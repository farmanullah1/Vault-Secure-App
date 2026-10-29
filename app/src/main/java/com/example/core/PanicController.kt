package com.example.core

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.os.Build

/**
 * PanicController conforming to Master Spec 04 §X-K.
 * Guarantees instantaneous (< 300 ms) transition:
 * 1. Halts all active media playback
 * 2. Locks vault authentication session
 * 3. Resets UI navigation to cover disguise
 * 4. Applies neutral true-black screen & neutral recents masking
 */
class PanicController(
    private val onStopPlayback: () -> Unit,
    private val onLockVault: () -> Unit,
    private val onResetToCover: () -> Unit,
    private val activityProvider: () -> Activity? = { null }
) {

    fun panic() {
        onStopPlayback()
        onLockVault()
        onResetToCover()
        activityProvider()?.let { activity ->
            activity.window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
            if (Build.VERSION.SDK_INT >= 33) {
                activity.setRecentsScreenshotEnabled(false)
            }
        }
    }
}
