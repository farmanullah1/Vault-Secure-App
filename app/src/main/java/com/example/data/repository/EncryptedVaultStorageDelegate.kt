package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaDao
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class BatchExifInspection(
    val totalPhotos: Int,
    val photosWithGps: Int,
    val photosWithCameraTags: Int
)

data class BatchExifScrubResult(
    val processed: Int,
    val scrubbed: Int,
    val failed: Int
)

data class EncryptedMigrationProgress(
    val current: Int,
    val total: Int,
    val fileName: String,
    val migratedCount: Int,
    val finished: Boolean = false
)

/**
 * Modular storage delegate handling AES-256-GCM internal vault blobs (`vblob://`),
 * streaming downloads, EXIF metadata inspection/scrubbing, and unencrypted-to-encrypted migration.
 */
class EncryptedVaultStorageDelegate(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val thumbnailGenerator: ThumbnailGenerator
) {
    companion object {
        const val MAX_STREAM_DOWNLOAD_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
    }

    fun openDecryptedByteArray(uriString: String): ByteArray? {
        if (VaultBlobUri.isVaultBlob(uriString)) {
            val file = VaultBlobUri.resolveFile(context, uriString) ?: return null
            if (!file.exists()) return null
            return runCatching { MasterVaultCipher.decryptToBytes(file) }.getOrNull()
        }
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                uri.path?.let { File(it).readBytes() }
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
    }

    fun copyDecryptedToStream(uriString: String, output: OutputStream): Long {
        if (VaultBlobUri.isVaultBlob(uriString)) {
            val file = VaultBlobUri.resolveFile(context, uriString) ?: return 0L
            val header = MasterVaultCipher.readHeader(file) ?: return 0L
            val buf = ByteArray(MasterVaultCipher.CHUNK_SIZE)
            var pos = 0L
            while (pos < header.plaintextLength) {
                val read = MasterVaultCipher.readSlice(file, pos, buf, 0, buf.size)
                if (read <= 0) break
                output.write(buf, 0, read)
                pos += read
            }
            output.flush()
            return pos
        }
        val uri = Uri.parse(uriString)
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val copied = input.copyTo(output)
            output.flush()
            copied
        } ?: 0L
    }

    suspend fun saveBytesEncrypted(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        folderName: String = "Default",
        originDir: String = "Private Vault",
        tagsCsv: String = "",
        width: Int = 0,
        height: Int = 0
    ): Long = withContext(Dispatchers.IO) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "file_${System.currentTimeMillis()}" }
        val ext = safeName.substringAfterLast('.', "vblob")
        val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
        val plainLen = MasterVaultCipher.encryptBytes(bytes, blobFile)
        val vblobUri = VaultBlobUri.toUriString(blobFile.name)

        val mediaType = MediaType.fromMimeType(mimeType)
        val meta = if (mediaType == MediaType.VIDEO || mediaType == MediaType.AUDIO) {
            thumbnailGenerator.extractMetadata(vblobUri)
        } else null

        var finalW = meta?.width ?: width
        var finalH = meta?.height ?: height
        if (mediaType == MediaType.PHOTO && (finalW == 0 || finalH == 0)) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                finalW = bounds.outWidth
                finalH = bounds.outHeight
            }
        }

        mediaDao.insert(
            VaultMediaItem(
                uriString = vblobUri,
                originalPathOrUri = "",
                originalDirectory = originDir,
                fileName = safeName,
                mimeType = mimeType,
                mediaType = mediaType.name,
                fileSizeBytes = plainLen,
                durationMs = meta?.durationMs ?: 0L,
                width = finalW,
                height = finalH,
                dateAdded = System.currentTimeMillis(),
                folderName = folderName,
                tagsCsv = tagsCsv,
                isEncryptedInternal = true
            )
        )
    }

    suspend fun importUriToEncryptedBlob(
        sourceUri: Uri,
        fileName: String,
        mimeType: String,
        sourceSize: Long,
        directoryGuess: String,
        folderName: String = "Default"
    ): VaultMediaItem? = withContext(Dispatchers.IO) {
        val ext = fileName.substringAfterLast('.', "vblob")
        val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
        var writtenPlain = 0L
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                writtenPlain = MasterVaultCipher.encryptStream(input, blobFile, sourceSize.takeIf { it > 0 })
            } ?: return@withContext null

            val verified = if (sourceSize > 0L) writtenPlain == sourceSize else writtenPlain > 0L
            if (!verified) {
                blobFile.delete()
                return@withContext null
            }

            val vblobUri = VaultBlobUri.toUriString(blobFile.name)
            val mediaType = MediaType.fromMimeType(mimeType)
            val meta = if (mediaType == MediaType.VIDEO || mediaType == MediaType.AUDIO) {
                thumbnailGenerator.extractMetadata(vblobUri)
            } else null

            VaultMediaItem(
                uriString = vblobUri,
                originalPathOrUri = sourceUri.toString(),
                originalDirectory = directoryGuess,
                fileName = fileName,
                mimeType = mimeType,
                mediaType = mediaType.name,
                fileSizeBytes = writtenPlain,
                durationMs = meta?.durationMs ?: 0L,
                width = meta?.width ?: 0,
                height = meta?.height ?: 0,
                dateAdded = System.currentTimeMillis(),
                folderName = folderName,
                isEncryptedInternal = true
            )
        } catch (_: Exception) {
            blobFile.delete()
            null
        }
    }

    suspend fun streamBrowserDownloadToVault(
        url: String,
        fileName: String,
        mimeType: String,
        folderName: String,
        encryptInternal: Boolean,
        stripExifIfImage: Boolean,
        safVaultFolderUri: Uri?,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "download_${System.currentTimeMillis()}" }
        val tempFile = File(context.cacheDir, "dl_${System.currentTimeMillis()}.tmp")
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android)")
            }
            val totalLen = conn.contentLengthLong
            if (totalLen > MAX_STREAM_DOWNLOAD_BYTES) {
                throw IllegalStateException("File exceeds 250 MB safety download limit")
            }

            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { out ->
                    val buf = ByteArray(32 * 1024)
                    while (coroutineContext.isActive) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_STREAM_DOWNLOAD_BYTES) {
                            throw IllegalStateException("Download exceeded 250 MB safety limit")
                        }
                        out.write(buf, 0, read)
                        onProgress(downloaded, totalLen)
                    }
                    out.flush()
                }
            }

            if (stripExifIfImage && mimeType.startsWith("image/jpeg", ignoreCase = true)) {
                runCatching { ExifSanitizer.sanitizePhotoFile(tempFile) }
            }

            val mediaType = MediaType.fromMimeType(mimeType)
            if (encryptInternal) {
                val ext = safeName.substringAfterLast('.', "vblob")
                val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
                val plainLen = FileInputStream(tempFile).use { input ->
                    MasterVaultCipher.encryptStream(input, blobFile, tempFile.length())
                }
                val vblobUri = VaultBlobUri.toUriString(blobFile.name)
                val meta = if (mediaType == MediaType.VIDEO || mediaType == MediaType.AUDIO) {
                    thumbnailGenerator.extractMetadata(vblobUri)
                } else null
                mediaDao.insert(
                    VaultMediaItem(
                        uriString = vblobUri,
                        originalPathOrUri = url,
                        originalDirectory = "Private Browser",
                        fileName = safeName,
                        mimeType = mimeType,
                        mediaType = mediaType.name,
                        fileSizeBytes = plainLen,
                        durationMs = meta?.durationMs ?: 0L,
                        width = meta?.width ?: 0,
                        height = meta?.height ?: 0,
                        dateAdded = System.currentTimeMillis(),
                        folderName = folderName,
                        tagsCsv = "browser",
                        isEncryptedInternal = true
                    )
                )
            } else {
                val targetDir = safVaultFolderUri?.let { DocumentFile.fromTreeUri(context, it) }
                val doc = targetDir?.createFile(mimeType, safeName)
                val destUri: Uri = if (doc != null) {
                    context.contentResolver.openOutputStream(doc.uri)?.use { out ->
                        FileInputStream(tempFile).use { it.copyTo(out) }
                    }
                    doc.uri
                } else {
                    val fallbackDir = File(context.filesDir, "private_vault").apply { mkdirs() }
                    val outFile = File(fallbackDir, "${System.currentTimeMillis()}_$safeName")
                    tempFile.copyTo(outFile, overwrite = true)
                    Uri.fromFile(outFile)
                }
                mediaDao.insert(
                    VaultMediaItem(
                        uriString = destUri.toString(),
                        originalPathOrUri = url,
                        originalDirectory = "Private Browser",
                        fileName = safeName,
                        mimeType = mimeType,
                        mediaType = mediaType.name,
                        fileSizeBytes = tempFile.length(),
                        dateAdded = System.currentTimeMillis(),
                        folderName = folderName,
                        tagsCsv = "browser",
                        isEncryptedInternal = false
                    )
                )
            }
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    suspend fun inspectBatchExif(items: List<VaultMediaItem>): BatchExifInspection = withContext(Dispatchers.IO) {
        val photos = items.filter { it.mediaType == MediaType.PHOTO.name }
        var withGps = 0
        var withCamera = 0
        for (photo in photos) {
            val summary = if (VaultBlobUri.isVaultBlob(photo.uriString)) {
                val bytes = openDecryptedByteArray(photo.uriString)
                if (bytes != null) {
                    runCatching {
                        val exif = ExifInterface(ByteArrayInputStream(bytes))
                        val latLong = FloatArray(2)
                        val gps = exif.getLatLong(latLong)
                        val hasCam = !exif.getAttribute(ExifInterface.TAG_MAKE).isNullOrBlank() ||
                            !exif.getAttribute(ExifInterface.TAG_MODEL).isNullOrBlank()
                        gps to hasCam
                    }.getOrDefault(false to false)
                } else (false to false)
            } else {
                val summary = ExifSanitizer.inspectExif(context, Uri.parse(photo.uriString))
                summary.hasGps to (!summary.cameraMakeModel.isNullOrBlank())
            }
            if (summary.first) withGps++
            if (summary.second) withCamera++
        }
        BatchExifInspection(
            totalPhotos = photos.size,
            photosWithGps = withGps,
            photosWithCameraTags = withCamera
        )
    }

    suspend fun batchScrubExif(items: List<VaultMediaItem>): BatchExifScrubResult = withContext(Dispatchers.IO) {
        val photos = items.filter { it.mediaType == MediaType.PHOTO.name }
        var scrubbed = 0
        var failed = 0
        for (photo in photos) {
            val ok = scrubSinglePhotoInPlace(photo)
            if (ok) scrubbed++ else failed++
        }
        BatchExifScrubResult(processed = photos.size, scrubbed = scrubbed, failed = failed)
    }

    private suspend fun scrubSinglePhotoInPlace(photo: VaultMediaItem): Boolean {
        val tempFile = File(context.cacheDir, "scrub_${photo.id}_${System.currentTimeMillis()}.jpg")
        return try {
            val rawBytes = openDecryptedByteArray(photo.uriString) ?: return false
            tempFile.writeBytes(rawBytes)
            val ok = ExifSanitizer.sanitizePhotoFile(tempFile)
            if (!ok) return false
            val cleanedBytes = tempFile.readBytes()

            if (VaultBlobUri.isVaultBlob(photo.uriString)) {
                val blobFile = VaultBlobUri.resolveFile(context, photo.uriString) ?: return false
                val newLen = MasterVaultCipher.encryptBytes(cleanedBytes, blobFile)
                mediaDao.updateStorageLocation(photo.id, photo.uriString, newLen, true)
                true
            } else {
                val uri = Uri.parse(photo.uriString)
                val wrote = runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        out.write(cleanedBytes)
                        out.flush()
                    } != null
                }.getOrDefault(false)
                if (wrote) {
                    mediaDao.update(photo.copy(fileSizeBytes = cleanedBytes.size.toLong()))
                }
                wrote
            }
        } catch (_: Exception) {
            false
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    suspend fun migrateUnencryptedMediaToInternalVault(
        onProgress: (EncryptedMigrationProgress) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val candidates = mediaDao.getUnencryptedActiveMedia()
            .filter { !VaultBlobUri.isVaultBlob(it.uriString) && it.mediaType != MediaType.NOTE.name }
        val total = candidates.size
        var migrated = 0

        for ((idx, item) in candidates.withIndex()) {
            if (!coroutineContext.isActive) break
            onProgress(EncryptedMigrationProgress(idx + 1, total, item.fileName, migrated, false))

            val srcUri = Uri.parse(item.uriString)
            val ext = item.fileName.substringAfterLast('.', "vblob")
            val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
            val ok = try {
                val copied = context.contentResolver.openInputStream(srcUri)?.use { input ->
                    MasterVaultCipher.encryptStream(input, blobFile, item.fileSizeBytes.takeIf { it > 0 })
                } ?: -1L
                val valid = if (item.fileSizeBytes > 0L) copied == item.fileSizeBytes else copied > 0L
                if (!valid) {
                    blobFile.delete()
                    false
                } else {
                    val vblobUri = VaultBlobUri.toUriString(blobFile.name)
                    mediaDao.updateStorageLocation(item.id, vblobUri, copied, true)
                    // Best-effort cleanup of old unencrypted SAF/file copy
                    runCatching {
                        if (srcUri.scheme == "file") {
                            srcUri.path?.let { File(it).delete() }
                        } else {
                            DocumentsContract.deleteDocument(context.contentResolver, srcUri)
                        }
                    }
                    true
                }
            } catch (_: Exception) {
                blobFile.delete()
                false
            }
            if (ok) migrated++
        }

        onProgress(EncryptedMigrationProgress(total, total, "", migrated, true))
        migrated
    }
}
