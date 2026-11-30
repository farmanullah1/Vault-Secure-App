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
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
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
        val referencedBlobNames = HashSet<String>()

        for (item in allToInspect) {
            if (item.mediaType == MediaType.NOTE.name && !VaultBlobUri.isVaultBlob(item.uriString)) continue
            val parsedClip = MediaClipUri.parse(item.uriString)
            if (VaultBlobUri.isVaultBlob(parsedClip.baseUriString)) {
                VaultBlobUri.resolveFile(context, parsedClip.baseUriString)?.name?.let { referencedBlobNames.add(it) }
            }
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

        val vaultDir = VaultBlobUri.getVaultDir(context)
        val unreferencedFiles = vaultDir.listFiles()
            ?.filter { it.isFile && it.name !in referencedBlobNames }
            .orEmpty()

        VaultHealthReport(
            scannedCount = allToInspect.size,
            brokenUriIds = brokenIds,
            zeroByteIds = zeroByteIds,
            staleTrashCount = staleTrash,
            missingNoMedia = !hasNoMedia,
            dbIntegrityOk = dbIntegrityOk,
            thumbnailCacheBytes = thumbBytes,
            unreferencedBlobNames = unreferencedFiles.map { it.name }.sorted(),
            unreferencedBlobBytes = unreferencedFiles.sumOf { it.length() }
        )
    }

    suspend fun repair(report: VaultHealthReport, retentionDays: Int): VaultRepairResult = withContext(Dispatchers.IO) {
        val candidateIds = (report.brokenUriIds + report.zeroByteIds).distinct()
        val confirmedBrokenIds = mutableListOf<Long>()
        for (id in candidateIds) {
            val item = mediaDao.getMediaById(id) ?: continue
            if (item.mediaType == MediaType.NOTE.name && !VaultBlobUri.isVaultBlob(item.uriString)) continue
            val readable = isUriReadable(item.uriString)
            if (!readable || item.fileSizeBytes <= 0L) {
                confirmedBrokenIds.add(id)
                repository.cleanupItemArtifactsOnly(item)
            }
        }

        var removedCount = 0
        if (confirmedBrokenIds.isNotEmpty()) {
            mediaDao.deleteByIds(confirmedBrokenIds)
            removedCount = confirmedBrokenIds.size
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
        var removedThumbFiles = 0
        val thumbDir = File(context.cacheDir, "vault_thumbs")
        if (thumbDir.exists()) {
            thumbDir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                val size = file.length()
                val shouldRemove = size == 0L || !file.name.endsWith(".vthumb", ignoreCase = true)
                if (shouldRemove && file.delete()) {
                    clearedThumbBytes += size
                    removedThumbFiles++
                }
            }
        }

        VaultRepairResult(
            removedBrokenEntries = removedCount,
            restoredNoMedia = restoredNoMedia,
            purgedStaleTrash = purged,
            clearedThumbCacheBytes = clearedThumbBytes,
            removedThumbFiles = removedThumbFiles
        )
    }

    suspend fun purgeUnreferencedBlobs(blobNames: List<String>): Long = withContext(Dispatchers.IO) {
        val vaultDir = VaultBlobUri.getVaultDir(context)
        var reclaimed = 0L
        for (name in blobNames) {
            val safeName = File(name).name
            if (safeName != name || safeName.isBlank()) continue
            val file = File(vaultDir, safeName)
            if (file.exists() && file.isFile) {
                val len = file.length()
                if (file.delete()) reclaimed += len
            }
        }
        reclaimed
    }

    private fun isUriReadable(uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val parsedClip = MediaClipUri.parse(uriString)
        val rawUri = parsedClip.baseUriString
        return try {
            if (VaultBlobUri.isVaultBlob(rawUri)) {
                val blobFile = VaultBlobUri.resolveFile(context, rawUri) ?: return false
                val header = MasterVaultCipher.readHeader(blobFile) ?: return false
                return if (header.plaintextLength > 0L) {
                    val probe = ByteArray(1)
                    MasterVaultCipher.readSlice(blobFile, 0L, probe, 0, 1) > 0
                } else {
                    true
                }
            }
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
