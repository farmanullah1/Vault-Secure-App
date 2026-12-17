package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.ui.util.LocalReduceMotion

/**
 * Soft Obsidian Aurora shimmer placeholder for async thumbnails and loading cards.
 * Honors [LocalReduceMotion] by falling back to a calm static tonal gradient.
 */
@Composable
fun VaultShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val base = VColor.Surface2
    val peak = VColor.Surface3
    val tint = VColor.AccentB.copy(alpha = 0.08f)

    if (reduceMotion) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(base, peak, base)
                    )
                )
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "vault_shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )

    Canvas(
        modifier = modifier.clip(shape)
    ) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val startX = shift * w
        val endX = startX + w * 0.9f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, peak, tint, peak, base),
                start = Offset(startX, 0f),
                end = Offset(endX, h * 0.65f)
            )
        )
    }
}

/**
 * Subtle layered radial aurora glow used behind hero badges and empty-state artwork.
 */
@Composable
fun VaultAuroraHalo(
    modifier: Modifier = Modifier,
    primaryTint: Color = VColor.AccentSolid,
    secondaryTint: Color = VColor.AccentB,
    pulse: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    val reduceBlur = LocalReduceBlur.current
    val alphaScale = if (reduceBlur) {
        0.55f
    } else if (pulse && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "aurora_halo")
        val animated by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "halo_alpha"
        )
        animated
    } else {
        1f
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.5f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryTint.copy(alpha = (0.24f * alphaScale).coerceIn(0f, 0.38f)),
                    secondaryTint.copy(alpha = (0.12f * alphaScale).coerceIn(0f, 0.22f)),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius
        )
    }
}
