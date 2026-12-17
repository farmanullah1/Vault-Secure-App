package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/**
 * Unified bundled typography alias backed by local Google Fonts in Theme.kt.
 */
val Typography: Typography = VaultType

/** Applies tabular numerals (`tnum`) and optional monospace family for jitter-free numeric readouts. */
fun TextStyle.tabular(monoFamily: FontFamily? = null): TextStyle = copy(
    fontFamily = monoFamily ?: fontFamily,
    fontFeatureSettings = "tnum"
)
