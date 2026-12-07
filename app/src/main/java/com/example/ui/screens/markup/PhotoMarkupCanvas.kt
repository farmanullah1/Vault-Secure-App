package com.example.ui.screens.markup

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal data class MarkupHistorySnapshot(
    val bitmap: Bitmap,
    val redactions: List<RedactionArea>,
    val strokes: List<FreehandStroke>,
    val filter: PhotoFilter,
    val adjustments: PhotoAdjustments,
    val resizePreset: ResizePreset,
    val rotationDegrees: Int,
    val cropCount: Int
)

internal suspend fun decodeMarkupBitmap(context: Context, item: VaultMediaItem): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val bmp = if (VaultBlobUri.isVaultBlob(item.uriString)) {
                val blobFile = VaultBlobUri.resolveFile(context, item.uriString)
                if (blobFile != null && blobFile.exists()) {
                    val plain = MasterVaultCipher.decryptToBytes(blobFile)
                    ExifSanitizer.decodeBytesWithExif(plain)
                } else null
            } else {
                val uri = Uri.parse(item.uriString)
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (rawBytes != null) ExifSanitizer.decodeBytesWithExif(rawBytes) else null
            }
            if (bmp == null) {
                DiagLog.w("PhotoMarkup", "Bitmap decode returned null id=${item.id}")
            }
            bmp
        } catch (e: Exception) {
            DiagLog.e("PhotoMarkup", "Image decode failed id=${item.id}", e)
            null
        }
    }

