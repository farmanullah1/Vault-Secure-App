package com.example.data.health

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import com.example.core.DiagLog
import com.example.data.dao.MediaDao
import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class VaultHealthAuditor(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val repository: VaultRepository
) {
    suspend fun audit(
        activeMedia: List<VaultMediaItem>,
        trashMedia: List<VaultMediaItem>,
        retentionDays: Int,
        dbIntegrityOk: Boolean
    ): VaultHealthReport = withContext(Dispatchers.IO) {
        val allToInspect = activeMedia + trashMedia
        val brokenIds = mutableListOf<Long>()
        val zeroByteIds = mutableListOf<Long>()

        for (item in allToInspect) {
            if (item.mediaType == MediaType.NOTE.name) continue
            val isReadable = isUriReadable(item.uriString)
            if (!isReadable) {
                brokenIds.add(item.id)
            } else if (item.fileSizeBytes <= 0L) {
                zeroByteIds.add(item.id)
            }
        }

        val now = System.currentTimeMillis()
        val cutoff = now - retentionDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
        val staleTrash = trashMedia.count { it.trashTimestamp in 1L until cutoff }

        val hasNoMedia = try {
            repository.checkNoMediaStatus()
        } catch (e: Exception) {
            DiagLog.e("health", "Failed checking .nomedia status", e)
            false
        }

        val thumbDir = File(context.cacheDir, "vault_thumbs")
        val thumbBytes = if (thumbDir.exists()) {
            thumbDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else 0L

        VaultHealthReport(
            scannedCount = allToInspect.size,
            brokenUriIds = brokenIds,
            zeroByteIds = zeroByteIds,
            staleTrashCount = staleTrash,
            missingNoMedia = !hasNoMedia,
            dbIntegrityOk = dbIntegrityOk,
            thumbnailCacheBytes = thumbBytes
        )
    }

    suspend fun repair(report: VaultHealthReport, retentionDays: Int): VaultRepairResult = withContext(Dispatchers.IO) {
        val idsToClean = (report.brokenUriIds + report.zeroByteIds).distinct()
        var removedCount = 0
        if (idsToClean.isNotEmpty()) {
            mediaDao.deleteByIds(idsToClean)
            removedCount = idsToClean.size
        }

        var restoredNoMedia = false
        if (report.missingNoMedia) {
            restoredNoMedia = try {
                repository.ensureNoMediaFile()
            } catch (e: Exception) {
                DiagLog.e("health", "Failed restoring .nomedia", e)
                false
            }
        }

        val purged = try {
            repository.purgeOldTrash(retentionDays)
        } catch (e: Exception) {
            DiagLog.e("health", "Failed purging stale trash", e)
            0
        }

        var clearedThumbBytes = 0L
        val thumbDir = File(context.cacheDir, "vault_thumbs")
        if (thumbDir.exists()) {
            thumbDir.listFiles()?.forEach { file ->
                if (file.isFile && file.length() == 0L) {
                    file.delete()
                }
            }
            clearedThumbBytes = report.thumbnailCacheBytes
        }

        VaultRepairResult(
            removedBrokenEntries = removedCount,
            restoredNoMedia = restoredNoMedia,
            purgedStaleTrash = purged,
            clearedThumbCacheBytes = clearedThumbBytes
        )
    }

    private fun isUriReadable(uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val parsedClip = MediaClipUri.parse(uriString)
        val rawUri = parsedClip.baseUriString
        return try {
            val uri = Uri.parse(rawUri)
            when (uri.scheme) {
                "file" -> {
                    val path = uri.path ?: return false
                    val f = File(path)
                    f.exists() && f.canRead()
                }
                "content" -> {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                }
                else -> File(rawUri).exists()
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun readDeviceStorageStats(): Pair<Long, Long> {
            return try {
                val stat = StatFs(Environment.getDataDirectory().path)
                val free = stat.availableBytes
                val total = stat.totalBytes
                free to total
            } catch (_: Exception) {
                0L to 0L
            }
        }
    }
}
