package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import com.example.core.DiagLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

object PdfRedactionEngine {

    fun applyPageRedactionsToBitmap(
        source: Bitmap,
        boxes: List<PdfRedactionBox>,
        strokes: List<PdfInkStroke>
    ): Bitmap {
        val result = Bitmap.createBitmap(
            source.width.coerceAtLeast(1),
            source.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(result)
        canvas.drawBitmap(source, 0f, 0f, null)

        val w = result.width.toFloat()
        val h = result.height.toFloat()

        val blackoutPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }

        for (box in boxes) {
            val l = (min(box.left, box.right) * w).coerceIn(0f, w)
            val r = (max(box.left, box.right) * w).coerceIn(0f, w)
            val t = (min(box.top, box.bottom) * h).coerceIn(0f, h)
            val b = (max(box.top, box.bottom) * h).coerceIn(0f, h)
            val rectW = (r - l).toInt()
            val rectH = (b - t).toInt()
            if (rectW <= 1 || rectH <= 1) continue

            when (box.tool) {
                PdfRedactionTool.BLACKOUT -> {
                    canvas.drawRect(l, t, r, b, blackoutPaint)
                }
                PdfRedactionTool.PIXELATE -> {
                    applyPixelateOrBlur(
                        bitmap = result,
                        canvas = canvas,
                        left = l,
                        top = t,
                        rectW = rectW,
                        rectH = rectH,
                        smoothBlur = false,
                        strength = box.strength,
                        fallbackPaint = blackoutPaint
                    )
                }
                PdfRedactionTool.BLUR -> {
                    applyPixelateOrBlur(
                        bitmap = result,
                        canvas = canvas,
                        left = l,
                        top = t,
                        rectW = rectW,
                        rectH = rectH,
                        smoothBlur = true,
                        strength = box.strength,
                        fallbackPaint = blackoutPaint
                    )
                }
                PdfRedactionTool.INK_PEN -> {
                    canvas.drawRect(l, t, r, b, blackoutPaint)
                }
            }
        }

        for (stroke in strokes) {
            if (stroke.points.size < 2) continue
            val strokePx = max(4f, stroke.widthNorm * min(w, h))
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb.toInt()
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path().apply {
                moveTo(stroke.points[0].first * w, stroke.points[0].second * h)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].first * w, stroke.points[i].second * h)
                }
            }
            canvas.drawPath(path, inkPaint)
        }

        return result
    }

    suspend fun exportRedactedPdfBytes(
        controller: SerializedPdfController,
        pageEdits: Map<Int, PdfPageRedactions>,
        maxEdgePx: Int = 1600
    ): ByteArray = withContext(Dispatchers.IO) {
        val totalPages = controller.pageCount
        check(totalPages > 0) { "PDF has no pages to export" }

        val pdfDocument = PdfDocument()
        try {
            for (pageIndex in 0 until totalPages) {
                val rawBitmap = controller.renderPageForExport(pageIndex, maxEdgePx)
                    ?: throw IllegalStateException("Could not render PDF page ${pageIndex + 1}")
                val edits = pageEdits[pageIndex]
                val finalBitmap = if (edits != null && !edits.isEmpty) {
                    val flattened = applyPageRedactionsToBitmap(rawBitmap, edits.boxes, edits.strokes)
                    if (edits.textStamps.isNotEmpty()) {
                        PdfAnnotationRenderer.drawTextStampsOnCanvas(
                            Canvas(flattened),
                            flattened.width,
                            flattened.height,
                            edits.textStamps
                        )
                    }
                    rawBitmap.recycle()
                    flattened
                } else {
                    rawBitmap
                }
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        finalBitmap.width.coerceAtLeast(100),
                        finalBitmap.height.coerceAtLeast(100),
                        pageIndex + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawBitmap(finalBitmap, 0f, 0f, null)
                    pdfDocument.finishPage(page)
                } finally {
                    if (!finalBitmap.isRecycled) finalBitmap.recycle()
                }
            }
            val baos = ByteArrayOutputStream()
            pdfDocument.writeTo(baos)
            baos.toByteArray()
        } finally {
            runCatching { pdfDocument.close() }
        }
    }

    private fun applyPixelateOrBlur(
        bitmap: Bitmap,
        canvas: Canvas,
        left: Float,
        top: Float,
        rectW: Int,
        rectH: Int,
        smoothBlur: Boolean,
        strength: Float,
        fallbackPaint: Paint
    ) {
        try {
            val cropL = left.toInt().coerceIn(0, bitmap.width - 1)
            val cropT = top.toInt().coerceIn(0, bitmap.height - 1)
            val cropW = rectW.coerceAtMost(bitmap.width - cropL)
            val cropH = rectH.coerceAtMost(bitmap.height - cropT)
            if (cropW <= 4 || cropH <= 4) {
                canvas.drawRect(left, top, left + rectW, top + rectH, fallbackPaint)
                return
            }

            val sub = Bitmap.createBitmap(bitmap, cropL, cropT, cropW, cropH)
            val blockScale = if (smoothBlur) {
                max(8, (min(cropW, cropH) / (10f - strength * 4f).coerceIn(5f, 10f)).toInt())
            } else {
                max(6, (min(cropW, cropH) / (16f - strength * 8f).coerceIn(7f, 15f)).toInt())
            }
            val smallW = max(1, cropW / blockScale)
            val smallH = max(1, cropH / blockScale)

            val small = Bitmap.createScaledBitmap(sub, smallW, smallH, smoothBlur)
            val upscaled = Bitmap.createScaledBitmap(small, cropW, cropH, smoothBlur)

            canvas.drawBitmap(upscaled, cropL.toFloat(), cropT.toFloat(), null)
            if (smoothBlur) {
                val veilPaint = Paint().apply {
                    color = Color.argb(64, 24, 30, 42)
                    style = Paint.Style.FILL
                }
                canvas.drawRect(
                    cropL.toFloat(),
                    cropT.toFloat(),
                    (cropL + cropW).toFloat(),
                    (cropT + cropH).toFloat(),
                    veilPaint
                )
            }
            sub.recycle()
            small.recycle()
            upscaled.recycle()
        } catch (e: Exception) {
            DiagLog.w("PdfRedact", "Region redaction fallback: ${e.javaClass.simpleName}")
            canvas.drawRect(left, top, left + rectW, top + rectH, fallbackPaint)
        }
    }
}
