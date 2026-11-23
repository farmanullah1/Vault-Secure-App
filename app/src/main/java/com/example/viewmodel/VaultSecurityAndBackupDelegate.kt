package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.core.Outcome
import com.example.data.backup.BackupBookmarkRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupWalletRecord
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
import com.example.data.repository.BatchExifInspection
import com.example.data.repository.EncryptedMigrationProgress
import com.example.data.repository.VaultRepository
import com.example.security.MasterVaultCipher
import com.example.security.PinHasher
import com.example.security.PinSecurityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BrowserDownloadState(
    val isActive: Boolean = false,
    val fileName: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L
)

data class BackupProgressState(
    val isActive: Boolean = true,
    val isExport: Boolean = true,
    val current: Int = 0,
    val total: Int = 0,
    val currentFileName: String = ""
)

/**
 * Modular ViewModel delegate coordinating:
 * 1. Passphrase-encrypted Backup v2 ("VBK2") & Portable Media Backup v3 ("VBK3" .vaultpack)
 * 2. Nested album paths & per-album PBKDF2 PIN locks
 * 3. Streaming browser download-to-vault progress & cancellation
 * 4. Batch EXIF metadata inspection & scrubbing
 * 5. Migration of legacy unencrypted media into AES-256-GCM internal vault blobs
 */
class VaultSecurityAndBackupDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val securityManager: PinSecurityManager,
    private val backupManager: BackupManager,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val pinHasher = PinHasher()

    private val _unlockedAlbumFolders = MutableStateFlow<Set<String>>(emptySet())
    val unlockedAlbumFolders: StateFlow<Set<String>> = _unlockedAlbumFolders.asStateFlow()

    private val _browserDownloadState = MutableStateFlow<BrowserDownloadState?>(null)
    val browserDownloadState: StateFlow<BrowserDownloadState?> = _browserDownloadState.asStateFlow()
    private var browserDownloadJob: Job? = null

    private val _encryptedMigrationProgress = MutableStateFlow<EncryptedMigrationProgress?>(null)
    val encryptedMigrationProgress: StateFlow<EncryptedMigrationProgress?> = _encryptedMigrationProgress.asStateFlow()

    private val _backupProgress = MutableStateFlow<BackupProgressState?>(null)
    val backupProgress: StateFlow<BackupProgressState?> = _backupProgress.asStateFlow()
    private var backupJob: Job? = null

    fun lockAllAlbums() {
        _unlockedAlbumFolders.value = emptySet()
    }

    fun lockAlbumNow(folderName: String) {
        _unlockedAlbumFolders.value = _unlockedAlbumFolders.value - folderName
    }

    fun buildHierarchicalFolderPath(parentFolder: String?, leafName: String): String {
        val cleanLeaf = leafName.trim().replace("/", "-").take(40)
        if (cleanLeaf.isBlank()) return ""
        val cleanParent = parentFolder?.trim()?.trim('/') ?: ""
        return if (cleanParent.isBlank() || cleanParent == "Default") cleanLeaf else "$cleanParent/$cleanLeaf"
    }

    fun createNestedAlbum(
        parentFolder: String?,
        leafName: String,
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean
    ) {
        val fullPath = buildHierarchicalFolderPath(parentFolder, leafName)
        if (fullPath.isBlank()) return
        scope.launch {
            try {
                database.albumDao().upsert(
                    VaultAlbumEntity(
                        folderName = fullPath,
                        iconKey = iconKey,
                        accentHex = accentHex,
                        isPinned = isPinned,
                        parentFolderName = parentFolder?.trim()?.takeIf { it.isNotBlank() && it != "Default" } ?: "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
                messenger.show("Created album '$fullPath'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Album creation failed", e.message ?: "Could not save nested album.", ErrorCategory.STORAGE, null)
            }
        }
    }

    fun setAlbumPinLock(folderName: String, pin: String) {
        if (folderName.isBlank() || pin.length !in 4..8) return
        scope.launch {
            try {
                val existing = database.albumDao().getAlbum(folderName) ?: VaultAlbumEntity(folderName = folderName)
                val rec = pinHasher.create(pin.toCharArray())
                val updated = existing.copy(
                    isLocked = true,
                    pinHashHex = rec.hash.toHex(),
                    pinSaltHex = rec.salt.toHex(),
                    pinIterations = rec.iterations,
                    updatedAt = System.currentTimeMillis()
                )
                database.albumDao().upsert(updated)
                _unlockedAlbumFolders.value = _unlockedAlbumFolders.value + folderName
                messenger.show("PIN lock enabled for '$folderName'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Album lock failed", e.message ?: "Could not lock album.", ErrorCategory.SECURITY, null)
            }
        }
    }

    fun clearAlbumPinLock(folderName: String) {
        scope.launch {
            try {
                database.albumDao().setAlbumLock(
                    folderName = folderName,
                    isLocked = false,
                    pinHashHex = "",
                    pinSaltHex = "",
                    pinIterations = PinHasher.DEFAULT_ITERATIONS
                )
                _unlockedAlbumFolders.value = _unlockedAlbumFolders.value + folderName
                messenger.show("Removed PIN lock from '$folderName'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Unlock config failed", e.message ?: "Could not remove album lock.", ErrorCategory.SECURITY, null)
            }
        }
    }

    fun verifyAndUnlockAlbum(album: VaultAlbumEntity, pin: String): Boolean {
        if (!album.isLocked || album.pinHashHex.isBlank() || album.pinSaltHex.isBlank()) {
            _unlockedAlbumFolders.value = _unlockedAlbumFolders.value + album.folderName
            return true
        }
        val rec = PinHasher.Record(
            salt = album.pinSaltHex.fromHex(),
            hash = album.pinHashHex.fromHex(),
            iterations = album.pinIterations,
            version = PinHasher.VERSION_PBKDF2_210K
        )
        val ok = pinHasher.verify(pin.toCharArray(), rec)
        if (ok) {
            _unlockedAlbumFolders.value = _unlockedAlbumFolders.value + album.folderName
        }
        return ok
    }

    fun startStreamingBrowserDownload(
        url: String,
        fileName: String,
        mimeType: String,
        folderName: String,
        encryptInternal: Boolean,
        stripExifIfImage: Boolean
    ) {
        browserDownloadJob?.cancel()
        browserDownloadJob = scope.launch {
            _browserDownloadState.value = BrowserDownloadState(
                isActive = true,
                fileName = fileName,
                downloadedBytes = 0L,
                totalBytes = -1L
            )
            try {
                repository.encryptedStorage.streamBrowserDownloadToVault(
                    url = url,
                    fileName = fileName,
                    mimeType = mimeType,
                    folderName = folderName.ifBlank { "Browser" },
                    encryptInternal = encryptInternal,
                    stripExifIfImage = stripExifIfImage,
                    safVaultFolderUri = repository.getVaultFolderUri(),
                    onProgress = { dl, total ->
                        _browserDownloadState.value = BrowserDownloadState(
                            isActive = true,
                            fileName = fileName,
                            downloadedBytes = dl,
                            totalBytes = total
                        )
                    }
                )
                _browserDownloadState.value = null
                val suffix = if (encryptInternal) " (AES-256 encrypted)" else ""
                messenger.show("Saved '$fileName' to vault$suffix")
            } catch (ce: CancellationException) {
                _browserDownloadState.value = null
                throw ce
            } catch (e: Exception) {
                _browserDownloadState.value = null
                reportError(
                    "Browser download failed",
                    e.message ?: "Could not download '$fileName'.",
                    ErrorCategory.BROWSER
                ) {
                    startStreamingBrowserDownload(url, fileName, mimeType, folderName, encryptInternal, stripExifIfImage)
                }
            }
        }
    }

    fun cancelStreamingBrowserDownload() {
        browserDownloadJob?.cancel()
        browserDownloadJob = null
        _browserDownloadState.value = null
        messenger.show("Download cancelled")
    }

    suspend fun inspectSelectedExif(items: List<VaultMediaItem>): BatchExifInspection {
        return repository.encryptedStorage.inspectBatchExif(items)
    }

    fun scrubSelectedExif(items: List<VaultMediaItem>, onFinished: () -> Unit = {}) {
        scope.launch {
            try {
                val result = repository.encryptedStorage.batchScrubExif(items)
                if (result.processed == 0) {
                    messenger.show("Select at least one photo to scrub EXIF metadata")
                } else {
                    messenger.show("Scrubbed EXIF tags from ${result.scrubbed}/${result.processed} photo(s)")
                }
                onFinished()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("EXIF scrub failed", e.message ?: "Could not scrub selected photos.", ErrorCategory.STORAGE, null)
            }
        }
    }

    fun migrateUnencryptedToEncryptedVault() {
        scope.launch {
            try {
                val migrated = repository.encryptedStorage.migrateUnencryptedMediaToInternalVault { prog ->
                    _encryptedMigrationProgress.value = prog
                }
                _encryptedMigrationProgress.value = null
                if (migrated == 0) {
                    messenger.show("All vault items are already sealed internally")
                } else {
                    messenger.show("Encrypted $migrated item(s) with AES-256-GCM")
                }
            } catch (ce: CancellationException) {
                _encryptedMigrationProgress.value = null
                throw ce
            } catch (e: Exception) {
                _encryptedMigrationProgress.value = null
                reportError("Encryption migration failed", e.message ?: "Could not encrypt existing items.", ErrorCategory.STORAGE) {
                    migrateUnencryptedToEncryptedVault()
                }
            }
        }
    }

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
                    is Outcome.Ok -> messenger.show("Encrypted backup exported (${favs.size} favs, ${walletRecords.size} wallet)")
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
                    is Outcome.Ok -> messenger.show("Portable .vaultpack exported (${res.value} item(s) + ${walletRecords.size} wallet)")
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
                            messenger.show(
                                "Restored .vaultpack ($restoredMediaCount item(s), ${res.value.walletRecords.size} wallet)"
                            )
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

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.fromHex(): ByteArray {
        val clean = trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
