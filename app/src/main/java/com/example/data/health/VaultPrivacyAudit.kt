package com.example.data.health

import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.VaultExpiryFormatter

enum class AuditSeverityLevel { GOOD, WARN, INFO }

data class PrivacyAuditReport(
    val scorePercent: Int,
    val scannedPhotosCount: Int,
    val gpsExposedIds: List<Long>,
    val exifExposedIds: List<Long>,
    val unencryptedIds: List<Long>,
    val expiringIds: List<Long>,
    val urgentExpiringIds: List<Long>,
    val lastScannedAtMs: Long,
    val gpsLevel: AuditSeverityLevel,
    val encryptionLevel: AuditSeverityLevel,
    val expiryLevel: AuditSeverityLevel
) {
    val totalActionableIssues: Int
        get() = gpsExposedIds.size + unencryptedIds.size + urgentExpiringIds.size
}

/**
 * Pure calculator producing an actionable Privacy Audit snapshot across
 * GPS/EXIF exposure, internal AES-256 encryption coverage, and timed self-destruct timers.
 */
object VaultPrivacyAuditCalculator {

    fun unencryptedCandidates(allMedia: List<VaultMediaItem>): List<VaultMediaItem> =
        allMedia.filter { item ->
            !item.isTrash &&
                !item.isEncryptedInternal &&
                item.mediaType != MediaType.NOTE.name
        }

    fun evaluate(
        allMedia: List<VaultMediaItem>,
        scannedPhotosCount: Int,
        gpsExposedIds: List<Long>,
        exifExposedIds: List<Long>,
        expiryMap: Map<Long, Long>,
        nowMs: Long
    ): PrivacyAuditReport {
        val activeIds = allMedia.asSequence().filter { !it.isTrash }.map { it.id }.toSet()
        val unencrypted = unencryptedCandidates(allMedia).map { it.id }
        val expiring = expiryMap.keys.filter { it in activeIds }
        val urgent = expiring.filter { id ->
            val ts = expiryMap[id] ?: Long.MAX_VALUE
            VaultExpiryFormatter.isUrgent(ts, nowMs)
        }

        val cleanGps = gpsExposedIds.filter { it in activeIds }.distinct()
        val cleanExif = exifExposedIds.filter { it in activeIds }.distinct()

        val gpsLevel = if (cleanGps.isEmpty()) AuditSeverityLevel.GOOD else AuditSeverityLevel.WARN
        val encLevel = if (unencrypted.isEmpty()) AuditSeverityLevel.GOOD else AuditSeverityLevel.WARN
        val expLevel = when {
            urgent.isNotEmpty() -> AuditSeverityLevel.WARN
            expiring.isNotEmpty() -> AuditSeverityLevel.INFO
            else -> AuditSeverityLevel.GOOD
        }

        var score = 100
        if (cleanGps.isNotEmpty()) score -= (15 + (cleanGps.size * 3).coerceAtMost(25))
        if (cleanExif.size > cleanGps.size) score -= 5
        if (unencrypted.isNotEmpty()) score -= (15 + (unencrypted.size * 2).coerceAtMost(25))
        if (urgent.isNotEmpty()) score -= 5

        return PrivacyAuditReport(
            scorePercent = score.coerceIn(10, 100),
            scannedPhotosCount = scannedPhotosCount,
            gpsExposedIds = cleanGps,
            exifExposedIds = cleanExif,
            unencryptedIds = unencrypted,
            expiringIds = expiring,
            urgentExpiringIds = urgent,
            lastScannedAtMs = nowMs,
            gpsLevel = gpsLevel,
            encryptionLevel = encLevel,
            expiryLevel = expLevel
        )
    }
}
