package com.example.security

/**
 * LockoutPolicy enforces exponential rate limiting and backoff thresholds for incorrect PIN attempts.
 * Conforms to Master Spec v6 Section 9.3 and Section 9.10.
 *
 * Thresholds:
 * - 1..4 failed attempts: No lockout, reports attempts remaining before lockout (5 - count).
 * - 5 failed attempts: 30 seconds (30,000 ms).
 * - 6 failed attempts: 60 seconds (60,000 ms).
 * - 7 failed attempts: 300 seconds (5 minutes = 300,000 ms).
 * - 8+ failed attempts: 900 seconds (15 minutes cap = 900,000 ms).
 */
class LockoutPolicy {

    sealed class Decision {
        data class Failed(val failedAttempts: Int, val attemptsRemaining: Int) : Decision()
        data class LockedOut(val failedAttempts: Int, val lockoutDurationMs: Long) : Decision()
    }

    companion object {
        const val ATTEMPTS_BEFORE_LOCKOUT = 5
        const val LOCKOUT_5_ATTEMPTS_MS = 30_000L   // 30s
        const val LOCKOUT_6_ATTEMPTS_MS = 60_000L   // 60s
        const val LOCKOUT_7_ATTEMPTS_MS = 300_000L  // 5m
        const val LOCKOUT_8_ATTEMPTS_MS = 900_000L  // 15m (cap)
    }

    /**
     * Calculates the lockout duration in milliseconds for a given total number of failed attempts.
     */
    fun calculateLockoutDurationMs(failedAttempts: Int): Long {
        return when {
            failedAttempts >= 8 -> LOCKOUT_8_ATTEMPTS_MS
            failedAttempts == 7 -> LOCKOUT_7_ATTEMPTS_MS
            failedAttempts == 6 -> LOCKOUT_6_ATTEMPTS_MS
            failedAttempts == 5 -> LOCKOUT_5_ATTEMPTS_MS
            else -> 0L
        }
    }

    /**
     * Registers a failed attempt and computes the resulting decision (Lockout vs Warning).
     */
    fun onAttemptFailed(currentFailedCount: Int): Decision {
        val newCount = currentFailedCount + 1
        val duration = calculateLockoutDurationMs(newCount)
        return if (duration > 0L) {
            Decision.LockedOut(failedAttempts = newCount, lockoutDurationMs = duration)
        } else {
            val remaining = (ATTEMPTS_BEFORE_LOCKOUT - newCount).coerceAtLeast(0)
            Decision.Failed(failedAttempts = newCount, attemptsRemaining = remaining)
        }
    }

    /**
     * Determines whether a lockout is currently active, with reboot fail-safe logic.
     * If a reboot happened (monotonic clock was reset), falls back to persisted wall-clock timestamp.
     * Prevents shortening the lockout if the user moved the device clock back.
     */
    fun isLockedOut(
        lockoutUntilElapsedMs: Long,
        currentElapsedMs: Long,
        lockoutUntilWallTimeMs: Long = 0L,
        currentWallTimeMs: Long = 0L
    ): Long {
        val remainingElapsed = lockoutUntilElapsedMs - currentElapsedMs
        if (remainingElapsed > 0L) {
            return remainingElapsed
        }

        // Reboot protection: if elapsed indicates expired but wall time lockout is still in the future
        if (lockoutUntilWallTimeMs > 0L && currentWallTimeMs > 0L) {
            val remainingWall = lockoutUntilWallTimeMs - currentWallTimeMs
            if (remainingWall > 0L) {
                return remainingWall
            }
        }

        return 0L
    }
}
