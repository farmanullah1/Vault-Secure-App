package com.example.ui.screens.cover

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReduceBlur
import com.example.ui.theme.VColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Condition-aware atmospheric sky emblem behind the hero weather icon with layered
 * halo ring, crisp condition accents (stars/solar rays/clouds/RTL-aware rain streaks).
 */
@Composable
internal fun WeatherHeroAtmosphere(
    condition: String,
    sunColor: Color,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val reduceBlur = LocalReduceBlur.current
    val isRainy = condition.contains("Rain", ignoreCase = true) || condition.contains("Shower", ignoreCase = true)
    val isCloudy = condition.contains("Cloud", ignoreCase = true) || condition.contains("Haze", ignoreCase = true) || condition.contains("Mist", ignoreCase = true)
    val isNight = condition.contains("Night", ignoreCase = true) || condition.contains("Clear", ignoreCase = true)
    val rainColor = VColor.AccentB
    val cloudMistColor = VColor.TextSecondary.copy(alpha = 0.28f)
    val accentRingColor = when {
        isRainy -> rainColor
        isCloudy -> VColor.TextSecondary
        else -> sunColor
    }
    val rainSlantDir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f

    Box(
        modifier = modifier
            .size(132.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            },
        contentAlignment = Alignment.Center
    ) {
        if (!reduceBlur) {
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                accentRingColor.copy(alpha = 0.28f),
                                rainColor.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = size.minDimension * 0.45f
            val innerR = outerR * 0.80f

            // Layered atmospheric rings
            drawCircle(
                color = accentRingColor.copy(alpha = 0.16f),
                radius = outerR,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = accentRingColor.copy(alpha = 0.10f),
                radius = innerR,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )

            when {
                isRainy -> {
                    for (i in -2..2) {
                        val startX = center.x + i * 11.dp.toPx()
                        val startY = center.y + outerR * 0.42f
                        drawLine(
                            color = rainColor.copy(alpha = if (i % 2 == 0) 0.56f else 0.36f),
                            start = Offset(startX, startY),
                            end = Offset(startX + rainSlantDir * 4.dp.toPx(), startY + 13.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                isCloudy -> {
                    // Subtle layered mist / breeze arcs
                    drawArc(
                        color = cloudMistColor,
                        startAngle = 200f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR * 0.94f, center.y - outerR * 0.94f),
                        size = androidx.compose.ui.geometry.Size(outerR * 1.88f, outerR * 1.88f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = rainColor.copy(alpha = 0.24f),
                        startAngle = 25f,
                        sweepAngle = 55f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR * 0.94f, center.y - outerR * 0.94f),
                        size = androidx.compose.ui.geometry.Size(outerR * 1.88f, outerR * 1.88f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                else -> {
                    // Crisp radiant rays + ambient starlight dots for clear skies
                    for (i in 0 until 8) {
                        val angle = (i * 45f) * (PI / 180.0)
                        val startR = outerR * 0.85f
                        val endR = if (i % 2 == 0) outerR * 1.03f else outerR * 0.96f
                        drawLine(
                            color = sunColor.copy(alpha = if (i % 2 == 0) 0.45f else 0.26f),
                            start = Offset(
                                x = center.x + (startR * cos(angle)).toFloat(),
                                y = center.y + (startR * sin(angle)).toFloat()
                            ),
                            end = Offset(
                                x = center.x + (endR * cos(angle)).toFloat(),
                                y = center.y + (endR * sin(angle)).toFloat()
                            ),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    if (isNight) {
                        val starCoords = listOf(
                            Offset(center.x - outerR * 0.72f, center.y - outerR * 0.56f),
                            Offset(center.x + outerR * 0.78f, center.y - outerR * 0.42f),
                            Offset(center.x + outerR * 0.64f, center.y + outerR * 0.52f)
                        )
                        starCoords.forEachIndexed { idx, pt ->
                            drawCircle(
                                color = Color.White.copy(alpha = if (idx == 0) 0.65f else 0.40f),
                                radius = if (idx == 0) 2.2.dp.toPx() else 1.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }
        }

        Icon(
            imageVector = weatherConditionIcon(condition),
            contentDescription = condition,
            tint = sunColor,
            modifier = Modifier.size(68.dp)
        )
    }
}

/**
 * RTL-aware smooth cubic Bezier hourly temperature sparkline with translucent aurora fill
 * and a glowing highlight node at the current hour ("Now").
 */
@Composable
internal fun WeatherHourlySparkline(
    temps: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (temps.size < 2) return
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceBlur = LocalReduceBlur.current

    val minVal = temps.minOrNull() ?: 0
    val maxVal = temps.maxOrNull() ?: 1
    val range = (maxVal - minVal).coerceAtLeast(1)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        val horizontalPad = 8.dp.toPx()
        val verticalPad = 7.dp.toPx()
        val usableW = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
        val usableH = (size.height - verticalPad * 2f).coerceAtLeast(1f)
        val stepX = usableW / (temps.size - 1).toFloat()

        val points = temps.mapIndexed { index, value ->
            val rawX = horizontalPad + stepX * index
            val x = if (isRtl) size.width - rawX else rawX
            val normalized = (value - minVal).toFloat() / range.toFloat()
            val y = verticalPad + (1f - normalized) * usableH
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val ctrlX = (p0.x + p1.x) / 2f
                cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = accentColor.copy(alpha = 0.88f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        val nowPt = points.first()
        if (!reduceBlur) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.45f), Color.Transparent),
                    center = nowPt,
                    radius = 9.dp.toPx()
                ),
                radius = 9.dp.toPx(),
                center = nowPt
            )
        }
        drawCircle(
            color = accentColor,
            radius = 3.2.dp.toPx(),
            center = nowPt
        )
        points.drop(1).forEach { pt ->
            drawCircle(
                color = accentColor.copy(alpha = 0.55f),
                radius = 1.8.dp.toPx(),
                center = pt
            )
        }
    }
}
