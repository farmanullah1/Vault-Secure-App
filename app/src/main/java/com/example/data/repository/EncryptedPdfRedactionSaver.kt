package com.example.data.repository

import android.content.Context
import com.example.data.dao.MediaDao
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Locale

internal object EncryptedPdfRedactionSaver {

    suspend fun saveRedactedPdf(
        context: Context,
        mediaDao: MediaDao,
        thumbnailGenerator: ThumbnailGenerator,
        shredAndDeleteOldItem: (VaultMediaItem) -> Unit,
        originalItem: VaultMediaItem,
        pdfBytes: ByteArray,
        replaceOriginal: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        try {
            check(pdfBytes.isNotEmpty()) { "Redacted PDF bytes are empty" }

            val baseName = originalItem.fileName.substringBeforeLast(".")
            val targetFileName = if (replaceOriginal) {
                if (originalItem.fileName.endsWith(".pdf", ignoreCase = true)) {
                    originalItem.fileName
                } else {
                    "$baseName.pdf"
                }
            } else {
                "${baseName}_redacted_${System.currentTimeMillis() % 100000}.pdf"
            }

            val shaHex = MessageDigest.getInstance("SHA-256")
                .digest(pdfBytes)
                .joinToString("") { "%02x".format(Locale.US, it) }

            val blobFile = VaultBlobUri.createNewBlobFile(context, "pdf")
            try {
                val plainLen = MasterVaultCipher.encryptBytes(pdfBytes, blobFile)
                val header = MasterVaultCipher.readHeader(blobFile)
                check(header != null && header.plaintextLength == pdfBytes.size.toLong()) {
                    "Encrypted redacted PDF blob verification failed"
                }
                val newUriString = VaultBlobUri.toUriString(blobFile.name)

                if (replaceOriginal) {
                    mediaDao.updateReplacedMedia(
                        id = originalItem.id,
                        uriString = newUriString,
                        fileName = targetFileName,
                        mimeType = "application/pdf",
                        fileSizeBytes = plainLen,
                        width = 0,
                        height = 0,
                        contentSha256 = shaHex,
                        isEncryptedInternal = true
                    )
                    if (originalItem.uriString != newUriString) {
                        runCatching { thumbnailGenerator.evictThumbnail(originalItem.uriString) }
                        runCatching { shredAndDeleteOldItem(originalItem) }
                    }
                    originalItem.id
                } else {
                    val tags = originalItem.parsedUserTags()
                        .plus("redacted")
                        .plus("pdf")
                        .distinct()
                        .joinToString(",")
                    val newItem = VaultMediaItem(
                        uriString = newUriString,
                        originalPathOrUri = originalItem.originalPathOrUri,
                        originalDirectory = originalItem.originalDirectory.ifBlank { "Document Redaction" },
                        fileName = targetFileName,
                        mimeType = "application/pdf",
                        mediaType = MediaType.DOCUMENT.name,
                        fileSizeBytes = plainLen,
                        dateAdded = System.currentTimeMillis(),
                        folderName = originalItem.folderName,
                        directoryId = originalItem.directoryId,
                        tagsCsv = tags,
                        isEncryptedInternal = true,
                        contentSha256 = shaHex
                    )
                    mediaDao.insert(newItem)
                }
            } catch (e: Exception) {
                runCatching { blobFile.delete() }
                throw e
            }
        } finally {
            pdfBytes.fill(0)
        }
    }

    suspend fun saveComposedPdf(
        context: Context,
        mediaDao: MediaDao,
        thumbnailGenerator: ThumbnailGenerator,
        shredAndDeleteOldItem: (VaultMediaItem) -> Unit,
        pdfBytes: ByteArray,
        fileName: String,
        folderName: String,
        directoryId: Long? = null,
        extraTags: List<String> = emptyList(),
        replaceTarget: VaultMediaItem? = null
    ): Long = withContext(Dispatchers.IO) {
        try {
            check(pdfBytes.isNotEmpty()) { "Generated PDF bytes are empty" }
            val safeFileName = if (fileName.endsWith(".pdf", ignoreCase = true)) fileName else "$fileName.pdf"
            val shaHex = MessageDigest.getInstance("SHA-256")
                .digest(pdfBytes)
                .joinToString("") { "%02x".format(Locale.US, it) }

            val blobFile = VaultBlobUri.createNewBlobFile(context, "pdf")
            try {
                val plainLen = MasterVaultCipher.encryptBytes(pdfBytes, blobFile)
                val header = MasterVaultCipher.readHeader(blobFile)
                check(header != null && header.plaintextLength == pdfBytes.size.toLong()) {
                    "Encrypted PDF blob verification failed"
                }
                val newUriString = VaultBlobUri.toUriString(blobFile.name)

                if (replaceTarget != null) {
                    mediaDao.updateReplacedMedia(
                        id = replaceTarget.id,
                        uriString = newUriString,
                        fileName = safeFileName,
                        mimeType = "application/pdf",
                        fileSizeBytes = plainLen,
                        width = 0,
                        height = 0,
                        contentSha256 = shaHex,
                        isEncryptedInternal = true
                    )
                    if (replaceTarget.uriString != newUriString) {
                        runCatching { thumbnailGenerator.evictThumbnail(replaceTarget.uriString) }
                        runCatching { shredAndDeleteOldItem(replaceTarget) }
                    }
                    replaceTarget.id
                } else {
                    val tags = (listOf("pdf") + extraTags)
                        .map { it.trim().lowercase(Locale.US) }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(",")
                    val newItem = VaultMediaItem(
                        uriString = newUriString,
                        originalPathOrUri = newUriString,
                        originalDirectory = "PDF Studio",
                        fileName = safeFileName,
                        mimeType = "application/pdf",
                        mediaType = MediaType.DOCUMENT.name,
                        fileSizeBytes = plainLen,
                        dateAdded = System.currentTimeMillis(),
                        folderName = folderName.ifBlank { "Default" },
                        directoryId = directoryId,
                        tagsCsv = tags,
                        isEncryptedInternal = true,
                        contentSha256 = shaHex
                    )
                    mediaDao.insert(newItem)
                }
            } catch (e: Exception) {
                runCatching { blobFile.delete() }
                throw e
            }
        } finally {
            pdfBytes.fill(0)
        }
    }
}

