package com.example.security

import com.example.data.model.PersonalRecordExpirySummary

enum class AuditStatus {
    OK,
    WARN,
    RISK
}

enum class AuditTarget {
    SETTINGS_SECURITY,
    SETTINGS_BACKUP,
    SETTINGS_APPEARANCE,
    PERSONAL_HUB_IDS,
    SECRET_WALLET,
    DIAGNOSTICS
}

data class SecurityAuditCheck(
    val id: String,
    val titleResKey: String,
    val status: AuditStatus,
    val pointsEarned: Int,
    val maxPoints: Int,
    val detail: String,
    val target: AuditTarget
)

data class SecurityAuditReport(
    val scorePercent: Int,
    val checks: List<SecurityAuditCheck>
) {
    val healthyCount: Int get() = checks.count { it.status == AuditStatus.OK }
    val issueCount: Int get() = checks.count { it.status != AuditStatus.OK }
}

/**
 * Pure offline vault safety posture evaluator. Produces a deterministic 0..100 score
 * across authentication, stealth disguise, backup freshness, ID expiry, and wallet hygiene
 * without logging or transmitting any sensitive data.
 */
object SecurityAuditEvaluator {

    data class SnapshotInput(
        val isPinSet: Boolean,
        val isDecoyPinSet: Boolean,
        val isBiometricEnabled: Boolean,
        val isFlagSecureEnabled: Boolean,
        val isSensitiveReauthEnabled: Boolean,
        val isRecoveryVerified: Boolean,
        val lastBackupTimestampMs: Long,
        val backupReminderDays: Int,
        val walletIssueCount: Int,
        val idExpirySummary: PersonalRecordExpirySummary,
        val nowMs: Long = System.currentTimeMillis()
    )

    fun evaluate(input: SnapshotInput): SecurityAuditReport {
        val checks = mutableListOf<SecurityAuditCheck>()

        checks.add(
            if (input.isPinSet) {
                SecurityAuditCheck("pin", "pin", AuditStatus.OK, 20, 20, "Master PIN configured with PBKDF2-SHA256", AuditTarget.SETTINGS_SECURITY)
            } else {
                SecurityAuditCheck("pin", "pin", AuditStatus.RISK, 0, 20, "No master PIN configured", AuditTarget.SETTINGS_SECURITY)
            }
        )

        checks.add(
            if (input.isFlagSecureEnabled) {
                SecurityAuditCheck("screen_privacy", "screen_privacy", AuditStatus.OK, 15, 15, "Screenshots and recents previews blocked", AuditTarget.SETTINGS_SECURITY)
            } else {
                SecurityAuditCheck("screen_privacy", "screen_privacy", AuditStatus.RISK, 0, 15, "Screen capture blocking is turned off", AuditTarget.SETTINGS_SECURITY)
            }
        )

        val backupOverdue = BackupReminderPolicy.isBackupOverdue(
            lastBackupTimestampMs = input.lastBackupTimestampMs,
            intervalDays = input.backupReminderDays,
            nowMs = input.nowMs
        )
        checks.add(
            when {
                input.lastBackupTimestampMs <= 0L -> SecurityAuditCheck(
                    "backup", "backup", AuditStatus.RISK, 0, 20,
                    "No encrypted backup exported yet", AuditTarget.SETTINGS_BACKUP
                )
                backupOverdue -> SecurityAuditCheck(
                    "backup", "backup", AuditStatus.WARN, 8, 20,
                    BackupReminderPolicy.reminderSummary(input.lastBackupTimestampMs, input.backupReminderDays, input.nowMs),
                    AuditTarget.SETTINGS_BACKUP
                )
                else -> SecurityAuditCheck(
                    "backup", "backup", AuditStatus.OK, 20, 20,
                    BackupReminderPolicy.reminderSummary(input.lastBackupTimestampMs, input.backupReminderDays, input.nowMs),
                    AuditTarget.SETTINGS_BACKUP
                )
            }
        )

        checks.add(
            if (input.isDecoyPinSet) {
                SecurityAuditCheck("decoy", "decoy", AuditStatus.OK, 10, 10, "Plausible decoy vault PIN active", AuditTarget.SETTINGS_SECURITY)
            } else {
                SecurityAuditCheck("decoy", "decoy", AuditStatus.WARN, 3, 10, "Optional secondary decoy PIN not configured", AuditTarget.SETTINGS_SECURITY)
            }
        )

        checks.add(
            if (input.isSensitiveReauthEnabled) {
                SecurityAuditCheck("reauth", "reauth", AuditStatus.OK, 10, 10, "Re-verification guards sensitive actions & IDs", AuditTarget.SETTINGS_SECURITY)
            } else {
                SecurityAuditCheck("reauth", "reauth", AuditStatus.WARN, 4, 10, "Enable re-lock for ID cards and exports", AuditTarget.SETTINGS_SECURITY)
            }
        )

        checks.add(
            if (input.isRecoveryVerified) {
                SecurityAuditCheck("disguise", "disguise", AuditStatus.OK, 10, 10, "Unlock gesture and recovery note verified", AuditTarget.SETTINGS_APPEARANCE)
            } else {
                SecurityAuditCheck("disguise", "disguise", AuditStatus.WARN, 4, 10, "Confirm cover unlock trigger in Settings", AuditTarget.SETTINGS_APPEARANCE)
            }
        )

        checks.add(
            if (input.isBiometricEnabled) {
                SecurityAuditCheck("biometric", "biometric", AuditStatus.OK, 5, 5, "Quick Class-3 biometric unlock enabled", AuditTarget.SETTINGS_SECURITY)
            } else {
                SecurityAuditCheck("biometric", "biometric", AuditStatus.WARN, 2, 5, "PIN-only unlock active", AuditTarget.SETTINGS_SECURITY)
            }
        )

        checks.add(
            when {
                input.idExpirySummary.expiredCount > 0 -> SecurityAuditCheck(
                    "ids", "ids", AuditStatus.RISK, 0, 5,
                    "${input.idExpirySummary.expiredCount} expired • ${input.idExpirySummary.expiringSoonCount} expiring soon",
                    AuditTarget.PERSONAL_HUB_IDS
                )
                input.idExpirySummary.expiringSoonCount > 0 -> SecurityAuditCheck(
                    "ids", "ids", AuditStatus.WARN, 2, 5,
                    "${input.idExpirySummary.expiringSoonCount} ID card(s) expiring within 60 days",
                    AuditTarget.PERSONAL_HUB_IDS
                )
                else -> SecurityAuditCheck(
                    "ids", "ids", AuditStatus.OK, 5, 5,
                    "All tracked ID cards are up to date", AuditTarget.PERSONAL_HUB_IDS
                )
            }
        )

        checks.add(
            if (input.walletIssueCount == 0) {
                SecurityAuditCheck("wallet", "wallet", AuditStatus.OK, 5, 5, "No weak or reused wallet passwords detected", AuditTarget.SECRET_WALLET)
            } else {
                SecurityAuditCheck("wallet", "wallet", AuditStatus.WARN, 1, 5, "${input.walletIssueCount} Secret Wallet password(s) flagged", AuditTarget.SECRET_WALLET)
            }
        )

        val earned = checks.sumOf { it.pointsEarned }
        val max = checks.sumOf { it.maxPoints }.coerceAtLeast(1)
        val pct = ((earned * 100.0) / max).toInt().coerceIn(0, 100)
        return SecurityAuditReport(scorePercent = pct, checks = checks)
    }
}
