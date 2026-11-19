package com.example.ui.thumbs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class MediaMetadataResult(
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
)

/**
 * High-performance thumbnail generator and metadata extractor for hidden (.nomedia) video and audio files.
 * Conforms to Master Spec v6 Section 43.2 and Code Pack J.
 *
 * Root-cause Checklist:
 * 1. Document URI (not tree URI) opened with persisted read permission.
 * 2. Background dispatcher (Dispatchers.IO) execution.
 * 3. Bounded concurrency (Semaphore of 4 concurrent operations to avoid OOM).
 * 4. Stable cache keys based on MD5 hash of URI.
 * 5. Black-frame skip: frame retrieved at 1.0 second (1,000,000 µs).
 */
class ThumbnailGenerator(private val context: Context) {

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(30 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val diskCacheDir = File(context.cacheDir, "vault_thumbs").apply { if (!exists()) mkdirs() }
    private val concurrencyLimit = Semaphore(4)

    suspend fun loadVideoThumbnail(uriString: String, targetSizePx: Int = 256): Bitmap? = withContext(Dispatchers.IO) {
        memoryCache.get(uriString)?.let { return@withContext it }

        val diskFile = getDiskCacheFile(uriString)
        if (diskFile.exists()) {
            try {
                val cached = BitmapFactory.decodeFile(diskFile.absolutePath)
                if (cached != null) {
                    memoryCache.put(uriString, cached)
                    return@withContext cached
                }
            } catch (e: Exception) {
                // corrupted cache file, regenerate
                diskFile.delete()
            }
        }

        concurrencyLimit.withPermit {
            // Check memory cache again after acquiring permit
            memoryCache.get(uriString)?.let { return@withPermit it }

            var retriever: MediaMetadataRetriever? = null
            try {
                val parsed = com.example.data.model.MediaClipUri.parse(uriString)
                val uri = Uri.parse(parsed.baseUriString)
                retriever = MediaMetadataRetriever()
                
                // Use FileDescriptor if available via ContentResolver, else fallback to Context + URI
                val pfd = try {
                    context.contentResolver.openFileDescriptor(uri, "r")
                } catch (e: Exception) { null }

                if (pfd != null) {
                    pfd.use { fd -> retriever.setDataSource(fd.fileDescriptor) }
                } else {
                    retriever.setDataSource(context, uri)
                }

                // Black frame skip: sample at clipStart + 1.0 second (1,000,000 µs)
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
                        FileOutputStream(diskFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        }
                    } catch (_: Exception) {}
                    return@withPermit bitmap
                }
            } catch (e: Exception) {
                // Return null on failure (typed placeholder tile will render)
            } finally {
                try { retriever?.release() } catch (_: Exception) {}
            }
            null
        }
    }

    /**
     * Extracts duration, width, and height for indexed media items.
     */
    suspend fun extractMetadata(uriString: String): MediaMetadataResult = withContext(Dispatchers.IO) {
        var retriever: MediaMetadataRetriever? = null
        try {
            val parsed = com.example.data.model.MediaClipUri.parse(uriString)
            val uri = Uri.parse(parsed.baseUriString)
            retriever = MediaMetadataRetriever()
            val pfd = try {
                context.contentResolver.openFileDescriptor(uri, "r")
            } catch (e: Exception) { null }

            if (pfd != null) {
                pfd.use { fd -> retriever.setDataSource(fd.fileDescriptor) }
            } else {
                retriever.setDataSource(context, uri)
            }

            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)

            val durationMs = durationStr?.toLongOrNull() ?: 0L
            val width = widthStr?.toIntOrNull() ?: 0
            val height = heightStr?.toIntOrNull() ?: 0

            MediaMetadataResult(durationMs, width, height)
        } catch (e: Exception) {
            MediaMetadataResult()
        } finally {
            try { retriever?.release() } catch (_: Exception) {}
        }
    }

    fun clearCache() {
        memoryCache.evictAll()
        diskCacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun getDiskCacheFile(key: String): File {
        val hash = try {
            val md = MessageDigest.getInstance("MD5")
            Base64.encodeToString(md.digest(key.toByteArray()), Base64.URL_SAFE or Base64.NO_WRAP).trim()
        } catch (e: Exception) {
            key.hashCode().toString()
        }
        return File(diskCacheDir, "$hash.jpg")
    }
}
