package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.TransferHistoryDao
import com.example.data.model.OperationJournalEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class FileConflictPolicy {
    REPLACE,
    KEEP_BOTH,
    SKIP,
    COMPARE
}

data class FileConflictEntry(
    val sourceItem: VaultMediaItem,
    val existingTarget: VaultMediaItem
)

data class ActiveTransferState(
    val operationId: String,
    val operationType: String,
    val title: String,
    val processedItems: Int,
    val totalItems: Int,
    val processedBytes: Long,
    val totalBytes: Long,
    val currentFileName: String,
    val status: String = TransferHistoryEntity.STATUS_RUNNING
)

data class BatchOperationResult(
    val operationId: String,
    val succeeded: Int,
    val skipped: Int,
    val failed: Int,
    val conflicts: List<FileConflictEntry> = emptyList(),
    val createdIds: List<Long> = emptyList()
)

/**
 * Coordinates safe, verified encrypted vault file operations (copy, move, rename,
 * SHA-256 verification, conflict resolution, and album cross-refs) with an observable queue
 * and persisted history in `transfer_history`.
 */
class FileOperationRepository(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val mediaAlbumRefDao: MediaAlbumRefDao,
    private val directoryRepository: VaultDirectoryRepository,
    private val transferHistoryDao: TransferHistoryDao,
    private val operationJournalDao: OperationJournalDao
) {
    private val _activeTransfer = MutableStateFlow<ActiveTransferState?>(null)
    val activeTransfer: StateFlow<ActiveTransferState?> = _activeTransfer.asStateFlow()

    private val cancelRequested = AtomicBoolean(false)

    fun cancelActiveTransfer() {
        cancelRequested.set(true)
    }

    suspend fun detectConflicts(
        items: List<VaultMediaItem>,
        targetDirectoryId: Long
    ): List<FileConflictEntry> = withContext(Dispatchers.IO) {
        items.mapNotNull { item ->
            val collision = mediaDao.findInDirectoryByName(targetDirectoryId, item.fileName)
            if (collision != null && collision.id != item.id) {
                FileConflictEntry(sourceItem = item, existingTarget = collision)
            } else {
                null
            }
        }
    }

    suspend fun moveItemsToDirectory(
        items: List<VaultMediaItem>,
        targetDirectory: VaultDirectoryEntity,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        onTrashReplaced: suspend (VaultMediaItem) -> Unit = {}
    ): BatchOperationResult = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext BatchOperationResult("", 0, 0, 0)
        cancelRequested.set(false)
        val opId = UUID.randomUUID().toString()
        val totalBytes = items.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        val targetFolderName = directoryRepository.toFolderName(targetDirectory.fullPath)

        transferHistoryDao.upsert(
            TransferHistoryEntity(
                operationId = opId,
                operationType = TransferHistoryEntity.TYPE_MOVE,
                title = "Move ${items.size} item(s) to ${targetDirectory.name}",
                destinationSummary = targetDirectory.fullPath,
                conflictPolicy = conflictPolicy.name,
                totalItems = items.size,
                totalBytes = totalBytes,
                status = TransferHistoryEntity.STATUS_RUNNING
            )
        )

        var moved = 0
        var skipped = 0
        var failed = 0
        var processedBytes = 0L
        val conflicts = mutableListOf<FileConflictEntry>()

        for ((index, item) in items.withIndex()) {
            if (cancelRequested.get()) {
                transferHistoryDao.updateProgress(
                    opId, moved, failed, processedBytes,
                    TransferHistoryEntity.STATUS_CANCELLED, "Cancelled by user", System.currentTimeMillis()
                )
                _activeTransfer.value = null
                return@withContext BatchOperationResult(opId, moved, skipped, failed, conflicts)
            }

            _activeTransfer.value = ActiveTransferState(
                operationId = opId,
                operationType = TransferHistoryEntity.TYPE_MOVE,
                title = "Moving to ${targetDirectory.name}",
                processedItems = index,
                totalItems = items.size,
                processedBytes = processedBytes,
                totalBytes = totalBytes,
                currentFileName = item.fileName
            )

            try {
                if (item.directoryId == targetDirectory.id) {
                    skipped++
                    continue
                }
                val collision = mediaDao.findInDirectoryByName(targetDirectory.id, item.fileName)
                var finalName = item.fileName
                if (collision != null && collision.id != item.id) {
                    when (conflictPolicy) {
                        FileConflictPolicy.COMPARE -> {
                            conflicts.add(FileConflictEntry(item, collision))
                            skipped++
                            continue
                        }
                        FileConflictPolicy.SKIP -> {
                            skipped++
                            continue
                        }
                        FileConflictPolicy.REPLACE -> {
                            onTrashReplaced(collision)
                        }
                        FileConflictPolicy.KEEP_BOTH -> {
                            finalName = directoryRepository.resolveUniqueFileName(targetDirectory.id, item.fileName)
                        }
                    }
                }

                mediaDao.updateDirectoryAndFolderForIds(listOf(item.id), targetDirectory.id, targetFolderName)
                if (finalName != item.fileName) {
                    mediaDao.updateFileName(item.id, finalName)
                }
                mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(item.id, targetFolderName))
                moved++
                processedBytes += item.fileSizeBytes.coerceAtLeast(0L)
            } catch (_: Exception) {
                failed++
            }
        }

        val finalStatus = if (failed > 0 && moved == 0) TransferHistoryEntity.STATUS_FAILED else TransferHistoryEntity.STATUS_COMPLETED
        transferHistoryDao.updateProgress(opId, moved, failed, processedBytes, finalStatus, "", System.currentTimeMillis())
        _activeTransfer.value = null
        BatchOperationResult(opId, moved, skipped, failed, conflicts)
    }

    suspend fun copyItemsToDirectory(
        items: List<VaultMediaItem>,
        targetDirectory: VaultDirectoryEntity,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        onTrashReplaced: suspend (VaultMediaItem) -> Unit = {}
    ): BatchOperationResult = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext BatchOperationResult("", 0, 0, 0)
        cancelRequested.set(false)
        val opId = UUID.randomUUID().toString()
        val totalBytes = items.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        val targetFolderName = directoryRepository.toFolderName(targetDirectory.fullPath)

        transferHistoryDao.upsert(
            TransferHistoryEntity(
                operationId = opId,
                operationType = TransferHistoryEntity.TYPE_COPY,
                title = "Copy ${items.size} item(s) to ${targetDirectory.name}",
                destinationSummary = targetDirectory.fullPath,
                conflictPolicy = conflictPolicy.name,
                totalItems = items.size,
                totalBytes = totalBytes,
                status = TransferHistoryEntity.STATUS_RUNNING
            )
        )

        var copied = 0
        var skipped = 0
        var failed = 0
        var processedBytes = 0L
        val createdIds = mutableListOf<Long>()
        val conflicts = mutableListOf<FileConflictEntry>()

        for ((index, item) in items.withIndex()) {
            if (cancelRequested.get()) {
                transferHistoryDao.updateProgress(
                    opId, copied, failed, processedBytes,
                    TransferHistoryEntity.STATUS_CANCELLED, "Cancelled by user", System.currentTimeMillis()
                )
                _activeTransfer.value = null
                return@withContext BatchOperationResult(opId, copied, skipped, failed, conflicts, createdIds)
            }

            _activeTransfer.value = ActiveTransferState(
                operationId = opId,
                operationType = TransferHistoryEntity.TYPE_COPY,
                title = "Copying to ${targetDirectory.name}",
                processedItems = index,
                totalItems = items.size,
                processedBytes = processedBytes,
                totalBytes = totalBytes,
                currentFileName = item.fileName
            )

            try {
                val collision = mediaDao.findInDirectoryByName(targetDirectory.id, item.fileName)
                var finalName = item.fileName
                if (collision != null) {
                    when (conflictPolicy) {
                        FileConflictPolicy.COMPARE -> {
                            conflicts.add(FileConflictEntry(item, collision))
                            skipped++
                            continue
                        }
                        FileConflictPolicy.SKIP -> {
                            skipped++
                            continue
                        }
                        FileConflictPolicy.REPLACE -> {
                            if (collision.id == item.id) {
                                finalName = directoryRepository.resolveUniqueFileName(targetDirectory.id, item.fileName)
                            } else {
                                onTrashReplaced(collision)
                            }
                        }
                        FileConflictPolicy.KEEP_BOTH -> {
                            finalName = directoryRepository.resolveUniqueFileName(targetDirectory.id, item.fileName)
                        }
                    }
                }

                if (item.uriString.startsWith("note://", ignoreCase = true)) {
                    val noteCopy = item.copy(
                        id = 0L,
                        uriString = "note://${System.currentTimeMillis()}_$index",
                        fileName = finalName,
                        dateAdded = System.currentTimeMillis(),
                        folderName = targetFolderName,
                        directoryId = targetDirectory.id
                    )
                    val newId = mediaDao.insert(noteCopy)
                    mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(newId, targetFolderName))
                    createdIds.add(newId)
                    copied++
                    processedBytes += item.fileSizeBytes.coerceAtLeast(0L)
                    continue
                }

                val ext = finalName.substringAfterLast('.', "vblob")
                val destBlob = VaultBlobUri.createNewBlobFile(context, ext)
                val digest = MessageDigest.getInstance("SHA-256")
                var writtenPlain = -1L

                openDecryptedStream(item.uriString)?.use { rawIn ->
                    val hashingStream = DigestInputStreamWrapper(rawIn, digest)
                    writtenPlain = MasterVaultCipher.encryptStream(hashingStream, destBlob, item.fileSizeBytes.takeIf { it > 0L })
                }

                val verified = writtenPlain >= 0L && (item.fileSizeBytes <= 0L || writtenPlain == item.fileSizeBytes)
                if (!verified) {
                    destBlob.delete()
                    failed++
                    continue
                }

                val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                val newItem = item.copy(
                    id = 0L,
                    uriString = VaultBlobUri.toUriString(destBlob.name),
                    fileName = finalName,
                    fileSizeBytes = writtenPlain,
                    dateAdded = System.currentTimeMillis(),
                    folderName = targetFolderName,
                    directoryId = targetDirectory.id,
                    isEncryptedInternal = true,
                    contentSha256 = shaHex,
                    lastViewedAt = 0L,
                    lastPlayedAt = 0L,
                    lastPlayedPositionMs = 0L
                )
                val newId = mediaDao.insert(newItem)
                mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(newId, targetFolderName))
                createdIds.add(newId)
                copied++
                processedBytes += writtenPlain
            } catch (_: Exception) {
                failed++
            }
        }

        val finalStatus = if (failed > 0 && copied == 0) TransferHistoryEntity.STATUS_FAILED else TransferHistoryEntity.STATUS_COMPLETED
        transferHistoryDao.updateProgress(opId, copied, failed, processedBytes, finalStatus, "", System.currentTimeMillis())
        _activeTransfer.value = null
        BatchOperationResult(opId, copied, skipped, failed, conflicts, createdIds)
    }

    suspend fun renameItem(item: VaultMediaItem, requestedName: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = requestedName.replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_").trim()
        if (cleanName.isBlank()) return@withContext false
        val targetDirId = item.directoryId
        val finalName = if (targetDirId != null) {
            val collision = mediaDao.findInDirectoryByName(targetDirId, cleanName)
            if (collision != null && collision.id != item.id) {
                directoryRepository.resolveUniqueFileName(targetDirId, cleanName)
            } else cleanName
        } else cleanName

        if (!VaultBlobUri.isVaultBlob(item.uriString) && !item.uriString.startsWith("note://")) {
            runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(item.uriString))?.renameTo(finalName)
            }
        }
        mediaDao.updateFileName(item.id, finalName)
        transferHistoryDao.upsert(
            TransferHistoryEntity(
                operationId = UUID.randomUUID().toString(),
                operationType = TransferHistoryEntity.TYPE_RENAME,
                title = "Renamed '${item.fileName}' to '$finalName'",
                processedItems = 1,
                totalItems = 1,
                status = TransferHistoryEntity.STATUS_COMPLETED,
                finishedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun linkItemsToAlbum(mediaIds: List<Long>, albumFolderName: String) = withContext(Dispatchers.IO) {
        if (mediaIds.isEmpty() || albumFolderName.isBlank()) return@withContext
        val refs = mediaIds.map { VaultMediaAlbumCrossRef(mediaId = it, albumFolderName = albumFolderName.trim()) }
        mediaAlbumRefDao.insertAll(refs)
    }

    suspend fun unlinkItemsFromAlbum(mediaIds: List<Long>, albumFolderName: String) = withContext(Dispatchers.IO) {
        for (id in mediaIds) {
            mediaAlbumRefDao.deleteRef(id, albumFolderName)
        }
    }

    suspend fun computeAndCacheSha256(item: VaultMediaItem): String? = withContext(Dispatchers.IO) {
        item.contentSha256?.takeIf { it.length == 64 }?.let { return@withContext it }
        if (item.uriString.startsWith("note://", ignoreCase = true)) {
            val bytes = item.unsealedNoteText().toByteArray(Charsets.UTF_8)
            val hex = sha256Bytes(bytes)
            mediaDao.updateContentSha256(item.id, hex)
            return@withContext hex
        }
        val hex = openDecryptedStream(item.uriString)?.use { stream ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } ?: return@withContext null

        mediaDao.updateContentSha256(item.id, hex)
        hex
    }

    fun openDecryptedStream(uriString: String): InputStream? {
        if (VaultBlobUri.isVaultBlob(uriString)) {
            val blobFile = VaultBlobUri.resolveFile(context, uriString) ?: return null
            val header = MasterVaultCipher.readHeader(blobFile) ?: return null
            return VaultBlobSliceInputStream(blobFile, header.plaintextLength)
        }
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                uri.path?.let { FileInputStream(File(it)) }
            } else {
                context.contentResolver.openInputStream(uri)
            }
        }.getOrNull()
    }

    suspend fun recordJournal(
        operationType: String,
        sourceUri: String,
        destinationUri: String?,
        sizeBytes: Long,
        stage: String = OperationJournalEntity.STAGE_COMPLETED
    ) {
        operationJournalDao.insert(
            OperationJournalEntity(
                operationId = UUID.randomUUID().toString(),
                operationType = operationType,
                sourceUri = sourceUri,
                destinationUri = destinationUri,
                fileSizeBytes = sizeBytes,
                bytesTransferred = sizeBytes,
                stage = stage
            )
        )
    }

    private fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private class VaultBlobSliceInputStream(
        private val blobFile: File,
        private val plaintextLength: Long
    ) : InputStream() {
        private var position = 0L
        private val singleByte = ByteArray(1)

        override fun read(): Int {
            val n = read(singleByte, 0, 1)
            return if (n <= 0) -1 else (singleByte[0].toInt() and 0xFF)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (position >= plaintextLength || len == 0) return -1
            val read = MasterVaultCipher.readSlice(blobFile, position, b, off, len)
            if (read <= 0) return -1
            position += read
            return read
        }
    }

    private class DigestInputStreamWrapper(
        private val delegate: InputStream,
        private val digest: MessageDigest
    ) : InputStream() {
        override fun read(): Int {
            val b = delegate.read()
            if (b >= 0) digest.update(b.toByte())
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = delegate.read(b, off, len)
            if (n > 0) digest.update(b, off, n)
            return n
        }

        override fun close() {
            delegate.close()
        }
    }
}
