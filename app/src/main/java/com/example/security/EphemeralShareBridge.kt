package com.example.security

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID

/**
 * Prepares safe short-lived FileProvider content:// URIs when sharing vblob://
 * encrypted vault media or private notes to external apps, and securely overwrites
 * and purges all cached share copies whenever the vault locks or starts up.
 */
object EphemeralShareBridge {
    private const val SHARE_DIR = "ephemeral_share"

    fun getShareDir(context: Context): File {
        return File(context.cacheDir, SHARE_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun prepareShareUri(context: Context, item: VaultMediaItem): Pair<Uri, String>? =
        withContext(Dispatchers.IO) {
            val safeName = item.fileName
                .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                .ifBlank { "shared_item" }
            val mime = item.mimeType.ifBlank {
                when (item.mediaType) {
                    "PHOTO" -> "image/jpeg"
                    "VIDEO" -> "video/mp4"
                    "AUDIO" -> "audio/mp4"
                    "DOCUMENT" -> "application/pdf"
                    else -> "text/plain"
                }
            }

            if (item.uriString.startsWith("note://", ignoreCase = true) || item.mediaType == "NOTE") {
                val shareFile = File(getShareDir(context), "${UUID.randomUUID().toString().take(8)}_$safeName")
                val plainNote = MasterVaultCipher.unsealText(item.noteContent)
                shareFile.writeText(plainNote, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
                return@withContext uri to "text/plain"
            }

            if (VaultBlobUri.isVaultBlob(item.uriString)) {
                val blobFile = VaultBlobUri.resolveFile(context, item.uriString) ?: return@withContext null
                if (!blobFile.exists()) return@withContext null
                val header = MasterVaultCipher.readHeader(blobFile) ?: return@withContext null
                val destFile = File(getShareDir(context), "${UUID.randomUUID().toString().take(8)}_$safeName")
                FileOutputStream(destFile).use { out ->
                    val buf = ByteArray(MasterVaultCipher.CHUNK_SIZE)
                    var pos = 0L
                    while (pos < header.plaintextLength) {
                        val toRead = minOf(buf.size.toLong(), header.plaintextLength - pos).toInt()
                        val read = MasterVaultCipher.readSlice(blobFile, pos, buf, 0, toRead)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        pos += read
                    }
                    out.flush()
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destFile)
                return@withContext uri to mime
            }

            val parsed = runCatching { Uri.parse(item.uriString) }.getOrNull() ?: return@withContext null
            if (parsed.scheme == "file") {
                val src = parsed.path?.let { File(it) } ?: return@withContext null
                if (!src.exists()) return@withContext null
                val destFile = File(getShareDir(context), "${UUID.randomUUID().toString().take(8)}_$safeName")
                src.inputStream().use { inp -> destFile.outputStream().use { out -> inp.copyTo(out) } }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destFile)
                return@withContext uri to mime
            }

            parsed to mime
        }

    /**
     * Overwrites and deletes all temporary decrypted share files.
     * Invoked synchronously on lock, panic, and app startup.
     */
    fun purgeAll(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, SHARE_DIR)
            if (!dir.exists()) return
            val rng = SecureRandom()
            val zeroBuf = ByteArray(4096)
            dir.listFiles()?.forEach { f ->
                if (f.isFile) {
                    val len = f.length().coerceAtMost(256_000L).toInt()
                    if (len > 0) {
                        runCatching {
                            f.outputStream().use { out ->
                                var written = 0
                                while (written < len) {
                                    rng.nextBytes(zeroBuf)
                                    val chunk = minOf(zeroBuf.size, len - written)
                                    out.write(zeroBuf, 0, chunk)
                                    written += chunk
                                }
                                out.flush()
                            }
                        }
                    }
                    f.delete()
                } else if (f.isDirectory) {
                    f.deleteRecursively()
                }
            }
        }.onFailure { err ->
            DiagLog.w("share", "Ephemeral share purge warning: ${err.message}")
        }
    }
}
