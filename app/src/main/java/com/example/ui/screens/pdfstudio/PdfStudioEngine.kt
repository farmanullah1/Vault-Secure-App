package com.example.ui.screens.pdfstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.screens.pdf.PdfOpenResult
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.screens.pdf.openSerializedPdfController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 100% offline, RAM-conscious PDF composition engine for merging, splitting,
 * reorganizing/rotating PDF pages, and bundling vault photos into PDFs.
 *
 * Opens source PDFs via [openSerializedPdfController] (anonymous `memfd_create`
 * on API 30+ or auto-shredded fallback files), processes one page bitmap at a
 * time, and closes/zeroizes all transient buffers even on cancellation or error.
 */
object PdfStudioEngine {

    suspend fun probePageCount(context: Context, item: VaultMediaItem): Int? =
        withContext(Dispatchers.IO) {
            when (val res = openSerializedPdfController(context, item)) {
                is PdfOpenResult.Ready -> {
                    val count = res.controller.pageCount
                    res.controller.closeAsync()
                    count.takeIf { it > 0 }
                }
                is PdfOpenResult.Failed -> null
            }
        }

    suspend fun composePdfFromPages(
        context: Context,
        sourcesById: Map<Long, VaultMediaItem>,
        pages: List<PdfPageSpec>,
        maxEdgePx: Int = 1600,
        watermarkText: String = "",
        onProgress: (PdfComposeProgress) -> Unit = {}
    ): ByteArray = withContext(Dispatchers.IO) {
        check(pages.isNotEmpty()) { "No pages selected to build PDF" }
        val openControllers = linkedMapOf<Long, SerializedPdfController>()
        val pdfDocument = PdfDocument()
        try {
            val total = pages.size
            for ((outIdx, spec) in pages.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(PdfComposeProgress(outIdx, total, "Rendering page ${outIdx + 1} of $total"))

                val sourceItem = sourcesById[spec.sourceMediaId]
                    ?: throw IllegalStateException("Source PDF is no longer available")
                val controller = openControllers.getOrPut(sourceItem.id) {
                    when (val opened = openSerializedPdfController(context, sourceItem)) {
                        is PdfOpenResult.Ready -> opened.controller
                        is PdfOpenResult.Failed -> throw IllegalStateException(
                            "Could not open '${sourceItem.fileName}': ${opened.message}"
                        )
                    }
                }

                val rendered = controller.renderPageForExport(spec.sourcePageIndex, maxEdgePx)
                    ?: throw IllegalStateException(
                        "Failed rendering page ${spec.sourcePageIndex + 1} of '${sourceItem.fileName}'"
                    )

                val oriented = rotateBitmapIfNeeded(rendered, spec.rotationDegrees)
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        oriented.width.coerceAtLeast(100),
                        oriented.height.coerceAtLeast(100),
                        outIdx + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(oriented, 0f, 0f, null)
                    drawDiagonalWatermark(
                        canvas = page.canvas,
                        width = pageInfo.pageWidth.toFloat(),
                        height = pageInfo.pageHeight.toFloat(),
                        watermarkText = watermarkText
                    )
                    pdfDocument.finishPage(page)
                } finally {
                    if (!oriented.isRecycled) oriented.recycle()
                }
            }
            onProgress(PdfComposeProgress(total, total, "Finalizing encrypted PDF"))
            val baos = ByteArrayOutputStream()
            pdfDocument.writeTo(baos)
            baos.toByteArray()
        } finally {
            runCatching { pdfDocument.close() }
            openControllers.values.forEach { it.closeAsync() }
            openControllers.clear()
        }
    }

    suspend fun composeMergePdf(
        context: Context,
        sources: List<VaultMediaItem>,
        maxEdgePx: Int = 1600,
        watermarkText: String = "",
        onProgress: (PdfComposeProgress) -> Unit = {}
    ): ByteArray = withContext(Dispatchers.IO) {
        check(sources.size >= 2) { "Select at least 2 PDFs to merge" }
        val openControllers = linkedMapOf<Long, SerializedPdfController>()
        val pdfDocument = PdfDocument()
        try {
            val plan = mutableListOf<Pair<Long, Int>>()
            val sourceMap = sources.associateBy { it.id }
            for ((idx, item) in sources.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(PdfComposeProgress(0, sources.size, "Inspecting PDF ${idx + 1} of ${sources.size}"))
                val controller = when (val opened = openSerializedPdfController(context, item)) {
                    is PdfOpenResult.Ready -> opened.controller
                    is PdfOpenResult.Failed -> throw IllegalStateException(
                        "Could not open '${item.fileName}': ${opened.message}"
                    )
                }
                openControllers[item.id] = controller
                val count = controller.pageCount
                check(count > 0) { "'${item.fileName}' contains no pages" }
                for (p in 0 until count) {
                    plan.add(item.id to p)
                }
            }

            val totalPages = plan.size
            for ((outIdx, entry) in plan.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(PdfComposeProgress(outIdx, totalPages, "Merging page ${outIdx + 1} of $totalPages"))
                val (mediaId, pageIdx) = entry
                val controller = openControllers[mediaId]
                    ?: throw IllegalStateException("Missing PDF stream")
                val bitmap = controller.renderPageForExport(pageIdx, maxEdgePx)
                    ?: throw IllegalStateException(
                        "Failed rendering page ${pageIdx + 1} of '${sourceMap[mediaId]?.fileName.orEmpty()}'"
                    )
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        bitmap.width.coerceAtLeast(100),
                        bitmap.height.coerceAtLeast(100),
                        outIdx + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    drawDiagonalWatermark(
                        canvas = page.canvas,
                        width = pageInfo.pageWidth.toFloat(),
                        height = pageInfo.pageHeight.toFloat(),
                        watermarkText = watermarkText
                    )
                    pdfDocument.finishPage(page)
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
            onProgress(PdfComposeProgress(totalPages, totalPages, "Finalizing merged PDF"))
            val baos = ByteArrayOutputStream()
            pdfDocument.writeTo(baos)
            baos.toByteArray()
        } finally {
            runCatching { pdfDocument.close() }
            openControllers.values.forEach { it.closeAsync() }
            openControllers.clear()
        }
    }

    suspend fun splitPdf(
        context: Context,
        source: VaultMediaItem,
        selectedIndices: List<Int>,
        outputMode: PdfSplitOutputMode,
        baseOutputName: String,
        maxEdgePx: Int = 1600,
        watermarkText: String = "",
        onProgress: (PdfComposeProgress) -> Unit = {}
    ): List<PdfSplitOutput> = withContext(Dispatchers.IO) {
        val sorted = selectedIndices.distinct().sorted()
        check(sorted.isNotEmpty()) { "Select at least one page to extract" }

        return@withContext when (outputMode) {
            PdfSplitOutputMode.SINGLE_FILE -> {
                val specs = sorted.map { idx ->
                    PdfPageSpec(
                        uid = "${source.id}_$idx",
                        sourceMediaId = source.id,
                        sourcePageIndex = idx,
                        rotationDegrees = 0
                    )
                }
                val bytes = composePdfFromPages(
                    context = context,
                    sourcesById = mapOf(source.id to source),
                    pages = specs,
                    maxEdgePx = maxEdgePx,
                    watermarkText = watermarkText,
                    onProgress = onProgress
                )
                listOf(
                    PdfSplitOutput(
                        fileName = PdfStudioHelpers.sanitizePdfOutputName(baseOutputName, "split_pdf"),
                        bytes = bytes,
                        pageCount = sorted.size
                    )
                )
            }
            PdfSplitOutputMode.PER_PAGE -> {
                val controller = when (val opened = openSerializedPdfController(context, source)) {
                    is PdfOpenResult.Ready -> opened.controller
                    is PdfOpenResult.Failed -> throw IllegalStateException(
                        "Could not open '${source.fileName}': ${opened.message}"
                    )
                }
                try {
                    val outputs = mutableListOf<PdfSplitOutput>()
                    val total = sorted.size
                    for ((pos, pageIdx) in sorted.withIndex()) {
                        currentCoroutineContext().ensureActive()
                        onProgress(
                            PdfComposeProgress(pos, total, "Extracting page ${pageIdx + 1} (${pos + 1}/$total)")
                        )
                        val bitmap = controller.renderPageForExport(pageIdx, maxEdgePx)
                            ?: throw IllegalStateException("Could not render page ${pageIdx + 1}")
                        val doc = PdfDocument()
                        try {
                            val pageInfo = PdfDocument.PageInfo.Builder(
                                bitmap.width.coerceAtLeast(100),
                                bitmap.height.coerceAtLeast(100),
                                1
                            ).create()
                            val page = doc.startPage(pageInfo)
                            page.canvas.drawColor(Color.WHITE)
                            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                            drawDiagonalWatermark(
                                canvas = page.canvas,
                                width = pageInfo.pageWidth.toFloat(),
                                height = pageInfo.pageHeight.toFloat(),
                                watermarkText = watermarkText
                            )
                            doc.finishPage(page)
                            val baos = ByteArrayOutputStream()
                            doc.writeTo(baos)
                            outputs.add(
                                PdfSplitOutput(
                                    fileName = PdfStudioHelpers.buildSplitPageFileName(baseOutputName, pageIdx + 1),
                                    bytes = baos.toByteArray(),
                                    pageCount = 1
                                )
                            )
                        } finally {
                            runCatching { doc.close() }
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                    }
                    onProgress(PdfComposeProgress(total, total, "Finalizing extracted PDFs"))
                    outputs
                } finally {
                    controller.closeAsync()
                }
            }
        }
    }

    suspend fun composePdfFromPhotos(
        context: Context,
        photos: List<VaultMediaItem>,
        config: PdfPhotoBundleConfig,
        watermarkText: String = "",
        onProgress: (PdfComposeProgress) -> Unit = {}
    ): ByteArray = withContext(Dispatchers.IO) {
        check(photos.isNotEmpty()) { "Select at least one photo to build a PDF" }
        val pdfDocument = PdfDocument()
        try {
            val total = photos.size
            for ((idx, item) in photos.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(PdfComposeProgress(idx, total, "Placing photo ${idx + 1} of $total"))

                val bitmap = decodeVaultPhotoSafely(context, item, config.quality.maxEdgePx)
                    ?: throw IllegalStateException("Could not decode photo '${item.fileName}'")
                try {
                    val geometry = PdfStudioHelpers.computePhotoPageGeometry(
                        imageWidthPx = bitmap.width,
                        imageHeightPx = bitmap.height,
                        config = config
                    )
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        geometry.pageWidthPt,
                        geometry.pageHeightPt,
                        idx + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)
                    val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    page.canvas.drawBitmap(bitmap, null, geometry.toRectF(), drawPaint)
                    drawDiagonalWatermark(
                        canvas = page.canvas,
                        width = geometry.pageWidthPt.toFloat(),
                        height = geometry.pageHeightPt.toFloat(),
                        watermarkText = watermarkText
                    )
                    pdfDocument.finishPage(page)
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
            onProgress(PdfComposeProgress(total, total, "Finalizing photo PDF"))
            val baos = ByteArrayOutputStream()
            pdfDocument.writeTo(baos)
            baos.toByteArray()
        } finally {
            runCatching { pdfDocument.close() }
        }
    }

    private fun decodeVaultPhotoSafely(
        context: Context,
        item: VaultMediaItem,
        maxEdgePx: Int
    ): Bitmap? {
        val rawBytes: ByteArray? = try {
            if (VaultBlobUri.isVaultBlob(item.uriString)) {
                val file = VaultBlobUri.resolveFile(context, item.uriString)
                if (file != null && file.exists()) MasterVaultCipher.decryptToBytes(file) else null
            } else {
                context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { it.readBytes() }
            }
        } catch (e: Exception) {
            DiagLog.w("PdfStudio", "Photo read failed id=${item.id}: ${e.javaClass.simpleName}")
            null
        }
        if (rawBytes == null || rawBytes.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val sample = PdfStudioHelpers.calculateSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
            val exifDeg = readExifRotationDegrees(rawBytes)
            rotateBitmapIfNeeded(decoded, exifDeg)
        } finally {
            rawBytes.fill(0)
        }
    }

    private fun readExifRotationDegrees(bytes: ByteArray): Int = runCatching {
        ByteArrayInputStream(bytes).use { stream ->
            when (
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
    }.getOrDefault(0)

    internal fun rotateBitmapIfNeeded(source: Bitmap, rawDegrees: Int): Bitmap {
        val deg = PdfStudioHelpers.normalizeRotation(rawDegrees)
        if (deg == 0) return source
        val matrix = Matrix().apply { postRotate(deg.toFloat()) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (rotated != source && !source.isRecycled) source.recycle()
        return rotated
    }

    internal fun drawDiagonalWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        watermarkText: String
    ) {
        val clean = watermarkText.trim()
        if (clean.isEmpty()) return
        val diag = hypot(width.toDouble(), height.toDouble()).toFloat()
        val textSize = max(18f, (diag * 0.042f)).roundToInt().toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 30, 41, 59)
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.rotate(-34f)
        canvas.drawText(clean.take(40), 0f, textSize / 3f, paint)
        canvas.restore()
    }
}
