package com.example.ui.thumbs

import androidx.compose.runtime.compositionLocalOf

/**
 * ThumbMode determines how thumbnails are rendered throughout the vault.
 * Conforms to Master Spec v6 Section 43.6.
 */
enum class ThumbMode {
    SHOW,
    BLUR,
    HIDE
}

data class ThumbPolicy(
    val globalMode: ThumbMode = ThumbMode.SHOW,
    val photosMode: ThumbMode? = null,
    val videosMode: ThumbMode? = null,
    val audioMode: ThumbMode? = null,
    val filesMode: ThumbMode? = null
) {
    fun modeFor(mediaType: String): ThumbMode {
        val override = when (mediaType) {
            "PHOTO" -> photosMode
            "VIDEO" -> videosMode
            "AUDIO" -> audioMode
            "DOCUMENT", "NOTE", "OTHER" -> filesMode
            else -> null
        }
        return override ?: globalMode
    }
}

val LocalThumbPolicy = compositionLocalOf { ThumbPolicy() }
