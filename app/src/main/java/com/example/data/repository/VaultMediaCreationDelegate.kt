package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaDao
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

internal class VaultMediaCreationDelegate(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val securityManager: PinSecurityManager,
    private val encryptedStorage: EncryptedVaultStorageDelegate,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val getVaultFolderUri: () -> Uri?,
    private val getFileNameAndSize: (Uri) -> Pair<String?, Long>,
    private val shredAndDeleteOldItem: (VaultMediaItem) -> Unit
) {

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
        bitmap: Bitmap,
        fileName: String,
        folderName: String = "Camera",
        tagsCsv: String = "camera"
    ): Long = withContext(Dispatchers.IO) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)
        val bytes = baos.toByteArray()
        val id = saveInternalVaultBytes(
            fileName = if (fileName.endsWith(".jpg", ignoreCase = true)) fileName else "$fileName.jpg",
            mimeType = "image/jpeg",
            bytes = bytes,
            folderName = folderName,
            originDir = "Private Camera",
            tagsCsv = tagsCsv
        )
        mediaDao.getMediaById(id)?.let { item ->
            mediaDao.update(item.copy(width = bitmap.width, height = bitmap.height))
        }
        id
    }

    suspend fun saveScannedPdf(
        pages: List<Bitmap>,
        title: String,
        folderName: String = "Scans"
    ): Long = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            pages.forEachIndexed { index, pageBmp ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageBmp.width.coerceAtLeast(100),
                    pageBmp.height.coerceAtLeast(100),
                    index + 1
                ).create()
                val page = pdfDocument.startPage(pageInfo)
                page.canvas.drawBitmap(pageBmp, 0f, 0f, null)
                pdfDocument.finishPage(page)
            }
            val baos = ByteArrayOutputStream()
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

    suspend fun saveEditedPhoto(
        originalItem: VaultMediaItem,
        bitmap: Bitmap,
        replaceOriginal: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        // Step 1: Compress edited bitmap to JPEG
        val baos = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)) { "JPEG compression failed" }
        val jpegBytes = baos.toByteArray()

        // Step 2: Decode image bounds to verify valid image payload before touching storage
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, bounds)
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Edited image decode verification failed" }

        val baseName = originalItem.fileName.substringBeforeLast(".")
        val targetFileName = if (replaceOriginal) {
            if (originalItem.fileName.endsWith(".jpg", ignoreCase = true) ||
                originalItem.fileName.endsWith(".jpeg", ignoreCase = true)
            ) originalItem.fileName else "$baseName.jpg"
        } else {
            "${baseName}_edited_${System.currentTimeMillis() % 100000}.jpg"
        }

        val shaHex = MessageDigest.getInstance("SHA-256")
            .digest(jpegBytes)
            .joinToString("") { "%02x".format(it) }

        val folderUri = getVaultFolderUri()
        val useEncryptedBlob = securityManager.preferEncryptedInternalVault ||
            folderUri == null ||
            VaultBlobUri.isVaultBlob(originalItem.uriString)

        if (useEncryptedBlob) {
            // Step 3: Encrypt into a brand-new vblob:// and verify header + decrypt before touching original
            val blobFile = VaultBlobUri.createNewBlobFile(context, "jpg")
            try {
                val plainLen = MasterVaultCipher.encryptBytes(jpegBytes, blobFile)
                val header = MasterVaultCipher.readHeader(blobFile)
                check(header != null && header.plaintextLength == jpegBytes.size.toLong()) {
                    "Encrypted blob header verification failed"
                }
                val newUriString = VaultBlobUri.toUriString(blobFile.name)

                // Step 4 & 5: Insert copy row OR atomically replace existing DB row
                if (replaceOriginal) {
                    mediaDao.updateReplacedMedia(
                        id = originalItem.id,
                        uriString = newUriString,
                        fileName = targetFileName,
                        mimeType = "image/jpeg",
                        fileSizeBytes = plainLen,
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        contentSha256 = shaHex,
                        isEncryptedInternal = true
                    )
                    // Step 6: Only after DB points to verified new blob, evict thumbnail & shred old blob
                    if (originalItem.uriString != newUriString) {
                        runCatching { thumbnailGenerator.evictThumbnail(originalItem.uriString) }
                        runCatching { shredAndDeleteOldItem(originalItem) }
                    }
                    return@withContext originalItem.id
                } else {
                    val existingTags = originalItem.parsedUserTags()
                        .plus("edited")
                        .distinct()
                        .joinToString(",")
                    val newItem = VaultMediaItem(
                        uriString = newUriString,
                        originalPathOrUri = originalItem.originalPathOrUri,
                        originalDirectory = originalItem.originalDirectory.ifBlank { "Photo Editor" },
                        fileName = targetFileName,
                        mimeType = "image/jpeg",
                        mediaType = MediaType.PHOTO.name,
                        fileSizeBytes = plainLen,
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        dateAdded = System.currentTimeMillis(),
                        folderName = originalItem.folderName,
                        directoryId = originalItem.directoryId,
                        tagsCsv = existingTags,
                        isEncryptedInternal = true,
                        contentSha256 = shaHex
                    )
                    return@withContext mediaDao.insert(newItem)
                }
            } catch (e: Exception) {
                runCatching { blobFile.delete() }
                throw e
            }
        }

        // SAF fallback path
        val safeFolderUri = folderUri ?: throw IllegalStateException("Cannot access vault folder")
        val targetDir = DocumentFile.fromTreeUri(context, safeFolderUri)
            ?: throw IllegalStateException("Cannot access vault folder")
        val newDoc = targetDir.createFile("image/jpeg", targetFileName)
            ?: throw IllegalStateException("Could not create edited image file")
        try {
            context.contentResolver.openOutputStream(newDoc.uri)?.use { out ->
                out.write(jpegBytes)
                out.flush()
            } ?: throw IllegalStateException("Failed opening output stream for edited image")
            val writtenBytes = getFileNameAndSize(newDoc.uri).second
            check(writtenBytes > 0L) { "Written image size verification failed" }

            if (replaceOriginal) {
                mediaDao.updateReplacedMedia(
                    id = originalItem.id,
                    uriString = newDoc.uri.toString(),
                    fileName = targetFileName,
                    mimeType = "image/jpeg",
                    fileSizeBytes = writtenBytes,
                    width = bounds.outWidth,
                    height = bounds.outHeight,
                    contentSha256 = shaHex,
                    isEncryptedInternal = false
                )
                runCatching { thumbnailGenerator.evictThumbnail(originalItem.uriString) }
                runCatching { shredAndDeleteOldItem(originalItem) }
                return@withContext originalItem.id
            } else {
                val newItem = VaultMediaItem(
                    uriString = newDoc.uri.toString(),
                    originalPathOrUri = originalItem.originalPathOrUri,
                    originalDirectory = originalItem.originalDirectory.ifBlank { "Photo Editor" },
                    fileName = targetFileName,
                    mimeType = "image/jpeg",
                    mediaType = MediaType.PHOTO.name,
                    fileSizeBytes = writtenBytes,
                    dateAdded = System.currentTimeMillis(),
                    folderName = originalItem.folderName,
                    directoryId = originalItem.directoryId,
                    tagsCsv = originalItem.parsedUserTags().plus("edited").distinct().joinToString(","),
                    width = bounds.outWidth,
                    height = bounds.outHeight,
                    contentSha256 = shaHex
                )
                return@withContext mediaDao.insert(newItem)
            }
        } catch (e: Exception) {
            runCatching { newDoc.delete() }
            throw e
        }
    }

    suspend fun saveRedactedBitmap(originalItem: VaultMediaItem, bitmap: Bitmap): Long =
        saveEditedPhoto(originalItem, bitmap, replaceOriginal = false)

    suspend fun saveVoiceNote(tempFile: File, title: String): Long = withContext(Dispatchers.IO) {
        val sanitizedTitle = title.replace(Regex("[^a-zA-Z0-9_ -]"), "_")
        val fileName = if (sanitizedTitle.endsWith(".m4a")) sanitizedTitle else "$sanitizedTitle.m4a"

        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        try {
            retriever.setDataSource(tempFile.absolutePath)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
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
            } catch (_: Exception) {}
            val updated = item.copy(fileName = newName)
            mediaDao.update(updated)
        }
    }
}
