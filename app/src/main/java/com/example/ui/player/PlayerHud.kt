package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.Motion
import com.example.ui.util.formatDuration
import kotlin.math.abs
import kotlin.math.roundToInt

sealed interface Hud {
    data class Brightness(val f: Float) : Hud
    data class Volume(val f: Float, val isBoosted: Boolean = false) : Hud
    data class Seek(val targetMs: Long, val deltaMs: Long) : Hud
    data class Speed(val s: Float) : Hud
    data class Zoom(val z: Float) : Hud
    data class Text(val t: String) : Hud
}

/**
 * Player HUD view per Code Pack G5. Rendered inside a glass panel with 600ms fadeout.
 */
@Composable
fun PlayerHudView(hud: Hud?) {
    AnimatedVisibility(
        visible = hud != null,
        enter = fadeIn(tween(100)),
        exit = fadeOut(tween(Motion.HUD_FADE_MS))
    ) {
        val h = hud ?: return@AnimatedVisibility
        GlassPanel(radius = 16.dp) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (h) {
                    is Hud.Brightness -> {
                        Icon(Icons.Default.BrightnessMedium, contentDescription = null, tint = Color.White)
                        Text("  ${(h.f * 100).roundToInt()}%", color = Color.White)
                    }
                    is Hud.Volume -> {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White)
                        val text = if (h.isBoosted) {
                            "  Boost ${(h.f * 100).roundToInt()}%"
                        } else {
                            "  ${(h.f * 100).roundToInt()}%"
                        }
                        Text(text, color = Color.White)
                    }
                    is Hud.Seek -> {
                        val sign = if (h.deltaMs >= 0) "+" else "−"
                        Text(
                            "${formatDuration(h.targetMs)}  ($sign${formatDuration(abs(h.deltaMs))})",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    is Hud.Speed -> {
                        Text("${h.s}×", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    is Hud.Zoom -> {
                        Text("Zoom ${(h.z * 100).roundToInt()}%", color = Color.White)
                    }
                    is Hud.Text -> {
                        Text(h.t, color = Color.White)
                    }
                }
            }
        }
    }
}
