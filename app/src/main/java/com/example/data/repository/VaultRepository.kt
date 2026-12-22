package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.AlbumDao
import com.example.data.dao.DirectoryDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaBookmarkDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.dao.SourceDao
import com.example.data.dao.TransferHistoryDao
import com.example.data.model.SourceEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.security.SecureRandom

data class ImportProgress(
    val current: Int,
    val total: Int,
    val currentFileName: String,
    val isFinished: Boolean = false,
    val errorMessage: String? = null
)

class VaultRepository(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val operationJournalDao: OperationJournalDao,
    private val sourceDao: SourceDao,
    private val securityManager: PinSecurityManager,
    val thumbnailGenerator: ThumbnailGenerator,
    private val playbackMemoryDao: PlaybackMemoryDao? = null,
    private val mediaBookmarkDao: MediaBookmarkDao? = null,
    private val miniAppStateStore: MiniAppStateStore? = null,
    private val directoryDao: DirectoryDao? = null,
    private val albumDao: AlbumDao? = null,
    private val mediaAlbumRefDao: MediaAlbumRefDao? = null,
    private val transferHistoryDao: TransferHistoryDao? = null
) {
    val encryptedStorage = EncryptedVaultStorageDelegate(context, mediaDao, thumbnailGenerator)
    val directoryRepository: VaultDirectoryRepository? = if (
        directoryDao != null && albumDao != null && mediaAlbumRefDao != null
    ) {
        VaultDirectoryRepository(directoryDao, mediaDao, albumDao, mediaAlbumRefDao)
    } else null
    val fileOperations: FileOperationRepository? = if (
        directoryRepository != null && mediaAlbumRefDao != null && transferHistoryDao != null
    ) {
        FileOperationRepository(context, mediaDao, mediaAlbumRefDao, directoryRepository, transferHistoryDao, operationJournalDao)
    } else null
    private val scannerDelegate = VaultSourceScannerDelegate(context, mediaDao, sourceDao, securityManager, thumbnailGenerator)
    private val importExportDelegate = VaultImportExportDelegate(
        context = context,
        mediaDao = mediaDao,
        operationJournalDao = operationJournalDao,
        securityManager = securityManager,
        encryptedStorage = encryptedStorage,
        getVaultFolderUri = { scannerDelegate.getVaultFolderUri() },
        onSoftDeleteMedia = { item -> deleteMedia(item) },
        onItemInserted = { id, folder -> syncNewItemDirectoryAndAlbum(id, folder) }
    )
    private val creationDelegate = VaultMediaCreationDelegate(
        context = context,
        mediaDao = mediaDao,
        securityManager = securityManager,
        encryptedStorage = encryptedStorage,
        thumbnailGenerator = thumbnailGenerator,
        getVaultFolderUri = { scannerDelegate.getVaultFolderUri() },
        getFileNameAndSize = { uri -> importExportDelegate.getFileNameAndSize(uri) },
        shredAndDeleteOldItem = { oldItem ->
            shredDocument(oldItem)
            deleteDocumentFromStorage(oldItem.uriString)
        }
    )

    suspend fun searchFtsIds(rawText: String): Set<Long>? = withContext(Dispatchers.IO) {
        val tokens = rawText.trim()
            .split(Regex("\\s+"))
            .map { it.replace(Regex("[^a-zA-Z0-9_]"), "") }
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return@withContext null
        val matchExpr = tokens.joinToString(" ") { "$it*" }
        runCatching {
            mediaDao.searchMediaFts(matchExpr).map { it.id }.toSet()
        }.getOrNull()
    }

    val allMedia: Flow<List<VaultMediaItem>> = mediaDao.getAllMedia()
    val totalActiveCount: Flow<Int> = mediaDao.getTotalActiveCount()
    val trashMedia: Flow<List<VaultMediaItem>> = mediaDao.getTrashMedia()
    val trashCount: Flow<Int> = mediaDao.countTrash()
    val allSources: Flow<List<SourceEntity>> = sourceDao.getAllSources()
    val enabledSources: Flow<List<SourceEntity>> = sourceDao.getEnabledSources()

    fun getMediaWindowed(limit: Int): Flow<List<VaultMediaItem>> = mediaDao.getMediaWindowed(limit)

    fun getMediaByType(type: String): Flow<List<VaultMediaItem>> {
        return mediaDao.getMediaByType(type)
    }

    suspend fun getMediaById(id: Long): VaultMediaItem? = withContext(Dispatchers.IO) {
        mediaDao.getMediaById(id)
    }

    suspend fun toggleFavorite(item: VaultMediaItem) = withContext(Dispatchers.IO) {
        mediaDao.updateFavorite(item.id, !item.isFavorite)
    }

    suspend fun updateLastPlayedPosition(id: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        mediaDao.updateLastPlayedPosition(id, positionMs)
    }

    suspend fun markMediaViewed(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.updateLastViewedAt(id, System.currentTimeMillis())
    }

    suspend fun markMediaPlayed(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.updateLastPlayedAt(id, System.currentTimeMillis())
    }

    // Move to Recycle Bin (Trash)
    suspend fun moveToTrash(item: VaultMediaItem) = withContext(Dispatchers.IO) {
        mediaDao.moveToTrash(item.id, System.currentTimeMillis())
    }

    suspend fun moveToTrashBatch(items: List<VaultMediaItem>) = withContext(Dispatchers.IO) {
        val ids = items.map { it.id }
        mediaDao.moveToTrashBatch(ids, System.currentTimeMillis())
    }

    // Restore from Trash
    suspend fun restoreFromTrash(item: VaultMediaItem) = withContext(Dispatchers.IO) {
        mediaDao.restoreFromTrash(item.id)
    }

    suspend fun restoreFromTrashBatch(items: List<VaultMediaItem>) = withContext(Dispatchers.IO) {
        val ids = items.map { it.id }
        mediaDao.restoreFromTrashBatch(ids)
    }

    suspend fun cleanupItemArtifactsOnly(item: VaultMediaItem) {
        runCatching { thumbnailGenerator.evictThumbnail(item.uriString) }
        runCatching { playbackMemoryDao?.delete(item.id) }
        runCatching { mediaBookmarkDao?.deleteForMedia(item.id) }
        runCatching { mediaAlbumRefDao?.deleteAllForMedia(item.id) }
        runCatching { miniAppStateStore?.clearDocumentState(item.id) }
    }

    // Permanent Deletion with optional Secure Shredder (Zero-fill overwrite)
    suspend fun permanentDelete(item: VaultMediaItem, secureShred: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (secureShred) {
            shredDocument(item)
        }
        deleteDocumentFromStorage(item.uriString)
        cleanupItemArtifactsOnly(item)
        mediaDao.delete(item)
        true
    }

    suspend fun permanentDeleteBatch(items: List<VaultMediaItem>, secureShred: Boolean = false): Int = withContext(Dispatchers.IO) {
        var count = 0
        for (item in items) {
            if (secureShred) {
                shredDocument(item)
            }
            deleteDocumentFromStorage(item.uriString)
            cleanupItemArtifactsOnly(item)
            mediaDao.delete(item)
            count++
        }
        count
    }

    suspend fun emptyTrash(secureShred: Boolean = false): Int = withContext(Dispatchers.IO) {
        val trashItems = mediaDao.getTrashMediaList()
        var count = 0
        for (item in trashItems) {
            if (secureShred) {
                shredDocument(item)
            }
            deleteDocumentFromStorage(item.uriString)
            cleanupItemArtifactsOnly(item)
            count++
        }
        mediaDao.emptyTrash()
        count
    }

    private fun deleteDocumentFromStorage(uriString: String) {
        try {
            if (VaultBlobUri.isVaultBlob(uriString)) {
                VaultBlobUri.resolveFile(context, uriString)?.delete()
                return
            }
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                uri.path?.let { File(it).delete() }
                return
            }
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: Exception) {
            try {
                DocumentFile.fromSingleUri(context, Uri.parse(uriString))?.delete()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    /**
     * 3-pass secure file shredder: Pass 1 random bytes, Pass 2 0x00, Pass 3 0xFF.
     */
    private fun shredDocument(item: VaultMediaItem) {
        try {
            val isBlob = VaultBlobUri.isVaultBlob(item.uriString)
            val blobFile = if (isBlob) VaultBlobUri.resolveFile(context, item.uriString) else null
            val uri = Uri.parse(item.uriString)
            val size = if (blobFile != null && blobFile.exists()) blobFile.length() else item.fileSizeBytes
            if (size <= 0L || uri.scheme.equals("note", ignoreCase = true)) return

            fun overwritePass(fillByte: Byte?) {
                val stream: OutputStream? = when {
                    blobFile != null -> blobFile.outputStream()
                    uri.scheme == "file" -> uri.path?.let { File(it).outputStream() }
                    else -> context.contentResolver.openOutputStream(uri, "rwt")
                }
                stream?.use { out ->
                    val buffer = ByteArray(8192)
                    val rng = if (fillByte == null) SecureRandom() else null
                    if (fillByte != null) buffer.fill(fillByte)
                    var written = 0L
                    while (written < size) {
                        if (rng != null) rng.nextBytes(buffer)
                        val toWrite = minOf(buffer.size.toLong(), size - written).toInt()
                        out.write(buffer, 0, toWrite)
                        written += toWrite
                    }
                    out.flush()
                }
            }

            overwritePass(null)
            overwritePass(0x00)
            overwritePass(0xFF.toByte())
        } catch (_: Exception) {
            // Best effort overwrite
        }
    }

    // Auto-purge trash older than configured retention days (default 30)
    suspend fun purgeOldTrash(retentionDays: Int = securityManager.trashRetentionDays): Int = withContext(Dispatchers.IO) {
        val safeDays = retentionDays.coerceIn(1, 90)
        val cutoff = System.currentTimeMillis() - (safeDays.toLong() * 24 * 60 * 60 * 1000L)
        val expired = mediaDao.getTrashOlderThan(cutoff)
        for (item in expired) {
            deleteDocumentFromStorage(item.uriString)
            cleanupItemArtifactsOnly(item)
        }
        mediaDao.purgeTrashOlderThan(cutoff)
        expired.size
    }

    // Backward-compatible deleteMedia moves to trash
    suspend fun deleteMedia(item: VaultMediaItem): Boolean = withContext(Dispatchers.IO) {
        moveToTrash(item)
        true
    }

    suspend fun deleteBatch(items: List<VaultMediaItem>): Int = withContext(Dispatchers.IO) {
        moveToTrashBatch(items)
        items.size
    }

    fun getVaultFolderUri(): Uri? = scannerDelegate.getVaultFolderUri()

    fun setVaultFolderUri(uri: Uri) = scannerDelegate.setVaultFolderUri(uri)

    suspend fun checkNoMediaStatus(): Boolean = scannerDelegate.checkNoMediaStatus()

    suspend fun ensureNoMediaFile(): Boolean = scannerDelegate.ensureNoMediaFile()

    suspend fun importFiles(
        sourceUris: List<Uri>,
        isMove: Boolean,
        onProgress: (ImportProgress) -> Unit
    ): Int = importExportDelegate.importFiles(sourceUris, isMove, onProgress)

    suspend fun restoreOrExportMedia(
        item: VaultMediaItem,
        destinationTreeUri: Uri,
        deleteFromVault: Boolean = false
    ): Boolean = importExportDelegate.restoreOrExportMedia(item, destinationTreeUri, deleteFromVault)

    suspend fun syncVaultFolder(): Int = scannerDelegate.syncVaultFolder()

    suspend fun addSource(label: String, treeUri: String, folderName: String): Long =
        scannerDelegate.addSource(label, treeUri, folderName)

    suspend fun setSourceEnabled(id: Long, enabled: Boolean) =
        scannerDelegate.setSourceEnabled(id, enabled)

    suspend fun removeSource(source: SourceEntity) = scannerDelegate.removeSource(source)

    suspend fun reconcilePendingOperations(): Int = importExportDelegate.reconcilePendingOperations()

    suspend fun safeResetDatabase() = withContext(Dispatchers.IO) {
        mediaDao.clearAll()
        securityManager.safeResetAuth()
    }

    val allFolders: Flow<List<String>> = mediaDao.getAllFolders()

    fun getMediaByFolder(folderName: String): Flow<List<VaultMediaItem>> = mediaDao.getMediaByFolder(folderName)

    fun getDocumentsAndNotes(): Flow<List<VaultMediaItem>> = mediaDao.getDocumentsAndNotes()

    suspend fun saveNote(title: String, content: String, folderName: String = "Default"): Long =
        creationDelegate.saveNote(title, content, folderName).also { id ->
            syncNewItemDirectoryAndAlbum(id, folderName)
        }

    suspend fun updateNote(id: Long, title: String, content: String) =
        creationDelegate.updateNote(id, title, content)

    suspend fun sealLegacyPlaintextNotes(): Int = creationDelegate.sealLegacyPlaintextNotes()

    suspend fun batchMoveToFolder(ids: List<Long>, folderName: String) = withContext(Dispatchers.IO) {
        val dir = directoryRepository?.getOrCreatePath(folderName)
        mediaDao.updateDirectoryAndFolderForIds(ids, dir?.id, folderName)
        mediaAlbumRefDao?.insertAll(ids.map { VaultMediaAlbumCrossRef(it, folderName) })
    }

    suspend fun syncNewItemDirectoryAndAlbum(mediaId: Long, folderName: String) = withContext(Dispatchers.IO) {
        if (mediaId <= 0L) return@withContext
        val cleanFolder = folderName.trim().ifBlank { "Default" }
        val dir = directoryRepository?.getOrCreatePath(cleanFolder)
        if (dir != null) {
            mediaDao.updateDirectoryAndFolderForIds(listOf(mediaId), dir.id, cleanFolder)
        }
        mediaAlbumRefDao?.insert(VaultMediaAlbumCrossRef(mediaId, cleanFolder))
    }

    suspend fun batchSetFavorite(ids: List<Long>, isFav: Boolean) = withContext(Dispatchers.IO) {
        mediaDao.updateFavoriteForIds(ids, isFav)
    }

    suspend fun updateTagsForItems(ids: List<Long>, tags: List<String>) = withContext(Dispatchers.IO) {
        val cleanCsv = tags.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }.distinct().joinToString(",")
        mediaDao.updateTagsForIds(ids, cleanCsv)
    }

    suspend fun saveInternalVaultBytes(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        folderName: String = "Default",
        originDir: String = "Private Vault",
        tagsCsv: String = ""
    ): Long = creationDelegate.saveInternalVaultBytes(fileName, mimeType, bytes, folderName, originDir, tagsCsv).also { id ->
        syncNewItemDirectoryAndAlbum(id, folderName)
    }

    suspend fun saveCapturedBitmap(
        bitmap: android.graphics.Bitmap,
        fileName: String,
        folderName: String = "Camera",
        tagsCsv: String = "camera"
    ): Long = creationDelegate.saveCapturedBitmap(bitmap, fileName, folderName, tagsCsv).also { id ->
        syncNewItemDirectoryAndAlbum(id, folderName)
    }

    suspend fun saveScannedPdf(
        pages: List<android.graphics.Bitmap>,
        title: String,
        folderName: String = "Scans"
    ): Long = creationDelegate.saveScannedPdf(pages, title, folderName).also { id ->
        syncNewItemDirectoryAndAlbum(id, folderName)
    }

    suspend fun saveEditedPhoto(
        originalItem: VaultMediaItem,
        bitmap: android.graphics.Bitmap,
        replaceOriginal: Boolean = false
    ): Long = creationDelegate.saveEditedPhoto(originalItem, bitmap, replaceOriginal).also { id ->
        if (!replaceOriginal) syncNewItemDirectoryAndAlbum(id, originalItem.folderName)
    }

    suspend fun saveRedactedBitmap(originalItem: VaultMediaItem, bitmap: android.graphics.Bitmap): Long =
        saveEditedPhoto(originalItem, bitmap, replaceOriginal = false)

    suspend fun saveRedactedPdf(
        originalItem: VaultMediaItem,
        pdfBytes: ByteArray,
        replaceOriginal: Boolean = false
    ): Long = EncryptedPdfRedactionSaver.saveRedactedPdf(
        context = context,
        mediaDao = mediaDao,
        thumbnailGenerator = thumbnailGenerator,
        shredAndDeleteOldItem = { oldItem ->
            shredDocument(oldItem)
            deleteDocumentFromStorage(oldItem.uriString)
        },
        originalItem = originalItem,
        pdfBytes = pdfBytes,
        replaceOriginal = replaceOriginal
    ).also { id ->
        if (!replaceOriginal) syncNewItemDirectoryAndAlbum(id, originalItem.folderName)
    }

    suspend fun saveComposedPdf(
        pdfBytes: ByteArray,
        fileName: String,
        folderName: String,
        directoryId: Long? = null,
        extraTags: List<String> = emptyList(),
        replaceTarget: VaultMediaItem? = null
    ): Long = EncryptedPdfRedactionSaver.saveComposedPdf(
        context = context,
        mediaDao = mediaDao,
        thumbnailGenerator = thumbnailGenerator,
        shredAndDeleteOldItem = { oldItem ->
            shredDocument(oldItem)
            deleteDocumentFromStorage(oldItem.uriString)
        },
        pdfBytes = pdfBytes,
        fileName = fileName,
        folderName = folderName,
        directoryId = directoryId,
        extraTags = extraTags,
        replaceTarget = replaceTarget
    ).also { id ->
        if (replaceTarget == null) syncNewItemDirectoryAndAlbum(id, folderName.ifBlank { "Default" })
    }

    suspend fun linkItemsToAlbum(ids: List<Long>, albumFolderName: String) = withContext(Dispatchers.IO) {
        if (ids.isEmpty() || albumFolderName.isBlank()) return@withContext
        mediaAlbumRefDao?.insertAll(ids.map { VaultMediaAlbumCrossRef(it, albumFolderName.trim()) })
    }

    suspend fun unlinkItemFromAlbum(mediaId: Long, albumFolderName: String) = withContext(Dispatchers.IO) {
        mediaAlbumRefDao?.deleteRef(mediaId, albumFolderName)
    }

    suspend fun saveVoiceNote(tempFile: File, title: String): Long =
        creationDelegate.saveVoiceNote(tempFile, title).also { id ->
            syncNewItemDirectoryAndAlbum(id, "Default")
        }

    suspend fun sanitizePhotoExif(item: VaultMediaItem): Boolean =
        creationDelegate.sanitizePhotoExif(item)

    suspend fun batchRename(renamedPairs: List<Pair<VaultMediaItem, String>>) =
        creationDelegate.batchRename(renamedPairs)
}
