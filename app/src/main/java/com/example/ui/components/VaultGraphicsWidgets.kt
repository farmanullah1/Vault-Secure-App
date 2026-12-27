package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalReduceBlur
import com.example.ui.theme.VColor
import com.example.ui.theme.tabular
import com.example.ui.util.LocalReduceMotion
import com.example.ui.util.formatFileSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class StorageDonutSegment(
    val label: String,
    val bytes: Long,
    val color: Color
)

/**
 * Animated radial donut ring visualizing vault storage distribution by category.
 * Respects [LocalReduceMotion] and [LocalReduceBlur].
 */
@Composable
fun VaultStorageDonutChart(
    totalBytes: Long,
    segments: List<StorageDonutSegment>,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 100.dp,
    strokeWidth: Dp = 9.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val reduceBlur = LocalReduceBlur.current
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 640,
            easing = FastOutSlowInEasing
        ),
        label = "storage_donut_progress"
    )
    val trackColor = VColor.Surface3.copy(alpha = 0.7f)
    val glowAlpha = if (reduceBlur) 0f else 0.10f
    val glowColor = VColor.AccentB.copy(alpha = glowAlpha)
    val activeSegments = remember(segments) { segments.filter { it.bytes > 0L } }

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.6f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            if (glowAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowColor, Color.Transparent)
                    ),
                    radius = size.minDimension * 0.5f
                )
            }
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (totalBytes > 0L && activeSegments.isNotEmpty()) {
                val gap = if (activeSegments.size > 1) 4.5f else 0f
                val availableSweep = (360f - gap * activeSegments.size).coerceAtLeast(10f)
                var startAngle = -90f
                activeSegments.forEach { seg ->
                    val rawSweep = (seg.bytes.toFloat() / totalBytes.toFloat()) * availableSweep
                    val sweep = (rawSweep * progress).coerceAtLeast(if (rawSweep > 1f) 2f else 0f)
                    if (sweep > 0.5f) {
                        drawArc(
                            color = seg.color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    startAngle += rawSweep + gap
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatFileSize(totalBytes),
                style = MaterialTheme.typography.labelLarge.tabular(LocalMonoFontFamily.current),
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "USED",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = VColor.TextTertiary
            )
        }
    }
}

/**
 * Compact circular health/integrity gauge used on security banners and Diagnostics.
 */
@Composable
fun VaultHealthGaugeRing(
    scoreFraction: Float,
    accentColor: Color,
    centerLabel: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val clamped = scoreFraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(if (reduceMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "health_gauge_sweep"
    )
    val track = VColor.Surface3

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.dp.toPx()
            val inset = strokePx * 0.6f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = animated * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
    }
}

/**
 * Subtle animated 3-bar equalizer emblem for active audio playback in the mini-player.
 * Freezes cleanly when paused or when [LocalReduceMotion] is enabled.
 */
@Composable
fun LiveEqualizerBars(
    isPlaying: Boolean,
    tint: Color = VColor.AccentSolid,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val phase = if (isPlaying && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "mini_eq")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "eq_phase"
        )
        p
    } else {
        0.9f
    }

    Canvas(modifier = modifier.width(18.dp).height(16.dp)) {
        val barWidth = 3.dp.toPx()
        val gap = (size.width - barWidth * 3f) / 2f
        val heights = if (!isPlaying) {
            listOf(0.32f, 0.52f, 0.36f)
        } else {
            listOf(
                0.28f + 0.68f * abs(sin(phase)),
                0.30f + 0.70f * abs(sin(phase + 1.4f)),
                0.26f + 0.66f * abs(sin(phase + 2.7f))
            )
        }
        heights.forEachIndexed { idx, frac ->
            val bh = (size.height * frac).coerceAtLeast(3.dp.toPx())
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = tint,
                topLeft = Offset(x, size.height - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
