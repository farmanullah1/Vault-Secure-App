package com.example.ui.screens.pdf

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid

enum class PdfColorFilterMode(val label: String) {
    NORMAL("Original"),
    NIGHT_INVERT("Dark"),
    WARM_SEPIA("Sepia");

    fun next(): PdfColorFilterMode = when (this) {
        NORMAL -> NIGHT_INVERT
        NIGHT_INVERT -> WARM_SEPIA
        WARM_SEPIA -> NORMAL
    }

    @Composable
    fun localizedLabel(): String = when (this) {
        NORMAL -> stringResource(R.string.pdf_mode_original)
        NIGHT_INVERT -> stringResource(R.string.pdf_mode_dark)
        WARM_SEPIA -> stringResource(R.string.pdf_mode_sepia)
    }
}

fun pdfColorFilterFor(mode: PdfColorFilterMode): ColorFilter? = when (mode) {
    PdfColorFilterMode.NORMAL -> null
    PdfColorFilterMode.NIGHT_INVERT -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    PdfColorFilterMode.WARM_SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.96f, 0f, 0f, 0f, 8f,
                0f, 0.90f, 0f, 0f, 4f,
                0f, 0f, 0.74f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

@Composable
internal fun PdfPageCard(
    pageIndex: Int,
    pdfController: SerializedPdfController,
    cachedBitmap: Bitmap?,
    filterMode: PdfColorFilterMode,
    isRedactMode: Boolean = false,
    activeTool: PdfRedactionTool = PdfRedactionTool.BLACKOUT,
    pageRedactions: PdfPageRedactions? = null,
    onAddBox: (PdfRedactionBox) -> Unit = {},
    onAddStroke: (PdfInkStroke) -> Unit = {},
    onMoveTextStamp: (Int, Float, Float) -> Unit = { _, _, _ -> },
    onTapTextStamp: (Int) -> Unit = {},
    onBitmapRendered: (Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var pageError by remember { mutableStateOf(false) }
    var pageRetryNonce by remember { mutableIntStateOf(0) }
    var dragStart by remember(pageIndex, isRedactMode) { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember(pageIndex, isRedactMode) { mutableStateOf<Offset?>(null) }
    val activeStrokePts = remember(pageIndex, isRedactMode) { mutableStateListOf<Pair<Float, Float>>() }
    val accentColor = VColor.AccentSolid

    LaunchedEffect(isRedactMode) {
        if (isRedactMode) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    LaunchedEffect(pageIndex, pdfController, cachedBitmap, pageRetryNonce) {
        if (cachedBitmap == null) {
            pageError = false
            val rendered = pdfController.renderFullPage(pageIndex)
            if (rendered != null) {
                onBitmapRendered(rendered)
            } else {
                pageError = true
            }
        }
    }

    val pageSurfaceColor = when (filterMode) {
        PdfColorFilterMode.NORMAL -> Color.White
        PdfColorFilterMode.NIGHT_INVERT -> Color(0xFF141416)
        PdfColorFilterMode.WARM_SEPIA -> Color(0xFFF4ECD8)
    }
    val accentBColor = VColor.AccentB

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .background(pageSurfaceColor)
            .pointerInput(isRedactMode) {
                if (!isRedactMode) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        if (scale > 1f) {
                            offset += pan
                        } else {
                            offset = Offset.Zero
                        }
                    }
                }
            }
            .testTag("pdf_page_$pageIndex")
    ) {
        val safeBmp = cachedBitmap?.takeIf { !it.isRecycled }
        if (safeBmp != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(safeBmp.width.toFloat() / safeBmp.height.toFloat())
            ) {
                Image(
                    bitmap = safeBmp.asImageBitmap(),
                    contentDescription = "PDF Page ${pageIndex + 1}",
                    colorFilter = pdfColorFilterFor(filterMode),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
                if (isRedactMode || (pageRedactions != null && !pageRedactions.isEmpty)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .then(
                                if (isRedactMode) {
                                    Modifier.pointerInput(pageIndex, activeTool) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                if (activeTool == PdfRedactionTool.INK_PEN) {
                                                    activeStrokePts.clear()
                                                    val nx = (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    activeStrokePts.add(nx to ny)
                                                } else {
                                                    dragStart = start
                                                    dragCurrent = start
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val pos = change.position
                                                if (activeTool == PdfRedactionTool.INK_PEN) {
                                                    val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    activeStrokePts.add(nx to ny)
                                                } else {
                                                    dragCurrent = Offset(
                                                        pos.x.coerceIn(0f, size.width.toFloat()),
                                                        pos.y.coerceIn(0f, size.height.toFloat())
                                                    )
                                                }
                                            },
                                            onDragEnd = {
                                                val w = size.width.coerceAtLeast(1).toFloat()
                                                val h = size.height.coerceAtLeast(1).toFloat()
                                                if (activeTool == PdfRedactionTool.INK_PEN) {
                                                    if (activeStrokePts.size >= 2) {
                                                        onAddStroke(PdfInkStroke(points = activeStrokePts.toList()))
                                                    }
                                                    activeStrokePts.clear()
                                                } else {
                                                    val s = dragStart
                                                    val e = dragCurrent
                                                    if (s != null && e != null && abs(e.x - s.x) > 10f && abs(e.y - s.y) > 10f) {
                                                        onAddBox(
                                                            PdfRedactionBox(
                                                                left = (min(s.x, e.x) / w).coerceIn(0f, 1f),
                                                                top = (min(s.y, e.y) / h).coerceIn(0f, 1f),
                                                                right = (max(s.x, e.x) / w).coerceIn(0f, 1f),
                                                                bottom = (max(s.y, e.y) / h).coerceIn(0f, 1f),
                                                                tool = activeTool
                                                            )
                                                        )
                                                    }
                                                    dragStart = null
                                                    dragCurrent = null
                                                }
                                            },
                                            onDragCancel = {
                                                dragStart = null
                                                dragCurrent = null
                                                activeStrokePts.clear()
                                            }
                                        )
                                    }
                                } else Modifier
                            )
                    ) {
                        drawPdfPageRedactions(
                            edits = pageRedactions,
                            activeTool = activeTool,
                            dragStart = dragStart,
                            dragCurrent = dragCurrent,
                            activeStrokePoints = activeStrokePts,
                            accentColor = accentColor,
                            accentBColor = accentBColor
                        )
                    }
                    if (isRedactMode && pageRedactions != null && pageRedactions.textStamps.isNotEmpty()) {
                        val pageW = this@BoxWithConstraints.constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val pageH = (pageW * safeBmp.height.toFloat() / safeBmp.width.toFloat()).coerceAtLeast(1f)
                        val dragDesc = stringResource(R.string.pdf_annotate_drag_handle_cd)
                        val currentOnMove by rememberUpdatedState(onMoveTextStamp)
                        val currentOnTap by rememberUpdatedState(onTapTextStamp)
                        pageRedactions.textStamps.forEachIndexed { idx, stamp ->
                            val latestStamp by rememberUpdatedState(stamp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (stamp.xNorm * pageW - 24f).roundToInt(),
                                            (stamp.yNorm * pageH - 44f).roundToInt()
                                        )
                                    }
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accentColor.copy(alpha = 0.88f))
                                    .semantics { contentDescription = dragDesc }
                                    .pointerInput(pageIndex, idx) {
                                        detectTapGestures { currentOnTap(idx) }
                                    }
                                    .pointerInput(pageIndex, idx, pageW, pageH) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val nx = latestStamp.xNorm + dragAmount.x / pageW
                                            val ny = latestStamp.yNorm + dragAmount.y / pageH
                                            currentOnMove(idx, nx, ny)
                                        }
                                    }
                                    .testTag("pdf_stamp_handle_${pageIndex}_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenWith,
                                    contentDescription = null,
                                    tint = onAccentSolid(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (pageError) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(VColor.Surface2)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = VColor.Warning,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.pdf_page_render_error_fmt, pageIndex + 1),
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { pageRetryNonce++ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pdf_retry_page))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = VColor.AccentA,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
