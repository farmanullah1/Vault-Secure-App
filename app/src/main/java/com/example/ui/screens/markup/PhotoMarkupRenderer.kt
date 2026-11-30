package com.example.ui.screens.markup

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.DiagLog
import kotlin.math.max
import kotlin.math.min

fun photoFilterColorFilter(filter: PhotoFilter, adjustments: PhotoAdjustments = PhotoAdjustments()): ColorFilter? {
    if (filter == PhotoFilter.ORIGINAL && adjustments.isDefault) return null
    val matrixValues = buildCombinedColorMatrixValues(filter, adjustments)
    return ColorFilter.colorMatrix(ColorMatrix(matrixValues))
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

fun DrawScope.drawFreehandStrokes(
    strokes: List<FreehandStroke>,
    activeStrokePoints: List<Pair<Float, Float>>,
    drawMode: MarkupDrawMode,
    penColorArgb: Long,
    strength: Float,
    imgBounds: Rect
) {
    fun drawOne(
        pts: List<Pair<Float, Float>>,
        tool: FreehandTool,
        colorArgb: Long,
        widthNorm: Float,
        strokeStrength: Float
    ) {
        if (pts.size < 2) return
        val path = androidx.compose.ui.graphics.Path()
        val p0 = pts.first()
        path.moveTo(imgBounds.left + p0.first * imgBounds.width, imgBounds.top + p0.second * imgBounds.height)
        for (i in 1 until pts.size) {
            val pt = pts[i]
            path.lineTo(imgBounds.left + pt.first * imgBounds.width, imgBounds.top + pt.second * imgBounds.height)
        }
        val pxWidth = max(4f, widthNorm * min(imgBounds.width, imgBounds.height) * (0.65f + strokeStrength * 0.8f))
        val strokeColor = if (tool == FreehandTool.PEN) {
            Color(colorArgb).copy(alpha = (0.5f + strokeStrength * 0.5f).coerceIn(0.4f, 1f))
        } else {
            Color(0xFF334155).copy(alpha = (0.62f + strokeStrength * 0.30f).coerceAtMost(0.94f))
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = pxWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    strokes.forEach { s -> drawOne(s.points, s.tool, s.colorArgb, s.widthNorm, s.strength) }
    if (activeStrokePoints.size >= 2) {
        val activeTool = if (drawMode == MarkupDrawMode.FREEHAND_MOSAIC) FreehandTool.MOSAIC_BRUSH else FreehandTool.PEN
        drawOne(activeStrokePoints, activeTool, penColorArgb, 0.018f, strength)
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
): Bitmap = renderFinalEditedBitmap(source, redactions, emptyList(), filter, PhotoAdjustments(), ResizePreset.ORIGINAL)

fun renderFinalEditedBitmap(
    source: Bitmap,
    redactions: List<RedactionArea>,
    strokes: List<FreehandStroke> = emptyList(),
    filter: PhotoFilter = PhotoFilter.ORIGINAL,
    adjustments: PhotoAdjustments = PhotoAdjustments(),
    resizePreset: ResizePreset = ResizePreset.ORIGINAL
): Bitmap {
    val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)
    val w = source.width.toFloat()
    val h = source.height.toFloat()

    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (filter != PhotoFilter.ORIGINAL || !adjustments.isDefault) {
        val cm = android.graphics.ColorMatrix(buildCombinedColorMatrixValues(filter, adjustments))
        basePaint.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(source, 0f, 0f, basePaint)

    if (adjustments.sharpness > 0.02f) {
        applySharpenPass(result, adjustments.sharpness)
    }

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
                pixelateRegion(result, canvas, left, top, rectWidth, rectHeight, s, blackoutPaint)
            }
        }
    }

    for (stroke in strokes) {
        if (stroke.points.size < 2) continue
        val strokePx = max(6f, stroke.widthNorm * min(w, h) * (0.65f + stroke.strength * 0.8f))
        if (stroke.tool == FreehandTool.PEN) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb.toInt()
                alpha = ((0.5f + stroke.strength * 0.5f) * 255f).toInt().coerceIn(90, 255)
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path()
            path.moveTo(stroke.points[0].first * w, stroke.points[0].second * h)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].first * w, stroke.points[i].second * h)
            }
            canvas.drawPath(path, paint)
        } else {
            val half = strokePx / 2f
            for ((nx, ny) in stroke.points) {
                val cx = (nx * w)
                val cy = (ny * h)
                val l = (cx - half).coerceIn(0f, w - 1f)
                val t = (cy - half).coerceIn(0f, h - 1f)
                val rw = min(strokePx, w - l).toInt()
                val rh = min(strokePx, h - t).toInt()
                if (rw > 4 && rh > 4) {
                    pixelateRegion(result, canvas, l, t, rw, rh, stroke.strength, blackoutPaint)
                }
            }
        }
    }

    val (targetW, targetH) = computeTargetDimensions(result.width, result.height, resizePreset)
    return if (targetW != result.width || targetH != result.height) {
        val scaled = Bitmap.createScaledBitmap(result, targetW, targetH, true)
        result.recycle()
        scaled
    } else {
        result
    }
}

