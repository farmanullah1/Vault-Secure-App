package com.example.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class GridPdfPreset(
    val cols: Int,
    val rows: Int,
    val label: String
) {
    GRID_1X1(1, 1, "1×1"),
    GRID_2X2(2, 2, "2×2"),
    GRID_2X3(2, 3, "2×3"),
    GRID_3X3(3, 3, "3×3");

    val cellsPerPage: Int get() = cols * rows
}

data class GridCellRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
}

/**
 * Pure layout math and native offline Canvas/PdfDocument renderers for
 * Batch Watermark stamping and Multi-Photo Contact Sheet PDF creation.
 */
object BatchStudioEngine {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    fun pageCount(itemCount: Int, preset: GridPdfPreset): Int {
        if (itemCount <= 0) return 0
        return ceil(itemCount.toDouble() / preset.cellsPerPage.toDouble()).toInt().coerceAtLeast(1)
    }

    fun computeGridCells(
        pageWidth: Float,
        pageHeight: Float,
        preset: GridPdfPreset,
        margin: Float = 28f,
        footerHeight: Float = 24f,
        gap: Float = 12f
    ): List<GridCellRect> {
        val usableW = (pageWidth - margin * 2f - gap * (preset.cols - 1)).coerceAtLeast(10f)
        val usableH = (pageHeight - margin * 2f - footerHeight - gap * (preset.rows - 1)).coerceAtLeast(10f)
        val cellW = usableW / preset.cols
        val cellH = usableH / preset.rows
        val cells = ArrayList<GridCellRect>(preset.cellsPerPage)
        for (r in 0 until preset.rows) {
            for (c in 0 until preset.cols) {
                val left = margin + c * (cellW + gap)
                val top = margin + r * (cellH + gap)
                cells.add(GridCellRect(left, top, left + cellW, top + cellH))
            }
        }
        return cells
    }

    fun computeFitRect(srcW: Int, srcH: Int, destLeft: Float, destTop: Float, destW: Float, destH: Float): RectF {
        if (srcW <= 0 || srcH <= 0 || destW <= 0f || destH <= 0f) {
            return RectF(destLeft, destTop, destLeft + destW, destTop + destH)
        }
        val scale = min(destW / srcW.toFloat(), destH / srcH.toFloat())
        val drawW = srcW * scale
        val drawH = srcH * scale
        val x = destLeft + (destW - drawW) / 2f
        val y = destTop + (destH - drawH) / 2f
        return RectF(x, y, x + drawW, y + drawH)
    }

    fun applyWatermarkToBitmap(
        source: Bitmap,
        watermarkText: String,
        timestampText: String?,
        opacity: Float,
        angleDeg: Float
    ): Bitmap {
        val out = Bitmap.createBitmap(
            source.width.coerceAtLeast(1),
            source.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        canvas.drawBitmap(source, 0f, 0f, null)

        val baseText = watermarkText.trim().ifBlank { "SIM SERVICE" }
        val combined = if (!timestampText.isNullOrBlank()) "$baseText • $timestampText" else baseText
        val alphaInt = (opacity.coerceIn(0.05f, 0.70f) * 255f).toInt()
        val textSize = max(18f, min(out.width, out.height) * 0.048f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alphaInt, 255, 255, 255)
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(textSize * 0.14f, 1f, 1f, Color.argb((alphaInt * 0.7f).toInt(), 0, 0, 0))
        }

        val stepX = max(paint.measureText(combined) * 1.45f, out.width * 0.42f)
        val stepY = max(textSize * 4.5f, out.height * 0.22f)

        canvas.save()
        canvas.rotate(angleDeg.coerceIn(-60f, 60f), out.width / 2f, out.height / 2f)
        var y = -out.height.toFloat() * 0.5f
        while (y < out.height * 1.6f) {
            var x = -out.width.toFloat() * 0.5f
            while (x < out.width * 1.6f) {
                canvas.drawText(combined, x, y, paint)
                x += stepX
            }
            y += stepY
        }
        canvas.restore()
        return out
    }

    fun renderPhotoGridPdf(
        pagesInput: List<Pair<Bitmap, String>>,
        preset: GridPdfPreset,
        showCaptions: Boolean,
        footerText: String?
    ): ByteArray {
        val pdf = PdfDocument()
        try {
            val captionHeight = if (showCaptions) 18f else 0f
            val footerHeight = if (!footerText.isNullOrBlank()) 24f else 0f
            val cells = computeGridCells(
                pageWidth = A4_WIDTH_PT.toFloat(),
                pageHeight = A4_HEIGHT_PT.toFloat(),
                preset = preset,
                footerHeight = footerHeight
            )
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(40, 48, 64)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
                color = Color.rgb(210, 218, 230)
            }
            val bgPaint = Paint().apply {
                color = Color.WHITE
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
            }

            val totalPages = pageCount(pagesInput.size, preset)
            for (pageIndex in 0 until totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawRect(0f, 0f, A4_WIDTH_PT.toFloat(), A4_HEIGHT_PT.toFloat(), bgPaint)

                val startIdx = pageIndex * preset.cellsPerPage
                val slice = pagesInput.subList(startIdx, min(startIdx + preset.cellsPerPage, pagesInput.size))

                slice.forEachIndexed { localIdx, (bitmap, label) ->
                    val cell = cells[localIdx]
                    val imgAreaH = (cell.height - captionHeight).coerceAtLeast(10f)
                    val fitRect = computeFitRect(bitmap.width, bitmap.height, cell.left, cell.top, cell.width, imgAreaH)
                    canvas.drawBitmap(
                        bitmap,
                        Rect(0, 0, bitmap.width, bitmap.height),
                        fitRect,
                        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                    )
                    canvas.drawRect(cell.left, cell.top, cell.right, cell.top + imgAreaH, borderPaint)

                    if (showCaptions && label.isNotBlank()) {
                        val trimmed = if (label.length > 32) "${label.take(30)}…" else label
                        canvas.drawText(
                            trimmed,
                            cell.left + 2f,
                            cell.top + imgAreaH + 12f,
                            captionPaint
                        )
                    }
                }

                if (!footerText.isNullOrBlank()) {
                    canvas.drawText(
                        "$footerText  •  ${pageIndex + 1} / $totalPages",
                        A4_WIDTH_PT / 2f,
                        A4_HEIGHT_PT - 14f,
                        footerPaint
                    )
                }
                pdf.finishPage(page)
            }

            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            return baos.toByteArray()
        } finally {
            pdf.close()
        }
    }
}
