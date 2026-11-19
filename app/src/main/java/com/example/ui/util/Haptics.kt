package com.example.ui.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import java.lang.ref.WeakReference

/**
 * Centralized Haptics controller conforming to Master Spec 04 §X-O.
 * Uses View.performHapticFeedback to respect system settings and avoid requiring VIBRATE permission.
 */
object Haptics {
    enum class Level { OFF, LIGHT, STRONG }

    @Volatile
    var level: Level = Level.LIGHT

    var view: WeakReference<View>? = null

    private fun go(light: Int, strong: Int) {
        if (level == Level.OFF) return
        val target = if (level == Level.STRONG) strong else light
        view?.get()?.performHapticFeedback(target)
    }

    fun tap() = go(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.VIRTUAL_KEY)

    fun tick() = go(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.KEYBOARD_TAP)

    fun select() = go(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.LONG_PRESS)

    fun wrong() {
        if (level == Level.OFF) return
        val v = view?.get() ?: return
        if (Build.VERSION.SDK_INT >= 30) {
            v.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } else {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    fun confirmStrong() {
        if (level == Level.OFF) return
        val v = view?.get() ?: return
        if (Build.VERSION.SDK_INT >= 30) {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    fun heavy() = confirmStrong()
}
