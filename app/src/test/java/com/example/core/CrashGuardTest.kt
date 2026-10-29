package com.example.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * CrashGuardTest per Master Spec 04 §X-U:
 * Proves that:
 * - 3 crashes within 2 minutes triggers safe mode
 * - 2 crashes does not trigger safe mode
 * - Old crashes outside the 2-minute window expire
 * - Clearing reset the crash counter
 */
@RunWith(RobolectricTestRunner::class)
class CrashGuardTest {

    private lateinit var context: Context
    private lateinit var crashGuard: CrashGuard

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        crashGuard = CrashGuard(context)
        crashGuard.clear()
    }

    @Test
    fun twoCrashesDoNotTriggerSafeMode() {
        val now = 1_000_000L
        crashGuard.record(now - 10_000L)
        crashGuard.record(now - 5_000L)

        assertFalse("2 crashes should not trigger safe mode", crashGuard.shouldEnterSafeMode(now))
    }

    @Test
    fun threeCrashesWithinWindowTriggersSafeMode() {
        val now = 1_000_000L
        crashGuard.record(now - 30_000L)
        crashGuard.record(now - 20_000L)
        crashGuard.record(now - 5_000L)

        assertTrue("3 crashes in 2 min window must trigger safe mode", crashGuard.shouldEnterSafeMode(now))
    }

    @Test
    fun oldCrashesExpireOutsideWindow() {
        val now = 1_000_000L
        // Record 2 crashes older than the 2-minute (120,000 ms) window
        crashGuard.record(now - 150_000L)
        crashGuard.record(now - 140_000L)
        // Record 1 recent crash
        crashGuard.record(now - 10_000L)

        assertFalse("Old crashes outside window must expire and not trigger safe mode", crashGuard.shouldEnterSafeMode(now))
    }

    @Test
    fun clearResetsCrashCounter() {
        val now = 1_000_000L
        crashGuard.record(now - 30_000L)
        crashGuard.record(now - 20_000L)
        crashGuard.record(now - 5_000L)
        assertTrue(crashGuard.shouldEnterSafeMode(now))

        crashGuard.clear()
        assertFalse("Clear must reset safe mode status", crashGuard.shouldEnterSafeMode(now))
    }
}
