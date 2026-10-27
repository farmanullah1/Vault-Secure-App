package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Obsidian Aurora Motion Tokens (Code Pack A3 & Spec v6 §4.5).
 * All Compose animation, no network, no Lottie.
 */
object Motion {
    const val MICRO = 120
    const val STANDARD = 240
    const val EMPHASIZED = 360
    const val SCREEN = 300
    const val POPUP_MS = 3500L           // transient popup duration (Spec v6 §6.3)
    const val POPUP_ACTION_MS = 4000L    // popups with an action
    const val HUD_FADE_MS = 600
    const val CONTROLS_HIDE_MS = 3000L

    fun <T> spring() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    fun <T> standard(reduce: Boolean = false) = if (reduce) tween<T>(80) else tween(STANDARD, easing = FastOutSlowInEasing)
}
