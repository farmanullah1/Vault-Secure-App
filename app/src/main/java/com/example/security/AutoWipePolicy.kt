package com.example.security

import java.util.concurrent.TimeUnit

object AutoWipePolicy {

    val THRESHOLD_OPTIONS = listOf(0, 30, 60, 90)

    fun getLabelForThreshold(days: Int): String {
        return when (days) {
            0 -> "Disabled (Never auto-wipe)"
            30 -> "30 Days of inactivity"
            60 -> "60 Days of inactivity"
            90 -> "90 Days of inactivity"
            else -> "$days Days of inactivity"
        }
    }

    fun shouldAutoWipe(
        lastUnlockTimestamp: Long,
        autoWipeDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (autoWipeDays <= 0) return false
        if (lastUnlockTimestamp <= 0L) return false

        val elapsedMs = nowMillis - lastUnlockTimestamp
        val thresholdMs = TimeUnit.DAYS.toMillis(autoWipeDays.toLong())
        return elapsedMs > thresholdMs
    }

    fun getRemainingDays(
        lastUnlockTimestamp: Long,
        autoWipeDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (autoWipeDays <= 0) return -1
        val elapsedMs = nowMillis - lastUnlockTimestamp
        val thresholdMs = TimeUnit.DAYS.toMillis(autoWipeDays.toLong())
        val remainingMs = thresholdMs - elapsedMs
        return if (remainingMs > 0) {
            TimeUnit.MILLISECONDS.toDays(remainingMs).toInt()
        } else {
            0
        }
    }
}
