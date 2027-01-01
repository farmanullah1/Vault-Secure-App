package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.screens.markup.CropAspectPreset
import com.example.ui.screens.markup.EditorTab
import com.example.ui.screens.markup.FreehandStroke
import com.example.ui.screens.markup.MarkupCropResult
import com.example.ui.screens.markup.MarkupDrawMode
import com.example.ui.screens.markup.MarkupHistorySnapshot
import com.example.ui.screens.markup.PhotoAdjustments
import com.example.ui.screens.markup.PhotoFilter
import com.example.ui.screens.markup.PhotoMarkupBottomPanel
import com.example.ui.screens.markup.PhotoMarkupErrorState
import com.example.ui.screens.markup.PhotoMarkupLoadingState
import com.example.ui.screens.markup.PhotoMarkupTopBar
import com.example.ui.screens.markup.PhotoMarkupViewportCanvas
import com.example.ui.screens.markup.PhotoSaveChoiceDialog
import com.example.ui.screens.markup.RedactionArea
import com.example.ui.screens.markup.RedactionTool
import com.example.ui.screens.markup.ResizePreset
import com.example.ui.screens.markup.computeAspectPresetCropRect
import com.example.ui.screens.markup.cropBitmapSafe
import com.example.ui.screens.markup.decodeMarkupBitmap
import com.example.ui.screens.markup.flipBitmapSafe
import com.example.ui.screens.markup.flipRedactionAreasHorizontal
import com.example.ui.screens.markup.flipRedactionAreasVertical
import com.example.ui.screens.markup.flipStrokesHorizontal
import com.example.ui.screens.markup.flipStrokesVertical
import com.example.ui.screens.markup.remapRedactionAreasForCrop
import com.example.ui.screens.markup.remapStrokesForCrop
import com.example.ui.screens.markup.renderFinalEditedBitmap
import com.example.ui.screens.markup.rotateBitmapSafe
import com.example.ui.screens.markup.rotateRedactionAreas90Ccw
import com.example.ui.screens.markup.rotateRedactionAreas90Cw
import com.example.ui.screens.markup.rotateStrokes90Ccw
import com.example.ui.screens.markup.rotateStrokes90Cw
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Non-destructive Photo Studio: Rotate/Flip/Crop, Filters, Tone Adjustments,
 * Redaction Masks, Freehand Ink & Mosaic Brush, Resize, Undo/Redo, and Save Copy/Replace.
 */
