package com.example.ui.screens.markup

import androidx.compose.ui.geometry.Rect
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class RedactionTool {
    PIXEL_BLUR,
    BLACKOUT,
    TAPE_YELLOW
}

enum class FreehandTool {
    PEN,
    MOSAIC_BRUSH
}

enum class MarkupDrawMode {
    BOX_PIXEL_BLUR,
    BOX_BLACKOUT,
    BOX_TAPE_YELLOW,
    FREEHAND_PEN,
    FREEHAND_MOSAIC
}

enum class EditorTab(val label: String) {
    TRANSFORM("Transform"),
    ADJUST("Adjust"),
    FILTERS("Filters"),
    DRAW_MASK("Draw / Mask"),
    RESIZE("Resize")
}

enum class PhotoFilter(val label: String) {
    ORIGINAL("Original"),
    MONO("B&W"),
    SEPIA("Sepia"),
    VIVID("Vivid"),
    COOL("Cool"),
    WARM("Warm")
}

data class PhotoAdjustments(
    val brightness: Float = 0f,    // -0.4f..+0.4f
    val contrast: Float = 1f,      // 0.5f..1.8f
    val saturation: Float = 1f,    // 0f..2.0f
    val warmth: Float = 0f,        // -0.5f..+0.5f
    val sharpness: Float = 0f      // 0f..1.0f
) {
    val isDefault: Boolean
        get() = kotlin.math.abs(brightness) < 0.01f &&
            kotlin.math.abs(contrast - 1f) < 0.01f &&
            kotlin.math.abs(saturation - 1f) < 0.01f &&
            kotlin.math.abs(warmth) < 0.01f &&
            sharpness < 0.02f
}

enum class ResizePreset(val label: String, val scaleFactor: Float, val maxLongestEdge: Int) {
    ORIGINAL("Original 100%", 1.0f, 0),
    SCALE_75("75%", 0.75f, 0),
    SCALE_50("50%", 0.50f, 0),
    MAX_1080("1080px Max", 1.0f, 1080)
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
        return Rect(min(left, right), min(top, bottom), max(left, right), max(top, bottom))
    }
}

data class FreehandStroke(
    val points: List<Pair<Float, Float>>, // normalized 0..1 coordinates
    val tool: FreehandTool,
    val colorArgb: Long = 0xFFEF4444L,
    val widthNorm: Float = 0.016f,
    val strength: Float = 0.85f
)

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

fun computeTargetDimensions(srcW: Int, srcH: Int, preset: ResizePreset): Pair<Int, Int> {
    if (srcW <= 0 || srcH <= 0) return 0 to 0
    return when {
        preset.maxLongestEdge > 0 -> {
            val longest = max(srcW, srcH)
            if (longest <= preset.maxLongestEdge) {
                srcW to srcH
            } else {
                val factor = preset.maxLongestEdge.toFloat() / longest.toFloat()
                max(1, (srcW * factor).roundToInt()) to max(1, (srcH * factor).roundToInt())
            }
        }
        preset.scaleFactor < 0.999f -> {
            max(1, (srcW * preset.scaleFactor).roundToInt()) to max(1, (srcH * preset.scaleFactor).roundToInt())
        }
        else -> srcW to srcH
    }
}

