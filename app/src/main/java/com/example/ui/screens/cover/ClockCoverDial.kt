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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VColor
import com.example.ui.util.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Precision bedside clock dial ring with 60 minute/second tick marks and an
 * Obsidian Aurora second-sweep arc. Honors [LocalReduceMotion].
 */
@Composable
internal fun ClockPrecisionBezel(
    secondsValue: Int,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val targetSweep = ((secondsValue.coerceIn(0, 59) + 1) / 60f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = if (reduceMotion || secondsValue == 0) 0 else 280),
        label = "clock_second_sweep"
    )
    val trackColor = VColor.OutlineStrong.copy(alpha = 0.25f)
    val tickColor = VColor.TextTertiary.copy(alpha = 0.35f)
    val activeTickColor = VColor.AccentB
    val sweepColor = VColor.AccentSolid

    Box(
        modifier = modifier.heightIn(min = 148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension * 0.48f).coerceAtLeast(12f)
            val strokePx = 2.dp.toPx()

            drawCircle(
                color = trackColor,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )

            // 12 subtle hour-marker ticks along the perimeter
            for (i in 0 until 12) {
                val angleRad = ((i * 30f) - 90f) * (PI / 180.0)
                val innerR = radius - 7.dp.toPx()
                val outerR = radius - 1.5.dp.toPx()
                val isQuarter = i % 3 == 0
                drawLine(
                    color = if (isQuarter) activeTickColor.copy(alpha = 0.55f) else tickColor,
                    start = Offset(
                        x = center.x + (innerR * cos(angleRad)).toFloat(),
                        y = center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (outerR * cos(angleRad)).toFloat(),
                        y = center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isQuarter) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Smooth second-sweep arc + glowing head dot
            drawArc(
                color = sweepColor.copy(alpha = 0.65f),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            val headAngle = (animatedSweep - 90f) * (PI / 180.0)
            val headCenter = Offset(
                x = center.x + (radius * cos(headAngle)).toFloat(),
                y = center.y + (radius * sin(headAngle)).toFloat()
            )
            drawCircle(
                color = activeTickColor,
                radius = 3.5.dp.toPx(),
                center = headCenter
            )
        }
        content()
    }
}
