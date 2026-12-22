package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.core.DefaultDispatcherProvider
import com.example.core.DispatcherProvider
import com.example.core.Outcome
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupExportFilter
import com.example.data.backup.BackupExportScopeMode
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.DryRunVerificationState
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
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
 * and Portable Media Backup v3 ("VBK3" .vaultpack) across vault media,
 * virtual directories, multi-album links, Far-Gallery sync history, PDF states,
 * Secret Wallet credentials, and settings.
 */
class VaultBackupDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val backupManager: BackupManager,
    private val miniAppStateStore: MiniAppStateStore,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    private val onBackupExported: () -> Unit = {},
    private val onBackupVerified: (formatLabel: String) -> Unit = {},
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
                        onBackupVerified(formatLabel(res.value.format))
                        _dryRunState.value = DryRunVerificationState.Verified(res.value)
                    }
                    is Outcome.Fail -> _dryRunState.value = DryRunVerificationState.Failed(res.error.userMessage)
                }
            } catch (ce: CancellationException) {
                _dryRunState.value = DryRunVerificationState.Idle
                throw ce
            } catch (e: Exception) {
                _dryRunState.value = DryRunVerificationState.Failed(e.message ?: "Unable to verify archive")
            }
        }
    }

    fun exportPassphraseBackup(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackMemoryMap: Map<Long, PlaybackMemoryEntity>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>,
        albumMetadataMap: Map<String, VaultAlbumEntity> = emptyMap(),
        albumRefs: List<VaultMediaAlbumCrossRef> = emptyList()
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val data = VaultBackupMetadataBuilder.buildExtendedBackupData(
                    database = database,
                    miniAppStateStore = miniAppStateStore,
                    version = 2,
                    includeWalletAndBookmarks = includeWalletAndBookmarks,
                    allMedia = allMedia,
                    folders = folders,
                    playbackMemoryMap = playbackMemoryMap,
                    settingsMap = settingsMap,
                    walletEntries = walletEntries,
                    bookmarks = bookmarks,
                    albumMetadataMap = albumMetadataMap,
                    albumRefs = albumRefs
                )
                when (val res = backupManager.exportEncryptedBackup(destUri, passphrase.toCharArray(), data)) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        val verifyRes = BackupDryRunVerifier.verifyUriDryRun(
                            context = context,
                            src = destUri,
                            passphrase = passphrase.toCharArray(),
                            dispatcherProvider = dispatchers
                        )
                        if (verifyRes is Outcome.Ok) {
                            onBackupVerified(formatLabel(verifyRes.value.format))
                            messenger.show(
                                "Encrypted backup exported & verified (${data.favorites.size} favs, ${data.vaultDirectories.size} dirs, ${data.walletRecords.size} wallet)"
                            )
                        } else {
                            val reason = (verifyRes as? Outcome.Fail)?.error?.userMessage ?: "verification failed"
                            reportError("Backup verification warning", "Exported file could not be verified: $reason", ErrorCategory.BACKUP, null)
                        }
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
        playbackMemoryMap: Map<Long, PlaybackMemoryEntity>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>,
        albumMetadataMap: Map<String, VaultAlbumEntity> = emptyMap(),
        albumRefs: List<VaultMediaAlbumCrossRef> = emptyList(),
        exportFilter: BackupExportFilter = BackupExportFilter()
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val filteredMedia = exportFilter.filterMedia(allMedia)
                val filteredIds = filteredMedia.map { it.id }.toSet()
                val scopedFolders = if (exportFilter.mode == BackupExportScopeMode.FULL_VAULT) {
                    folders
                } else {
                    filteredMedia.map { it.folderName }.distinct()
                }
                val scopedPlayback = if (exportFilter.mode == BackupExportScopeMode.FULL_VAULT) {
                    playbackMemoryMap
                } else {
                    playbackMemoryMap.filterKeys { it in filteredIds }
                }
                val scopedAlbumMeta = if (exportFilter.mode == BackupExportScopeMode.FULL_VAULT) {
                    albumMetadataMap
                } else {
                    val folderSet = scopedFolders.map { it.lowercase() }.toSet()
                    albumMetadataMap.filterKeys { it.lowercase() in folderSet }
                }
                val scopedRefs = if (exportFilter.mode == BackupExportScopeMode.FULL_VAULT) {
                    albumRefs
                } else {
                    albumRefs.filter { it.mediaId in filteredIds }
                }
                val baseData = VaultBackupMetadataBuilder.buildExtendedBackupData(
                    database = database,
                    miniAppStateStore = miniAppStateStore,
                    version = 3,
                    includeWalletAndBookmarks = includeWalletAndBookmarks,
                    allMedia = filteredMedia,
                    folders = scopedFolders,
                    playbackMemoryMap = scopedPlayback,
                    settingsMap = settingsMap,
                    walletEntries = walletEntries,
                    bookmarks = bookmarks,
                    albumMetadataMap = scopedAlbumMeta,
                    albumRefs = scopedRefs
                )
                _backupProgress.value = BackupProgressState(isActive = true, isExport = true, 0, filteredMedia.size, "Preparing...")
                val res = backupManager.exportPortableVaultPack(
                    context = context,
                    dest = destUri,
                    passphrase = passphrase.toCharArray(),
                    baseData = baseData,
                    mediaItems = filteredMedia
                ) { done, total, name ->
                    _backupProgress.value = BackupProgressState(true, true, done, total, name)
                }
                _backupProgress.value = null
                when (res) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        _backupProgress.value = BackupProgressState(true, true, filteredMedia.size, filteredMedia.size, "Verifying archive...")
                        val verifyRes = BackupDryRunVerifier.verifyUriDryRun(
                            context = context,
                            src = destUri,
                            passphrase = passphrase.toCharArray(),
                            dispatcherProvider = dispatchers
                        )
                        _backupProgress.value = null
                        if (verifyRes is Outcome.Ok) {
                            onBackupVerified(formatLabel(verifyRes.value.format))
                            messenger.show(
                                "Portable .vaultpack exported & verified (${res.value} item(s), ${baseData.vaultDirectories.size} dirs, ${baseData.walletRecords.size} wallet)"
                            )
                        } else {
                            val reason = (verifyRes as? Outcome.Fail)?.error?.userMessage ?: "verification failed"
                            reportError("Backup verification warning", "Exported .vaultpack could not be verified: $reason", ErrorCategory.BACKUP, null)
                        }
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
                    val dirRepo = repository.directoryRepository
                    val newlyRestoredMedia = mutableListOf<VaultMediaItem>()
                    val res = backupManager.importPortableVaultPack(
                        context = context,
                        src = srcUri,
                        passphrase = pass,
                        onMediaRestored = { rec, vUri, sizeBytes ->
                            val isNote = rec.mediaType == MediaType.NOTE.name
                            val sealedNote = if (isNote) MasterVaultCipher.sealText(rec.notePlaintext) else ""
                            val resolvedDirId: Long? = runCatching {
                                dirRepo?.getOrCreatePath(rec.directoryPath.ifBlank { "/${rec.folderName}" })?.id
                            }.getOrNull()
                            val item = VaultMediaItem(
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
                                isEncryptedInternal = true,
                                directoryId = resolvedDirId,
                                contentSha256 = rec.contentSha256
                            )
                            val insertedId = database.mediaDao().insert(item)
                            newlyRestoredMedia.add(item.copy(id = insertedId))
                            restoredMediaCount++
                        },
                        onProgress = { done, total, name ->
                            _backupProgress.value = BackupProgressState(true, false, done, total, name)
                        }
                    )
                    _backupProgress.value = null
                    when (res) {
                        is Outcome.Ok -> {
                            applyRestoredMetadata(res.value, currentMedia + newlyRestoredMedia, applySettings)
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
                            "Restored backup (${data.favorites.size} favs, ${data.vaultDirectories.size} dirs, ${data.walletRecords.size} wallet)"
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

    internal suspend fun applyRestoredMetadata(
        data: BackupData,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit
    ) {
        VaultBackupMetadataRestorer.applyRestoredMetadata(
            database = database,
            repository = repository,
            miniAppStateStore = miniAppStateStore,
            data = data,
            currentMedia = currentMedia,
            applySettings = applySettings
        )
    }

    private fun formatLabel(format: BackupFormat): String = when (format) {
        BackupFormat.V3_PORTABLE_VAULTPACK -> "VBK3"
        BackupFormat.V2_ENCRYPTED_METADATA -> "VBK2"
        BackupFormat.V1_LEGACY_GZIP -> "V1"
    }
}
