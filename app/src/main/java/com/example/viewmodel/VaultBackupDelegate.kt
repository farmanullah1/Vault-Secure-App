package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.core.DefaultDispatcherProvider
import com.example.core.DispatcherProvider
import com.example.core.Outcome
import com.example.data.backup.BackupBookmarkRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupWalletRecord
import com.example.data.backup.DryRunVerificationState
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.repository.VaultRepository
import com.example.security.MasterVaultCipher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupProgressState(
    val isActive: Boolean = true,
    val isExport: Boolean = true,
    val current: Int = 0,
    val total: Int = 0,
    val currentFileName: String = ""
)

/**
 * ViewModel delegate coordinating Passphrase-encrypted Backup v2 ("VBK2")
 * and Portable Media Backup v3 ("VBK3" .vaultpack).
 */
class VaultBackupDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val backupManager: BackupManager,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    private val onBackupExported: () -> Unit = {},
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val _backupProgress = MutableStateFlow<BackupProgressState?>(null)
    val backupProgress: StateFlow<BackupProgressState?> = _backupProgress.asStateFlow()
    private val _dryRunState = MutableStateFlow<DryRunVerificationState>(DryRunVerificationState.Idle)
    val dryRunState: StateFlow<DryRunVerificationState> = _dryRunState.asStateFlow()
    private var backupJob: Job? = null
    private var dryRunJob: Job? = null

    suspend fun inspectBackupNeedsPassphrase(srcUri: Uri): Boolean {
        return when (val res = backupManager.inspectNeedsPassphrase(srcUri)) {
            is Outcome.Ok -> res.value
            is Outcome.Fail -> false
        }
    }

    suspend fun inspectBackupFormat(srcUri: Uri): BackupFormat {
        return when (val res = backupManager.inspectBackupFormat(srcUri)) {
            is Outcome.Ok -> res.value
            is Outcome.Fail -> BackupFormat.V1_LEGACY_GZIP
        }
    }

    fun cancelBackupTransfer() {
        backupJob?.cancel()
        backupJob = null
        _backupProgress.value = null
        messenger.show("Backup transfer cancelled")
    }

    fun dismissDryRunVerification() {
        dryRunJob?.cancel()
        dryRunJob = null
        _dryRunState.value = DryRunVerificationState.Idle
    }

    fun verifyBackupArchiveDryRun(srcUri: Uri, passphrase: String?) {
        dryRunJob?.cancel()
        dryRunJob = scope.launch {
            _dryRunState.value = DryRunVerificationState.Verifying("Inspecting archive header...")
            try {
                when (
                    val res = BackupDryRunVerifier.verifyUriDryRun(
                        context = context,
                        src = srcUri,
                        passphrase = passphrase?.toCharArray(),
                        dispatcherProvider = dispatchers
                    ) { stage ->
                        _dryRunState.value = DryRunVerificationState.Verifying(stage)
                    }
                ) {
                    is Outcome.Ok -> {
                        _dryRunState.value = DryRunVerificationState.Verified(res.value)
                    }
                    is Outcome.Fail -> {
                        _dryRunState.value = DryRunVerificationState.Failed(res.error.userMessage)
                    }
                }
            } catch (ce: CancellationException) {
                _dryRunState.value = DryRunVerificationState.Idle
                throw ce
            } catch (e: Exception) {
                _dryRunState.value = DryRunVerificationState.Failed(e.message ?: "Unable to verify archive")
            }
        }
    }

    private fun collectWalletRecords(
        includeWalletAndBookmarks: Boolean,
        walletEntries: List<SecretWalletEntry>
    ): List<BackupWalletRecord> {
        if (!includeWalletAndBookmarks) return emptyList()
        return walletEntries.map { entry ->
            val unsealed = entry.unsealPayload()
            BackupWalletRecord(
                title = entry.title,
                category = entry.category,
                usernameOrHint = entry.usernameOrHint,
                primarySecret = unsealed.primarySecret,
                secondarySecret = unsealed.secondarySecret,
                expiryOrMeta = unsealed.expiryOrMeta,
                websiteOrIssuer = unsealed.websiteOrIssuer,
                notes = unsealed.notes,
                totpSecret = unsealed.totpSecret,
                isFavorite = entry.isFavorite
            )
        }
    }

    fun exportPassphraseBackup(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackPositions: List<PlaybackPositionRecord>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val favs = allMedia.filter { it.isFavorite }.map { it.fileName }
                val walletRecords = collectWalletRecords(includeWalletAndBookmarks, walletEntries)
                val bookmarkRecords = if (includeWalletAndBookmarks) {
                    bookmarks.map { BackupBookmarkRecord(it.title, it.url) }
                } else emptyList()

                val data = BackupData(
                    version = 2,
                    favorites = favs,
                    folders = folders,
                    playbackPositions = playbackPositions,
                    settings = settingsMap,
                    walletRecords = walletRecords,
                    browserBookmarks = bookmarkRecords
                )
                when (val res = backupManager.exportEncryptedBackup(destUri, passphrase.toCharArray(), data)) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        messenger.show("Encrypted backup exported (${favs.size} favs, ${walletRecords.size} wallet)")
                    }
                    is Outcome.Fail -> reportError("Backup export failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Backup export failed", e.message ?: "Could not write encrypted backup.", ErrorCategory.BACKUP, null)
            }
        }
    }

    fun exportPortableVaultPack(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackPositions: List<PlaybackPositionRecord>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val favs = allMedia.filter { it.isFavorite }.map { it.fileName }
                val walletRecords = collectWalletRecords(includeWalletAndBookmarks, walletEntries)
                val bookmarkRecords = if (includeWalletAndBookmarks) {
                    bookmarks.map { BackupBookmarkRecord(it.title, it.url) }
                } else emptyList()

                val baseData = BackupData(
                    version = 3,
                    favorites = favs,
                    folders = folders,
                    playbackPositions = playbackPositions,
                    settings = settingsMap,
                    walletRecords = walletRecords,
                    browserBookmarks = bookmarkRecords
                )
                _backupProgress.value = BackupProgressState(isActive = true, isExport = true, 0, allMedia.size, "Preparing...")
                val res = backupManager.exportPortableVaultPack(
                    context = context,
                    dest = destUri,
                    passphrase = passphrase.toCharArray(),
                    baseData = baseData,
                    mediaItems = allMedia
                ) { done, total, name ->
                    _backupProgress.value = BackupProgressState(true, true, done, total, name)
                }
                _backupProgress.value = null
                when (res) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        messenger.show("Portable .vaultpack exported (${res.value} item(s) + ${walletRecords.size} wallet)")
                    }
                    is Outcome.Fail -> reportError("Portable backup failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                _backupProgress.value = null
                throw ce
            } catch (e: Exception) {
                _backupProgress.value = null
                reportError("Portable backup failed", e.message ?: "Could not create .vaultpack archive.", ErrorCategory.BACKUP, null)
            }
        }
    }

    fun importPassphraseBackup(
        srcUri: Uri,
        passphrase: String?,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit,
        onNotesRestored: () -> Unit = {}
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val format = inspectBackupFormat(srcUri)
                if (format == BackupFormat.V3_PORTABLE_VAULTPACK) {
                    val pass = passphrase?.toCharArray() ?: run {
                        reportError("Passphrase required", "Enter the passphrase for this .vaultpack archive.", ErrorCategory.BACKUP, null)
                        return@launch
                    }
                    _backupProgress.value = BackupProgressState(true, false, 0, 1, "Unlocking .vaultpack...")
                    var restoredMediaCount = 0
                    val res = backupManager.importPortableVaultPack(
                        context = context,
                        src = srcUri,
                        passphrase = pass,
                        onMediaRestored = { rec, vUri, sizeBytes ->
                            val isNote = rec.mediaType == MediaType.NOTE.name
                            val sealedNote = if (isNote) MasterVaultCipher.sealText(rec.notePlaintext) else ""
                            database.mediaDao().insert(
                                VaultMediaItem(
                                    uriString = vUri,
                                    originalDirectory = rec.originalDirectory,
                                    fileName = rec.fileName,
                                    mimeType = rec.mimeType,
                                    mediaType = rec.mediaType,
                                    fileSizeBytes = sizeBytes,
                                    durationMs = rec.durationMs,
                                    dateAdded = rec.dateAdded,
                                    width = rec.width,
                                    height = rec.height,
                                    isFavorite = rec.isFavorite,
                                    folderName = rec.folderName,
                                    tagsCsv = rec.tagsCsv,
                                    noteContent = sealedNote,
                                    isEncryptedInternal = true
                                )
                            )
                            restoredMediaCount++
                        },
                        onProgress = { done, total, name ->
                            _backupProgress.value = BackupProgressState(true, false, done, total, name)
                        }
                    )
                    _backupProgress.value = null
                    when (res) {
                        is Outcome.Ok -> {
                            applyRestoredMetadata(res.value, currentMedia, applySettings)
                            onNotesRestored()
                            messenger.show("Restored .vaultpack ($restoredMediaCount item(s), ${res.value.walletRecords.size} wallet)")
                        }
                        is Outcome.Fail -> reportError("Portable restore failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                    }
                    return@launch
                }

                when (val res = backupManager.importEncryptedBackup(srcUri, passphrase?.toCharArray())) {
                    is Outcome.Ok -> {
                        val data = res.value
                        applyRestoredMetadata(data, currentMedia, applySettings)
                        messenger.show(
                            "Restored backup (${data.favorites.size} favs, ${data.walletRecords.size} wallet, ${data.browserBookmarks.size} bookmarks)"
                        )
                    }
                    is Outcome.Fail -> reportError("Backup restore failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                _backupProgress.value = null
                throw ce
            } catch (e: Exception) {
                _backupProgress.value = null
                reportError("Backup restore failed", e.message ?: "Unreadable backup archive.", ErrorCategory.BACKUP, null)
            }
        }
    }

    private suspend fun applyRestoredMetadata(
        data: BackupData,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit
    ) {
        if (data.favorites.isNotEmpty()) {
            val favSet = data.favorites.toSet()
            val toFav = currentMedia.filter { it.fileName in favSet }.map { it.id }
            if (toFav.isNotEmpty()) repository.batchSetFavorite(toFav, true)
        }
        if (data.folders.isNotEmpty()) {
            for (folder in data.folders) {
                if (database.albumDao().getAlbum(folder) == null) {
                    val parent = folder.substringBeforeLast('/', "").takeIf { folder.contains('/') } ?: ""
                    database.albumDao().upsert(VaultAlbumEntity(folderName = folder, parentFolderName = parent))
                }
            }
        }
        if (data.walletRecords.isNotEmpty()) {
            for (rec in data.walletRecords) {
                database.secretWalletDao().upsert(
                    SecretWalletEntry.createSealed(
                        title = rec.title,
                        category = WalletCategory.fromId(rec.category),
                        usernameOrHint = rec.usernameOrHint,
                        payload = SecretWalletPayload(
                            primarySecret = rec.primarySecret,
                            secondarySecret = rec.secondarySecret,
                            expiryOrMeta = rec.expiryOrMeta,
                            websiteOrIssuer = rec.websiteOrIssuer,
                            notes = rec.notes,
                            totpSecret = rec.totpSecret
                        ),
                        isFavorite = rec.isFavorite
                    )
                )
            }
        }
        if (data.browserBookmarks.isNotEmpty()) {
            for (bm in data.browserBookmarks) {
                database.browserBookmarkDao().insert(BrowserBookmarkEntity(title = bm.title, url = bm.url))
            }
        }
        applySettings(data.settings)
    }
}
