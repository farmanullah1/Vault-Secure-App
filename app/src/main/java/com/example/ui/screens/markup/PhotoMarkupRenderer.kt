package com.example.ui.screens.markup

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.DiagLog
import kotlin.math.max
import kotlin.math.min

enum class RedactionTool {
    PIXEL_BLUR,
    BLACKOUT,
    TAPE_YELLOW
}

enum class PhotoFilter(val label: String) {
    ORIGINAL("Original"),
    MONO("B&W"),
    SEPIA("Sepia"),
    VIVID("Vivid"),
    COOL("Cool"),
    WARM("Warm")
}

data class RedactionArea(
    val normalizedLeft: Float,
    val normalizedTop: Float,
    val normalizedRight: Float,
    val normalizedBottom: Float,
    val tool: RedactionTool,
    val strength: Float = 1.0f
) {
    fun toScreenRect(bounds: Rect): Rect {
        val left = bounds.left + normalizedLeft * bounds.width
        val top = bounds.top + normalizedTop * bounds.height
        val right = bounds.left + normalizedRight * bounds.width
        val bottom = bounds.top + normalizedBottom * bounds.height
        return Rect(
            min(left, right),
            min(top, bottom),
            max(left, right),
            max(top, bottom)
        )
    }
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

fun photoFilterColorFilter(filter: PhotoFilter): ColorFilter? = when (filter) {
    PhotoFilter.ORIGINAL -> null
    PhotoFilter.MONO -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    PhotoFilter.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    PhotoFilter.VIVID -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.25f, 0f, 0f, 0f, -10f,
                0f, 1.25f, 0f, 0f, -10f,
                0f, 0f, 1.25f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    PhotoFilter.COOL -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.9f, 0f, 0f, 0f, 0f,
                0f, 1.0f, 0f, 0f, 0f,
                0f, 0f, 1.25f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    PhotoFilter.WARM -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.2f, 0f, 0f, 0f, 15f,
                0f, 1.05f, 0f, 0f, 5f,
                0f, 0f, 0.85f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

fun computeAspectPresetCropRect(preset: CropAspectPreset, bmpWidth: Int, bmpHeight: Int): Rect {
    val targetRatio = preset.ratio ?: return Rect(0.08f, 0.08f, 0.92f, 0.92f)
    val bmpAspect = bmpWidth.toFloat() / bmpHeight.toFloat().coerceAtLeast(1f)
    val normRatio = (targetRatio / bmpAspect).coerceAtLeast(0.05f)
    val (nw, nh) = if (normRatio >= 1f) {
        val w = 0.84f
        val h = (w / normRatio).coerceAtMost(0.84f)
        (h * normRatio).coerceAtMost(0.92f) to h
    } else {
        val h = 0.84f
        val w = (h * normRatio).coerceAtMost(0.84f)
        w to (w / normRatio).coerceAtMost(0.92f)
    }
    val left = (1f - nw) / 2f
    val top = (1f - nh) / 2f
    return Rect(left, top, left + nw, top + nh)
}

fun rotateRedactionAreas90Cw(areas: List<RedactionArea>): List<RedactionArea> {
    return areas.map { area ->
        val newL = (1f - area.normalizedBottom).coerceIn(0f, 1f)
        val newT = area.normalizedLeft.coerceIn(0f, 1f)
        val newR = (1f - area.normalizedTop).coerceIn(0f, 1f)
        val newB = area.normalizedRight.coerceIn(0f, 1f)
        area.copy(
            normalizedLeft = min(newL, newR),
            normalizedTop = min(newT, newB),
            normalizedRight = max(newL, newR),
            normalizedBottom = max(newT, newB)
        )
    }
}

fun remapRedactionAreasForCrop(areas: List<RedactionArea>, cropRect: Rect): List<RedactionArea> {
    val normCropW = cropRect.width.coerceAtLeast(0.01f)
    val normCropH = cropRect.height.coerceAtLeast(0.01f)
    return areas.mapNotNull { area ->
        val nl = ((area.normalizedLeft - cropRect.left) / normCropW).coerceIn(0f, 1f)
        val nr = ((area.normalizedRight - cropRect.left) / normCropW).coerceIn(0f, 1f)
        val nt = ((area.normalizedTop - cropRect.top) / normCropH).coerceIn(0f, 1f)
        val nb = ((area.normalizedBottom - cropRect.top) / normCropH).coerceIn(0f, 1f)
        if (nr - nl > 0.01f && nb - nt > 0.01f) {
            area.copy(normalizedLeft = nl, normalizedTop = nt, normalizedRight = nr, normalizedBottom = nb)
        } else {
            null
        }
    }
}

fun DrawScope.drawRedactionOverlays(
    redactions: List<RedactionArea>,
    imgBounds: Rect,
    accentSolidColor: Color
) {
    for (area in redactions) {
        val screenRect = area.toScreenRect(imgBounds)
        val s = area.strength.coerceIn(0.25f, 1.0f)
        when (area.tool) {
            RedactionTool.BLACKOUT -> {
                drawRect(color = Color.Black.copy(alpha = s), topLeft = screenRect.topLeft, size = screenRect.size)
                drawRect(
                    color = Color.White.copy(alpha = 0.4f),
                    topLeft = screenRect.topLeft,
                    size = screenRect.size,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            RedactionTool.PIXEL_BLUR -> {
                drawRect(
                    color = Color(0xFF202630).copy(alpha = (0.55f + s * 0.41f).coerceAtMost(0.96f)),
                    topLeft = screenRect.topLeft,
                    size = screenRect.size
                )
                val step = (8f + s * 10f).dp.toPx()
                var x = screenRect.left
                while (x < screenRect.right) {
                    var y = screenRect.top
                    while (y < screenRect.bottom) {
                        val cellW = min(step, screenRect.right - x)
                        val cellH = min(step, screenRect.bottom - y)
                        drawRect(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = Offset(x, y),
                            size = Size(cellW, cellH),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        y += step
                    }
                    x += step
                }
                drawRect(
                    color = accentSolidColor.copy(alpha = 0.6f),
                    topLeft = screenRect.topLeft,
                    size = screenRect.size,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            RedactionTool.TAPE_YELLOW -> {
                drawRect(
                    color = Color(0xFFFFD54F).copy(alpha = (0.45f + s * 0.50f).coerceAtMost(0.95f)),
                    topLeft = screenRect.topLeft,
                    size = screenRect.size
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.7f),
                    topLeft = screenRect.topLeft,
                    size = screenRect.size,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

fun DrawScope.drawCropAndDragOverlay(
    isCropMode: Boolean,
    cropNormRect: Rect,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    accentSolidColor: Color,
    activeTool: RedactionTool,
    dragStart: Offset?,
    dragCurr: Offset?
) {
    if (isCropMode) {
        val cLeft = drawLeft + cropNormRect.left * drawW
        val cTop = drawTop + cropNormRect.top * drawH
        val cRight = drawLeft + cropNormRect.right * drawW
        val cBottom = drawTop + cropNormRect.bottom * drawH
        val dimColor = Color.Black.copy(alpha = 0.56f)

        drawRect(dimColor, topLeft = Offset(drawLeft, drawTop), size = Size(drawW, (cTop - drawTop).coerceAtLeast(0f)))
        drawRect(dimColor, topLeft = Offset(drawLeft, cBottom), size = Size(drawW, (drawTop + drawH - cBottom).coerceAtLeast(0f)))
        drawRect(dimColor, topLeft = Offset(drawLeft, cTop), size = Size((cLeft - drawLeft).coerceAtLeast(0f), (cBottom - cTop).coerceAtLeast(0f)))
        drawRect(dimColor, topLeft = Offset(cRight, cTop), size = Size((drawLeft + drawW - cRight).coerceAtLeast(0f), (cBottom - cTop).coerceAtLeast(0f)))

        drawRect(
            color = accentSolidColor,
            topLeft = Offset(cLeft, cTop),
            size = Size((cRight - cLeft).coerceAtLeast(1f), (cBottom - cTop).coerceAtLeast(1f)),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }

    if (dragStart != null && dragCurr != null) {
        val liveLeft = min(dragStart.x, dragCurr.x)
        val liveTop = min(dragStart.y, dragCurr.y)
        val liveW = max(1f, (max(dragStart.x, dragCurr.x) - liveLeft))
        val liveH = max(1f, (max(dragStart.y, dragCurr.y) - liveTop))

        drawRect(
            color = if (isCropMode) {
                accentSolidColor.copy(alpha = 0.25f)
            } else {
                when (activeTool) {
                    RedactionTool.BLACKOUT -> Color.Black.copy(alpha = 0.7f)
                    RedactionTool.PIXEL_BLUR -> accentSolidColor.copy(alpha = 0.4f)
                    RedactionTool.TAPE_YELLOW -> Color(0xFFFFD54F).copy(alpha = 0.5f)
                }
            },
            topLeft = Offset(liveLeft, liveTop),
            size = Size(liveW, liveH)
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(liveLeft, liveTop),
            size = Size(liveW, liveH),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

fun renderFinalRedactedBitmap(
    source: Bitmap,
    redactions: List<RedactionArea>,
    filter: PhotoFilter = PhotoFilter.ORIGINAL
): Bitmap {
    val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)
    val w = source.width.toFloat()
    val h = source.height.toFloat()

    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (filter != PhotoFilter.ORIGINAL) {
        val cm = android.graphics.ColorMatrix()
        when (filter) {
            PhotoFilter.MONO -> cm.setSaturation(0f)
            PhotoFilter.SEPIA -> cm.set(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilter.VIVID -> cm.set(
                floatArrayOf(
                    1.25f, 0f, 0f, 0f, -10f,
                    0f, 1.25f, 0f, 0f, -10f,
                    0f, 0f, 1.25f, 0f, -10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilter.COOL -> cm.set(
                floatArrayOf(
                    0.9f, 0f, 0f, 0f, 0f,
                    0f, 1.0f, 0f, 0f, 0f,
                    0f, 0f, 1.25f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilter.WARM -> cm.set(
                floatArrayOf(
                    1.2f, 0f, 0f, 0f, 15f,
                    0f, 1.05f, 0f, 0f, 5f,
                    0f, 0f, 0.85f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilter.ORIGINAL -> {}
        }
        basePaint.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(source, 0f, 0f, basePaint)

    val blackoutPaint = Paint().apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }
    val tapePaint = Paint().apply {
        color = android.graphics.Color.argb(240, 255, 213, 79)
        style = Paint.Style.FILL
    }
    val tapeBorder = Paint().apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = max(2f, w * 0.003f)
    }

    for (area in redactions) {
        val left = (area.normalizedLeft * w).coerceIn(0f, w)
        val right = (area.normalizedRight * w).coerceIn(0f, w)
        val top = (area.normalizedTop * h).coerceIn(0f, h)
        val bottom = (area.normalizedBottom * h).coerceIn(0f, h)
        val rectWidth = (right - left).toInt()
        val rectHeight = (bottom - top).toInt()
        if (rectWidth <= 0 || rectHeight <= 0) continue
        val s = area.strength.coerceIn(0.25f, 1.0f)

        when (area.tool) {
            RedactionTool.BLACKOUT -> {
                blackoutPaint.alpha = (s * 255f).toInt().coerceIn(70, 255)
                canvas.drawRect(left, top, right, bottom, blackoutPaint)
            }
            RedactionTool.TAPE_YELLOW -> {
                tapePaint.alpha = ((0.45f + s * 0.50f) * 255f).toInt().coerceIn(115, 245)
                canvas.drawRect(left, top, right, bottom, tapePaint)
                canvas.drawRect(left, top, right, bottom, tapeBorder)
            }
            RedactionTool.PIXEL_BLUR -> {
                try {
                    val cropLeft = left.toInt().coerceIn(0, result.width - 1)
                    val cropTop = top.toInt().coerceIn(0, result.height - 1)
                    val cropW = rectWidth.coerceAtMost(result.width - cropLeft)
                    val cropH = rectHeight.coerceAtMost(result.height - cropTop)
                    if (cropW > 4 && cropH > 4) {
                        val sub = Bitmap.createBitmap(result, cropLeft, cropTop, cropW, cropH)
                        val divisor = (22f - s * 12f).coerceIn(8f, 20f)
                        val pixelFactor = max(4, (cropW / divisor).toInt())
                        val smallW = max(1, cropW / pixelFactor)
                        val smallH = max(1, cropH / pixelFactor)
                        val small = Bitmap.createScaledBitmap(sub, smallW, smallH, false)
                        val pixelated = Bitmap.createScaledBitmap(small, cropW, cropH, false)
                        canvas.drawBitmap(pixelated, cropLeft.toFloat(), cropTop.toFloat(), null)
                        sub.recycle()
                        small.recycle()
                        pixelated.recycle()
                    } else {
                        blackoutPaint.alpha = 255
                        canvas.drawRect(left, top, right, bottom, blackoutPaint)
                    }
                } catch (e: Exception) {
                    DiagLog.w("PhotoMarkup", "Pixelate redaction fallback: ${e.javaClass.simpleName}")
                    blackoutPaint.alpha = 255
                    canvas.drawRect(left, top, right, bottom, blackoutPaint)
                }
            }
        }
    }
    return result
}
