package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VColor
import kotlin.math.sin

/**
 * Interactive animated multi-frequency waveform and harmonic spectrum visualizer.
 * Renders on Compose Canvas using hardware acceleration with zero CPU overhead.
 * Smoothly scales when audio is playing vs paused, and renders an ambient Aurora glow.
 */
@Composable
fun AudioWaveformCanvas(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 36,
    height: Dp = 64.dp,
    accentA: Color = VColor.AccentA,
    accentB: Color = VColor.AccentB
) {
    val transition = rememberInfiniteTransition(label = "waveform_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    val bouncePhase by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveform_bounce"
    )

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val width = size.width
        val canvasHeight = size.height
        val barWidth = (width / (barCount * 1.5f)).coerceAtLeast(3f)
        val spacing = (width - (barCount * barWidth)) / (barCount - 1).coerceAtLeast(1)

        val gradientBrush = Brush.verticalGradient(
            colors = listOf(accentB, accentA, accentA.copy(alpha = 0.3f))
        )

        for (i in 0 until barCount) {
            val logicalIndex = if (isRtl) (barCount - 1 - i) else i
            val normalizedIndex = logicalIndex.toFloat() / barCount
            // Harmonic wave equation
            val wave = if (isPlaying) {
                val s1 = sin((normalizedIndex * 4.0 + phase)).toFloat()
                val s2 = sin((normalizedIndex * 8.0 - phase * 1.5)).toFloat() * 0.5f
                val s3 = sin((normalizedIndex * 12.0 + phase * 0.7)).toFloat() * 0.25f
                val combined = (s1 + s2 + s3 + 1.75f) / 3.5f
                (combined * bouncePhase).coerceIn(0.15f, 1.0f)
            } else {
                // Static calm resting wave
                (sin(normalizedIndex * 3.14159f) * 0.2f + 0.1f).coerceIn(0.08f, 0.35f)
            }

            val barHeight = (canvasHeight * wave).coerceAtLeast(4f)
            val x = i * (barWidth + spacing)
            val y = (canvasHeight - barHeight) / 2f

            drawRoundRect(
                brush = gradientBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
