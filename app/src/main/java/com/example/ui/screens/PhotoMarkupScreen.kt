package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val tool: RedactionTool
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

private data class MarkupHistorySnapshot(
    val bitmap: Bitmap,
    val redactions: List<RedactionArea>,
    val rotationCount: Int,
    val cropCount: Int
)

/**
 * Interactive Photo Markup, Quick Filters, Rotate/Crop & Privacy Redaction tool.
 * Enables zero-leak in-app face blurring, blackout censoring, color tone grading,
 * lossless rotate/crop, and privacy masking before sharing or keeping in safe storage.
 */
@Composable
fun PhotoMarkupScreen(
    item: VaultMediaItem?,
    onBack: () -> Unit,
    onSaveRedacted: (VaultMediaItem, Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val messenger = LocalTransientMessenger.current
    val coroutineScope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(RedactionTool.PIXEL_BLUR) }
    var activeFilter by remember { mutableStateOf(PhotoFilter.ORIGINAL) }

    val redactions = remember { mutableStateListOf<RedactionArea>() }
    val transformHistory = remember { mutableStateListOf<MarkupHistorySnapshot>() }
    var rotationCount by remember { mutableIntStateOf(0) }
    var cropCount by remember { mutableIntStateOf(0) }

    var isCropMode by remember { mutableStateOf(false) }
    var cropAspect by remember { mutableStateOf(CropAspectPreset.FREE) }
    var cropNormRect by remember { mutableStateOf(Rect(0.1f, 0.1f, 0.9f, 0.9f)) }

    var currentDragStart by remember { mutableStateOf<Offset?>(null) }
    var currentDragCurrent by remember { mutableStateOf<Offset?>(null) }

    // Load original bitmap asynchronously
    LaunchedEffect(item?.uriString, retryNonce) {
        if (item == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                val bmp = if (VaultBlobUri.isVaultBlob(item.uriString)) {
                    val blobFile = VaultBlobUri.resolveFile(context, item.uriString)
                    if (blobFile != null && blobFile.exists()) {
                        val plain = MasterVaultCipher.decryptToBytes(blobFile)
                        BitmapFactory.decodeByteArray(plain, 0, plain.size)
                    } else null
                } else {
                    val uri = Uri.parse(item.uriString)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (bmp == null) {
                    DiagLog.w("PhotoMarkup", "Bitmap decode returned null id=${item.id}")
                }
                sourceBitmap = bmp
                workingBitmap = bmp
                redactions.clear()
                transformHistory.clear()
                rotationCount = 0
                cropCount = 0
                isCropMode = false
            } catch (e: Exception) {
                DiagLog.e("PhotoMarkup", "Image decode failed id=${item.id}", e)
                sourceBitmap = null
                workingBitmap = null
            } finally {
                isLoading = false
            }
        }
    }

    fun applyAspectPresetToCrop(preset: CropAspectPreset, bmp: Bitmap) {
        cropAspect = preset
        val targetRatio = preset.ratio
        if (targetRatio == null) {
            cropNormRect = Rect(0.08f, 0.08f, 0.92f, 0.92f)
            return
        }
        val bmpAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        // Normalized width/height satisfy (normW * bmpW) / (normH * bmpH) = targetRatio
        // => normW / normH = targetRatio / bmpAspect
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
        cropNormRect = Rect(left, top, left + nw, top + nh)
    }

    fun rotateWorkingBitmap90Cw() {
        val current = workingBitmap ?: return
        Haptics.tick()
        transformHistory.add(
            MarkupHistorySnapshot(
                bitmap = current,
                redactions = redactions.toList(),
                rotationCount = rotationCount,
                cropCount = cropCount
            )
        )
        val matrix = android.graphics.Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
        val rotatedAreas = redactions.map { area ->
            // 90 deg CW: x' = 1 - y, y' = x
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
        redactions.clear()
        redactions.addAll(rotatedAreas)
        workingBitmap = rotated
        rotationCount++
        isCropMode = false
        messenger.show("Rotated 90° clockwise")
    }

    fun commitCrop() {
        val current = workingBitmap ?: return
        val cw = (cropNormRect.width * current.width).toInt()
        val ch = (cropNormRect.height * current.height).toInt()
        if (cw < 24 || ch < 24) {
            messenger.show("Crop area too small", isError = true)
            return
        }
        val pxL = (cropNormRect.left * current.width).toInt().coerceIn(0, current.width - 1)
        val pxT = (cropNormRect.top * current.height).toInt().coerceIn(0, current.height - 1)
        val pxW = cw.coerceAtMost(current.width - pxL)
        val pxH = ch.coerceAtMost(current.height - pxT)
        if (pxW <= 8 || pxH <= 8) return

        Haptics.tick()
        transformHistory.add(
            MarkupHistorySnapshot(
                bitmap = current,
                redactions = redactions.toList(),
                rotationCount = rotationCount,
                cropCount = cropCount
            )
        )
        val cropped = Bitmap.createBitmap(current, pxL, pxT, pxW, pxH)
        val normCropW = cropNormRect.width.coerceAtLeast(0.01f)
        val normCropH = cropNormRect.height.coerceAtLeast(0.01f)
        val remappedAreas = redactions.mapNotNull { area ->
            val nl = ((area.normalizedLeft - cropNormRect.left) / normCropW).coerceIn(0f, 1f)
            val nr = ((area.normalizedRight - cropNormRect.left) / normCropW).coerceIn(0f, 1f)
            val nt = ((area.normalizedTop - cropNormRect.top) / normCropH).coerceIn(0f, 1f)
            val nb = ((area.normalizedBottom - cropNormRect.top) / normCropH).coerceIn(0f, 1f)
            if (nr - nl > 0.01f && nb - nt > 0.01f) {
                area.copy(normalizedLeft = nl, normalizedTop = nt, normalizedRight = nr, normalizedBottom = nb)
            } else {
                null
            }
        }
        redactions.clear()
        redactions.addAll(remappedAreas)
        workingBitmap = cropped
        cropCount++
        isCropMode = false
        messenger.show("Cropped to ${pxW}×${pxH}")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VColor.Bg)
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = VColor.AccentSolid)
                Text("Loading secure image...", color = VColor.TextSecondary, fontSize = 13.sp)
            }
        } else if (workingBitmap == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Clear, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(48.dp))
                Text("Unable to load image", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (item != null) {
                        Button(
                            onClick = { retryNonce++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VColor.AccentSolid,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("markup_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Go Back", color = VColor.TextPrimary)
                    }
                }
            }
        } else {
            val bmp = workingBitmap!!

            // Viewport BoxWithConstraints with cutout and overlay bar clearance
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 68.dp, bottom = 212.dp)
            ) {
                val viewportWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val viewportHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                // Compute aspect ratio fitted bounding box
                val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val containerRatio = viewportWidth / viewportHeight

                val (drawW, drawH, drawLeft, drawTop) = if (containerRatio > bmpRatio) {
                    val h = viewportHeight
                    val w = h * bmpRatio
                    val l = (viewportWidth - w) / 2f
                    listOf(w, h, l, 0f)
                } else {
                    val w = viewportWidth
                    val h = w / bmpRatio
                    val t = (viewportHeight - h) / 2f
                    listOf(w, h, 0f, t)
                }

                val accentSolidColor = VColor.AccentSolid

                // Interactive gesture canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bmp, activeTool, isCropMode, cropAspect) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    Haptics.tick()
                                    currentDragStart = startOffset
                                    currentDragCurrent = startOffset
                                },
                                onDragEnd = {
                                    val start = currentDragStart
                                    val curr = currentDragCurrent
                                    if (start != null && curr != null) {
                                        val leftPx = min(start.x, curr.x)
                                        val rightPx = max(start.x, curr.x)
                                        val topPx = min(start.y, curr.y)
                                        val bottomPx = max(start.y, curr.y)

                                        // Ensure non-zero drag
                                        if ((rightPx - leftPx) > 10f && (bottomPx - topPx) > 10f) {
                                            val normL = ((leftPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                            val normR = ((rightPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                            val normT = ((topPx - drawTop) / drawH).coerceIn(0f, 1f)
                                            val normB = ((bottomPx - drawTop) / drawH).coerceIn(0f, 1f)

                                            if (isCropMode) {
                                                if (normR - normL > 0.05f && normB - normT > 0.05f) {
                                                    val ratio = cropAspect.ratio
                                                    if (ratio == null) {
                                                        cropNormRect = Rect(normL, normT, normR, normB)
                                                    } else {
                                                        val bmpAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                                                        val normRatio = ratio / bmpAspect
                                                        val w = (normR - normL).coerceAtLeast(0.08f)
                                                        val h = (w / normRatio).coerceAtMost(1f - normT)
                                                        val clampedW = (h * normRatio).coerceAtMost(1f - normL)
                                                        cropNormRect = Rect(normL, normT, normL + clampedW, normT + h)
                                                    }
                                                    Haptics.tick()
                                                }
                                            } else if (normR > normL && normB > normT) {
                                                redactions.add(
                                                    RedactionArea(
                                                        normalizedLeft = normL,
                                                        normalizedTop = normT,
                                                        normalizedRight = normR,
                                                        normalizedBottom = normB,
                                                        tool = activeTool
                                                    )
                                                )
                                                Haptics.tick()
                                            }
                                        }
                                    }
                                    currentDragStart = null
                                    currentDragCurrent = null
                                },
                                onDragCancel = {
                                    currentDragStart = null
                                    currentDragCurrent = null
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    currentDragCurrent = (currentDragCurrent ?: currentDragStart)?.plus(dragAmount)
                                }
                            )
                        }
                ) {
                    val imgBounds = Rect(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)

                    val composeFilter = when (activeFilter) {
                        PhotoFilter.ORIGINAL -> null
                        PhotoFilter.MONO -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
                        )
                        PhotoFilter.SEPIA -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix(
                                floatArrayOf(
                                    0.393f, 0.769f, 0.189f, 0f, 0f,
                                    0.349f, 0.686f, 0.168f, 0f, 0f,
                                    0.272f, 0.534f, 0.131f, 0f, 0f,
                                    0f,     0f,     0f,     1f, 0f
                                )
                            )
                        )
                        PhotoFilter.VIVID -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix(
                                floatArrayOf(
                                    1.25f, 0f, 0f, 0f, -10f,
                                    0f, 1.25f, 0f, 0f, -10f,
                                    0f, 0f, 1.25f, 0f, -10f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                        PhotoFilter.COOL -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix(
                                floatArrayOf(
                                    0.9f, 0f, 0f, 0f, 0f,
                                    0f, 1.0f, 0f, 0f, 0f,
                                    0f, 0f, 1.25f, 0f, 10f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                        PhotoFilter.WARM -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                            androidx.compose.ui.graphics.ColorMatrix(
                                floatArrayOf(
                                    1.2f, 0f, 0f, 0f, 15f,
                                    0f, 1.05f, 0f, 0f, 5f,
                                    0f, 0f, 0.85f, 0f, 0f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                        )
                    }

                    // 1. Draw base photo
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(drawLeft.toInt(), drawTop.toInt()),
                        dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                        colorFilter = composeFilter
                    )

                    // 2. Draw committed redactions
                    for (area in redactions) {
                        val screenRect = area.toScreenRect(imgBounds)
                        when (area.tool) {
                            RedactionTool.BLACKOUT -> {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = screenRect.topLeft,
                                    size = screenRect.size
                                )
                                drawRect(
                                    color = Color.White.copy(alpha = 0.4f),
                                    topLeft = screenRect.topLeft,
                                    size = screenRect.size,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            RedactionTool.PIXEL_BLUR -> {
                                // Frosted pixelation simulation on Canvas preview
                                drawRect(
                                    color = Color(0xFF202630).copy(alpha = 0.92f),
                                    topLeft = screenRect.topLeft,
                                    size = screenRect.size
                                )
                                // Checkerboard mosaic grid preview
                                val step = 14.dp.toPx()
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
                                    color = Color(0xFFFFD54F).copy(alpha = 0.88f),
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

                    // 3. Draw Crop Overlay or Live Dragging Preview Box
                    if (isCropMode) {
                        val cLeft = drawLeft + cropNormRect.left * drawW
                        val cTop = drawTop + cropNormRect.top * drawH
                        val cRight = drawLeft + cropNormRect.right * drawW
                        val cBottom = drawTop + cropNormRect.bottom * drawH
                        val dimColor = Color.Black.copy(alpha = 0.56f)

                        // Dim surrounding bands outside crop box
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

                    val dragStart = currentDragStart
                    val dragCurr = currentDragCurrent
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
            }
        }

        // Top App Bar Controls
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            color = VColor.Surface1.copy(alpha = 0.95f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("markup_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                }

                val hasTransformEdits = rotationCount > 0 || cropCount > 0
                val canUndo = redactions.isNotEmpty() || transformHistory.isNotEmpty()

                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        if (isCropMode) "Crop Photo" else "Photo Editor & Redact",
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        when {
                            isCropMode -> "Drag crop frame or pick preset"
                            redactions.isEmpty() && !hasTransformEdits -> "Drag to mask or use crop & rotate"
                            else -> "${redactions.size} masks" + if (hasTransformEdits) " • ${rotationCount * 90}°/${cropCount} crop" else ""
                        },
                        color = VColor.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Undo Button
                IconButton(
                    onClick = {
                        when {
                            redactions.isNotEmpty() -> {
                                redactions.removeAt(redactions.lastIndex)
                                Haptics.tick()
                                messenger.show("Redaction undone")
                            }
                            transformHistory.isNotEmpty() -> {
                                val prev = transformHistory.removeAt(transformHistory.lastIndex)
                                workingBitmap = prev.bitmap
                                redactions.clear()
                                redactions.addAll(prev.redactions)
                                rotationCount = prev.rotationCount
                                cropCount = prev.cropCount
                                isCropMode = false
                                Haptics.tick()
                                messenger.show("Transform undone")
                            }
                        }
                    },
                    enabled = canUndo,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("markup_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) VColor.TextPrimary else VColor.TextTertiary
                    )
                }

                // Clear All Button
                IconButton(
                    onClick = {
                        if (redactions.isNotEmpty()) {
                            redactions.clear()
                            Haptics.tick()
                            messenger.show("All redactions cleared")
                        } else if (hasTransformEdits && sourceBitmap != null) {
                            workingBitmap = sourceBitmap
                            transformHistory.clear()
                            rotationCount = 0
                            cropCount = 0
                            isCropMode = false
                            Haptics.tick()
                            messenger.show("Image reset to original")
                        }
                    },
                    enabled = redactions.isNotEmpty() || hasTransformEdits,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("markup_clear_button")
                ) {
                    Icon(
                        Icons.Default.LayersClear,
                        contentDescription = "Clear All",
                        tint = if (redactions.isNotEmpty() || hasTransformEdits) VColor.Danger else VColor.TextTertiary
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Save Copy Button
                Button(
                    onClick = {
                        val activeBmp = workingBitmap ?: return@Button
                        if (item == null || isSaving) return@Button
                        isSaving = true
                        coroutineScope.launch {
                            val outputBmp = withContext(Dispatchers.Default) {
                                renderFinalRedactedBitmap(activeBmp, redactions, activeFilter)
                            }
                            isSaving = false
                            onSaveRedacted(item, outputBmp)
                        }
                    },
                    enabled = !isSaving && (redactions.isNotEmpty() || activeFilter != PhotoFilter.ORIGINAL || hasTransformEdits),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White,
                        disabledContainerColor = VColor.Surface3,
                        disabledContentColor = VColor.TextTertiary
                    ),
                    shape = RoundedCornerShape(Dimens.RadiusButton),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("markup_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = VColor.TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Bottom Tool Selector Panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
            color = VColor.Surface1.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isCropMode) {
                    Text(
                        "CROP ASPECT RATIO",
                        color = VColor.TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CropAspectPreset.entries) { preset ->
                            val selected = cropAspect == preset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    Haptics.tick()
                                    workingBitmap?.let { applyAspectPresetToCrop(preset, it) }
                                },
                                label = { Text(preset.label) },
                                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = VColor.Outline,
                                    selectedBorderColor = VColor.AccentSolid
                                ),
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("crop_preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isCropMode = false },
                            shape = RoundedCornerShape(Dimens.RadiusButton),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("crop_cancel_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = VColor.TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text("Cancel", color = VColor.TextSecondary)
                        }
                        Button(
                            onClick = { commitCrop() },
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                            shape = RoundedCornerShape(Dimens.RadiusButton),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("crop_apply_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Apply Crop", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    // Transform Action Strip: Rotate 90° CW + Crop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { rotateWorkingBitmap90Cw() },
                            enabled = workingBitmap != null,
                            shape = RoundedCornerShape(Dimens.RadiusButton),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("markup_rotate_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rotate 90°", color = VColor.TextPrimary, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                Haptics.tick()
                                workingBitmap?.let { applyAspectPresetToCrop(CropAspectPreset.FREE, it) }
                                isCropMode = true
                            },
                            enabled = workingBitmap != null,
                            shape = RoundedCornerShape(Dimens.RadiusButton),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("markup_crop_button")
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Crop", color = VColor.TextPrimary, fontSize = 13.sp)
                        }
                    }

                    Text(
                        "PHOTO FILTER PRESET",
                        color = VColor.TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PhotoFilter.entries) { filter ->
                            val isSelected = activeFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    activeFilter = filter
                                    Haptics.tick()
                                },
                                label = { Text(filter.label) },
                                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = VColor.Outline,
                                    selectedBorderColor = VColor.AccentSolid
                                ),
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        "CHOOSE REDACTION STYLE",
                        color = VColor.TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pixel Blur
                        val isPixelBlur = activeTool == RedactionTool.PIXEL_BLUR
                        FilterChip(
                            selected = isPixelBlur,
                            onClick = {
                                activeTool = RedactionTool.PIXEL_BLUR
                                Haptics.tick()
                            },
                            label = { Text("Pixel Blur") },
                            leadingIcon = { Icon(Icons.Default.BlurOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isPixelBlur,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("tool_pixel_blur")
                        )

                        // Blackout Box
                        val isBlackout = activeTool == RedactionTool.BLACKOUT
                        FilterChip(
                            selected = isBlackout,
                            onClick = {
                                activeTool = RedactionTool.BLACKOUT
                                Haptics.tick()
                            },
                            label = { Text("Blackout") },
                            leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isBlackout,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("tool_blackout")
                        )

                        // Yellow Tape
                        val isTape = activeTool == RedactionTool.TAPE_YELLOW
                        FilterChip(
                            selected = isTape,
                            onClick = {
                                activeTool = RedactionTool.TAPE_YELLOW
                                Haptics.tick()
                            },
                            label = { Text("Tape Mask") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface2,
                                selectedContainerColor = Color(0xFFFFD54F),
                                selectedLabelColor = Color.Black,
                                selectedIconColor = Color.Black
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isTape,
                                borderColor = VColor.Outline,
                                selectedBorderColor = Color(0xFFB45309)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("tool_tape_mask")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Creates a high-fidelity redacted bitmap by rendering quick filters and mosaic pixelation or solid blackout
 * directly into a copy of the source full-resolution Bitmap.
 */
private fun renderFinalRedactedBitmap(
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
            PhotoFilter.SEPIA -> {
                cm.set(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f,     0f,     0f,     1f, 0f
                    )
                )
            }
            PhotoFilter.VIVID -> {
                cm.set(
                    floatArrayOf(
                        1.25f, 0f, 0f, 0f, -10f,
                        0f, 1.25f, 0f, 0f, -10f,
                        0f, 0f, 1.25f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            PhotoFilter.COOL -> {
                cm.set(
                    floatArrayOf(
                        0.9f, 0f, 0f, 0f, 0f,
                        0f, 1.0f, 0f, 0f, 0f,
                        0f, 0f, 1.25f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            PhotoFilter.WARM -> {
                cm.set(
                    floatArrayOf(
                        1.2f, 0f, 0f, 0f, 15f,
                        0f, 1.05f, 0f, 0f, 5f,
                        0f, 0f, 0.85f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            else -> {}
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

        when (area.tool) {
            RedactionTool.BLACKOUT -> {
                canvas.drawRect(left, top, right, bottom, blackoutPaint)
            }
            RedactionTool.TAPE_YELLOW -> {
                canvas.drawRect(left, top, right, bottom, tapePaint)
                canvas.drawRect(left, top, right, bottom, tapeBorder)
            }
            RedactionTool.PIXEL_BLUR -> {
                try {
                    // Extract sub-bitmap, scale down drastically, scale back up with bilinear filtering off
                    val cropLeft = left.toInt().coerceIn(0, result.width - 1)
                    val cropTop = top.toInt().coerceIn(0, result.height - 1)
                    val cropW = rectWidth.coerceAtMost(result.width - cropLeft)
                    val cropH = rectHeight.coerceAtMost(result.height - cropTop)

                    if (cropW > 4 && cropH > 4) {
                        val sub = Bitmap.createBitmap(result, cropLeft, cropTop, cropW, cropH)
                        val pixelFactor = max(4, (cropW / 14))
                        val smallW = max(1, cropW / pixelFactor)
                        val smallH = max(1, cropH / pixelFactor)
                        val small = Bitmap.createScaledBitmap(sub, smallW, smallH, false)
                        val pixelated = Bitmap.createScaledBitmap(small, cropW, cropH, false)

                        canvas.drawBitmap(pixelated, cropLeft.toFloat(), cropTop.toFloat(), null)
                        sub.recycle()
                        small.recycle()
                        pixelated.recycle()
                    } else {
                        canvas.drawRect(left, top, right, bottom, blackoutPaint)
                    }
                } catch (e: Exception) {
                    DiagLog.w("PhotoMarkup", "Pixelate redaction fallback: ${e.javaClass.simpleName}")
                    canvas.drawRect(left, top, right, bottom, blackoutPaint)
                }
            }
        }
    }
    return result
}
