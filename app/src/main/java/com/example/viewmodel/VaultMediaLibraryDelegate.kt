package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.ErrorCategory
import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

data class PendingShareImport(
    val uris: List<Uri> = emptyList(),
    val sharedText: String? = null,
    val sharedSubject: String? = null,
    val mimeType: String = "*/*",
    val isFarGalleryTransfer: Boolean = false
) {
    val totalCount: Int get() = uris.size + if (!sharedText.isNullOrBlank()) 1 else 0
}

/**
 * Modular ViewModel delegate managing Vault Media operations:
 * - Windowed Room pagination (`mediaPageLimit`, `hasMoreMedia`, `loadNextMediaPage`)
 * - Lock-gated external Share-Into-Vault (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
 * - Batch Trash / Restore / Delete / Move / Favorite / Rename / Redact / Trim / EXIF sanitize
 * - Duplicate finder scan and safe cleanup
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class VaultMediaLibraryDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val securityManager: PinSecurityManager,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    companion object {
        const val INITIAL_PAGE_LIMIT = 180
        const val PAGE_STEP = 180
    }

    private val _mediaPageLimit = MutableStateFlow(INITIAL_PAGE_LIMIT)
    val mediaPageLimit: StateFlow<Int> = _mediaPageLimit.asStateFlow()

    val totalActiveMediaCount: StateFlow<Int> = combine(repository.totalActiveCount, isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val pagedMediaWindow: StateFlow<List<VaultMediaItem>> = combine(_mediaPageLimit, isDecoyActive) { limit, isDecoy ->
        if (isDecoy) 0 else limit
    }.flatMapLatest { limit ->
        if (limit <= 0) kotlinx.coroutines.flow.flowOf(emptyList())
        else repository.getMediaWindowed(limit)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasMoreMedia: StateFlow<Boolean> = combine(totalActiveMediaCount, _mediaPageLimit, isDecoyActive) { total, limit, isDecoy ->
        !isDecoy && total > limit
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), false)

    fun loadNextMediaPage() {
        _mediaPageLimit.value = (_mediaPageLimit.value + PAGE_STEP).coerceAtMost(50_000)
    }

    fun resetMediaPageWindow() {
        _mediaPageLimit.value = INITIAL_PAGE_LIMIT
    }

    private val _pendingShareImport = MutableStateFlow<PendingShareImport?>(null)
    val pendingShareImport: StateFlow<PendingShareImport?> = _pendingShareImport.asStateFlow()

    /** Results of the last Far-Gallery protocol transfer, observable by MainActivity for setResult(). */
    private val _farGalleryTransferResults = MutableStateFlow<List<FarGalleryTransferResult>?>(null)
    val farGalleryTransferResults: StateFlow<List<FarGalleryTransferResult>?> = _farGalleryTransferResults.asStateFlow()

    fun queueIncomingShare(
        uris: List<Uri>,
        sharedText: String?,
        sharedSubject: String?,
        mimeType: String,
        isFarGalleryTransfer: Boolean = false
    ) {
        val cleanText = sharedText?.trim()?.takeIf { it.isNotBlank() }
        if (uris.isEmpty() && cleanText == null) return
        _pendingShareImport.value = PendingShareImport(
            uris = uris.distinct(),
            sharedText = cleanText,
            sharedSubject = sharedSubject?.trim()?.takeIf { it.isNotBlank() },
            mimeType = mimeType,
            isFarGalleryTransfer = isFarGalleryTransfer
        )
    }

    fun dismissPendingShare() {
        _pendingShareImport.value = null
    }

    fun commitPendingShare(
        folderName: String,
        stripExifPhotos: Boolean,
        onImportProgress: (ImportProgress?) -> Unit,
        onNotesChanged: () -> Unit
    ) {
        val pending = _pendingShareImport.value ?: return
        if (isDecoyActive.value) {
            _pendingShareImport.value = null
            messenger.show("Nothing imported in this session")
            return
        }
        _pendingShareImport.value = null
        scope.launch {
            val targetFolder = folderName.ifBlank { "Shared" }
            val isFarGalleryTarget = targetFolder.equals(
                com.example.data.fargallery.FarGallerySyncRepository.FAR_GALLERY_FOLDER,
                ignoreCase = true
            )
            val tagsCsv = if (isFarGalleryTarget) "shared,far_gallery" else "shared"
            val sourceIdTag = if (isFarGalleryTarget) com.example.data.fargallery.FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID else "new"
            var importedCount = 0
            try {
                if (!pending.sharedText.isNullOrBlank()) {
                    val title = pending.sharedSubject ?: "Shared Note ${System.currentTimeMillis() % 10000}"
                    repository.saveNote(title, pending.sharedText, targetFolder)
                    importedCount++
                    onNotesChanged()
                }
                val total = pending.uris.size
                pending.uris.forEachIndexed { idx, uri ->
                    val nameAndMime = withContext(Dispatchers.IO) { resolveSharedMeta(uri, pending.mimeType) }
                    onImportProgress(ImportProgress(idx + 1, total.coerceAtLeast(1), nameAndMime.first))
                    val importedId: Long? = withContext(Dispatchers.IO) {
                        if (stripExifPhotos && nameAndMime.second.startsWith("image/jpeg", ignoreCase = true)) {
                            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            if (raw != null) {
                                val tmp = java.io.File.createTempFile("share_exif_", ".jpg", context.cacheDir)
                                try {
                                    tmp.writeBytes(raw)
                                    ExifSanitizer.sanitizePhotoFile(tmp)
                                    val cleanBytes = tmp.readBytes()
                                    val shaHex = computeSha256(cleanBytes)
                                    val newId = repository.saveInternalVaultBytes(
                                        fileName = nameAndMime.first,
                                        mimeType = nameAndMime.second,
                                        bytes = cleanBytes,
                                        folderName = targetFolder,
                                        originDir = if (isFarGalleryTarget) "Far Gallery" else "Shared Into Vault",
                                        tagsCsv = tagsCsv
                                    )
                                    database.mediaDao().getMediaById(newId)?.let { saved ->
                                        database.mediaDao().update(saved.copy(sourceId = sourceIdTag, contentSha256 = shaHex))
                                    }
                                    newId
                                } finally {
                                    tmp.delete()
                                }
                            } else null
                        } else if (securityManager.preferEncryptedInternalVault) {
                            repository.encryptedStorage.importUriToEncryptedBlob(
                                sourceUri = uri,
                                fileName = nameAndMime.first,
                                mimeType = nameAndMime.second,
                                sourceSize = nameAndMime.third,
                                directoryGuess = if (isFarGalleryTarget) "Far Gallery" else "Shared Into Vault",
                                folderName = targetFolder
                            )?.let { item ->
                                val shaHex = computeUriSha256(uri)
                                val id = database.mediaDao().insert(
                                    item.copy(
                                        tagsCsv = tagsCsv,
                                        sourceId = sourceIdTag,
                                        contentSha256 = shaHex
                                    )
                                )
                                repository.syncNewItemDirectoryAndAlbum(id, targetFolder)
                                id
                            }
                        } else {
                            null
                        }
                    }
                    if (importedId != null && isFarGalleryTarget) {
                        withContext(Dispatchers.IO) {
                            val saved = database.mediaDao().getMediaById(importedId)
                            if (saved != null) {
                                val conn = database.farGalleryDao().getPrimaryConnection() ?: run {
                                    val id = database.farGalleryDao().upsertConnection(
                                        com.example.data.model.FarGalleryConnectionEntity(
                                            displayName = "Far Gallery (Share Import)",
                                            connectionMethod = com.example.data.model.FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                                            status = com.example.data.model.FarGalleryConnectionEntity.STATUS_CONNECTED
                                        )
                                    )
                                    database.farGalleryDao().getConnectionById(id)
                                }
                                if (conn != null) {
                                    database.farGalleryDao().upsertSyncItem(
                                        com.example.data.model.FarGallerySyncItemEntity(
                                            connectionId = conn.id,
                                            remoteKey = "share://$importedId/${java.util.UUID.randomUUID()}",
                                            fileName = saved.fileName,
                                            fileSizeBytes = saved.fileSizeBytes,
                                            sourceLastModified = saved.dateAdded,
                                            contentSha256 = saved.contentSha256.orEmpty(),
                                            localMediaId = importedId,
                                            syncState = com.example.data.model.FarGallerySyncItemEntity.STATE_IMPORTED,
                                            syncedAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (importedId == null && !securityManager.preferEncryptedInternalVault) {
                        repository.importFiles(listOf(uri), isMove = false) {}
                        importedCount++
                    } else if (importedId != null) {
                        importedCount++
                    }
                }
                onImportProgress(null)
                messenger.show("Encrypted & saved $importedCount shared item(s) to '$targetFolder'")
            } catch (ce: CancellationException) {
                onImportProgress(null)
                throw ce
            } catch (e: Exception) {
                onImportProgress(null)
                reportError("Share import failed", e.message ?: "Could not import shared content.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    /**
     * Imports a Far-Gallery protocol transfer without interactive confirmation.
     * Streams each URI directly into MasterVaultCipher encrypted storage, computes
     * full SHA-256 during streaming, verifies by encrypted read-back, commits
     * VaultMediaItem + /Far-Gallery directory + Far-Gallery album membership,
     * and returns per-item durable outcomes via [onComplete].
     */
    fun commitFarGalleryTransfer(onComplete: (results: List<FarGalleryTransferResult>) -> Unit) {
        val pending = _pendingShareImport.value ?: return
        if (!pending.isFarGalleryTransfer) {
            onComplete(emptyList())
            return
        }
        if (isDecoyActive.value) {
            _pendingShareImport.value = null
            onComplete(emptyList())
            return
        }
        _pendingShareImport.value = null

        scope.launch {
            val results = mutableListOf<FarGalleryTransferResult>()
            val targetFolder = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE
            val tagsCsv = "shared,far_gallery"
            val sourceIdTag = com.example.data.fargallery.FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID

            val farDirId = ensureFarGalleryDirectory()
            ensureFarGalleryAlbum()

            pending.uris.forEachIndexed { idx, uri ->
                val result = importSingleFarGalleryUri(
                    uri = uri,
                    itemId = "item_$idx",
                    total = pending.uris.size,
                    index = idx,
                    targetFolder = targetFolder,
                    tagsCsv = tagsCsv,
                    sourceIdTag = sourceIdTag,
                    farDirId = farDirId
                )
                results += result
            }

            _farGalleryTransferResults.value = results.toList()
            onComplete(results.toList())
        }
    }

    private suspend fun ensureFarGalleryDirectory(): Long {
        val dirRepo = repository.directoryRepository ?: return 1L
        return withContext(Dispatchers.IO) {
            dirRepo.getOrCreatePath(
                "/Far-Gallery",
                virtualKind = com.example.data.model.VaultDirectoryEntity.KIND_FAR_GALLERY
            ).id
        }
    }

    private suspend fun ensureFarGalleryAlbum() {
        val albumDao = repository.albumDao ?: return
        withContext(Dispatchers.IO) {
            if (albumDao.getAlbum(FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE) == null) {
                albumDao.upsert(
                    com.example.data.model.VaultAlbumEntity(
                        folderName = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE,
                        iconKey = "folder",
                        accentHex = 0xFF6366F1L,
                        isPinned = true,
                        description = "Imported encrypted media from Far-Gallery"
                    )
                )
            }
        }
    }

    private suspend fun importSingleFarGalleryUri(
        uri: Uri,
        itemId: String,
        total: Int,
        index: Int,
        targetFolder: String,
        tagsCsv: String,
        sourceIdTag: String,
        farDirId: Long
    ): FarGalleryTransferResult {
        val sizeBytes = resolveSharedMeta(uri, "*/*").third

        // Validate content URI scheme
        if (uri.scheme != "content") {
            return FarGalleryTransferResult(
                itemId = itemId,
                status = FarGalleryIntegrationContract.STATUS_INVALID_URI,
                sizeBytes = sizeBytes,
                errorCode = "NON_CONTENT_URI"
            )
        }

        val blobFile = VaultBlobUri.createNewBlobFile(
            context,
            android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(
                context.contentResolver.getType(uri) ?: "*/*"
            ) ?: "vblob"
        )

        var writtenPlain: Long = -1L
        var shaHex: String? = null

        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val digest = MessageDigest.getInstance("SHA-256")
                val digestInput = DigestInputStream(input, digest)
                writtenPlain = MasterVaultCipher.encryptStream(
                    digestInput,
                    blobFile,
                    sizeBytes.takeIf { it > 0L }
                )
                shaHex = digest.digest().joinToString("") { "%02x".format(it) }
            } ?: throw IOException("Cannot open input stream for $uri")

            // Verify header
            val header = MasterVaultCipher.readHeader(blobFile)
            if (header == null || header.plaintextLength != writtenPlain) {
                blobFile.delete()
                FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_VERIFY_FAILED,
                    sha256 = shaHex,
                    sizeBytes = writtenPlain.coerceAtLeast(0),
                    errorCode = "HEADER_MISMATCH"
                )
            } else {
                // Read-back verification: compute SHA-256 of decrypted content via encrypted read path
                val verifyDigest = MessageDigest.getInstance("SHA-256")
                var pos = 0L
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = MasterVaultCipher.readSlice(blobFile, pos, buf, 0, buf.size)
                    if (n <= 0) break
                    verifyDigest.update(buf, 0, n)
                    pos += n
                    if (pos >= header.plaintextLength) break
                }
                val verifySha = verifyDigest.digest().joinToString("") { "%02x".format(it) }

                if (verifySha != shaHex) {
                    blobFile.delete()
                    FarGalleryTransferResult(
                        itemId = itemId,
                        status = FarGalleryIntegrationContract.STATUS_VERIFY_FAILED,
                        sha256 = shaHex,
                        sizeBytes = writtenPlain.coerceAtLeast(0),
                        errorCode = "HASH_MISMATCH"
                    )
                } else {
                    // Exact-content deduplication
                    val existing = database.mediaDao().findActiveBySha256(shaHex)
                    val mediaId: Long
                    if (existing != null) {
                        mediaId = existing.id
                        repository.syncNewItemDirectoryAndAlbum(mediaId, targetFolder)
                        database.mediaAlbumRefDao().insert(
                            com.example.data.model.VaultMediaAlbumCrossRef(mediaId, targetFolder)
                        )
                    } else {
                        val vblobUri = VaultBlobUri.toUriString(blobFile.name)
                        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                        val mediaType = MediaType.fromMimeType(mime)
                        val item = VaultMediaItem(
                            uriString = vblobUri,
                            originalPathOrUri = uri.toString(),
                            originalDirectory = "Far-Gallery",
                            fileName = blobFile.name,
                            mimeType = mime,
                            mediaType = mediaType.name,
                            fileSizeBytes = writtenPlain.coerceAtLeast(0),
                            dateAdded = System.currentTimeMillis(),
                            folderName = targetFolder,
                            directoryId = farDirId,
                            sourceId = sourceIdTag,
                            tagsCsv = tagsCsv,
                            isEncryptedInternal = true,
                            contentSha256 = shaHex
                        )
                        val newId = database.mediaDao().insert(item)
                        database.mediaAlbumRefDao().insert(
                            com.example.data.model.VaultMediaAlbumCrossRef(newId, targetFolder)
                        )
                        mediaId = newId
                    }

                    // Record Far-Gallery sync item
                    val conn = database.farGalleryDao().getPrimaryConnection() ?: run {
                        val id = database.farGalleryDao().upsertConnection(
                            com.example.data.model.FarGalleryConnectionEntity(
                                displayName = "Far-Gallery (Protocol Import)",
                                connectionMethod = com.example.data.model.FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                                status = com.example.data.model.FarGalleryConnectionEntity.STATUS_CONNECTED
                            )
                        )
                        database.farGalleryDao().getConnectionById(id)
                    }
                    if (conn != null) {
                        database.farGalleryDao().upsertSyncItem(
                            com.example.data.model.FarGallerySyncItemEntity(
                                connectionId = conn.id,
                                remoteKey = "fargallery://$mediaId/${java.util.UUID.randomUUID()}",
                                fileName = blobFile.name,
                                fileSizeBytes = writtenPlain.coerceAtLeast(0),
                                sourceLastModified = System.currentTimeMillis(),
                                contentSha256 = shaHex.orEmpty(),
                                localMediaId = mediaId,
                                syncState = com.example.data.model.FarGallerySyncItemEntity.STATE_IMPORTED,
                                syncedAt = System.currentTimeMillis()
                            )
                        )
                    }

                    FarGalleryTransferResult(
                        itemId = itemId,
                        status = FarGalleryIntegrationContract.STATUS_VERIFIED,
                        sha256 = shaHex,
                        sizeBytes = writtenPlain.coerceAtLeast(0)
                    )
                }
            }
        } catch (e: Exception) {
            runCatching { blobFile.delete() }
            DiagLog.e("far_gallery_protocol", "Failed importing $uri", e)
            FarGalleryTransferResult(
                itemId = itemId,
                status = FarGalleryIntegrationContract.STATUS_ENCRYPTION_FAILED,
                sizeBytes = sizeBytes,
                errorCode = e.javaClass.simpleName
            )
        }
    }

    private fun computeSha256(bytes: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun computeUriSha256(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { inp ->
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }.getOrNull()

    private fun resolveSharedMeta(uri: Uri, fallbackMime: String): Triple<String, String, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameCol = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameCol != -1) name = c.getString(nameCol)
                    if (sizeCol != -1) size = c.getLong(sizeCol)
                }
            }
        }
        val mime = context.contentResolver.getType(uri) ?: fallbackMime.takeIf { it != "*/*" } ?: "application/octet-stream"
        val cleanName = name?.takeIf { it.isNotBlank() } ?: run {
            val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
            "shared_${System.currentTimeMillis() % 100000}.$ext"
        }
        return Triple(cleanName, mime, size)
    }

    fun saveTrimmedVideoClip(originalItem: VaultMediaItem, startMs: Long, endMs: Long, clipName: String) {
        scope.launch {
            if (isDecoyActive.value) return@launch
            try {
                val duration = (endMs - startMs).coerceAtLeast(0L)
                val trimmedName = if (clipName.endsWith(".mp4", ignoreCase = true)) clipName else "$clipName.mp4"
                val estimatedBytes = if (originalItem.durationMs > 0) {
                    ((duration.toDouble() / originalItem.durationMs) * originalItem.fileSizeBytes).toLong().coerceAtLeast(1024L)
                } else {
                    originalItem.fileSizeBytes
                }
                val newItem = VaultMediaItem(
                    uriString = MediaClipUri.formatClipUri(originalItem.uriString, startMs, endMs),
                    originalPathOrUri = originalItem.originalPathOrUri,
                    originalDirectory = originalItem.originalDirectory,
                    fileName = trimmedName,
                    mimeType = "video/mp4",
                    mediaType = MediaType.VIDEO.name,
                    fileSizeBytes = estimatedBytes,
                    durationMs = duration,
                    dateAdded = System.currentTimeMillis(),
                    width = originalItem.width,
                    height = originalItem.height,
                    isFavorite = false,
                    folderName = originalItem.folderName,
                    sourceId = originalItem.sourceId
                )
                database.mediaDao().insert(newItem)
                messenger.show("Saved trimmed clip: $trimmedName")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Trim clip failed",
                    e.message ?: "Could not save trimmed video clip.",
                    ErrorCategory.MEDIA,
                    false
                ) { saveTrimmedVideoClip(originalItem, startMs, endMs, clipName) }
            }
        }
    }

    // Duplicate Finder & Remover
    val duplicateFinder = DuplicateFinder(context.contentResolver, database.mediaDao(), context.applicationContext)

    private val _duplicateGroups = MutableStateFlow<List<DuplicateFinder.DuplicateGroup>?>(null)
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> = _duplicateGroups.asStateFlow()

    private val _isScanningDuplicates = MutableStateFlow(false)
    val isScanningDuplicates: StateFlow<Boolean> = _isScanningDuplicates.asStateFlow()

    private val _duplicateScanProgress = MutableStateFlow(0 to 0)
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> = _duplicateScanProgress.asStateFlow()

    private var duplicateScanJob: Job? = null

    fun scanDuplicates() {
        if (_isScanningDuplicates.value) return
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = true
        _duplicateScanProgress.value = 0 to 0
        duplicateScanJob = scope.launch {
            try {
                val results = duplicateFinder.find { done, total ->
                    _duplicateScanProgress.value = done to total
                }
                _duplicateGroups.value = results
            } catch (_: CancellationException) {
                // Cancelled by user
            } catch (e: Exception) {
                reportError(
                    "Duplicate scan failed",
                    e.message ?: "Could not hash vault files.",
                    ErrorCategory.STORAGE,
                    true
                ) { scanDuplicates() }
            } finally {
                _isScanningDuplicates.value = false
            }
        }
    }

    fun cancelDuplicateScan() {
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = false
    }

    fun moveDuplicatesToTrash(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        scope.launch {
            try {
                database.mediaDao().moveToTrashBatch(itemIds, System.currentTimeMillis())
                val current = _duplicateGroups.value
                if (current != null) {
                    val updated = current.mapNotNull { group ->
                        val remainingItems = group.items.filterNot { it.id in itemIds }
                        val remainingIds = group.ids.filterNot { it in itemIds }
                        if (remainingIds.size > 1) {
                            group.copy(ids = remainingIds, items = remainingItems)
                        } else {
                            null
                        }
                    }
                    _duplicateGroups.value = updated
                }

                messenger.show(
                    text = "Moved ${itemIds.size} duplicate(s) to Trash",
                    actionLabel = "Undo",
                    onAction = {
                        scope.launch {
                            try {
                                database.mediaDao().restoreFromTrashBatch(itemIds)
                                scanDuplicates()
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                reportError(
                                    "Undo duplicate trash failed",
                                    e.message ?: "Could not restore trashed duplicates.",
                                    ErrorCategory.STORAGE,
                                    false
                                ) { scanDuplicates() }
                            }
                        }
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Could not move duplicates",
                    e.message ?: "Failed moving redundant copies to Trash.",
                    ErrorCategory.STORAGE,
                    false
                ) { moveDuplicatesToTrash(itemIds) }
            }
        }
    }

    fun autoResolveAllKeepOldest() {
        val groups = _duplicateGroups.value ?: return
        val toTrash = mutableListOf<Long>()
        for (g in groups) {
            if (g.items.size > 1) {
                toTrash.addAll(g.items.drop(1).map { it.id })
            }
        }
        if (toTrash.isNotEmpty()) {
            moveDuplicatesToTrash(toTrash)
        }
    }
}

/** Per-item result returned by Vault to Far-Gallery after protocol import. */
data class FarGalleryTransferResult(
    val itemId: String,
    val status: String,
    val sha256: String? = null,
    val sizeBytes: Long = 0,
    val errorCode: String? = null
)

/**
 * Wraps an [InputStream] to compute a SHA-256 digest of all bytes read,
 * without writing plaintext to disk. Used by Far-Gallery protocol import
 * to hash content while streaming into MasterVaultCipher.
 */
private class DigestInputStream(
    private val inner: InputStream,
    private val digest: MessageDigest
) : InputStream() {
    override fun read(): Int {
        val b = inner.read()
        if (b != -1) digest.update(b.toByte())
        return b
    }

    override fun read(buffer: ByteArray, offset: Int, count: Int): Int {
        val n = inner.read(buffer, offset, count)
        if (n > 0) digest.update(buffer, offset, n)
        return n
    }

    override fun available(): Int = inner.available()
    override fun close() = inner.close()
}
