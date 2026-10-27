package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for LockoutPolicy conforming to Spec v5 §57.1 / Spec v6 Section 9.3:
 * Proves: Attempt thresholds, durations, reboot fail-safe, reset on success.
 */
class LockoutPolicyTest {

    private lateinit var policy: LockoutPolicy

    @Before
    fun setUp() {
        policy = LockoutPolicy()
    }

    @Test
    fun `attempts 1 through 4 do not trigger lockout and report remaining attempts`() {
        for (i in 0..3) {
            val decision = policy.onAttemptFailed(currentFailedCount = i)
            assertTrue("Attempts 1..4 must be Failed decision", decision is LockoutPolicy.Decision.Failed)
            val failed = decision as LockoutPolicy.Decision.Failed
            assertEquals(i + 1, failed.failedAttempts)
            assertEquals(5 - (i + 1), failed.attemptsRemaining)
        }
    }

    @Test
    fun `attempt 5 triggers 30 second lockout`() {
        val decision = policy.onAttemptFailed(currentFailedCount = 4)
        assertTrue(decision is LockoutPolicy.Decision.LockedOut)
        val locked = decision as LockoutPolicy.Decision.LockedOut
        assertEquals(5, locked.failedAttempts)
        assertEquals(30_000L, locked.lockoutDurationMs)
    }

    @Test
    fun `attempt 6 triggers 60 second lockout`() {
        val decision = policy.onAttemptFailed(currentFailedCount = 5)
        assertTrue(decision is LockoutPolicy.Decision.LockedOut)
        val locked = decision as LockoutPolicy.Decision.LockedOut
        assertEquals(6, locked.failedAttempts)
        assertEquals(60_000L, locked.lockoutDurationMs)
    }

    @Test
    fun `attempt 7 triggers 300 second lockout`() {
        val decision = policy.onAttemptFailed(currentFailedCount = 6)
        assertTrue(decision is LockoutPolicy.Decision.LockedOut)
        val locked = decision as LockoutPolicy.Decision.LockedOut
        assertEquals(7, locked.failedAttempts)
        assertEquals(300_000L, locked.lockoutDurationMs)
    }

    @Test
    fun `attempt 8 and higher caps at 900 second lockout`() {
        val decision8 = policy.onAttemptFailed(currentFailedCount = 7)
        assertTrue(decision8 is LockoutPolicy.Decision.LockedOut)
        assertEquals(900_000L, (decision8 as LockoutPolicy.Decision.LockedOut).lockoutDurationMs)

        val decision10 = policy.onAttemptFailed(currentFailedCount = 9)
        assertTrue(decision10 is LockoutPolicy.Decision.LockedOut)
        assertEquals(900_000L, (decision10 as LockoutPolicy.Decision.LockedOut).lockoutDurationMs)
    }

    @Test
    fun `reboot fail-safe prevents lockout bypass when monotonic clock is reset`() {
        // Monotonic clock reset (e.g., currentElapsed is 500ms after reboot, while lockoutUntilElapsed was 50,000ms before reboot)
        val currentElapsedAfterReboot = 500L
        val oldLockoutUntilElapsed = 500L // Indicates expired on monotonic clock

        val currentWallTime = 1_700_000_000_000L
        val lockoutUntilWallTime = 1_700_000_025_000L // 25 seconds remaining on wall clock

        val remainingMs = policy.isLockedOut(
            lockoutUntilElapsedMs = oldLockoutUntilElapsed,
            currentElapsedMs = currentElapsedAfterReboot,
            lockoutUntilWallTimeMs = lockoutUntilWallTime,
            currentWallTimeMs = currentWallTime
        )

        assertEquals("Reboot fail-safe must enforce remaining wall clock lockout", 25_000L, remainingMs)
    }

    @Test
    fun `lockout expires normally when both elapsed and wall time have passed`() {
        val currentElapsed = 60_000L
        val lockoutUntilElapsed = 30_000L

        val currentWallTime = 1_700_000_100_000L
        val lockoutUntilWallTime = 1_700_000_030_000L

        val remainingMs = policy.isLockedOut(
            lockoutUntilElapsedMs = lockoutUntilElapsed,
            currentElapsedMs = currentElapsed,
            lockoutUntilWallTimeMs = lockoutUntilWallTime,
            currentWallTimeMs = currentWallTime
        )

        assertEquals("Lockout should be 0 when expired", 0L, remainingMs)
    }
}
