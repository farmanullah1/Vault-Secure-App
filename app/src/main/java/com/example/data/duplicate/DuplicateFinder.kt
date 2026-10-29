package com.example.data.duplicate

import android.content.ContentResolver
import android.net.Uri
import com.example.data.dao.MediaDao
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Two-stage Duplicate Finder adhering to Master Spec 04 §X-E and Spec 01 §X-09.
 *
 * Algorithm:
 * 1. Fast SQL filter: Query sizes with COUNT(*) > 1 where fileSizeBytes > 0 and isTrash = 0.
 * 2. Hash filter: Compute SHA-256 over head (1MB) + tail (1MB) + byte count.
 *    Non-cryptographic fast check that avoids reading large multi-gigabyte files in full.
 * 3. Cache: Stores computed partial hash on [VaultMediaItem] for instant future checks.
 */
class DuplicateFinder(
    private val resolver: ContentResolver,
    private val dao: MediaDao
) {

    data class DuplicateGroup(
        val ids: List<Long>,
        val sizeBytes: Long,
        val items: List<VaultMediaItem> = emptyList()
    ) {
        val count: Int get() = ids.size
        val potentialReclaimBytes: Long get() = (count - 1L) * sizeBytes
    }

    suspend fun find(progress: (done: Int, total: Int) -> Unit): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val candidates = dao.getSizeCollisions()
        val groups = ArrayList<DuplicateGroup>()
        var done = 0

        for (size in candidates) {
            ensureActive()
            val items = dao.getBySize(size)
            if (items.size > 1) {
                val byHash = items.groupBy { item ->
                    item.partialHash ?: computePartialHash(item).also { hash ->
                        dao.updatePartialHash(item.id, hash)
                    }
                }

                for ((_, matchingItems) in byHash) {
                    if (matchingItems.size > 1) {
                        // Sort oldest to newest (by dateAdded)
                        val sorted = matchingItems.sortedBy { it.dateAdded }
                        groups.add(
                            DuplicateGroup(
                                ids = sorted.map { it.id },
                                sizeBytes = size,
                                items = sorted
                            )
                        )
                    }
                }
            }
            done++
            progress(done, candidates.size)
        }

        // Sort groups by potential reclaim size descending
        groups.sortedByDescending { it.potentialReclaimBytes }
    }

    /**
     * First 1 MB + last 1 MB + file byte count.
     * Safely reads content URI or file path and digests with SHA-256.
     */
    fun computePartialHash(item: VaultMediaItem): String {
        val md = MessageDigest.getInstance("SHA-256")
        try {
            openStream(item.uriString, item.originalPathOrUri)?.use { input ->
                val buf = ByteArray(1 shl 20) // 1 MB buffer
                val n = input.read(buf)
                if (n > 0) {
                    md.update(buf, 0, n)
                }

                if (item.fileSizeBytes > 2L * buf.size) {
                    // Skip middle portion to reach the tail without loading the entire file into memory
                    var toSkip = item.fileSizeBytes - n - buf.size
                    while (toSkip > 0) {
                        val s = input.skip(toSkip)
                        if (s <= 0) break
                        toSkip -= s
                    }
                    val n2 = input.read(buf)
                    if (n2 > 0) {
                        md.update(buf, 0, n2)
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback: incorporate uriString if stream read fails
            md.update(item.uriString.toByteArray())
        }

        md.update(item.fileSizeBytes.toString().toByteArray())
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun openStream(uriString: String, fallbackPath: String = ""): InputStream? {
        return try {
            when {
                uriString.startsWith("content://") -> {
                    resolver.openInputStream(Uri.parse(uriString))
                }
                uriString.startsWith("file://") -> {
                    val path = Uri.parse(uriString).path ?: uriString.removePrefix("file://")
                    File(path).inputStream()
                }
                uriString.startsWith("/") -> {
                    val file = File(uriString)
                    if (file.exists()) file.inputStream() else null
                }
                fallbackPath.isNotBlank() && File(fallbackPath).exists() -> {
                    File(fallbackPath).inputStream()
                }
                else -> {
                    resolver.openInputStream(Uri.parse(uriString))
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
