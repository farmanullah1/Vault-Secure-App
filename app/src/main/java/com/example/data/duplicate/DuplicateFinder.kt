package com.example.data.duplicate

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.example.data.dao.MediaDao
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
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
 *    For vblob:// files, reads decrypted slices strictly in RAM without temp plaintext files.
 * 3. Cache: Stores computed partial hash on [VaultMediaItem] for instant future checks.
 */
class DuplicateFinder(
    private val resolver: ContentResolver,
    private val dao: MediaDao,
    private val appContext: Context? = null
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

        groups.sortedByDescending { it.potentialReclaimBytes }
    }

    /**
     * First 1 MB + last 1 MB + file byte count.
     * Safely hashes decrypted slices for vblob:// blobs or streams content/file URIs.
     */
    fun computePartialHash(item: VaultMediaItem): String {
        val md = MessageDigest.getInstance("SHA-256")
        val sliceSize = 1 shl 20 // 1 MB buffer

        if (VaultBlobUri.isVaultBlob(item.uriString) && appContext != null) {
            val blobFile = VaultBlobUri.resolveFile(appContext, item.uriString)
            val header = blobFile?.let { MasterVaultCipher.readHeader(it) }
            if (blobFile != null && header != null) {
                try {
                    val buf = ByteArray(sliceSize)
                    val headLen = minOf(sliceSize.toLong(), header.plaintextLength).toInt()
                    if (headLen > 0) {
                        val readHead = MasterVaultCipher.readSlice(blobFile, 0L, buf, 0, headLen)
                        if (readHead > 0) md.update(buf, 0, readHead)
                    }
                    if (header.plaintextLength > 2L * sliceSize) {
                        val tailStart = (header.plaintextLength - sliceSize).coerceAtLeast(0L)
                        val readTail = MasterVaultCipher.readSlice(blobFile, tailStart, buf, 0, sliceSize)
                        if (readTail > 0) md.update(buf, 0, readTail)
                    }
                    md.update(header.plaintextLength.toString().toByteArray())
                    return md.digest().joinToString("") { "%02x".format(it) }
                } catch (_: Exception) {
                    md.reset()
                }
            }
            md.update(item.uriString.toByteArray())
            md.update(item.fileSizeBytes.toString().toByteArray())
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        var readAny = false
        try {
            openStream(item.uriString, item.originalPathOrUri)?.use { input ->
                val buf = ByteArray(sliceSize)
                val n = input.read(buf)
                if (n > 0) {
                    md.update(buf, 0, n)
                    readAny = true
                }

                if (item.fileSizeBytes > 2L * buf.size) {
                    var toSkip = item.fileSizeBytes - n.coerceAtLeast(0) - buf.size
                    while (toSkip > 0) {
                        val s = input.skip(toSkip)
                        if (s <= 0) break
                        toSkip -= s
                    }
                    val n2 = input.read(buf)
                    if (n2 > 0) {
                        md.update(buf, 0, n2)
                        readAny = true
                    }
                }
            }
        } catch (_: Exception) {
            readAny = false
        }

        if (!readAny) {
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
