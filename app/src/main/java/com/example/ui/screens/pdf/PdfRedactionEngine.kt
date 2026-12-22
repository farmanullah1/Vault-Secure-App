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

enum class PdfRedactionTool {
    BLACKOUT,
    PIXELATE,
    BLUR,
    INK_PEN
}

data class PdfRedactionBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val tool: PdfRedactionTool,
    val strength: Float = 0.9f
)

data class PdfInkStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Long = 0xFF111827L,
    val widthNorm: Float = 0.012f
)

data class PdfPageRedactions(
    val boxes: List<PdfRedactionBox> = emptyList(),
    val strokes: List<PdfInkStroke> = emptyList(),
    val undoIsBox: List<Boolean> = emptyList()
) {
    val isEmpty: Boolean get() = boxes.isEmpty() && strokes.isEmpty()

    fun addBox(box: PdfRedactionBox): PdfPageRedactions = copy(
        boxes = boxes + box,
        undoIsBox = undoIsBox + true
    )

    fun addStroke(stroke: PdfInkStroke): PdfPageRedactions = copy(
        strokes = strokes + stroke,
        undoIsBox = undoIsBox + false
    )

    fun undoLast(): PdfPageRedactions {
        if (undoIsBox.isEmpty()) return this
        val lastWasBox = undoIsBox.last()
        val nextHistory = undoIsBox.dropLast(1)
        return if (lastWasBox && boxes.isNotEmpty()) {
            copy(boxes = boxes.dropLast(1), undoIsBox = nextHistory)
        } else if (!lastWasBox && strokes.isNotEmpty()) {
            copy(strokes = strokes.dropLast(1), undoIsBox = nextHistory)
        } else {
            copy(undoIsBox = nextHistory)
        }
    }

    fun applyTemplate(template: PdfRedactionTemplate): PdfPageRedactions {
        var next = this
        for (box in template.boxes) {
            if (next.boxes.none { it == box }) {
                next = next.addBox(box)
            }
        }
        return next
    }
}

enum class PdfRedactionTemplate(val boxes: List<PdfRedactionBox>) {
    HEADER_MASK(
        listOf(PdfRedactionBox(0.0f, 0.0f, 1.0f, 0.09f, PdfRedactionTool.BLACKOUT))
    ),
    FOOTER_MASK(
        listOf(PdfRedactionBox(0.0f, 0.91f, 1.0f, 1.0f, PdfRedactionTool.BLACKOUT))
    ),
    TOP_RIGHT_STAMP(
        listOf(PdfRedactionBox(0.68f, 0.02f, 0.98f, 0.12f, PdfRedactionTool.BLACKOUT))
    )
}

enum class PdfPageRangePreset {
    CURRENT,
    ALL,
    FIRST,
    EVEN,
    ODD
}

sealed interface PdfPageRangeResult {
    data class Valid(val indices: Set<Int>) : PdfPageRangeResult
    data class Invalid(val errorKind: PdfPageRangeError) : PdfPageRangeResult
}

enum class PdfPageRangeError {
    EMPTY,
    INVALID_FORMAT,
    OUT_OF_BOUNDS
}

object PdfPageRangeParser {

    fun resolvePreset(
        preset: PdfPageRangePreset,
        currentPageIndex: Int,
        pageCount: Int
    ): Set<Int> {
        if (pageCount <= 0) return emptySet()
        return when (preset) {
            PdfPageRangePreset.CURRENT -> setOf(currentPageIndex.coerceIn(0, pageCount - 1))
            PdfPageRangePreset.ALL -> (0 until pageCount).toSet()
            PdfPageRangePreset.FIRST -> setOf(0)
            PdfPageRangePreset.EVEN -> (0 until pageCount).filter { (it + 1) % 2 == 0 }.toSet()
            PdfPageRangePreset.ODD -> (0 until pageCount).filter { (it + 1) % 2 == 1 }.toSet()
        }
    }

    /**
     * Parses 1-based comma-separated page expressions like `"1-3, 5, 8"` into
     * sorted 0-based page indices validated against `1..pageCount`.
     */
    fun parseCustom(expression: String, pageCount: Int): PdfPageRangeResult {
        if (pageCount <= 0) return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return PdfPageRangeResult.Invalid(PdfPageRangeError.EMPTY)

        val indices = linkedSetOf<Int>()
        val tokens = trimmed.split(",")
        for (rawToken in tokens) {
            val token = rawToken.trim()
            if (token.isEmpty()) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
            if (token.contains("-")) {
                val parts = token.split("-")
                if (parts.size != 2) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                val start = parts[0].trim().toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                val end = parts[1].trim().toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (start > end) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (start < 1 || end > pageCount) {
                    return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
                }
                for (page1Based in start..end) {
                    indices.add(page1Based - 1)
                }
            } else {
                val page1Based = token.toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (page1Based < 1 || page1Based > pageCount) {
                    return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
                }
                indices.add(page1Based - 1)
            }
        }
        return if (indices.isEmpty()) {
            PdfPageRangeResult.Invalid(PdfPageRangeError.EMPTY)
        } else {
            PdfPageRangeResult.Valid(indices.toSortedSet())
        }
    }
}

fun Map<Int, PdfPageRedactions>.applyPageToIndices(
    sourcePageIndex: Int,
    targetIndices: Set<Int>,
    pageCount: Int
): Map<Int, PdfPageRedactions> {
    if (pageCount <= 0 || targetIndices.isEmpty()) return this
    val source = this[sourcePageIndex] ?: return this
    if (source.isEmpty) return this
    val next = toMutableMap()
    for (idx in targetIndices) {
        if (idx !in 0 until pageCount || idx == sourcePageIndex) continue
        next[idx] = PdfPageRedactions(
            boxes = source.boxes.toList(),
            strokes = source.strokes.toList(),
            undoIsBox = source.undoIsBox.toList()
        )
    }
    return next
}

fun Map<Int, PdfPageRedactions>.applyTemplateToIndices(
    template: PdfRedactionTemplate,
    targetIndices: Set<Int>,
    pageCount: Int
): Map<Int, PdfPageRedactions> {
    if (pageCount <= 0 || targetIndices.isEmpty()) return this
    val next = toMutableMap()
    for (idx in targetIndices) {
        if (idx !in 0 until pageCount) continue
        val current = next[idx] ?: PdfPageRedactions()
        next[idx] = current.applyTemplate(template)
    }
    return next
}

fun Map<Int, PdfPageRedactions>.applyPageToAllPages(
    sourcePageIndex: Int,
    pageCount: Int
): Map<Int, PdfPageRedactions> = applyPageToIndices(
    sourcePageIndex = sourcePageIndex,
    targetIndices = (0 until pageCount.coerceAtLeast(0)).toSet(),
    pageCount = pageCount
)

fun Map<Int, PdfPageRedactions>.applyTemplateToAllPages(
    template: PdfRedactionTemplate,
    pageCount: Int
): Map<Int, PdfPageRedactions> = applyTemplateToIndices(
    template = template,
    targetIndices = (0 until pageCount.coerceAtLeast(0)).toSet(),
    pageCount = pageCount
)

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
