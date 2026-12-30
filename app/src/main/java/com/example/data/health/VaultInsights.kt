package com.example.data.health

import com.example.data.duplicate.DuplicateFinder
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure, zero-migration insight calculators deriving rich visual details from
 * existing Room entities and security state.
 */
data class StorageCategoryShare(
    val key: String,
    val bytes: Long,
    val percent: Int
)

data class StorageInsightsSummary(
    val totalVaultBytes: Long,
    val totalItems: Int,
    val avgItemBytes: Long,
    val largestCategoryKey: String?,
    val vaultShareOfDevicePercent: Int,
    val shares: List<StorageCategoryShare>
)

object StorageInsights {
    fun summarize(
        breakdown: StorageBreakdown,
        totalItems: Int
    ): StorageInsightsSummary {
        val total = breakdown.totalVaultBytes.coerceAtLeast(0L)
        val raw = listOf(
            "photos" to breakdown.photosBytes.coerceAtLeast(0L),
            "videos" to breakdown.videosBytes.coerceAtLeast(0L),
            "audio" to breakdown.audioBytes.coerceAtLeast(0L),
            "docs" to breakdown.docsNotesBytes.coerceAtLeast(0L),
            "trash" to breakdown.trashBytes.coerceAtLeast(0L)
        )
        val shares = raw.map { (key, bytes) ->
            val pct = if (total > 0L) ((bytes.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0
            StorageCategoryShare(key = key, bytes = bytes, percent = pct)
        }
        val largest = raw.filter { it.second > 0L }.maxByOrNull { it.second }?.first
        val avgBytes = if (totalItems > 0) total / totalItems else 0L
        val denom = (total + breakdown.deviceFreeBytes.coerceAtLeast(0L)).coerceAtLeast(1L)
        val devicePct = if (total > 0L) ((total.toDouble() / denom.toDouble()) * 100.0).roundToInt().coerceIn(1, 100) else 0
        return StorageInsightsSummary(
            totalVaultBytes = total,
            totalItems = totalItems.coerceAtLeast(0),
            avgItemBytes = avgBytes,
            largestCategoryKey = largest,
            vaultShareOfDevicePercent = devicePct,
            shares = shares
        )
    }
}

object MediaDetailFormatter {
    fun megapixelsLabel(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) return null
        val mp = (width.toLong() * height.toLong()).toDouble() / 1_000_000.0
        return if (mp >= 0.1) String.format(Locale.US, "%.1f MP", mp) else null
    }

    fun aspectRatioLabel(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) return null
        val d = gcd(width, height).coerceAtLeast(1)
        val w = width / d
        val h = height / d
        return if (w <= 32 && h <= 32) {
            "$w:$h"
        } else {
            val ratio = width.toDouble() / height.toDouble()
            when {
                ratio in 0.96..1.04 -> "1:1"
                ratio in 1.29..1.38 -> "4:3"
                ratio in 1.45..1.55 -> "3:2"
                ratio in 1.72..1.83 -> "16:9"
                ratio in 0.72..0.78 -> "3:4"
                ratio in 0.63..0.70 -> "2:3"
                ratio in 0.54..0.59 -> "9:16"
                ratio in 1.95..2.22 -> "2:1"
                else -> String.format(Locale.US, "%.2f:1", ratio)
            }
        }
    }

    fun orientationKey(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) return null
        return when {
            width > height -> "landscape"
            height > width -> "portrait"
            else -> "square"
        }
    }

    fun shortFingerprint(sha256: String?): String? {
        val clean = sha256?.trim().orEmpty()
        if (clean.length < 12) return null
        return "${clean.take(6)}…${clean.takeLast(6)}"
    }

    fun formatDurationMs(durationMs: Long): String? {
        if (durationMs <= 0L) return null
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun estimateBitrateLabel(fileSizeBytes: Long, durationMs: Long): String? {
        if (fileSizeBytes <= 0L || durationMs < 1000L) return null
        val kbps = ((fileSizeBytes.toDouble() * 8.0) / (durationMs.toDouble() / 1000.0) / 1000.0).roundToInt()
        if (kbps <= 0) return null
        return if (kbps >= 1000) String.format(Locale.US, "%.1f Mbps", kbps / 1000.0) else "$kbps kbps"
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = kotlin.math.abs(a)
        var y = kotlin.math.abs(b)
        while (y != 0) {
            val t = y
            y = x % y
            x = t
        }
        return x
    }
}

