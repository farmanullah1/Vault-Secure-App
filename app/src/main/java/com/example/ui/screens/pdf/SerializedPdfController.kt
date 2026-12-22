package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.core.DiagLog
import com.example.security.SecureTempFiles
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Thread-safe, coroutine-mutex-serialized wrapper around Android [PdfRenderer]
 * and its backing [ParcelFileDescriptor]. Guarantees that concurrent page renders,
 * thumbnail generation, dimension queries, and teardown can never interleave or
 * touch a closed [PdfRenderer] / open [PdfRenderer.Page].
 */
class SerializedPdfController(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    private val backingTempFile: File? = null
) {
    private val mutex = Mutex()

    @Volatile
    private var closed = false

    val pageCount: Int
        get() = if (closed) 0 else runCatching { renderer.pageCount }.getOrDefault(0)

    suspend fun getPageDimensions(pageIndex: Int): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (closed) return@withContext 0 to 0
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock 0 to 0
            runCatching {
                renderer.openPage(pageIndex).use { p -> p.width to p.height }
            }.getOrDefault(0 to 0)
        }
    }

    suspend fun renderFullPage(pageIndex: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (closed) return@withContext null
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock null
            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val width = (page.width * 2).coerceAtLeast(1)
                    val height = (page.height * 2).coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }.onFailure { e ->
                DiagLog.e("PdfViewer", "Failed rendering page=$pageIndex", e)
            }.getOrNull()
        }
    }

    suspend fun renderPageForExport(pageIndex: Int, maxEdgePx: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        if (closed) return@withContext null
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock null
            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val longest = maxOf(page.width, page.height).coerceAtLeast(1)
                    val scale = (maxEdgePx.toFloat() / longest.toFloat()).coerceIn(1f, 2f)
                    val width = (page.width * scale).roundToInt().coerceAtLeast(1)
                    val height = (page.height * scale).roundToInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }.onFailure { e ->
                DiagLog.e("PdfViewer", "Failed exporting page=$pageIndex", e)
            }.getOrNull()
        }
    }

    suspend fun renderThumbnail(pageIndex: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (closed) return@withContext null
        mutex.withLock {
            if (closed || pageIndex !in 0 until pageCount) return@withLock null
            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val targetW = 72
                    val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetW)
                        .roundToInt()
                        .coerceIn(72, 120)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
    }

    fun closeAsync() {
        if (closed) return
        closed = true
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            mutex.withLock {
                runCatching { renderer.close() }
                runCatching { pfd.close() }
                SecureTempFiles.shredAndDelete(backingTempFile)
            }
        }
    }
}
