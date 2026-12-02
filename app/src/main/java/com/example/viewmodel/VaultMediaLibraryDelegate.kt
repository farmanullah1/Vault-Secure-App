package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.ErrorCategory
import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.security.ExifSanitizer
import com.example.security.PinSecurityManager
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

data class PendingShareImport(
    val uris: List<Uri> = emptyList(),
    val sharedText: String? = null,
    val sharedSubject: String? = null,
    val mimeType: String = "*/*"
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

    fun queueIncomingShare(uris: List<Uri>, sharedText: String?, sharedSubject: String?, mimeType: String) {
        val cleanText = sharedText?.trim()?.takeIf { it.isNotBlank() }
        if (uris.isEmpty() && cleanText == null) return
        _pendingShareImport.value = PendingShareImport(
            uris = uris.distinct(),
            sharedText = cleanText,
            sharedSubject = sharedSubject?.trim()?.takeIf { it.isNotBlank() },
            mimeType = mimeType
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