object RecentSearchRules {
    const val MAX_RECENTS = 6

    fun record(existing: List<String>, rawQuery: String, isDecoy: Boolean): List<String> {
        if (isDecoy) return existing
        val clean = rawQuery.trim().replace(Regex("\\s+"), " ").take(48)
        if (clean.length < 2) return existing
        return (listOf(clean) + existing.filterNot { it.equals(clean, ignoreCase = true) }).take(MAX_RECENTS)
    }

    fun sanitizeStored(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim().take(48) }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(MAX_RECENTS)
            .toList()
    }
}

object MediaRowBadgeFormatter {
    fun formatBadges(
        fileSizeBytes: Long,
        durationMs: Long,
        tags: List<String>,
        includeDuration: Boolean = true,
        maxTags: Int = 2
    ): List<String> {
        val out = mutableListOf<String>()
        if (includeDuration) {
            MediaDetailFormatter.formatDurationMs(durationMs)?.let(out::add)
        }
        MediaDetailFormatter.estimateBitrateLabel(fileSizeBytes, durationMs)?.let(out::add)
        tags.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(maxTags.coerceAtLeast(0))
            .forEach { out.add("#$it") }
        return out
    }

    fun selectionTotalBytes(items: List<VaultMediaItem>, selectedIds: Set<Long>): Long {
        if (selectedIds.isEmpty()) return 0L
        var sum = 0L
        items.forEach { item ->
            if (item.id in selectedIds) {
                sum += item.fileSizeBytes.coerceAtLeast(0L)
            }
        }
        return sum
    }
}

data class AlbumInsightsSummary(
    val totalItems: Int,
    val totalBytes: Long,
    val photoCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val docNoteCount: Int,
    val encryptedCount: Int,
    val encryptedPercent: Int,
    val oldestTimestampMs: Long?,
    val newestTimestampMs: Long?,
    val linkedCount: Int
)

