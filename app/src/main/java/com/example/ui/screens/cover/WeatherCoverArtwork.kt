package com.example.ui.screens.cover

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Condition-aware atmospheric sky emblem behind the hero weather icon.
 */
@Composable
internal fun WeatherHeroAtmosphere(
    condition: String,
    sunColor: Color,
    pulseScale: Float,
    modifier: Modifier = Modifier
) {
    val isRainy = condition.contains("Rain", ignoreCase = true) || condition.contains("Shower", ignoreCase = true)
    val isCloudy = condition.contains("Cloud", ignoreCase = true) || condition.contains("Haze", ignoreCase = true) || condition.contains("Mist", ignoreCase = true)
    val rainColor = VColor.AccentB
    val accentRingColor = when {
        isRainy -> rainColor
        isCloudy -> VColor.TextSecondary
        else -> sunColor
    }
    val rainSlantDir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f

    Box(
        modifier = modifier
            .size(124.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            accentRingColor.copy(alpha = 0.28f),
                            rainColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = size.minDimension * 0.44f
            drawCircle(
                color = accentRingColor.copy(alpha = 0.16f),
                radius = outerR,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            if (isRainy) {
                for (i in -2..2) {
                    val startX = center.x + i * 11.dp.toPx()
                    val startY = center.y + outerR * 0.45f
                    drawLine(
                        color = rainColor.copy(alpha = 0.48f),
                        start = Offset(startX, startY),
                        end = Offset(startX + rainSlantDir * 4.dp.toPx(), startY + 12.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            } else if (!isCloudy) {
                for (i in 0 until 8) {
                    val angle = (i * 45f) * (PI / 180.0)
                    val inner = outerR * 0.86f
                    val outer = outerR * 1.02f
                    drawLine(
                        color = sunColor.copy(alpha = 0.35f),
                        start = Offset(
                            x = center.x + (inner * cos(angle)).toFloat(),
                            y = center.y + (inner * sin(angle)).toFloat()
                        ),
                        end = Offset(
                            x = center.x + (outer * cos(angle)).toFloat(),
                            y = center.y + (outer * sin(angle)).toFloat()
                        ),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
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