fun buildCombinedColorMatrixValues(filter: PhotoFilter, adj: PhotoAdjustments): FloatArray {
    val base = when (filter) {
        PhotoFilter.ORIGINAL -> identityMatrix4x5()
        PhotoFilter.MONO -> saturationMatrix4x5(0f)
        PhotoFilter.SEPIA -> floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilter.VIVID -> floatArrayOf(
            1.25f, 0f, 0f, 0f, -10f,
            0f, 1.25f, 0f, 0f, -10f,
            0f, 0f, 1.25f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilter.COOL -> floatArrayOf(
            0.9f, 0f, 0f, 0f, 0f,
            0f, 1.0f, 0f, 0f, 0f,
            0f, 0f, 1.25f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilter.WARM -> floatArrayOf(
            1.2f, 0f, 0f, 0f, 15f,
            0f, 1.05f, 0f, 0f, 5f,
            0f, 0f, 0.85f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    var m = multiplyColorMatrices(saturationMatrix4x5(adj.saturation), base)
    val c = adj.contrast
    val t = (1f - c) * 128f + adj.brightness * 255f
    val rWarm = (1f + adj.warmth * 0.28f).coerceAtLeast(0.4f)
    val bWarm = (1f - adj.warmth * 0.28f).coerceAtLeast(0.4f)
    val contrastWarmMatrix = floatArrayOf(
        c * rWarm, 0f, 0f, 0f, t,
        0f, c, 0f, 0f, t,
        0f, 0f, c * bWarm, 0f, t,
        0f, 0f, 0f, 1f, 0f
    )
    m = multiplyColorMatrices(contrastWarmMatrix, m)
    return m
}

private fun identityMatrix4x5(): FloatArray = floatArrayOf(
    1f, 0f, 0f, 0f, 0f,
    0f, 1f, 0f, 0f, 0f,
    0f, 0f, 1f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f
)

private fun saturationMatrix4x5(sat: Float): FloatArray {
    val invSat = 1f - sat
    val r = 0.213f * invSat
    val g = 0.715f * invSat
    val b = 0.072f * invSat
    return floatArrayOf(
        r + sat, g, b, 0f, 0f,
        r, g + sat, b, 0f, 0f,
        r, g, b + sat, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}

private fun multiplyColorMatrices(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0 until 4) {
        val rOff = row * 5
        for (col in 0 until 4) {
            out[rOff + col] =
                a[rOff + 0] * b[0 + col] +
                a[rOff + 1] * b[5 + col] +
                a[rOff + 2] * b[10 + col] +
                a[rOff + 3] * b[15 + col]
        }
        out[rOff + 4] =
            a[rOff + 0] * b[4] +
            a[rOff + 1] * b[9] +
            a[rOff + 2] * b[14] +
            a[rOff + 3] * b[19] +
            a[rOff + 4]
    }
    return out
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

fun rotateRedactionAreas90Cw(areas: List<RedactionArea>): List<RedactionArea> = areas.map { area ->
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

fun rotateRedactionAreas90Ccw(areas: List<RedactionArea>): List<RedactionArea> = areas.map { area ->
    val newL = area.normalizedTop.coerceIn(0f, 1f)
    val newT = (1f - area.normalizedRight).coerceIn(0f, 1f)
    val newR = area.normalizedBottom.coerceIn(0f, 1f)
    val newB = (1f - area.normalizedLeft).coerceIn(0f, 1f)
    area.copy(
        normalizedLeft = min(newL, newR),
        normalizedTop = min(newT, newB),
        normalizedRight = max(newL, newR),
        normalizedBottom = max(newT, newB)
    )
}

fun flipRedactionAreasHorizontal(areas: List<RedactionArea>): List<RedactionArea> = areas.map { area ->
    val l = (1f - area.normalizedRight).coerceIn(0f, 1f)
    val r = (1f - area.normalizedLeft).coerceIn(0f, 1f)
    area.copy(normalizedLeft = min(l, r), normalizedRight = max(l, r))
}

fun flipRedactionAreasVertical(areas: List<RedactionArea>): List<RedactionArea> = areas.map { area ->
    val t = (1f - area.normalizedBottom).coerceIn(0f, 1f)
    val b = (1f - area.normalizedTop).coerceIn(0f, 1f)
    area.copy(normalizedTop = min(t, b), normalizedBottom = max(t, b))
}

fun rotateStrokes90Cw(strokes: List<FreehandStroke>): List<FreehandStroke> = strokes.map { s ->
    s.copy(points = s.points.map { (x, y) -> (1f - y).coerceIn(0f, 1f) to x.coerceIn(0f, 1f) })
}

fun rotateStrokes90Ccw(strokes: List<FreehandStroke>): List<FreehandStroke> = strokes.map { s ->
    s.copy(points = s.points.map { (x, y) -> y.coerceIn(0f, 1f) to (1f - x).coerceIn(0f, 1f) })
}

fun flipStrokesHorizontal(strokes: List<FreehandStroke>): List<FreehandStroke> = strokes.map { s ->
    s.copy(points = s.points.map { (x, y) -> (1f - x).coerceIn(0f, 1f) to y })
}

fun flipStrokesVertical(strokes: List<FreehandStroke>): List<FreehandStroke> = strokes.map { s ->
    s.copy(points = s.points.map { (x, y) -> x to (1f - y).coerceIn(0f, 1f) })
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
        } else null
    }
}

fun remapStrokesForCrop(strokes: List<FreehandStroke>, cropRect: Rect): List<FreehandStroke> {
    val normCropW = cropRect.width.coerceAtLeast(0.01f)
    val normCropH = cropRect.height.coerceAtLeast(0.01f)
    return strokes.mapNotNull { stroke ->
        val remapped = stroke.points.mapNotNull { (x, y) ->
            val nx = (x - cropRect.left) / normCropW
            val ny = (y - cropRect.top) / normCropH
            if (nx in -0.05f..1.05f && ny in -0.05f..1.05f) {
                nx.coerceIn(0f, 1f) to ny.coerceIn(0f, 1f)
            } else null
        }
        if (remapped.size >= 2) stroke.copy(points = remapped) else null
    }
}
