package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.model.MediaType
import com.example.data.model.OperationJournalEntity
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

internal class VaultImportExportDelegate(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val operationJournalDao: OperationJournalDao,
    private val securityManager: PinSecurityManager,
    private val encryptedStorage: EncryptedVaultStorageDelegate,
    private val getVaultFolderUri: () -> Uri?,
    private val onSoftDeleteMedia: suspend (VaultMediaItem) -> Boolean,
    private val onItemInserted: suspend (Long, String) -> Unit = { _, _ -> }
) {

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
                    val insertedId = mediaDao.insert(insertedItem)
                    onItemInserted(insertedId, insertedItem.folderName)
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_COMPLETED, insertedItem.fileSizeBytes)
                    successCount++
                    continue
                }

                val dir = targetDir
                if (dir == null) {
                    operationJournalDao.updateStage(
                        operationId = opId,
                        stage = OperationJournalEntity.STAGE_FAILED,
                        bytesTransferred = 0L,
                        sanitizedError = "Vault folder not configured"
                    )
                    continue
                }
                val newDoc = dir.createFile(mimeType, fileName)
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
                val insertedId = mediaDao.insert(item)
                onItemInserted(insertedId, item.folderName)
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
                onSoftDeleteMedia(item)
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

    suspend fun reconcilePendingOperations(): Int = withContext(Dispatchers.IO) {
        val pending = operationJournalDao.getPendingOperations()
        var reconciledCount = 0
        for (op in pending) {
            when (op.stage) {
                OperationJournalEntity.STAGE_INITIALIZED,
                OperationJournalEntity.STAGE_COPYING -> {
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

    fun getFileNameAndSize(uri: Uri): Pair<String?, Long> {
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
