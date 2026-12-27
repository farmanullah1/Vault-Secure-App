package com.example.ui.screens.cover

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReduceBlur
import com.example.ui.theme.VColor
import com.example.ui.util.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Precision bedside clock dial ring with subtle obsidian radial depth, 60 fine
 * minute/second tick marks (stronger at hours and quarters), and an Obsidian
 * Aurora second-sweep arc with glowing leading dot. Honors [LocalReduceMotion]
 * and [LocalReduceBlur].
 */
@Composable
internal fun ClockPrecisionBezel(
    secondsValue: Int,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val reduceBlur = LocalReduceBlur.current
    val targetSweep = ((secondsValue.coerceIn(0, 59) + 1) / 60f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = if (reduceMotion || secondsValue == 0) 0 else 280),
        label = "clock_second_sweep"
    )
    val surfaceTop = VColor.Surface2.copy(alpha = 0.65f)
    val surfaceEdge = VColor.Bg.copy(alpha = 0.25f)
    val trackColor = VColor.OutlineStrong.copy(alpha = 0.28f)
    val innerBevelColor = VColor.Outline.copy(alpha = 0.35f)
    val minuteTickColor = VColor.TextTertiary.copy(alpha = 0.22f)
    val hourTickColor = VColor.TextSecondary.copy(alpha = 0.55f)
    val activeTickColor = VColor.AccentB
    val sweepColor = VColor.AccentSolid

    Box(
        modifier = modifier.heightIn(min = 148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension * 0.48f).coerceAtLeast(12f)
            val strokePx = 1.6.dp.toPx()

            // Subtle radial obsidian dial depth fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(surfaceTop, surfaceEdge, Color.Transparent),
                    center = Offset(center.x, center.y - radius * 0.14f),
                    radius = radius * 1.05f
                ),
                radius = radius,
                center = center
            )

            // Outer bezel ring + hairline inner bevel
            drawCircle(
                color = trackColor,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
            drawCircle(
                color = innerBevelColor,
                radius = (radius - 10.dp.toPx()).coerceAtLeast(4f),
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )

            // 60 precision minute/second ticks (quarters > hours > minutes)
            for (i in 0 until 60) {
                val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
                val isQuarter = i % 15 == 0
                val isHour = i % 5 == 0
                val isPast = (i * 6f) <= animatedSweep
                val tickLength = when {
                    isQuarter -> 9.dp.toPx()
                    isHour -> 6.5.dp.toPx()
                    else -> 3.5.dp.toPx()
                }
                val outerR = radius - 2.dp.toPx()
                val innerR = (outerR - tickLength).coerceAtLeast(2f)
                val color = when {
                    isQuarter -> activeTickColor.copy(alpha = if (isPast) 0.92f else 0.52f)
                    isHour -> if (isPast) activeTickColor.copy(alpha = 0.65f) else hourTickColor
                    else -> if (isPast) sweepColor.copy(alpha = 0.48f) else minuteTickColor
                }
                drawLine(
                    color = color,
                    start = Offset(
                        x = center.x + (innerR * cos(angleRad)).toFloat(),
                        y = center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (outerR * cos(angleRad)).toFloat(),
                        y = center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = when {
                        isQuarter -> 2.2.dp.toPx()
                        isHour -> 1.4.dp.toPx()
                        else -> 0.9.dp.toPx()
                    },
                    cap = StrokeCap.Round
                )
            }

            // Smooth second-sweep arc with gradient sheen
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(sweepColor.copy(alpha = 0.25f), sweepColor, activeTickColor),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Glowing halo + crisp leading second dot
            val headAngle = (animatedSweep - 90f) * (PI / 180.0)
            val headCenter = Offset(
                x = center.x + (radius * cos(headAngle)).toFloat(),
                y = center.y + (radius * sin(headAngle)).toFloat()
            )
            if (!reduceBlur) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeTickColor.copy(alpha = 0.55f), Color.Transparent),
                        center = headCenter,
                        radius = 12.dp.toPx()
                    ),
                    radius = 12.dp.toPx(),
                    center = headCenter
                )
            }
            drawCircle(
                color = activeTickColor,
                radius = 3.6.dp.toPx(),
                center = headCenter
            )
        }
        content()
    }
}
