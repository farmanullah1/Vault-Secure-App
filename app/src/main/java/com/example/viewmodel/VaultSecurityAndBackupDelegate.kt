package com.example.viewmodel

import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.BatchExifInspection
import com.example.data.repository.EncryptedMigrationProgress
import com.example.data.repository.VaultRepository
import com.example.security.PinHasher
import com.example.ui.components.TransientMessenger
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

enum class BrowserDownloadStatus {
    DOWNLOADING,
    SAVED,
    CANCELLED,
    FAILED
}

data class BrowserDownloadHistoryItem(
    val id: Long,
    val fileName: String,
    val mimeType: String,
    val folderName: String,
    val encrypted: Boolean,
    val bytes: Long,
    val status: BrowserDownloadStatus,
    val timestamp: Long = System.currentTimeMillis(),
    val errorDetail: String = ""
)

/**
 * ViewModel delegate coordinating:
 * 1. Nested album paths & per-album PBKDF2 PIN locks
 * 2. Streaming browser download-to-vault progress, queue history & cancellation
 * 3. Batch EXIF metadata inspection & scrubbing
 * 4. Migration of legacy unencrypted media into AES-256-GCM internal vault blobs
 */
class VaultSecurityAndBackupDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val messenger: TransientMessenger,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val pinHasher = PinHasher()

    private val _unlockedAlbumFolders = MutableStateFlow<Set<String>>(emptySet())
    val unlockedAlbumFolders: StateFlow<Set<String>> = _unlockedAlbumFolders.asStateFlow()

    private val _browserDownloadState = MutableStateFlow<BrowserDownloadState?>(null)
    val browserDownloadState: StateFlow<BrowserDownloadState?> = _browserDownloadState.asStateFlow()
    private val _browserDownloadHistory = MutableStateFlow<List<BrowserDownloadHistoryItem>>(emptyList())
    val browserDownloadHistory: StateFlow<List<BrowserDownloadHistoryItem>> = _browserDownloadHistory.asStateFlow()
    private var browserDownloadJob: Job? = null
    private var activeDownloadHistoryId: Long? = null

    private val _encryptedMigrationProgress = MutableStateFlow<EncryptedMigrationProgress?>(null)
    val encryptedMigrationProgress: StateFlow<EncryptedMigrationProgress?> = _encryptedMigrationProgress.asStateFlow()

    fun lockAllAlbums() {
        _unlockedAlbumFolders.value = emptySet()
    }

    fun lockAlbumNow(folderName: String) {
        _unlockedAlbumFolders.value = _unlockedAlbumFolders.value - folderName
    }

    fun clearBrowserDownloadHistory() {
        _browserDownloadHistory.value = _browserDownloadHistory.value.filter { it.status == BrowserDownloadStatus.DOWNLOADING }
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

    fun resetAllBrowserDownloadHistory() {
        browserDownloadJob?.cancel()
        browserDownloadJob = null
        activeDownloadHistoryId = null
        _browserDownloadState.value = null
        _browserDownloadHistory.value = emptyList()
    }

    private fun updateDownloadHistoryItem(id: Long, transform: (BrowserDownloadHistoryItem) -> BrowserDownloadHistoryItem) {
        _browserDownloadHistory.value = _browserDownloadHistory.value.map { item ->
            if (item.id == id) transform(item) else item
        }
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
        val entryId = System.nanoTime()
        activeDownloadHistoryId = entryId
        val targetFolder = folderName.ifBlank { "Browser" }
        _browserDownloadHistory.value = (listOf(
            BrowserDownloadHistoryItem(
                id = entryId,
                fileName = fileName,
                mimeType = mimeType,
                folderName = targetFolder,
                encrypted = encryptInternal,
                bytes = 0L,
                status = BrowserDownloadStatus.DOWNLOADING
            )
        ) + _browserDownloadHistory.value).take(25)
        browserDownloadJob = scope.launch {
            _browserDownloadState.value = BrowserDownloadState(
                isActive = true,
                fileName = fileName,
                downloadedBytes = 0L,
                totalBytes = -1L
            )
            var latestDownloaded = 0L
            try {
                repository.encryptedStorage.streamBrowserDownloadToVault(
                    url = url,
                    fileName = fileName,
                    mimeType = mimeType,
                    folderName = targetFolder,
                    encryptInternal = encryptInternal,
                    stripExifIfImage = stripExifIfImage,
                    safVaultFolderUri = repository.getVaultFolderUri(),
                    onProgress = { dl, total ->
                        latestDownloaded = dl
                        _browserDownloadState.value = BrowserDownloadState(
                            isActive = true,
                            fileName = fileName,
                            downloadedBytes = dl,
                            totalBytes = total
                        )
                        updateDownloadHistoryItem(entryId) {
                            it.copy(bytes = if (total > 0L) total else dl)
                        }
                    }
                )
                _browserDownloadState.value = null
                updateDownloadHistoryItem(entryId) {
                    it.copy(
                        status = BrowserDownloadStatus.SAVED,
                        bytes = latestDownloaded.coerceAtLeast(it.bytes),
                        timestamp = System.currentTimeMillis()
                    )
                }
                val suffix = if (encryptInternal) " (AES-256 encrypted)" else ""
                messenger.show("Saved '$fileName' to vault$suffix")
            } catch (ce: CancellationException) {
                _browserDownloadState.value = null
                updateDownloadHistoryItem(entryId) {
                    it.copy(status = BrowserDownloadStatus.CANCELLED, timestamp = System.currentTimeMillis())
                }
                throw ce
            } catch (e: Exception) {
                _browserDownloadState.value = null
                updateDownloadHistoryItem(entryId) {
                    it.copy(
                        status = BrowserDownloadStatus.FAILED,
                        errorDetail = e.message ?: "Download failed",
                        timestamp = System.currentTimeMillis()
                    )
                }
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
        val currentId = activeDownloadHistoryId
        browserDownloadJob?.cancel()
        browserDownloadJob = null
        activeDownloadHistoryId = null
        _browserDownloadState.value = null
        if (currentId != null) {
            updateDownloadHistoryItem(currentId) {
                it.copy(status = BrowserDownloadStatus.CANCELLED, timestamp = System.currentTimeMillis())
            }
        }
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

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.fromHex(): ByteArray {
        val clean = trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