@Composable
internal fun PhotoMarkupViewportCanvas(
    working: Bitmap,
    displayBmp: Bitmap,
    drawMode: MarkupDrawMode,
    penColorArgb: Long,
    redactionStrength: Float,
    isCropMode: Boolean,
    cropAspect: CropAspectPreset,
    cropNormRect: Rect,
    onCropRectChange: (Rect) -> Unit,
    isComparingOriginal: Boolean,
    activeFilter: PhotoFilter,
    adjustments: PhotoAdjustments,
    redactions: List<RedactionArea>,
    strokes: List<FreehandStroke>,
    activeStrokePoints: MutableList<Pair<Float, Float>>,
    currentDragStart: Offset?,
    currentDragCurrent: Offset?,
    onDragStartChange: (Offset?) -> Unit,
    onDragCurrentChange: (Offset?) -> Unit,
    activeBoxTool: () -> RedactionTool,
    onCommitStroke: (FreehandStroke) -> Unit,
    onCommitRedaction: (RedactionArea) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 68.dp, bottom = 248.dp)
    ) {
        val viewportWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewportHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val bmpRatio = displayBmp.width.toFloat() / displayBmp.height.toFloat().coerceAtLeast(1f)
        val containerRatio = viewportWidth / viewportHeight

        val (drawW, drawH, drawLeft, drawTop) = if (containerRatio > bmpRatio) {
            val h = viewportHeight
            val w = h * bmpRatio
            listOf(w, h, (viewportWidth - w) / 2f, 0f)
        } else {
            val w = viewportWidth
            val h = w / bmpRatio
            listOf(w, h, 0f, (viewportHeight - h) / 2f)
        }

        val accentSolidColor = VColor.AccentSolid
        val isFreehand = !isCropMode && (drawMode == MarkupDrawMode.FREEHAND_PEN || drawMode == MarkupDrawMode.FREEHAND_MOSAIC)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(working, drawMode, redactionStrength, isCropMode, cropAspect, penColorArgb) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            Haptics.tick()
                            if (isFreehand) {
                                activeStrokePoints.clear()
                                val nx = ((startOffset.x - drawLeft) / drawW).coerceIn(0f, 1f)
                                val ny = ((startOffset.y - drawTop) / drawH).coerceIn(0f, 1f)
                                activeStrokePoints.add(nx to ny)
                            } else {
                                onDragStartChange(startOffset)
                                onDragCurrentChange(startOffset)
                            }
                        },
                        onDragEnd = {
                            if (isFreehand) {
                                if (activeStrokePoints.size >= 2) {
                                    val tool = if (drawMode == MarkupDrawMode.FREEHAND_MOSAIC) FreehandTool.MOSAIC_BRUSH else FreehandTool.PEN
                                    onCommitStroke(
                                        FreehandStroke(
                                            points = activeStrokePoints.toList(),
                                            tool = tool,
                                            colorArgb = penColorArgb,
                                            widthNorm = 0.018f,
                                            strength = redactionStrength
                                        )
                                    )
                                    Haptics.tick()
                                }
                                activeStrokePoints.clear()
                            } else {
                                val start = currentDragStart
                                val curr = currentDragCurrent
                                if (start != null && curr != null) {
                                    val leftPx = min(start.x, curr.x)
                                    val rightPx = max(start.x, curr.x)
                                    val topPx = min(start.y, curr.y)
                                    val bottomPx = max(start.y, curr.y)
                                    if ((rightPx - leftPx) > 10f && (bottomPx - topPx) > 10f) {
                                        val normL = ((leftPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                        val normR = ((rightPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                        val normT = ((topPx - drawTop) / drawH).coerceIn(0f, 1f)
                                        val normB = ((bottomPx - drawTop) / drawH).coerceIn(0f, 1f)
                                        if (isCropMode) {
                                            if (normR - normL > 0.05f && normB - normT > 0.05f) {
                                                val ratio = cropAspect.ratio
                                                if (ratio == null) {
                                                    onCropRectChange(Rect(normL, normT, normR, normB))
                                                } else {
                                                    val bmpAspect = working.width.toFloat() / working.height.toFloat().coerceAtLeast(1f)
                                                    val normRatio = ratio / bmpAspect
                                                    val w = (normR - normL).coerceAtLeast(0.08f)
                                                    val h = (w / normRatio).coerceAtMost(1f - normT)
                                                    val clampedW = (h * normRatio).coerceAtMost(1f - normL)
                                                    onCropRectChange(Rect(normL, normT, normL + clampedW, normT + h))
                                                }
                                                Haptics.tick()
                                            }
                                        } else if (normR > normL && normB > normT) {
                                            onCommitRedaction(RedactionArea(normL, normT, normR, normB, activeBoxTool(), redactionStrength))
                                            Haptics.tick()
                                        }
                                    }
                                }
                                onDragStartChange(null)
                                onDragCurrentChange(null)
                            }
                        },
                        onDragCancel = {
                            onDragStartChange(null)
                            onDragCurrentChange(null)
                            activeStrokePoints.clear()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (isFreehand) {
                                val nx = ((change.position.x - drawLeft) / drawW).coerceIn(0f, 1f)
                                val ny = ((change.position.y - drawTop) / drawH).coerceIn(0f, 1f)
                                val last = activeStrokePoints.lastOrNull()
                                if (last == null || abs(last.first - nx) + abs(last.second - ny) > 0.004f) {
                                    activeStrokePoints.add(nx to ny)
                                }
                            } else {
                                onDragCurrentChange((currentDragCurrent ?: currentDragStart)?.plus(dragAmount))
                            }
                        }
                    )
                }
        ) {
            val imgBounds = Rect(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
            drawImage(
                image = displayBmp.asImageBitmap(),
                dstOffset = IntOffset(drawLeft.toInt(), drawTop.toInt()),
                dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                colorFilter = if (isComparingOriginal) null else photoFilterColorFilter(activeFilter, adjustments)
            )
            if (!isComparingOriginal) {
                drawRedactionOverlays(redactions, imgBounds, accentSolidColor)
                drawFreehandStrokes(
                    strokes = strokes,
                    activeStrokePoints = activeStrokePoints,
                    drawMode = drawMode,
                    penColorArgb = penColorArgb,
                    strength = redactionStrength,
                    imgBounds = imgBounds
                )
                drawCropAndDragOverlay(
                    isCropMode = isCropMode,
                    cropNormRect = cropNormRect,
                    drawLeft = drawLeft,
                    drawTop = drawTop,
                    drawW = drawW,
                    drawH = drawH,
                    accentSolidColor = accentSolidColor,
                    activeTool = activeBoxTool(),
                    dragStart = currentDragStart,
                    dragCurr = currentDragCurrent
                )
            }
        }
    }
}
