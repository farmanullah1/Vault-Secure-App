package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.SourceDao
import com.example.data.model.MediaType
import com.example.data.model.OperationJournalEntity
import com.example.data.model.SourceEntity
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.UUID
import com.example.security.ExifSanitizer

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
    private val thumbnailGenerator: ThumbnailGenerator
) {
    val encryptedStorage = EncryptedVaultStorageDelegate(context, mediaDao, thumbnailGenerator)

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

    // Permanent Deletion with optional Secure Shredder (Zero-fill overwrite)
    suspend fun permanentDelete(item: VaultMediaItem, secureShred: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (secureShred) {
            shredDocument(item)
        }
        deleteDocumentFromStorage(item.uriString)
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

    fun getVaultFolderUri(): Uri? {
        val uriStr = securityManager.vaultFolderUri ?: return null
        return Uri.parse(uriStr)
    }

    fun setVaultFolderUri(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        securityManager.vaultFolderUri = uri.toString()
    }

    suspend fun checkNoMediaStatus(): Boolean = withContext(Dispatchers.IO) {
        val folderUri = getVaultFolderUri() ?: return@withContext false
        val dir = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false
        if (!dir.exists() || !dir.isDirectory) return@withContext false

        val existing = dir.findFile(".nomedia")
        existing != null && existing.exists()
    }

    suspend fun ensureNoMediaFile(): Boolean = withContext(Dispatchers.IO) {
        val folderUri = getVaultFolderUri() ?: return@withContext false
        val dir = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false
        if (!dir.exists() || !dir.isDirectory) return@withContext false

        val existing = dir.findFile(".nomedia")
        if (existing != null && existing.exists()) {
            return@withContext true
        }

        try {
            val newFile = dir.createFile("application/octet-stream", ".nomedia")
            if (newFile != null) {
                context.contentResolver.openOutputStream(newFile.uri)?.use { out ->
                    out.write(ByteArray(0))
                }
                return@withContext true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        false
    }

    suspend fun importFiles(
        sourceUris: List<Uri>,
        isMove: Boolean,
        onProgress: (ImportProgress) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val useEncryptedInternal = securityManager.preferEncryptedInternalVault
        val folderUri = getVaultFolderUri()
        val targetDir = if (!useEncryptedInternal) {
            folderUri?.let { DocumentFile.fromTreeUri(context, it) }
                ?: throw IllegalStateException("Vault folder not configured")
        } else null

        var successCount = 0
        val total = sourceUris.size

        for ((index, sourceUri) in sourceUris.withIndex()) {
            val nameAndSize = getFileNameAndSize(sourceUri)
            val fileName = nameAndSize.first ?: "media_${System.currentTimeMillis()}"
            val sourceSize = nameAndSize.second
            val mimeType = context.contentResolver.getType(sourceUri) ?: getMimeTypeFromExtension(fileName)

            val pathSegments = sourceUri.pathSegments
            val directoryGuess = if (pathSegments.size > 1) {
                pathSegments[pathSegments.size - 2]
            } else {
                "Internal Storage"
            }

            onProgress(
                ImportProgress(
                    current = index + 1,
                    total = total,
                    currentFileName = fileName
                )
            )

            val opId = UUID.randomUUID().toString()
            val opType = if (isMove) OperationJournalEntity.TYPE_IMPORT_MOVE else OperationJournalEntity.TYPE_IMPORT_COPY
            operationJournalDao.insert(
                OperationJournalEntity(
                    operationId = opId,
                    operationType = opType,
                    sourceUri = sourceUri.toString(),
                    fileSizeBytes = sourceSize,
                    stage = OperationJournalEntity.STAGE_INITIALIZED
                )
            )

            try {
                operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_COPYING, 0L)

                if (useEncryptedInternal) {
                    val insertedItem = encryptedStorage.importUriToEncryptedBlob(
                        sourceUri = sourceUri,
                        fileName = fileName,
                        mimeType = mimeType,
                        sourceSize = sourceSize,
                        directoryGuess = directoryGuess
                    )
                    if (insertedItem == null) {
                        operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_FAILED, 0L, "Encrypted blob creation failed")
                        continue
                    }
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_VERIFYING, insertedItem.fileSizeBytes)
                    if (isMove) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, sourceUri) }
                            .onFailure { runCatching { DocumentFile.fromSingleUri(context, sourceUri)?.delete() } }
                        operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_SOURCE_DELETED, insertedItem.fileSizeBytes)
                    }
                    mediaDao.insert(insertedItem)
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_COMPLETED, insertedItem.fileSizeBytes)
                    successCount++
                    continue
                }

                val newDoc = targetDir!!.createFile(mimeType, fileName)
                if (newDoc == null) {
                    operationJournalDao.updateStage(
                        operationId = opId,
                        stage = OperationJournalEntity.STAGE_FAILED,
                        bytesTransferred = 0L,
                        sanitizedError = "Failed to create destination file in vault folder"
                    )
                    continue
                }

                var bytesCopied: Long = 0
                context.contentResolver.openInputStream(sourceUri)?.use { input: InputStream ->
                    context.contentResolver.openOutputStream(newDoc.uri)?.use { output: OutputStream ->
                        bytesCopied = input.copyTo(output)
                        output.flush()
                    }
                }

                operationJournalDao.updateStage(
                    operationId = opId,
                    stage = OperationJournalEntity.STAGE_VERIFYING,
                    bytesTransferred = bytesCopied
                )

                val verificationPassed = if (sourceSize > 0L) bytesCopied == sourceSize else bytesCopied > 0L
                if (!verificationPassed) {
                    try { newDoc.delete() } catch (_: Exception) {}
                    operationJournalDao.updateStage(
                        operationId = opId,
                        stage = OperationJournalEntity.STAGE_FAILED,
                        bytesTransferred = bytesCopied,
                        sanitizedError = "Destination size mismatch verification failed. Source preserved."
                    )
                    continue
                }

                if (isMove) {
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, sourceUri) }
                        .onFailure { runCatching { DocumentFile.fromSingleUri(context, sourceUri)?.delete() } }
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_SOURCE_DELETED, bytesCopied)
                }

                val mediaType = MediaType.fromMimeType(mimeType)
                val item = VaultMediaItem(
                    uriString = newDoc.uri.toString(),
                    originalPathOrUri = sourceUri.toString(),
                    originalDirectory = directoryGuess,
                    fileName = newDoc.name ?: fileName,
                    mimeType = mimeType,
                    mediaType = mediaType.name,
                    fileSizeBytes = bytesCopied,
                    dateAdded = System.currentTimeMillis()
                )
                mediaDao.insert(item)
                operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_COMPLETED, bytesCopied)
                successCount++
            } catch (e: Exception) {
                operationJournalDao.updateStage(
                    operationId = opId,
                    stage = OperationJournalEntity.STAGE_FAILED,
                    bytesTransferred = 0L,
                    sanitizedError = e.javaClass.simpleName
                )
            }
        }

        onProgress(
            ImportProgress(
                current = total,
                total = total,
                currentFileName = "",
                isFinished = true
            )
        )
        successCount
    }

    suspend fun restoreOrExportMedia(
        item: VaultMediaItem,
        destinationTreeUri: Uri,
        deleteFromVault: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val opId = UUID.randomUUID().toString()
        val opType = if (deleteFromVault) OperationJournalEntity.TYPE_RESTORE else OperationJournalEntity.TYPE_EXPORT
        val journalEntry = OperationJournalEntity(
            operationId = opId,
            operationType = opType,
            sourceUri = item.uriString,
            fileSizeBytes = item.fileSizeBytes,
            stage = OperationJournalEntity.STAGE_INITIALIZED
        )
        operationJournalDao.insert(journalEntry)

        try {
            val destDir = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return@withContext false
            val newFile = destDir.createFile(item.mimeType, item.fileName) ?: return@withContext false

            operationJournalDao.updateStage(
                operationId = opId,
                stage = OperationJournalEntity.STAGE_COPYING,
                bytesTransferred = 0L
            )

            var bytesCopied = 0L
            context.contentResolver.openOutputStream(newFile.uri)?.use { output ->
                bytesCopied = encryptedStorage.copyDecryptedToStream(item.uriString, output)
            }

            // Verify before deleting from vault if restore was requested
            val verified = if (item.fileSizeBytes > 0L) bytesCopied == item.fileSizeBytes else bytesCopied > 0L
            if (!verified) {
                try { newFile.delete() } catch (_: Exception) {}
                operationJournalDao.updateStage(
                    operationId = opId,
                    stage = OperationJournalEntity.STAGE_FAILED,
                    bytesTransferred = bytesCopied,
                    sanitizedError = "Export verification failed"
                )
                return@withContext false
            }

            if (deleteFromVault) {
                deleteMedia(item)
                operationJournalDao.updateStage(
                    operationId = opId,
                    stage = OperationJournalEntity.STAGE_SOURCE_DELETED,
                    bytesTransferred = bytesCopied
                )
            }

            operationJournalDao.updateStage(
                operationId = opId,
                stage = OperationJournalEntity.STAGE_COMPLETED,
                bytesTransferred = bytesCopied
            )
            true
        } catch (e: Exception) {
            operationJournalDao.updateStage(
                operationId = opId,
                stage = OperationJournalEntity.STAGE_FAILED,
                bytesTransferred = 0L,
                sanitizedError = e.javaClass.simpleName
            )
            false
        }
    }

    /**
     * Strictly read-only Index-in-Place scan of sources `new` and `new2` (and vault folder).
     * Conforms to Spec Section 1 (R-04), Section 44 (R-05), and Code Pack J.
     * Extracts durationMs, width, and height for all media items.
     * Never deletes, copies, or alters files on storage.
     */
    suspend fun syncVaultFolder(): Int = withContext(Dispatchers.IO) {
        ensureDefaultSourcesInitialized()

        val folderUri = getVaultFolderUri()
        var newCount = 0

        // 1. Scan primary granted vault directory
        if (folderUri != null) {
            val rootDir = DocumentFile.fromTreeUri(context, folderUri)
            if (rootDir != null && rootDir.exists() && rootDir.isDirectory) {
                // Check if rootDir contains subfolders "new" and/or "new2" (Option A per Spec 44.2)
                val newDir = rootDir.findFile("new")
                val new2Dir = rootDir.findFile("new2")

                if (newDir != null && newDir.isDirectory) {
                    newCount += scanDirectoryInPlace(newDir, sourceId = "new")
                }
                if (new2Dir != null && new2Dir.isDirectory) {
                    newCount += scanDirectoryInPlace(new2Dir, sourceId = "new2")
                }

                // Also index files sitting directly in the granted folder as source "new"
                newCount += scanDirectoryInPlace(rootDir, sourceId = "new")
            }
        }

        // 2. Scan all additional enabled sources from SourceDao (Option B per Spec 44.2)
        val sources = sourceDao.getAllSourcesSync()
        for (source in sources) {
            if (!source.enabled || source.treeUri.isBlank()) continue
            try {
                val sourceUri = Uri.parse(source.treeUri)
                val dir = DocumentFile.fromTreeUri(context, sourceUri)
                if (dir != null && dir.exists() && dir.isDirectory) {
                    newCount += scanDirectoryInPlace(dir, sourceId = source.label)
                }
            } catch (_: Exception) {}
        }

        newCount
    }

    private suspend fun scanDirectoryInPlace(dir: DocumentFile, sourceId: String): Int {
        val files = dir.listFiles()
        var count = 0
        var totalBytes = 0L
        var hasNoMedia = false

        for (file in files) {
            val name = file.name ?: continue
            if (name == ".nomedia") {
                hasNoMedia = true
                continue
            }
            if (file.isDirectory) continue

            totalBytes += file.length()
            val uriStr = file.uri.toString()
            val existing = mediaDao.getMediaByUri(uriStr)

            if (existing == null) {
                val mime = file.type ?: getMimeTypeFromExtension(name)
                val type = MediaType.fromMimeType(mime)

                // Extract durationMs and dimensions using ThumbnailGenerator per Code Pack J
                val metadata = if (type == MediaType.VIDEO || type == MediaType.AUDIO) {
                    thumbnailGenerator.extractMetadata(uriStr)
                } else {
                    com.example.ui.thumbs.MediaMetadataResult()
                }

                val item = VaultMediaItem(
                    uriString = uriStr,
                    originalPathOrUri = "",
                    originalDirectory = dir.name ?: sourceId,
                    fileName = name,
                    mimeType = mime,
                    mediaType = type.name,
                    fileSizeBytes = file.length(),
                    durationMs = metadata.durationMs,
                    width = metadata.width,
                    height = metadata.height,
                    dateAdded = file.lastModified(),
                    sourceId = sourceId,
                    folderName = dir.name ?: "Default"
                )
                mediaDao.insert(item)
                count++
            } else if (existing.durationMs <= 0L && (existing.mediaType == "VIDEO" || existing.mediaType == "AUDIO")) {
                // Backfill durationMs if missing from earlier scans
                val metadata = thumbnailGenerator.extractMetadata(uriStr)
                if (metadata.durationMs > 0L) {
                    mediaDao.update(existing.copy(durationMs = metadata.durationMs, width = metadata.width, height = metadata.height))
                }
            }
        }

        // Update source statistics and hideState
        val hideState = if (hasNoMedia) SourceEntity.HIDE_STATE_PRESENT else SourceEntity.HIDE_STATE_ABSENT
        sourceDao.updateHideState(sourceId, hideState)
        val totalCountInSource = mediaDao.countBySource(sourceId)
        val totalBytesInSource = mediaDao.totalBytesBySource(sourceId)
        sourceDao.updateStats(sourceId, totalCountInSource, totalBytesInSource, System.currentTimeMillis())

        return count
    }

    private suspend fun ensureDefaultSourcesInitialized() {
        val existing = sourceDao.getAllSourcesSync()
        if (existing.isEmpty()) {
            val folderUri = getVaultFolderUri()?.toString() ?: ""
            sourceDao.insert(
                SourceEntity(
                    label = SourceEntity.DEFAULT_SOURCE_NEW,
                    folderName = SourceEntity.DEFAULT_SOURCE_NEW,
                    treeUri = folderUri,
                    enabled = true
                )
            )
            sourceDao.insert(
                SourceEntity(
                    label = SourceEntity.DEFAULT_SOURCE_NEW2,
                    folderName = SourceEntity.DEFAULT_SOURCE_NEW2,
                    treeUri = "",
                    enabled = true
                )
            )
        }
    }

    suspend fun addSource(label: String, treeUri: String, folderName: String): Long = withContext(Dispatchers.IO) {
        val entity = SourceEntity(label = label, treeUri = treeUri, folderName = folderName, enabled = true)
        sourceDao.insert(entity)
    }

    suspend fun setSourceEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        sourceDao.setEnabled(id, enabled)
    }

    /**
     * Removes only index entries for a source per Spec 44.4. Never touches files on disk.
     */
    suspend fun removeSource(source: SourceEntity) = withContext(Dispatchers.IO) {
        sourceDao.delete(source)
    }

    /**
     * Reconciles any unfinished operations from process death or unexpected interruption.
     * Fulfills Spec 14.6 & PV-STO-003.
     */
    suspend fun reconcilePendingOperations(): Int = withContext(Dispatchers.IO) {
        val pending = operationJournalDao.getPendingOperations()
        var reconciledCount = 0
        for (op in pending) {
            when (op.stage) {
                OperationJournalEntity.STAGE_INITIALIZED,
                OperationJournalEntity.STAGE_COPYING -> {
                    // Interrupted before destination was verified:
                    // Source was not deleted. Mark failed for audit and preserve source.
                    operationJournalDao.updateStage(
                        operationId = op.operationId,
                        stage = OperationJournalEntity.STAGE_FAILED,
                        bytesTransferred = op.bytesTransferred,
                        sanitizedError = "Interrupted transfer before verification. Source preserved."
                    )
                    reconciledCount++
                }
                OperationJournalEntity.STAGE_VERIFYING,
                OperationJournalEntity.STAGE_SOURCE_DELETED -> {
                    // Destination verification or move reached; mark completed.
                    operationJournalDao.updateStage(
                        operationId = op.operationId,
                        stage = OperationJournalEntity.STAGE_COMPLETED,
                        bytesTransferred = op.bytesTransferred,
                        sanitizedError = null
                    )
                    reconciledCount++
                }
            }
        }
        reconciledCount
    }

    suspend fun safeResetDatabase() = withContext(Dispatchers.IO) {
        mediaDao.clearAll()
        securityManager.safeResetAuth()
    }

    val allFolders: Flow<List<String>> = mediaDao.getAllFolders()

    fun getMediaByFolder(folderName: String): Flow<List<VaultMediaItem>> = mediaDao.getMediaByFolder(folderName)

    fun getDocumentsAndNotes(): Flow<List<VaultMediaItem>> = mediaDao.getDocumentsAndNotes()

    suspend fun saveNote(title: String, content: String, folderName: String = "Default"): Long = withContext(Dispatchers.IO) {
        val fileName = if (title.endsWith(".txt") || title.endsWith(".md")) title else "$title.txt"
        val sealedContent = MasterVaultCipher.sealText(content)
        val noteItem = VaultMediaItem(
            uriString = "note://${System.currentTimeMillis()}",
            fileName = fileName,
            mimeType = "text/plain",
            mediaType = MediaType.NOTE.name,
            fileSizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
            dateAdded = System.currentTimeMillis(),
            folderName = folderName,
            noteContent = sealedContent,
            isEncryptedInternal = true
        )
        mediaDao.insert(noteItem)
    }

    suspend fun updateNote(id: Long, title: String, content: String) = withContext(Dispatchers.IO) {
        val existing = mediaDao.getMediaById(id) ?: return@withContext
        val fileName = if (title.endsWith(".txt") || title.endsWith(".md")) title else "$title.txt"
        val sealedContent = MasterVaultCipher.sealText(content)
        val updated = existing.copy(
            fileName = fileName,
            noteContent = sealedContent,
            fileSizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
            isEncryptedInternal = true
        )
        mediaDao.update(updated)
    }

    suspend fun sealLegacyPlaintextNotes(): Int = withContext(Dispatchers.IO) {
        val notes = mediaDao.getActiveNotes()
        var migrated = 0
        for (note in notes) {
            if (note.noteContent.isNotEmpty() && !MasterVaultCipher.isSealedText(note.noteContent)) {
                val sealed = MasterVaultCipher.sealText(note.noteContent)
                mediaDao.update(note.copy(noteContent = sealed, isEncryptedInternal = true))
                migrated++
            }
        }
        migrated
    }

    suspend fun batchMoveToFolder(ids: List<Long>, folderName: String) = withContext(Dispatchers.IO) {
        mediaDao.updateFolderForIds(ids, folderName)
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
    ): Long = withContext(Dispatchers.IO) {
        if (securityManager.preferEncryptedInternalVault) {
            return@withContext encryptedStorage.saveBytesEncrypted(
                fileName = fileName,
                mimeType = mimeType,
                bytes = bytes,
                folderName = folderName,
                originDir = originDir,
                tagsCsv = tagsCsv
            )
        }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "file_${System.currentTimeMillis()}" }
        val folderUri = getVaultFolderUri()
        val targetDir = folderUri?.let { DocumentFile.fromTreeUri(context, it) }?.takeIf { it.exists() && it.isDirectory }

        val destUri: Uri = if (targetDir != null) {
            val doc = targetDir.createFile(mimeType, safeName)
                ?: throw IllegalStateException("Could not create vault file")
            context.contentResolver.openOutputStream(doc.uri)?.use { out ->
                out.write(bytes)
                out.flush()
            }
            doc.uri
        } else {
            val internalDir = File(context.filesDir, "private_vault").apply { mkdirs() }
            val uniqueName = "${System.currentTimeMillis()}_$safeName"
            val outFile = File(internalDir, uniqueName)
            outFile.writeBytes(bytes)
            Uri.fromFile(outFile)
        }

        val mediaType = MediaType.fromMimeType(mimeType)
        val newItem = VaultMediaItem(
            uriString = destUri.toString(),
            originalPathOrUri = "",
            originalDirectory = originDir,
            fileName = safeName,
            mimeType = mimeType,
            mediaType = mediaType.name,
            fileSizeBytes = bytes.size.toLong(),
            dateAdded = System.currentTimeMillis(),
            folderName = folderName,
            tagsCsv = tagsCsv
        )
        mediaDao.insert(newItem)
    }

    suspend fun saveCapturedBitmap(
        bitmap: android.graphics.Bitmap,
        fileName: String,
        folderName: String = "Camera",
        tagsCsv: String = "camera"
    ): Long = withContext(Dispatchers.IO) {
        val baos = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, baos)
        val bytes = baos.toByteArray()
        val id = saveInternalVaultBytes(
            fileName = if (fileName.endsWith(".jpg", ignoreCase = true)) fileName else "$fileName.jpg",
            mimeType = "image/jpeg",
            bytes = bytes,
            folderName = folderName,
            originDir = "Private Camera",
            tagsCsv = tagsCsv
        )
        // Update exact dimensions
        mediaDao.getMediaById(id)?.let { item ->
            mediaDao.update(item.copy(width = bitmap.width, height = bitmap.height))
        }
        id
    }

    suspend fun saveScannedPdf(
        pages: List<android.graphics.Bitmap>,
        title: String,
        folderName: String = "Scans"
    ): Long = withContext(Dispatchers.IO) {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        try {
            pages.forEachIndexed { index, pageBmp ->
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(
                    pageBmp.width.coerceAtLeast(100),
                    pageBmp.height.coerceAtLeast(100),
                    index + 1
                ).create()
                val page = pdfDocument.startPage(pageInfo)
                page.canvas.drawBitmap(pageBmp, 0f, 0f, null)
                pdfDocument.finishPage(page)
            }
            val baos = java.io.ByteArrayOutputStream()
            pdfDocument.writeTo(baos)
            val safeTitle = title.trim().ifBlank { "Scan_${System.currentTimeMillis()}" }
            val pdfName = if (safeTitle.endsWith(".pdf", ignoreCase = true)) safeTitle else "$safeTitle.pdf"
            saveInternalVaultBytes(
                fileName = pdfName,
                mimeType = "application/pdf",
                bytes = baos.toByteArray(),
                folderName = folderName,
                originDir = "Document Scanner",
                tagsCsv = "scan,pdf"
            )
        } finally {
            pdfDocument.close()
        }
    }

    suspend fun saveRedactedBitmap(originalItem: VaultMediaItem, bitmap: android.graphics.Bitmap): Long = withContext(Dispatchers.IO) {
        val baseName = originalItem.fileName.substringBeforeLast(".")
        val newFileName = "${baseName}_redacted_${System.currentTimeMillis() % 10000}.jpg"
        val folderUri = getVaultFolderUri()
        if (securityManager.preferEncryptedInternalVault || folderUri == null) {
            val baos = java.io.ByteArrayOutputStream()
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, baos)
            return@withContext encryptedStorage.saveBytesEncrypted(
                fileName = newFileName,
                mimeType = "image/jpeg",
                bytes = baos.toByteArray(),
                folderName = originalItem.folderName,
                originDir = originalItem.originalDirectory.ifBlank { "Photo Markup" },
                tagsCsv = "redacted",
                width = bitmap.width,
                height = bitmap.height
            )
        }
        val targetDir = DocumentFile.fromTreeUri(context, folderUri)
            ?: throw IllegalStateException("Cannot access vault folder")

        val newDoc = targetDir.createFile("image/jpeg", newFileName)
            ?: throw IllegalStateException("Could not create target redacted file")

        context.contentResolver.openOutputStream(newDoc.uri)?.use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
        }

        val bytes = getFileNameAndSize(newDoc.uri).second
        val newItem = VaultMediaItem(
            uriString = newDoc.uri.toString(),
            originalPathOrUri = originalItem.originalPathOrUri,
            originalDirectory = originalItem.originalDirectory,
            fileName = newFileName,
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = if (bytes > 0) bytes else bitmap.byteCount.toLong(),
            dateAdded = System.currentTimeMillis(),
            folderName = originalItem.folderName,
            width = bitmap.width,
            height = bitmap.height
        )
        mediaDao.insert(newItem)
    }

    suspend fun saveVoiceNote(tempFile: File, title: String): Long = withContext(Dispatchers.IO) {
        val sanitizedTitle = title.replace(Regex("[^a-zA-Z0-9_ -]"), "_")
        val fileName = if (sanitizedTitle.endsWith(".m4a")) sanitizedTitle else "$sanitizedTitle.m4a"

        val retriever = android.media.MediaMetadataRetriever()
        var durationMs = 0L
        try {
            retriever.setDataSource(tempFile.absolutePath)
            durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }

        val folderUri = getVaultFolderUri()
        if (securityManager.preferEncryptedInternalVault || folderUri == null) {
            val bytes = tempFile.readBytes()
            tempFile.delete()
            return@withContext encryptedStorage.saveBytesEncrypted(
                fileName = fileName,
                mimeType = "audio/mp4",
                bytes = bytes,
                folderName = "Default",
                originDir = "Voice Notes",
                tagsCsv = "voice"
            )
        }

        val targetDir = DocumentFile.fromTreeUri(context, folderUri)
            ?: throw IllegalStateException("Cannot access vault folder")
        val newDoc = targetDir.createFile("audio/mp4", fileName)
            ?: throw IllegalStateException("Could not create audio recording file")

        context.contentResolver.openOutputStream(newDoc.uri)?.use { out ->
            FileInputStream(tempFile).use { input ->
                input.copyTo(out)
            }
        }

        val newItem = VaultMediaItem(
            uriString = newDoc.uri.toString(),
            originalPathOrUri = "",
            originalDirectory = "Voice Notes",
            fileName = fileName,
            mimeType = "audio/mp4",
            mediaType = MediaType.AUDIO.name,
            fileSizeBytes = tempFile.length(),
            durationMs = durationMs,
            dateAdded = System.currentTimeMillis(),
            folderName = "Default"
        )
        tempFile.delete()
        mediaDao.insert(newItem)
    }

    suspend fun sanitizePhotoExif(item: VaultMediaItem): Boolean = withContext(Dispatchers.IO) {
        if (VaultBlobUri.isVaultBlob(item.uriString) || getVaultFolderUri() == null) {
            val res = encryptedStorage.batchScrubExif(listOf(item))
            return@withContext res.scrubbed > 0
        }
        val folderUri = getVaultFolderUri() ?: return@withContext false
        val targetDir = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false
        val baseName = item.fileName.substringBeforeLast(".")
        val sanitizedName = "${baseName}_scrubbed_${System.currentTimeMillis() % 10000}.jpg"

        val doc = ExifSanitizer.createSanitizedCopy(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            targetFolder = targetDir,
            newFileName = sanitizedName
        ) ?: return@withContext false

        val bytes = getFileNameAndSize(doc.uri).second
        val newItem = VaultMediaItem(
            uriString = doc.uri.toString(),
            originalPathOrUri = item.originalPathOrUri,
            originalDirectory = item.originalDirectory,
            fileName = sanitizedName,
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = if (bytes > 0) bytes else item.fileSizeBytes,
            dateAdded = System.currentTimeMillis(),
            folderName = item.folderName
        )
        mediaDao.insert(newItem)
        true
    }

    suspend fun batchRename(renamedPairs: List<Pair<VaultMediaItem, String>>) = withContext(Dispatchers.IO) {
        for ((item, newName) in renamedPairs) {
            try {
                val uri = Uri.parse(item.uriString)
                val doc = DocumentFile.fromSingleUri(context, uri)
                doc?.renameTo(newName)
            } catch (e: Exception) {}
            val updated = item.copy(fileName = newName)
            mediaDao.update(updated)
        }
    }


    private fun getFileNameAndSize(uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size: Long = 0L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) name = cursor.getString(nameIndex)
                    if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
                }
            }
        } catch (e: Exception) {
            name = uri.lastPathSegment
        }
        return Pair(name, size)
    }

    private fun getMimeTypeFromExtension(name: String): String {
        val extension = MimeTypeMap.getFileExtensionFromUrl(name)
        if (!extension.isNullOrEmpty()) {
            val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
            if (type != null) return type
        }
        return "application/octet-stream"
    }
}
