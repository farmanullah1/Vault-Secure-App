package com.example.ui.thumbs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

data class MediaMetadataResult(
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
)

/**
 * High-performance thumbnail generator and metadata extractor for hidden (.nomedia)
 * and AES-256-GCM encrypted (vblob://) media files with heap-aware LRU memory cache
 * and bounded 100 MB disk LRU eviction.
 */
class ThumbnailGenerator(private val context: Context) {

    companion object {
        const val MAX_DISK_CACHE_BYTES = 100L * 1024L * 1024L
    }

    private val memoryCacheBytes: Int = run {
        val maxHeap = Runtime.getRuntime().maxMemory().coerceAtLeast(32L * 1024 * 1024)
        minOf(30 * 1024 * 1024, (maxHeap / 8L).toInt()).coerceAtLeast(4 * 1024 * 1024)
    }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(memoryCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val diskCacheDir = File(context.cacheDir, "vault_thumbs").apply { if (!exists()) mkdirs() }
    private val concurrencyLimit = Semaphore(4)

    suspend fun loadVideoThumbnail(uriString: String, targetSizePx: Int = 256): Bitmap? = withContext(Dispatchers.IO) {
        memoryCache.get(uriString)?.let { return@withContext it }

        val diskFile = getDiskCacheFile(uriString)
        purgeLegacyPlaintextVariant(diskFile)
        if (diskFile.exists()) {
            try {
                val decrypted = MasterVaultCipher.decryptToBytes(diskFile)
                val cached = if (decrypted.isNotEmpty()) {
                    BitmapFactory.decodeByteArray(decrypted, 0, decrypted.size)
                } else null
                if (cached != null) {
                    diskFile.setLastModified(System.currentTimeMillis())
                    memoryCache.put(uriString, cached)
                    return@withContext cached
                } else {
                    diskFile.delete()
                }
            } catch (_: Exception) {
                diskFile.delete()
            }
        }

        concurrencyLimit.withPermit {
            memoryCache.get(uriString)?.let { return@withPermit it }

            var retriever: MediaMetadataRetriever? = null
            try {
                val parsed = com.example.data.model.MediaClipUri.parse(uriString)
                retriever = MediaMetadataRetriever()
                if (!setRetrieverDataSource(retriever, parsed.baseUriString)) {
                    return@withPermit null
                }

                val baseOffsetUs = (parsed.clipStartMs ?: 0L) * 1000L
                val timeUs = baseOffsetUs + 1_000_000L
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        targetSizePx,
                        targetSizePx
                    ) ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                      ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } else {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }

                if (bitmap != null) {
                    memoryCache.put(uriString, bitmap)
                    try {
                        val baos = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                        MasterVaultCipher.encryptBytes(baos.toByteArray(), diskFile)
                        enforceDiskCacheCap()
                    } catch (_: Exception) {}
                    return@withPermit bitmap
                }
            } catch (_: Exception) {
                // Return null on failure (typed placeholder tile will render)
            } finally {
                try { retriever?.release() } catch (_: Exception) {}
            }
            null
        }
    }

    suspend fun extractMetadata(uriString: String): MediaMetadataResult = withContext(Dispatchers.IO) {
        var retriever: MediaMetadataRetriever? = null
        try {
            val parsed = com.example.data.model.MediaClipUri.parse(uriString)
            retriever = MediaMetadataRetriever()
            if (!setRetrieverDataSource(retriever, parsed.baseUriString)) {
                return@withContext MediaMetadataResult()
            }

            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)

            MediaMetadataResult(
                durationMs = durationStr?.toLongOrNull() ?: 0L,
                width = widthStr?.toIntOrNull() ?: 0,
                height = heightStr?.toIntOrNull() ?: 0
            )
        } catch (_: Exception) {
            MediaMetadataResult()
        } finally {
            try { retriever?.release() } catch (_: Exception) {}
        }
    }

    private fun setRetrieverDataSource(retriever: MediaMetadataRetriever, baseUriString: String): Boolean {
        if (VaultBlobUri.isVaultBlob(baseUriString)) {
            val blobFile = VaultBlobUri.resolveFile(context, baseUriString) ?: return false
            val mds = MasterVaultCipher.createMediaDataSource(blobFile) ?: return false
            retriever.setDataSource(mds)
            return true
        }
        val uri = Uri.parse(baseUriString)
        val pfd = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (_: Exception) { null }
        if (pfd != null) {
            pfd.use { fd -> retriever.setDataSource(fd.fileDescriptor) }
        } else {
            retriever.setDataSource(context, uri)
        }
        return true
    }

    fun enforceDiskCacheCap(maxBytes: Long = MAX_DISK_CACHE_BYTES): Int {
        purgeAllLegacyPlaintextThumbs()
        val files = diskCacheDir.listFiles()?.toList().orEmpty()
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return 0
        var deleted = 0
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= (maxBytes * 8L) / 10L) break
            val size = file.length()
            if (file.delete()) {
                total -= size
                deleted++
            }
        }
        return deleted
    }

    fun purgeAllLegacyPlaintextThumbs(): Int {
        var removed = 0
        diskCacheDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.endsWith(".vthumb", ignoreCase = true)) {
                if (f.delete()) removed++
            }
        }
        return removed
    }

    fun getDiskCacheBytes(): Long = diskCacheDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearMemoryCache() {
        memoryCache.evictAll()
    }

    fun evictThumbnail(uriString: String) {
        if (uriString.isBlank()) return
        memoryCache.remove(uriString)
        val diskFile = getDiskCacheFile(uriString)
        if (diskFile.exists()) diskFile.delete()
        purgeLegacyPlaintextVariant(diskFile)
    }

    fun clearCache() {
        memoryCache.evictAll()
        diskCacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun purgeLegacyPlaintextVariant(vthumbFile: File) {
        val base = vthumbFile.nameWithoutExtension
        val legacy = File(diskCacheDir, "$base.jpg")
        if (legacy.exists()) legacy.delete()
    }

    private fun getDiskCacheFile(key: String): File {
        val hash = try {
            val md = MessageDigest.getInstance("MD5")
            Base64.encodeToString(md.digest(key.toByteArray()), Base64.URL_SAFE or Base64.NO_WRAP).trim()
        } catch (_: Exception) {
            key.hashCode().toString()
        }
        return File(diskCacheDir, "$hash.vthumb")
    }
}
