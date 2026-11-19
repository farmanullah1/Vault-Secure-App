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
    alpha: Float = 0.08f,
    customTag: String? = null
) {
    val dateText = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
    }
    val watermarkText = remember(customTag, dateText) {
        val tag = customTag ?: "SECURE VAULT • #8ACC"
        "$tag  |  $dateText"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("anti_leak_watermark_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepX = 260f
            val stepY = 180f
            val width = size.width
            val height = size.height

            val textPaint = Paint().apply {
                color = android.graphics.Color.argb((alpha * 255).toInt(), 255, 255, 255)
                textSize = 32f
                isAntiAlias = true
                isFakeBoldText = true
            }

            rotate(degrees = -25f, pivot = Offset(width / 2f, height / 2f)) {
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
