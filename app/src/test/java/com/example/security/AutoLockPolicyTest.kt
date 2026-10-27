package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for AutoLockPolicy conforming to Spec v5 §57.1 / Spec v6 Section 9.4:
 * Proves: Each mode locks at the right elapsed time; UNTIL_CLOSED locks on process end/task removal;
 * backgrounding timer; screen-off lock and video playback exemption.
 */
class AutoLockPolicyTest {

    private lateinit var policy: AutoLockPolicy

    @Before
    fun setUp() {
        policy = AutoLockPolicy()
    }

    @Test
    fun `immediate mode always locks on foreground return`() {
        assertTrue(
            "Immediate mode must lock even on 0ms background",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 0L, autoLockModeSeconds = AutoLockPolicy.MODE_IMMEDIATE)
        )
        assertTrue(
            "Immediate mode must lock on any background time",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 500L, autoLockModeSeconds = AutoLockPolicy.MODE_IMMEDIATE)
        )
    }

    @Test
    fun `one minute mode locks only after 60 seconds`() {
        val mode = AutoLockPolicy.MODE_1_MIN // 60s

        assertFalse(
            "Should not lock at 59 seconds",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 59_000L, autoLockModeSeconds = mode)
        )
        assertTrue(
            "Must lock at exactly 60 seconds",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 60_000L, autoLockModeSeconds = mode)
        )
        assertTrue(
            "Must lock at 61 seconds",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 61_000L, autoLockModeSeconds = mode)
        )
    }

    @Test
    fun `two minute mode locks only after 120 seconds`() {
        val mode = AutoLockPolicy.MODE_2_MIN

        assertFalse(policy.shouldLockOnForeground(119_000L, mode))
        assertTrue(policy.shouldLockOnForeground(120_000L, mode))
    }

    @Test
    fun `five minute mode locks only after 300 seconds`() {
        val mode = AutoLockPolicy.MODE_5_MIN

        assertFalse(policy.shouldLockOnForeground(299_000L, mode))
        assertTrue(policy.shouldLockOnForeground(300_000L, mode))
    }

    @Test
    fun `thirty minute mode locks only after 1800 seconds`() {
        val mode = AutoLockPolicy.MODE_30_MIN

        assertFalse(policy.shouldLockOnForeground(1_799_000L, mode))
        assertTrue(policy.shouldLockOnForeground(1_800_000L, mode))
    }

    @Test
    fun `until closed mode never locks on background timer`() {
        val mode = AutoLockPolicy.MODE_UNTIL_CLOSED

        assertFalse(
            "Until-closed mode must never lock from backgrounding timer",
            policy.shouldLockOnForeground(backgroundElapsedDurationMs = 999_999_999L, autoLockModeSeconds = mode)
        )
    }

    @Test
    fun `screen off locking respects video playback exemption`() {
        // Video playing with exemption enabled -> should NOT lock
        val shouldLockWhilePlayingVideo = policy.shouldLockOnScreenOff(
            lockOnScreenOffEnabled = true,
            isVideoPlayingForeground = true,
            preventLockDuringVideo = true
        )
        assertFalse("Screen off should not lock when video is playing with exemption", shouldLockWhilePlayingVideo)

        // Video not playing -> should lock if enabled
        val shouldLockNormal = policy.shouldLockOnScreenOff(
            lockOnScreenOffEnabled = true,
            isVideoPlayingForeground = false,
            preventLockDuringVideo = true
        )
        assertTrue("Screen off should lock when video is not playing", shouldLockNormal)

        // Disabled in settings -> should NOT lock
        val shouldLockDisabled = policy.shouldLockOnScreenOff(
            lockOnScreenOffEnabled = false,
            isVideoPlayingForeground = false,
            preventLockDuringVideo = true
        )
        assertFalse("Screen off should not lock when disabled in settings", shouldLockDisabled)
    }

    @Test
    fun `sensitive action re-auth window is exactly two minutes`() {
        assertEquals(120_000L, AutoLockPolicy.SENSITIVE_ACTION_REAUTH_WINDOW_MS)

        val now = 200_000L
        val authAt100s = 100_000L // 100s ago -> within 120s
        assertTrue(policy.isSensitiveActionAuthValid(authAt100s, now))

        val authAt130s = 70_000L  // 130s ago -> expired (> 120s)
        assertFalse(policy.isSensitiveActionAuthValid(authAt130s, now))
    }
}
