package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import android.graphics.Paint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Anti-Leak & Anti-Recording Watermark Overlay.
 * Renders a subtle, non-intrusive repeating diagonal pattern over sensitive media viewports
 * to deter external photo capture or unauthorized screen leaks.
 */
@Composable
fun WatermarkOverlay(
    modifier: Modifier = Modifier,
    alpha: Float? = null,
    customTag: String? = null
) {
    val customization = com.example.security.LocalVaultCustomization.current
    val effectiveAlpha = (alpha ?: customization.watermarkOpacity).coerceIn(0.04f, 0.35f)
    val effectiveAngle = customization.watermarkAngleDeg.coerceIn(-45f, 45f)
    val showTimestamp = customization.watermarkShowTimestamp
    val dateText = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
    }
    val watermarkText = remember(customTag, customization.watermarkCustomText, showTimestamp, dateText) {
        val baseTag = (customTag ?: customization.watermarkCustomText).ifBlank { "SECURE VAULT" }
        if (showTimestamp) "$baseTag  |  $dateText" else baseTag
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("anti_leak_watermark_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepX = 280f
            val stepY = 180f
            val width = size.width
            val height = size.height

            val textPaint = Paint().apply {
                color = android.graphics.Color.argb((effectiveAlpha * 255).toInt(), 255, 255, 255)
                textSize = 32f
                isAntiAlias = true
                isFakeBoldText = true
            }

            rotate(degrees = effectiveAngle, pivot = Offset(width / 2f, height / 2f)) {
                var y = -height * 0.5f
                while (y < height * 1.5f) {
                    var x = -width * 0.5f
                    while (x < width * 1.5f) {
                        drawContext.canvas.nativeCanvas.drawText(
                            watermarkText,
                            x,
                            y,
                            textPaint
                        )
                        x += stepX
                    }
                    y += stepY
                }
            }
        }
    }
}
