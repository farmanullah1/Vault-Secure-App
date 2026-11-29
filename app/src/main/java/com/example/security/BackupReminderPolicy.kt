package com.example.security

/**
 * Pure policy evaluator for scheduled local offline vault backup reminders.
 */
object BackupReminderPolicy {
    const val INTERVAL_OFF = 0
    const val INTERVAL_WEEKLY = 7
    const val INTERVAL_BIWEEKLY = 14
    const val INTERVAL_MONTHLY = 30

    val SUPPORTED_INTERVALS = listOf(INTERVAL_OFF, INTERVAL_WEEKLY, INTERVAL_BIWEEKLY, INTERVAL_MONTHLY)

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun isBackupOverdue(
        lastBackupTimestampMs: Long,
        intervalDays: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (intervalDays <= 0) return false
        if (lastBackupTimestampMs <= 0L) return true
        val elapsedMs = (nowMs - lastBackupTimestampMs).coerceAtLeast(0L)
        return elapsedMs >= intervalDays.toLong() * DAY_MS
    }

    fun daysSinceLastBackup(
        lastBackupTimestampMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Int? {
        if (lastBackupTimestampMs <= 0L) return null
        val elapsedMs = (nowMs - lastBackupTimestampMs).coerceAtLeast(0L)
        return (elapsedMs / DAY_MS).toInt()
    }

    fun intervalLabel(intervalDays: Int): String = when (intervalDays) {
        INTERVAL_WEEKLY -> "Weekly"
        INTERVAL_BIWEEKLY -> "Biweekly"
        INTERVAL_MONTHLY -> "Monthly"
        else -> "Off"
    }

    fun reminderSummary(
        lastBackupTimestampMs: Long,
        intervalDays: Int,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        if (intervalDays <= 0) return "Reminders disabled"
        val days = daysSinceLastBackup(lastBackupTimestampMs, nowMs)
            ?: return "No encrypted backup recorded yet"
        return when {
            days >= intervalDays -> "Backup overdue ($days days since last export)"
            days == 0 -> "Backed up today"
            days == 1 -> "Backed up 1 day ago"
            else -> "Backed up $days days ago"
        }
    }
}
