package com.example.data.files

import android.content.Context
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileOperationRepository
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Safe read/write operations for encrypted text-based documents (TXT, MD, JSON, CSV, XML, NOTE).
 * Always writes and verifies the new encrypted `vblob://` before updating Room and shredding the old blob.
 */
object VaultTextFileOps {

    const val MAX_TEXT_PREVIEW_BYTES = 2 * 1024 * 1024 // 2 MB cap for smooth Compose rendering

    suspend fun readTextContent(
        item: VaultMediaItem,
        fileOps: FileOperationRepository,
        maxBytes: Int = MAX_TEXT_PREVIEW_BYTES
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (item.uriString.startsWith("note://", ignoreCase = true) || item.mediaType == MediaType.NOTE.name) {
                return@runCatching item.unsealedNoteText()
            }
            val stream = fileOps.openDecryptedStream(item.uriString)
                ?: throw IllegalStateException("File cannot be opened")
            stream.use { inp ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (total < maxBytes) {
                    val toRead = minOf(buf.size, maxBytes - total)
                    val n = inp.read(buf, 0, toRead)
                    if (n <= 0) break
                    baos.write(buf, 0, n)
                    total += n
                }
                baos.toByteArray().toString(Charsets.UTF_8)
            }
        }
    }

    suspend fun saveEditedTextFile(
        context: Context,
        item: VaultMediaItem,
        newText: String,
        mediaDao: MediaDao
    ): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            if (item.uriString.startsWith("note://", ignoreCase = true) || item.mediaType == MediaType.NOTE.name) {
                val sealed = MasterVaultCipher.sealText(newText)
                val plainLen = newText.toByteArray(Charsets.UTF_8).size.toLong()
                val sha = sha256(newText.toByteArray(Charsets.UTF_8))
                val updated = item.copy(
                    noteContent = sealed,
                    fileSizeBytes = plainLen,
                    contentSha256 = sha,
                    isEncryptedInternal = true
                )
                mediaDao.update(updated)
                return@runCatching updated
            }

            val bytes = newText.toByteArray(Charsets.UTF_8)
            val ext = FileFormatHelper.extensionOf(item.fileName).ifBlank { "txt" }
            val newBlob = VaultBlobUri.createNewBlobFile(context, ext)
            try {
                val plainLen = MasterVaultCipher.encryptBytes(bytes, newBlob)
                val header = MasterVaultCipher.readHeader(newBlob)
                check(header != null && header.plaintextLength == bytes.size.toLong()) {
                    "Encrypted file header verification failed"
                }
                val newUri = VaultBlobUri.toUriString(newBlob.name)
                val sha = sha256(bytes)
                val mime = item.mimeType.ifBlank { "text/plain" }

                mediaDao.updateReplacedMedia(
                    id = item.id,
                    uriString = newUri,
                    fileName = item.fileName,
                    mimeType = mime,
                    fileSizeBytes = plainLen,
                    width = item.width,
                    height = item.height,
                    contentSha256 = sha,
                    isEncryptedInternal = true
                )

                // Shred & delete previous vblob only after verified DB replacement
                if (item.uriString != newUri && VaultBlobUri.isVaultBlob(item.uriString)) {
                    VaultBlobUri.resolveFile(context, item.uriString)?.let { oldFile ->
                        shredAndDeleteLocalFile(oldFile)
                    }
                }
                mediaDao.getMediaById(item.id) ?: item.copy(
                    uriString = newUri,
                    fileSizeBytes = plainLen,
                    contentSha256 = sha,
                    isEncryptedInternal = true
                )
            } catch (e: Exception) {
                runCatching { newBlob.delete() }
                throw e
            }
        }
    }

    suspend fun createEncryptedTextFile(
        context: Context,
        requestedName: String,
        content: String,
        targetDirectory: VaultDirectoryEntity,
        mediaDao: MediaDao,
        mediaAlbumRefDao: MediaAlbumRefDao,
        directoryRepository: VaultDirectoryRepository
    ): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRequested = requestedName
                .replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_")
                .trim()
                .ifBlank { "Document_${System.currentTimeMillis() % 100000}.txt" }
            val withExt = if (cleanRequested.contains('.')) cleanRequested else "$cleanRequested.txt"
            val finalName = directoryRepository.resolveUniqueFileName(targetDirectory.id, withExt)
            val bytes = content.toByteArray(Charsets.UTF_8)
            val ext = FileFormatHelper.extensionOf(finalName).ifBlank { "txt" }
            val mime = when (ext) {
                "json" -> "application/json"
                "csv" -> "text/csv"
                "xml" -> "text/xml"
                "md" -> "text/markdown"
                else -> "text/plain"
            }

            val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
            val plainLen = MasterVaultCipher.encryptBytes(bytes, blobFile)
            val header = MasterVaultCipher.readHeader(blobFile)
            check(header != null && header.plaintextLength == bytes.size.toLong()) {
                blobFile.delete()
                "Encrypted text file verification failed"
            }

            val folderName = directoryRepository.toFolderName(targetDirectory.fullPath)
            val newItem = VaultMediaItem(
                uriString = VaultBlobUri.toUriString(blobFile.name),
                originalPathOrUri = "",
                originalDirectory = "Private File Manager",
                fileName = finalName,
                mimeType = mime,
                mediaType = MediaType.DOCUMENT.name,
                fileSizeBytes = plainLen,
                dateAdded = System.currentTimeMillis(),
                folderName = folderName,
                directoryId = targetDirectory.id,
                isEncryptedInternal = true,
                contentSha256 = sha256(bytes)
            )
            val newId = mediaDao.insert(newItem)
            mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(newId, folderName))
            newItem.copy(id = newId)
        }
    }

    private fun shredAndDeleteLocalFile(file: java.io.File) {
        if (!file.exists()) return
        runCatching {
            val len = file.length().coerceAtMost(512_000L).toInt()
            if (len > 0) {
                val rng = SecureRandom()
                val buf = ByteArray(4096)
                file.outputStream().use { out ->
                    var written = 0
                    while (written < len) {
                        rng.nextBytes(buf)
                        val chunk = minOf(buf.size, len - written)
                        out.write(buf, 0, chunk)
                        written += chunk
                    }
                    out.flush()
                }
            }
            file.delete()
        }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
