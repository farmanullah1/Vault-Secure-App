package com.example.ui.screens.pdfstudio

import android.graphics.RectF
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

enum class PdfStudioMode(val label: String) {
    MERGE("Merge"),
    SPLIT("Split"),
    ORGANIZE("Organize"),
    PHOTOS_TO_PDF("Photos");

    companion object {
        fun fromKey(raw: String?): PdfStudioMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MERGE
    }
}

enum class PdfPageSize(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    US_LETTER("Letter", 612, 792),
    FIT_IMAGE("Fit Image", 0, 0)
}

enum class PdfOrientation(val label: String) {
    AUTO("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class PdfMarginPreset(val label: String, val marginPt: Float) {
    NONE("None", 0f),
    COMPACT("Compact", 24f),
    STANDARD("Standard", 48f)
}

enum class PdfQualityPreset(val label: String, val maxEdgePx: Int) {
    COMPACT("Compact", 1200),
    BALANCED("Balanced", 1600),
    HIGH("High", 2200)
}

enum class PdfSplitOutputMode(val label: String) {
    SINGLE_FILE("Single PDF"),
    PER_PAGE("Separate PDFs")
}

data class PdfPageSpec(
    val uid: String,
    val sourceMediaId: Long,
    val sourcePageIndex: Int,
    val rotationDegrees: Int = 0
)

data class PdfPhotoBundleConfig(
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val orientation: PdfOrientation = PdfOrientation.AUTO,
    val margin: PdfMarginPreset = PdfMarginPreset.COMPACT,
    val quality: PdfQualityPreset = PdfQualityPreset.BALANCED
)

data class PdfExportOptions(
    val outputName: String,
    val destinationFolderName: String,
    val replaceOriginal: Boolean = false,
    val watermarkText: String = "",
    val splitOutputMode: PdfSplitOutputMode = PdfSplitOutputMode.SINGLE_FILE,
    val photoConfig: PdfPhotoBundleConfig = PdfPhotoBundleConfig()
)

data class PdfComposeProgress(
    val completed: Int,
    val total: Int,
    val label: String
) {
    val fraction: Float
        get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class PdfSplitOutput(
    val fileName: String,
    val bytes: ByteArray,
    val pageCount: Int
)

data class PdfPhotoPageGeometry(
    val pageWidthPt: Int,
    val pageHeightPt: Int,
    val drawLeft: Float,
    val drawTop: Float,
    val drawRight: Float,
    val drawBottom: Float
) {
    fun toRectF(): RectF = RectF(drawLeft, drawTop, drawRight, drawBottom)
}

object PdfStudioHelpers {

    fun normalizeRotation(degrees: Int): Int {
        val mod = degrees % 360
        return if (mod < 0) mod + 360 else mod
    }

    fun rotateNext90(degrees: Int): Int = normalizeRotation(degrees + 90)

    fun sanitizePdfOutputName(raw: String, fallbackBase: String): String {
        val stripped = raw
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), "_")
            .trim()
            .trim('.')
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .trim()
        val base = stripped.ifBlank {
            fallbackBase
                .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), "_")
                .trim()
                .removeSuffix(".pdf")
                .removeSuffix(".PDF")
                .ifBlank { "vault_document" }
        }.take(80)
        return "$base.pdf"
    }

    fun defaultOutputName(mode: PdfStudioMode, firstFileName: String?): String {
        val base = firstFileName
            ?.substringBeforeLast('.')
            ?.take(36)
            ?.ifBlank { "document" }
            ?: "document"
        val stamp = System.currentTimeMillis() % 100_000L
        return when (mode) {
            PdfStudioMode.MERGE -> String.format(Locale.US, "merged_%s_%05d.pdf", base, stamp)
            PdfStudioMode.SPLIT -> String.format(Locale.US, "split_%s_%05d.pdf", base, stamp)
            PdfStudioMode.ORGANIZE -> String.format(Locale.US, "organized_%s_%05d.pdf", base, stamp)
            PdfStudioMode.PHOTOS_TO_PDF -> String.format(Locale.US, "photos_%05d.pdf", stamp)
        }
    }

    fun buildPageSpecs(sourceMediaId: Long, pageCount: Int): List<PdfPageSpec> =
        if (pageCount <= 0) emptyList()
        else (0 until pageCount).map { idx ->
            PdfPageSpec(
                uid = "${sourceMediaId}_${idx}_0",
                sourceMediaId = sourceMediaId,
                sourcePageIndex = idx,
                rotationDegrees = 0
            )
        }

    fun buildSplitPageFileName(baseOutputName: String, originalPage1Based: Int): String {
        val base = baseOutputName
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .ifBlank { "page" }
        return sanitizePdfOutputName(
            String.format(Locale.US, "%s_p%02d", base, originalPage1Based),
            "page"
        )
    }

    fun <T> moveItem(list: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return list
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun rotatePageAt(list: List<PdfPageSpec>, index: Int): List<PdfPageSpec> {
        if (index !in list.indices) return list
        return list.mapIndexed { idx, spec ->
            if (idx == index) spec.copy(rotationDegrees = rotateNext90(spec.rotationDegrees)) else spec
        }
    }

    fun duplicatePageAt(list: List<PdfPageSpec>, index: Int): List<PdfPageSpec> {
        if (index !in list.indices) return list
        val original = list[index]
        val copy = original.copy(uid = "${original.uid}_dup_${System.nanoTime()}")
        val mutable = list.toMutableList()
        mutable.add(index + 1, copy)
        return mutable
    }

    fun removePageAt(list: List<PdfPageSpec>, index: Int): List<PdfPageSpec> {
        if (index !in list.indices) return list
        return list.filterIndexed { idx, _ -> idx != index }
    }

    /**
     * Computes output PDF page size in PostScript points and aspect-preserving target draw rect
     * inside [margin], supporting `A4`, `US_LETTER`, and `FIT_IMAGE` modes.
     */
    fun computePhotoPageGeometry(
        imageWidthPx: Int,
        imageHeightPx: Int,
        config: PdfPhotoBundleConfig
    ): PdfPhotoPageGeometry {
        val safeW = imageWidthPx.coerceAtLeast(1)
        val safeH = imageHeightPx.coerceAtLeast(1)
        val marginPt = config.margin.marginPt.coerceAtLeast(0f)

        val (pageW, pageH) = when (config.pageSize) {
            PdfPageSize.FIT_IMAGE -> {
                val longest = maxOf(safeW, safeH).toFloat()
                val scale = if (longest > 1200f) 1200f / longest else 1f
                val w = (safeW * scale + marginPt * 2f).roundToInt().coerceAtLeast(100)
                val h = (safeH * scale + marginPt * 2f).roundToInt().coerceAtLeast(100)
                w to h
            }
            PdfPageSize.A4, PdfPageSize.US_LETTER -> {
                val baseW = config.pageSize.widthPt
                val baseH = config.pageSize.heightPt
                val useLandscape = when (config.orientation) {
                    PdfOrientation.LANDSCAPE -> true
                    PdfOrientation.PORTRAIT -> false
                    PdfOrientation.AUTO -> safeW > safeH
                }
                if (useLandscape) maxOf(baseW, baseH) to minOf(baseW, baseH)
                else minOf(baseW, baseH) to maxOf(baseW, baseH)
            }
        }

        val maxAvailW = (pageW - marginPt * 2f).coerceAtLeast(16f)
        val maxAvailH = (pageH - marginPt * 2f).coerceAtLeast(16f)
        val fitScale = min(maxAvailW / safeW.toFloat(), maxAvailH / safeH.toFloat())
        val drawW = safeW * fitScale
        val drawH = safeH * fitScale
        val left = (pageW - drawW) / 2f
        val top = (pageH - drawH) / 2f

        return PdfPhotoPageGeometry(
            pageWidthPt = pageW,
            pageHeightPt = pageH,
            drawLeft = left,
            drawTop = top,
            drawRight = left + drawW,
            drawBottom = top + drawH
        )
    }

    fun calculateSampleSize(rawWidth: Int, rawHeight: Int, maxEdgePx: Int): Int {
        var sample = 1
        val cap = maxEdgePx.coerceAtLeast(256)
        var w = rawWidth.coerceAtLeast(1)
        var h = rawHeight.coerceAtLeast(1)
        while (maxOf(w, h) / 2 >= cap) {
            sample *= 2
            w /= 2
            h /= 2
        }
        return sample
    }
}
