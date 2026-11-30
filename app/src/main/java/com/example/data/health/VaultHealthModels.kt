package com.example.data.health

import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem

enum class ErrorCategory {
    STORAGE,
    MEDIA,
    SECURITY,
    CAMERA,
    BROWSER,
    BACKUP,
    GENERAL
}

data class VaultBannerError(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val category: ErrorCategory = ErrorCategory.GENERAL,
    val canRetry: Boolean = false,
    val showHealthShortcut: Boolean = false
)

data class VaultHealthReport(
    val scannedCount: Int,
    val brokenUriIds: List<Long>,
    val zeroByteIds: List<Long>,
    val staleTrashCount: Int,
    val missingNoMedia: Boolean,
    val dbIntegrityOk: Boolean,
    val thumbnailCacheBytes: Long,
    val checkedAt: Long = System.currentTimeMillis(),
    val unreferencedBlobNames: List<String> = emptyList(),
    val unreferencedBlobBytes: Long = 0L
) {
    val totalIssues: Int
        get() = brokenUriIds.size + zeroByteIds.size + (if (missingNoMedia) 1 else 0) + (if (!dbIntegrityOk) 1 else 0)

    val isHealthy: Boolean
        get() = totalIssues == 0
}

data class VaultRepairResult(
    val removedBrokenEntries: Int,
    val restoredNoMedia: Boolean,
    val purgedStaleTrash: Int,
    val clearedThumbCacheBytes: Long,
    val removedThumbFiles: Int = 0
)

data class StorageBreakdown(
    val photosBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val docsNotesBytes: Long = 0L,
    val trashBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val deviceTotalBytes: Long = 0L
) {
    val totalVaultBytes: Long
        get() = photosBytes + videosBytes + audioBytes + docsNotesBytes + trashBytes
}

object StorageAnalyzerCalculator {
    fun compute(
        activeMedia: List<VaultMediaItem>,
        trashMedia: List<VaultMediaItem>,
        deviceFreeBytes: Long = 0L,
        deviceTotalBytes: Long = 0L
    ): StorageBreakdown {
        var photos = 0L
        var videos = 0L
        var audio = 0L
        var docsNotes = 0L

        for (item in activeMedia) {
            val size = item.fileSizeBytes.coerceAtLeast(0L)
            when (item.mediaType) {
                MediaType.PHOTO.name -> photos += size
                MediaType.VIDEO.name -> videos += size
                MediaType.AUDIO.name -> audio += size
                else -> docsNotes += size
            }
        }

        val trash = trashMedia.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        return StorageBreakdown(
            photosBytes = photos,
            videosBytes = videos,
            audioBytes = audio,
            docsNotesBytes = docsNotes,
            trashBytes = trash,
            deviceFreeBytes = deviceFreeBytes.coerceAtLeast(0L),
            deviceTotalBytes = deviceTotalBytes.coerceAtLeast(0L)
        )
    }
}
