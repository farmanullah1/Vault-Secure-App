package com.example.security

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RebootLockoutTest {

    private lateinit var prefs: SharedPreferences
    private var fakeElapsedMs = 500_000L
    private var fakeWallMs = 1_700_000_000_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        prefs = context.getSharedPreferences("reboot_lockout_test_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        fakeElapsedMs = 500_000L
        fakeWallMs = 1_700_000_000_000L
    }

    private fun createDelegate(): PinAuthDelegate {
        return PinAuthDelegate(
            prefs = prefs,
            pinHasher = PinHasher(),
            lockoutPolicy = LockoutPolicy(),
            onDecoyActiveChanged = {},
            onRecordSensitiveAuth = {},
            onRecordIntruder = { _, _ -> },
            elapsedClockMs = { fakeElapsedMs },
            wallClockMs = { fakeWallMs }
        )
    }

    @Test
    fun `reboot preserves lockout remaining wall time without pre-reboot monotonic inflation`() {
        val preReboot = createDelegate()
        assertTrue(preReboot.setPin("2580"))

        repeat(4) {
            assertTrue(preReboot.verifyPin("0000") is PinSecurityManager.VerificationResult.Failed)
        }
        val locked = preReboot.verifyPin("0000")
        assertTrue(locked is PinSecurityManager.VerificationResult.LockedOut)
        assertEquals(30_000L, (locked as PinSecurityManager.VerificationResult.LockedOut).remainingMs)

        // Simulate device reboot 10 seconds later: monotonic clock resets to 2_000ms (was 500_000ms)
        fakeElapsedMs = 2_000L
        fakeWallMs += 10_000L

        val postReboot = createDelegate()
        assertEquals(20_000L, postReboot.getLockoutRemainingMs())
        val attemptAfterReboot = postReboot.verifyPin("2580")
        assertTrue(attemptAfterReboot is PinSecurityManager.VerificationResult.LockedOut)
        assertEquals(20_000L, (attemptAfterReboot as PinSecurityManager.VerificationResult.LockedOut).remainingMs)
    }

    @Test
    fun `wall-clock skew within 5 minutes is tolerated and aggressive backward clock tamper is bounded`() {
        val delegate = createDelegate()
        assertTrue(delegate.setPin("2580"))

        repeat(5) { delegate.verifyPin("0000") }
        assertEquals(30_000L, delegate.getLockoutRemainingMs())

        // Simulate reboot + 2-minute backward NTP skew (within 5-minute tolerance)
        fakeElapsedMs = 1_000L
        fakeWallMs -= 120_000L
        val withinToleranceRemaining = delegate.getLockoutRemainingMs()
        assertEquals(150_000L, withinToleranceRemaining)

        // Simulate reboot + 2-hour backward clock tamper (exceeds 5-minute tolerance)
        fakeWallMs -= 2 * 3_600_000L
        val clampedRemaining = delegate.getLockoutRemainingMs()
        assertEquals(
            LockoutPolicy.LOCKOUT_5_ATTEMPTS_MS + LockoutPolicy.WALL_CLOCK_SKEW_TOLERANCE_MS,
            clampedRemaining
        )
    }

    @Test
    fun `failed attempt counter survives lockout expiry across reboot and escalates on next wrong PIN`() {
        val preReboot = createDelegate()
        assertTrue(preReboot.setPin("2580"))

        repeat(5) { preReboot.verifyPin("0000") }
        assertEquals(5, prefs.getInt(PinSecurityManager.KEY_FAILED_ATTEMPTS, 0))

        // Reboot and wait past 30s lockout expiry
        fakeElapsedMs = 4_000L
        fakeWallMs += 35_000L

        val postReboot = createDelegate()
        assertEquals(0L, postReboot.getLockoutRemainingMs())
        assertEquals(5, prefs.getInt(PinSecurityManager.KEY_FAILED_ATTEMPTS, 0))

        // 6th wrong attempt immediately triggers 60-second lockout
        val sixthAttempt = postReboot.verifyPin("1111")
        assertTrue(sixthAttempt is PinSecurityManager.VerificationResult.LockedOut)
        assertEquals(60_000L, (sixthAttempt as PinSecurityManager.VerificationResult.LockedOut).remainingMs)
    }
}