@Composable
fun PhotoMarkupScreen(
    item: VaultMediaItem?,
    onBack: () -> Unit,
    onSaveRedacted: ((VaultMediaItem, Bitmap) -> Unit)? = null,
    onSaveEdited: ((VaultMediaItem, Bitmap, Boolean) -> Unit)? = null,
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
    var showSaveChoiceDialog by remember { mutableStateOf(false) }

    var activeTab by remember { mutableStateOf(EditorTab.DRAW_MASK) }
    var drawMode by remember { mutableStateOf(MarkupDrawMode.BOX_PIXEL_BLUR) }
    var penColorArgb by remember { mutableLongStateOf(0xFFEF4444L) }
    var activeFilter by remember { mutableStateOf(PhotoFilter.ORIGINAL) }
    var adjustments by remember { mutableStateOf(PhotoAdjustments()) }
    var resizePreset by remember { mutableStateOf(ResizePreset.ORIGINAL) }
    var redactionStrength by remember { mutableFloatStateOf(0.85f) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    val redactions = remember { mutableStateListOf<RedactionArea>() }
    val strokes = remember { mutableStateListOf<FreehandStroke>() }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    val undoStack = remember { mutableStateListOf<MarkupHistorySnapshot>() }
    val redoStack = remember { mutableStateListOf<MarkupHistorySnapshot>() }
    var rotationDegrees by remember { mutableIntStateOf(0) }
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
        val bmp = decodeMarkupBitmap(context, item)
        sourceBitmap = bmp
        workingBitmap = bmp
        redactions.clear()
        strokes.clear()
        activeStrokePoints.clear()
        undoStack.clear()
        redoStack.clear()
        activeFilter = PhotoFilter.ORIGINAL
        adjustments = PhotoAdjustments()
        resizePreset = ResizePreset.ORIGINAL
        rotationDegrees = 0
        cropCount = 0
        isCropMode = false
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            undoStack.clear()
            redoStack.clear()
            workingBitmap = null
            sourceBitmap = null
        }
    }

    fun captureSnapshot(): MarkupHistorySnapshot? {
        val bmp = workingBitmap?.takeUnless { it.isRecycled } ?: return null
        return MarkupHistorySnapshot(
            bitmap = bmp,
            redactions = redactions.toList(),
            strokes = strokes.toList(),
            filter = activeFilter,
            adjustments = adjustments,
            resizePreset = resizePreset,
            rotationDegrees = rotationDegrees,
            cropCount = cropCount
        )
    }

    fun pushUndoSnapshot() {
        val snap = captureSnapshot() ?: return
        undoStack.add(snap)
        if (undoStack.size > 8) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun restoreSnapshot(snap: MarkupHistorySnapshot) {
        workingBitmap = snap.bitmap
        redactions.clear(); redactions.addAll(snap.redactions)
        strokes.clear(); strokes.addAll(snap.strokes)
        activeFilter = snap.filter
        adjustments = snap.adjustments
        resizePreset = snap.resizePreset
        rotationDegrees = snap.rotationDegrees
        cropCount = snap.cropCount
        isCropMode = false
    }

    fun applyAspectPreset(preset: CropAspectPreset, bmp: Bitmap) {
        cropAspect = preset
        cropNormRect = computeAspectPresetCropRect(preset, bmp.width, bmp.height)
    }

    fun rotateWorkingBitmap(degrees: Float) {
        val current = workingBitmap?.takeUnless { it.isRecycled } ?: return
        val rotated = rotateBitmapSafe(current, degrees) ?: run {
            messenger.show(context.getString(com.example.R.string.w4_markup_rotate_oom), isError = true)
            return
        }
        pushUndoSnapshot()
        val rotatedAreas = if (degrees > 0f) rotateRedactionAreas90Cw(redactions) else rotateRedactionAreas90Ccw(redactions)
        val rotatedStrokes = if (degrees > 0f) rotateStrokes90Cw(strokes) else rotateStrokes90Ccw(strokes)
        redactions.clear(); redactions.addAll(rotatedAreas)
        strokes.clear(); strokes.addAll(rotatedStrokes)
        workingBitmap = rotated
        rotationDegrees += degrees.toInt()
        isCropMode = false
        messenger.show(context.getString(if (degrees > 0f) com.example.R.string.w4_markup_rotate_cw else com.example.R.string.w4_markup_rotate_ccw))
    }

    fun flipWorkingBitmap(horizontal: Boolean) {
        val current = workingBitmap?.takeUnless { it.isRecycled } ?: return
        val flipped = flipBitmapSafe(current, horizontal) ?: run {
            messenger.show(context.getString(com.example.R.string.w4_markup_flip_oom), isError = true)
            return
        }
        pushUndoSnapshot()
        val flippedAreas = if (horizontal) flipRedactionAreasHorizontal(redactions) else flipRedactionAreasVertical(redactions)
        val flippedStrokes = if (horizontal) flipStrokesHorizontal(strokes) else flipStrokesVertical(strokes)
        redactions.clear(); redactions.addAll(flippedAreas)
        strokes.clear(); strokes.addAll(flippedStrokes)
        workingBitmap = flipped
        isCropMode = false
        messenger.show(context.getString(if (horizontal) com.example.R.string.w4_markup_flip_h else com.example.R.string.w4_markup_flip_v))
    }

    fun commitCrop() {
        val current = workingBitmap?.takeUnless { it.isRecycled } ?: return
        when (val result = cropBitmapSafe(current, cropNormRect)) {
            MarkupCropResult.TooSmall -> messenger.show(context.getString(com.example.R.string.w4_markup_crop_small), isError = true)
            MarkupCropResult.OutOfMemory -> messenger.show(context.getString(com.example.R.string.w4_markup_crop_oom), isError = true)
            is MarkupCropResult.Success -> {
                Haptics.tick()
                pushUndoSnapshot()
                val remappedAreas = remapRedactionAreasForCrop(redactions, cropNormRect)
                val remappedStrokes = remapStrokesForCrop(strokes, cropNormRect)
                redactions.clear(); redactions.addAll(remappedAreas)
                strokes.clear(); strokes.addAll(remappedStrokes)
                workingBitmap = result.bitmap
                cropCount++
                isCropMode = false
                messenger.show(context.getString(com.example.R.string.w4_markup_cropped_fmt, result.width, result.height))
            }
        }
    }

    fun activeBoxTool(): RedactionTool = when (drawMode) {
        MarkupDrawMode.BOX_BLACKOUT -> RedactionTool.BLACKOUT
        MarkupDrawMode.BOX_TAPE_YELLOW -> RedactionTool.TAPE_YELLOW
        else -> RedactionTool.PIXEL_BLUR
    }

    fun performSave(replaceOriginal: Boolean) {
        val activeBmp = workingBitmap ?: return
        if (item == null || isSaving) return
        showSaveChoiceDialog = false
        isSaving = true
        coroutineScope.launch {
            val outputBmp = withContext(Dispatchers.Default) {
                renderFinalEditedBitmap(
                    source = activeBmp,
                    redactions = redactions.toList(),
                    strokes = strokes.toList(),
                    filter = activeFilter,
                    adjustments = adjustments,
                    resizePreset = resizePreset
                )
            }
            isSaving = false
            if (onSaveEdited != null) {
                onSaveEdited(item, outputBmp, replaceOriginal)
            } else {
                onSaveRedacted?.invoke(item, outputBmp)
            }
        }
    }

    val working = workingBitmap
    Box(modifier = modifier.fillMaxSize().background(VColor.Bg)) {
        if (isLoading) {
            PhotoMarkupLoadingState(modifier = Modifier.align(Alignment.Center))
        } else if (working == null) {
            PhotoMarkupErrorState(
                canRetry = item != null,
                onRetry = { retryNonce++ },
                onBack = onBack,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val displayBmp = if (isComparingOriginal) (sourceBitmap ?: working) else working
            PhotoMarkupViewportCanvas(
                working = working,
                displayBmp = displayBmp,
                drawMode = drawMode,
                penColorArgb = penColorArgb,
                redactionStrength = redactionStrength,
                isCropMode = isCropMode,
                cropAspect = cropAspect,
                cropNormRect = cropNormRect,
                onCropRectChange = { cropNormRect = it },
                isComparingOriginal = isComparingOriginal,
                activeFilter = activeFilter,
                adjustments = adjustments,
                redactions = redactions,
                strokes = strokes,
                activeStrokePoints = activeStrokePoints,
                currentDragStart = currentDragStart,
                currentDragCurrent = currentDragCurrent,
                onDragStartChange = { currentDragStart = it },
                onDragCurrentChange = { currentDragCurrent = it },
                activeBoxTool = ::activeBoxTool,
                onCommitStroke = { stroke ->
                    pushUndoSnapshot()
                    strokes.add(stroke)
                },
                onCommitRedaction = { area ->
                    pushUndoSnapshot()
                    redactions.add(area)
                }
            )
        }

        val normalizedDeg = ((rotationDegrees % 360) + 360) % 360
        val hasTransformEdits = normalizedDeg != 0 || cropCount > 0 || (workingBitmap != null && sourceBitmap != null && workingBitmap !== sourceBitmap)
        val hasAnyEdits = redactions.isNotEmpty() || strokes.isNotEmpty() || hasTransformEdits ||
            activeFilter != PhotoFilter.ORIGINAL || !adjustments.isDefault || resizePreset != ResizePreset.ORIGINAL

        PhotoMarkupTopBar(
            isCropMode = isCropMode,
            redactionCount = redactions.size,
            strokeCount = strokes.size,
            rotationDegrees = rotationDegrees,
            cropCount = cropCount,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            hasEdits = hasAnyEdits,
            canSave = hasAnyEdits,
            isSaving = isSaving,
            isComparingOriginal = isComparingOriginal,
            onCompareHoldChanged = { isComparingOriginal = it },
            onBack = onBack,
            onUndo = {
                if (undoStack.isNotEmpty()) {
                    captureSnapshot()?.let { redoStack.add(it) }
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    restoreSnapshot(prev)
                    Haptics.tick()
                    messenger.show(context.getString(com.example.R.string.w4_markup_undid))
                }
            },
            onRedo = {
                if (redoStack.isNotEmpty()) {
                    captureSnapshot()?.let { undoStack.add(it) }
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    restoreSnapshot(next)
                    Haptics.tick()
                    messenger.show(context.getString(com.example.R.string.w4_markup_redid))
                }
            },
            onClearAll = {
                val orig = sourceBitmap ?: return@PhotoMarkupTopBar
                pushUndoSnapshot()
                workingBitmap = orig
                redactions.clear()
                strokes.clear()
                activeFilter = PhotoFilter.ORIGINAL
                adjustments = PhotoAdjustments()
                resizePreset = ResizePreset.ORIGINAL
                rotationDegrees = 0
                cropCount = 0
                isCropMode = false
                Haptics.tick()
                messenger.show(context.getString(com.example.R.string.w4_markup_reset_all))
            },
            onSave = {
                if (workingBitmap != null && item != null && !isSaving) {
                    showSaveChoiceDialog = true
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        PhotoMarkupBottomPanel(
            isCropMode = isCropMode,
            cropAspect = cropAspect,
            activeTab = activeTab,
            activeFilter = activeFilter,
            adjustments = adjustments,
            drawMode = drawMode,
            penColorArgb = penColorArgb,
            redactionStrength = redactionStrength,
            resizePreset = resizePreset,
            sourceWidth = workingBitmap?.width ?: 0,
            sourceHeight = workingBitmap?.height ?: 0,
            hasBitmap = workingBitmap != null,
            onSelectTab = { activeTab = it },
            onSelectCropPreset = { preset -> workingBitmap?.let { applyAspectPreset(preset, it) } },
            onCancelCrop = { isCropMode = false },
            onApplyCrop = { commitCrop() },
            onRotateCcw = { rotateWorkingBitmap(-90f) },
            onRotateCw = { rotateWorkingBitmap(90f) },
            onFlipH = { flipWorkingBitmap(horizontal = true) },
            onFlipV = { flipWorkingBitmap(horizontal = false) },
            onEnterCrop = {
                Haptics.tick()
                workingBitmap?.let { applyAspectPreset(CropAspectPreset.FREE, it) }
                isCropMode = true
            },
            onAdjustmentsChange = { adjustments = it },
            onSelectFilter = {
                if (activeFilter != it) {
                    pushUndoSnapshot()
                    activeFilter = it
                }
            },
            onSelectDrawMode = { drawMode = it },
            onSelectPenColor = { penColorArgb = it },
            onRedactionStrengthChange = { redactionStrength = it },
            onSelectResizePreset = {
                if (resizePreset != it) {
                    pushUndoSnapshot()
                    resizePreset = it
                }
            },
            onAddQuickRedaction = { l, t, r, b ->
                pushUndoSnapshot()
                redactions.add(
                    RedactionArea(
                        normalizedLeft = l,
                        normalizedTop = t,
                        normalizedRight = r,
                        normalizedBottom = b,
                        tool = activeBoxTool(),
                        strength = redactionStrength
                    )
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showSaveChoiceDialog) {
            PhotoSaveChoiceDialog(
                onSaveNewCopy = { performSave(replaceOriginal = false) },
                onReplaceOriginal = { performSave(replaceOriginal = true) },
                onDismiss = { showSaveChoiceDialog = false }
            )
        }
    }
}
