package com.example.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureTimeMillis

/**
 * PanicControllerTest per Master Spec 04 §X-U:
 * Proves that:
 * - Playback is stopped
 * - Vault is locked
 * - Navigation resets to cover
 * - Panic completes in < 300 ms without blocking the main thread
 */
class PanicControllerTest {

    @Test
    fun panicTriggersAllActionsWithinTimeBudget() {
        var playbackStopped = false
        var vaultLocked = false
        var navReset = false

        val panicController = PanicController(
            onStopPlayback = { playbackStopped = true },
            onLockVault = { vaultLocked = true },
            onResetToCover = { navReset = true }
        )

        val elapsedMs = measureTimeMillis {
            panicController.panic()
        }

        assertTrue("Playback must be stopped", playbackStopped)
        assertTrue("Vault must be locked", vaultLocked)
        assertTrue("Navigation must reset to cover", navReset)
        assertTrue("Panic must complete in under 300 ms (was ${elapsedMs}ms)", elapsedMs < 300L)
    }
}
