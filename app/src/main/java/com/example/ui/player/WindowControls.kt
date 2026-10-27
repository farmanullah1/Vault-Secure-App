package com.example.ui.player

import android.app.Activity
import android.media.AudioManager
import kotlin.math.roundToInt

/**
 * Window and system audio controls per Code Pack G5.
 */
class WindowControls(private val activity: Activity) {
    private val am = activity.getSystemService(AudioManager::class.java)
    private val original = activity.window.attributes.screenBrightness
    var brightness = if (original >= 0) original else 0.5f

    fun addBrightness(delta: Float): Float {
        brightness = (brightness + delta).coerceIn(0.02f, 1f)
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = brightness }
        return brightness
    }

    fun restore() {
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = original }
    }

    fun volumeFraction(): Float {
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    fun addVolume(delta: Float): Float {
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val f = (volumeFraction() + delta).coerceIn(0f, 1f)
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, (f * max).roundToInt(), 0) }
        return f
    }
}
