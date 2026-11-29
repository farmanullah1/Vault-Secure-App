package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.ui.screens.markup.CropAspectPreset
import com.example.ui.screens.markup.PhotoFilter
import com.example.ui.screens.markup.PhotoMarkupBottomPanel
import com.example.ui.screens.markup.PhotoMarkupTopBar
import com.example.ui.screens.markup.RedactionArea
import com.example.ui.screens.markup.RedactionTool
import com.example.ui.screens.markup.computeAspectPresetCropRect
import com.example.ui.screens.markup.drawCropAndDragOverlay
import com.example.ui.screens.markup.drawRedactionOverlays
import com.example.ui.screens.markup.photoFilterColorFilter
import com.example.ui.screens.markup.remapRedactionAreasForCrop
import com.example.ui.screens.markup.renderFinalRedactedBitmap
import com.example.ui.screens.markup.rotateRedactionAreas90Cw
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private data class MarkupHistorySnapshot(
    val bitmap: Bitmap,
    val redactions: List<RedactionArea>,
    val rotationCount: Int,
    val cropCount: Int
)

/**
 * Interactive Photo Markup, Quick Filters, Rotate/Crop & Privacy Redaction tool.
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
    var redactionStrength by remember { mutableFloatStateOf(0.85f) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    val redactions = remember { mutableStateListOf<RedactionArea>() }
    val transformHistory = remember { mutableStateListOf<MarkupHistorySnapshot>() }
    var rotationCount by remember { mutableIntStateOf(0) }
    var cropCount by remember { mutableIntStateOf(0) }

    var isCropMode by remember { mutableStateOf(false) }
    var cropAspect by remember { mutableStateOf(CropAspectPreset.FREE) }
    var cropNormRect by remember { mutableStateOf(Rect(0.1f, 0.1f, 0.9f, 0.9f)) }
    var currentDragStart by remember { mutableStateOf<Offset?>(null) }
    var currentDragCurrent by remember { mutableStateOf<Offset?>(null) }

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

    fun applyAspectPreset(preset: CropAspectPreset, bmp: Bitmap) {
        cropAspect = preset
        cropNormRect = computeAspectPresetCropRect(preset, bmp.width, bmp.height)
    }

    fun rotateWorkingBitmap90Cw() {
        val current = workingBitmap ?: return
        Haptics.tick()
        transformHistory.add(MarkupHistorySnapshot(current, redactions.toList(), rotationCount, cropCount))
        val matrix = android.graphics.Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
        val rotatedAreas = rotateRedactionAreas90Cw(redactions)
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
        transformHistory.add(MarkupHistorySnapshot(current, redactions.toList(), rotationCount, cropCount))
        val cropped = Bitmap.createBitmap(current, pxL, pxT, pxW, pxH)
        val remappedAreas = remapRedactionAreasForCrop(redactions, cropNormRect)
        redactions.clear()
        redactions.addAll(remappedAreas)
        workingBitmap = cropped
        cropCount++
        isCropMode = false
        messenger.show("Cropped to ${pxW}×${pxH}")
    }

    Box(modifier = modifier.fillMaxSize().background(VColor.Bg)) {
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
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Clear, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(48.dp))
                Text("Unable to load image", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (item != null) {
                        Button(
                            onClick = { retryNonce++ },
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("markup_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                    OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Go Back", color = VColor.TextPrimary)
                    }
                }
            }
        } else {
            val working = workingBitmap!!
            val displayBmp = if (isComparingOriginal) (sourceBitmap ?: working) else working
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 68.dp, bottom = 252.dp)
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

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(working, activeTool, redactionStrength, isCropMode, cropAspect) {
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
                                                        val bmpAspect = working.width.toFloat() / working.height.toFloat().coerceAtLeast(1f)
                                                        val normRatio = ratio / bmpAspect
                                                        val w = (normR - normL).coerceAtLeast(0.08f)
                                                        val h = (w / normRatio).coerceAtMost(1f - normT)
                                                        val clampedW = (h * normRatio).coerceAtMost(1f - normL)
                                                        cropNormRect = Rect(normL, normT, normL + clampedW, normT + h)
                                                    }
                                                    Haptics.tick()
                                                }
                                            } else if (normR > normL && normB > normT) {
                                                redactions.add(RedactionArea(normL, normT, normR, normB, activeTool, redactionStrength))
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
                    drawImage(
                        image = displayBmp.asImageBitmap(),
                        dstOffset = IntOffset(drawLeft.toInt(), drawTop.toInt()),
                        dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                        colorFilter = if (isComparingOriginal) null else photoFilterColorFilter(activeFilter)
                    )
                    if (!isComparingOriginal) {
                        drawRedactionOverlays(redactions, imgBounds, accentSolidColor)
                        drawCropAndDragOverlay(
                            isCropMode = isCropMode,
                            cropNormRect = cropNormRect,
                            drawLeft = drawLeft,
                            drawTop = drawTop,
                            drawW = drawW,
                            drawH = drawH,
                            accentSolidColor = accentSolidColor,
                            activeTool = activeTool,
                            dragStart = currentDragStart,
                            dragCurr = currentDragCurrent
                        )
                    }
                }
            }
        }

        val hasTransformEdits = rotationCount > 0 || cropCount > 0
        PhotoMarkupTopBar(
            isCropMode = isCropMode,
            redactionCount = redactions.size,
            rotationCount = rotationCount,
            cropCount = cropCount,
            canUndo = redactions.isNotEmpty() || transformHistory.isNotEmpty(),
            hasEdits = redactions.isNotEmpty() || hasTransformEdits,
            canSave = redactions.isNotEmpty() || activeFilter != PhotoFilter.ORIGINAL || hasTransformEdits,
            isSaving = isSaving,
            isComparingOriginal = isComparingOriginal,
            onCompareHoldChanged = { isComparingOriginal = it },
            onBack = onBack,
            onUndo = {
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
            onClearAll = {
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
            onSave = {
                val activeBmp = workingBitmap ?: return@PhotoMarkupTopBar
                if (item == null || isSaving) return@PhotoMarkupTopBar
                isSaving = true
                coroutineScope.launch {
                    val outputBmp = withContext(Dispatchers.Default) {
                        renderFinalRedactedBitmap(activeBmp, redactions, activeFilter)
                    }
                    isSaving = false
                    onSaveRedacted(item, outputBmp)
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        PhotoMarkupBottomPanel(
            isCropMode = isCropMode,
            cropAspect = cropAspect,
            activeFilter = activeFilter,
            activeTool = activeTool,
            redactionStrength = redactionStrength,
            hasBitmap = workingBitmap != null,
            onSelectCropPreset = { preset -> workingBitmap?.let { applyAspectPreset(preset, it) } },
            onCancelCrop = { isCropMode = false },
            onApplyCrop = { commitCrop() },
            onRotate90 = { rotateWorkingBitmap90Cw() },
            onEnterCrop = {
                Haptics.tick()
                workingBitmap?.let { applyAspectPreset(CropAspectPreset.FREE, it) }
                isCropMode = true
            },
            onSelectFilter = { activeFilter = it },
            onSelectTool = { activeTool = it },
            onRedactionStrengthChange = { redactionStrength = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