private fun pixelateRegion(
    bitmap: Bitmap,
    canvas: android.graphics.Canvas,
    left: Float,
    top: Float,
    rectWidth: Int,
    rectHeight: Int,
    strength: Float,
    fallbackPaint: Paint
) {
    try {
        val cropLeft = left.toInt().coerceIn(0, bitmap.width - 1)
        val cropTop = top.toInt().coerceIn(0, bitmap.height - 1)
        val cropW = rectWidth.coerceAtMost(bitmap.width - cropLeft)
        val cropH = rectHeight.coerceAtMost(bitmap.height - cropTop)
        if (cropW > 4 && cropH > 4) {
            val sub = Bitmap.createBitmap(bitmap, cropLeft, cropTop, cropW, cropH)
            val divisor = (22f - strength * 12f).coerceIn(8f, 20f)
            val pixelFactor = max(4, (min(cropW, cropH) / divisor).toInt())
            val smallW = max(1, cropW / pixelFactor)
            val smallH = max(1, cropH / pixelFactor)
            val small = Bitmap.createScaledBitmap(sub, smallW, smallH, false)
            val pixelated = Bitmap.createScaledBitmap(small, cropW, cropH, false)
            canvas.drawBitmap(pixelated, cropLeft.toFloat(), cropTop.toFloat(), null)
            sub.recycle()
            small.recycle()
            pixelated.recycle()
        } else {
            fallbackPaint.alpha = 255
            canvas.drawRect(left, top, left + rectWidth, top + rectHeight, fallbackPaint)
        }
    } catch (e: Exception) {
        DiagLog.w("PhotoMarkup", "Pixelate redaction fallback: ${e.javaClass.simpleName}")
        fallbackPaint.alpha = 255
        canvas.drawRect(left, top, left + rectWidth, top + rectHeight, fallbackPaint)
    }
}

private fun applySharpenPass(bitmap: Bitmap, amount: Float) {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 3 || h < 3 || w * h > 16_000_000) return
    val src = IntArray(w * h)
    val dst = IntArray(w * h)
    bitmap.getPixels(src, 0, w, 0, 0, w, h)
    System.arraycopy(src, 0, dst, 0, src.size)
    val k = amount.coerceIn(0f, 1f) * 0.85f
    val centerW = 1f + 4f * k
    for (y in 1 until h - 1) {
        val row = y * w
        for (x in 1 until w - 1) {
            val idx = row + x
            val c = src[idx]
            val l = src[idx - 1]
            val r = src[idx + 1]
            val u = src[idx - w]
            val d = src[idx + w]
            val nr = ((c shr 16 and 0xFF) * centerW - ((l shr 16 and 0xFF) + (r shr 16 and 0xFF) + (u shr 16 and 0xFF) + (d shr 16 and 0xFF)) * k).toInt().coerceIn(0, 255)
            val ng = ((c shr 8 and 0xFF) * centerW - ((l shr 8 and 0xFF) + (r shr 8 and 0xFF) + (u shr 8 and 0xFF) + (d shr 8 and 0xFF)) * k).toInt().coerceIn(0, 255)
            val nb = ((c and 0xFF) * centerW - ((l and 0xFF) + (r and 0xFF) + (u and 0xFF) + (d and 0xFF)) * k).toInt().coerceIn(0, 255)
            dst[idx] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
        }
    }
    bitmap.setPixels(dst, 0, w, 0, 0, w, h)
}
