package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream

internal class VaultMediaCreationDelegate(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val securityManager: PinSecurityManager,
    private val encryptedStorage: EncryptedVaultStorageDelegate,
    private val getVaultFolderUri: () -> Uri?,
    private val getFileNameAndSize: (Uri) -> Pair<String?, Long>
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

    suspend fun saveRedactedBitmap(originalItem: VaultMediaItem, bitmap: Bitmap): Long = withContext(Dispatchers.IO) {
        val baseName = originalItem.fileName.substringBeforeLast(".")
        val newFileName = "${baseName}_redacted_${System.currentTimeMillis() % 10000}.jpg"
        val folderUri = getVaultFolderUri()
        if (securityManager.preferEncryptedInternalVault || folderUri == null) {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)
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
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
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