object AlbumInsights {
    fun summarize(
        items: List<VaultMediaItem>,
        linkedItemIds: Set<Long> = emptySet()
    ): AlbumInsightsSummary {
        if (items.isEmpty()) {
            return AlbumInsightsSummary(
                totalItems = 0,
                totalBytes = 0L,
                photoCount = 0,
                videoCount = 0,
                audioCount = 0,
                docNoteCount = 0,
                encryptedCount = 0,
                encryptedPercent = 0,
                oldestTimestampMs = null,
                newestTimestampMs = null,
                linkedCount = 0
            )
        }
        var totalBytes = 0L
        var photos = 0
        var videos = 0
        var audio = 0
        var docs = 0
        var encrypted = 0
        var linked = 0
        var minTs = Long.MAX_VALUE
        var maxTs = Long.MIN_VALUE

        items.forEach { item ->
            totalBytes += item.fileSizeBytes.coerceAtLeast(0L)
            when (item.mediaType) {
                MediaType.PHOTO.name -> photos++
                MediaType.VIDEO.name -> videos++
                MediaType.AUDIO.name -> audio++
                else -> docs++
            }
            if (item.isEncryptedInternal) encrypted++
            if (item.id in linkedItemIds) linked++
            if (item.dateAdded > 0L) {
                if (item.dateAdded < minTs) minTs = item.dateAdded
                if (item.dateAdded > maxTs) maxTs = item.dateAdded
            }
        }
        val encPct = ((encrypted.toDouble() / items.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        return AlbumInsightsSummary(
            totalItems = items.size,
            totalBytes = totalBytes,
            photoCount = photos,
            videoCount = videos,
            audioCount = audio,
            docNoteCount = docs,
            encryptedCount = encrypted,
            encryptedPercent = encPct,
            oldestTimestampMs = minTs.takeIf { it != Long.MAX_VALUE },
            newestTimestampMs = maxTs.takeIf { it != Long.MIN_VALUE },
            linkedCount = linked
        )
    }
}

enum class PostureStatus { PASS, WARN, INFO }

data class SecurityPostureCheck(
    val id: String,
    val status: PostureStatus
)

data class SecurityPostureReport(
    val scorePercent: Int,
    val checks: List<SecurityPostureCheck>
)

object SecurityPostureCalculator {
    fun evaluate(
        pinLength: Int,
        autoLockSeconds: Int,
        isBackupOverdue: Boolean,
        safeModeActive: Boolean,
        healthIssueCount: Int,
        openErrorCount: Int,
        isDecoy: Boolean
    ): SecurityPostureReport {
        val checks = mutableListOf<SecurityPostureCheck>()
        checks += SecurityPostureCheck(
            id = "pin_strength",
            status = when {
                pinLength >= 6 -> PostureStatus.PASS
                pinLength >= 4 -> PostureStatus.INFO
                else -> PostureStatus.WARN
            }
        )
        checks += SecurityPostureCheck(
            id = "auto_lock",
            status = when {
                autoLockSeconds in 0..60 -> PostureStatus.PASS
                autoLockSeconds in 61..300 -> PostureStatus.INFO
                autoLockSeconds == PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> PostureStatus.INFO
                else -> PostureStatus.WARN
            }
        )
        if (!isDecoy) {
            checks += SecurityPostureCheck(
                id = "backup_freshness",
                status = if (isBackupOverdue) PostureStatus.WARN else PostureStatus.PASS
            )
        }
        checks += SecurityPostureCheck(
            id = "safe_mode",
            status = if (safeModeActive) PostureStatus.WARN else PostureStatus.PASS
        )
        checks += SecurityPostureCheck(
            id = "health_integrity",
            status = if (healthIssueCount == 0) PostureStatus.PASS else PostureStatus.WARN
        )
        if (!isDecoy) {
            checks += SecurityPostureCheck(
                id = "error_log",
                status = if (openErrorCount == 0) PostureStatus.PASS else PostureStatus.INFO
            )
        }

        val totalWeight = checks.size.coerceAtLeast(1)
        val earned = checks.sumOf {
            when (it.status) {
                PostureStatus.PASS -> 100
                PostureStatus.INFO -> 75
                PostureStatus.WARN -> 30
            }
        }
        return SecurityPostureReport(
            scorePercent = (earned / totalWeight).coerceIn(0, 100),
            checks = checks
        )
    }
}

data class DuplicateSavingsSummary(
    val keptBytes: Long,
    val reclaimableBytes: Long,
    val totalDuplicateCopies: Int,
    val savingsPercent: Int
)

object DuplicateInsights {
    fun summarize(groups: List<DuplicateFinder.DuplicateGroup>): DuplicateSavingsSummary {
        if (groups.isEmpty()) {
            return DuplicateSavingsSummary(0L, 0L, 0, 0)
        }
        var kept = 0L
        var reclaim = 0L
        var extraCopies = 0
        groups.forEach { g ->
            val unitSize = g.sizeBytes.coerceAtLeast(0L)
            kept += unitSize
            reclaim += g.potentialReclaimBytes.coerceAtLeast(0L)
            extraCopies += (g.items.size - 1).coerceAtLeast(0)
        }
        val total = (kept + reclaim).coerceAtLeast(1L)
        val pct = if (reclaim > 0L) ((reclaim.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(1, 99) else 0
        return DuplicateSavingsSummary(
            keptBytes = kept,
            reclaimableBytes = reclaim,
            totalDuplicateCopies = extraCopies,
            savingsPercent = pct
        )
    }
}
