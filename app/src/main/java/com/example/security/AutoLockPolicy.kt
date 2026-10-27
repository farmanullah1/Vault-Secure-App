package com.example.security

/**
 * AutoLockPolicy defines auto-lock rules, timeouts, screen-off locking,
 * and sensitive-action re-auth windows.
 * Conforms to Master Spec v6 Section 9.4, 9.10 and Appendix C.3.
 */
class AutoLockPolicy {

    companion object {
        const val MODE_IMMEDIATE = 0
        const val MODE_1_MIN = 60        // Default 60 seconds
        const val MODE_2_MIN = 120
        const val MODE_5_MIN = 300
        const val MODE_30_MIN = 1800
        const val MODE_UNTIL_CLOSED = -1

        /** Sensitive action re-auth window is exactly 2 minutes (120,000 ms) per Spec 9.4 and 9.10 */
        const val SENSITIVE_ACTION_REAUTH_WINDOW_MS = 120_000L
    }

    /**
     * Determines whether the app should lock upon returning to the foreground based on background duration.
     */
    fun shouldLockOnForeground(backgroundElapsedDurationMs: Long, autoLockModeSeconds: Int): Boolean {
        return when (autoLockModeSeconds) {
            MODE_IMMEDIATE -> true
            MODE_UNTIL_CLOSED -> false
            else -> {
                if (autoLockModeSeconds > 0) {
                    backgroundElapsedDurationMs >= (autoLockModeSeconds * 1000L)
                } else {
                    false
                }
            }
        }
    }

    /**
     * Determines whether the app should lock when the screen turns off.
     * Prevents locking if a video is actively playing in foreground and preventLockDuringVideo is enabled.
     */
    fun shouldLockOnScreenOff(
        lockOnScreenOffEnabled: Boolean,
        isVideoPlayingForeground: Boolean = false,
        preventLockDuringVideo: Boolean = true
    ): Boolean {
        if (isVideoPlayingForeground && preventLockDuringVideo) {
            return false
        }
        return lockOnScreenOffEnabled
    }

    /**
     * Checks if the previous authentication is still within the 2-minute sensitive action window.
     */
    fun isSensitiveActionAuthValid(lastAuthElapsedMs: Long, currentElapsedMs: Long): Boolean {
        if (lastAuthElapsedMs <= 0L) return false
        val elapsed = currentElapsedMs - lastAuthElapsedMs
        return elapsed in 0L..SENSITIVE_ACTION_REAUTH_WINDOW_MS
    }
}
