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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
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

/**
 * Interactive Photo Markup, Quick Filters & Privacy Redaction tool.
 * Enables zero-leak in-app face blurring, blackout censoring, color tone grading,
 * and privacy masking before sharing or keeping in safe storage.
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
    var isLoading by remember { mutableStateOf(true) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(RedactionTool.PIXEL_BLUR) }
    var activeFilter by remember { mutableStateOf(PhotoFilter.ORIGINAL) }

    val redactions = remember { mutableStateListOf<RedactionArea>() }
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
                val uri = Uri.parse(item.uriString)
                val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
                if (bmp == null) {
                    DiagLog.w("PhotoMarkup", "Bitmap decode returned null id=${item.id}")
                }
                sourceBitmap = bmp
            } catch (e: Exception) {
                DiagLog.e("PhotoMarkup", "Image decode failed id=${item.id}", e)
                sourceBitmap = null
            } finally {
                isLoading = false
            }
        }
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
        } else if (sourceBitmap == null) {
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
            val bmp = sourceBitmap!!

            // Viewport BoxWithConstraints with cutout and overlay bar clearance
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 68.dp, bottom = 148.dp)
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
                        .pointerInput(bmp, activeTool) {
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
                                            // Convert to normalized coordinates relative to image bounds
                                            val normL = ((leftPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                            val normR = ((rightPx - drawLeft) / drawW).coerceIn(0f, 1f)
                                            val normT = ((topPx - drawTop) / drawH).coerceIn(0f, 1f)
                                            val normB = ((bottomPx - drawTop) / drawH).coerceIn(0f, 1f)

                                            if (normR > normL && normB > normT) {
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

                    // 3. Draw live dragging preview box
                    val dragStart = currentDragStart
                    val dragCurr = currentDragCurrent
                    if (dragStart != null && dragCurr != null) {
                        val liveLeft = min(dragStart.x, dragCurr.x)
                        val liveTop = min(dragStart.y, dragCurr.y)
                        val liveW = max(1f, (max(dragStart.x, dragCurr.x) - liveLeft))
                        val liveH = max(1f, (max(dragStart.y, dragCurr.y) - liveTop))

                        drawRect(
                            color = when (activeTool) {
                                RedactionTool.BLACKOUT -> Color.Black.copy(alpha = 0.7f)
                                RedactionTool.PIXEL_BLUR -> accentSolidColor.copy(alpha = 0.4f)
                                RedactionTool.TAPE_YELLOW -> Color(0xFFFFD54F).copy(alpha = 0.5f)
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

                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text("Privacy Redaction", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (redactions.isEmpty()) "Drag on photo to mask" else "${redactions.size} redactions applied",
                        color = VColor.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Undo Button
                IconButton(
                    onClick = {
                        if (redactions.isNotEmpty()) {
                            redactions.removeAt(redactions.lastIndex)
                            Haptics.tick()
                            messenger.show("Redaction undone")
                        }
                    },
                    enabled = redactions.isNotEmpty(),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("markup_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (redactions.isNotEmpty()) VColor.TextPrimary else VColor.TextTertiary
                    )
                }

                // Clear All Button
                IconButton(
                    onClick = {
                        if (redactions.isNotEmpty()) {
                            redactions.clear()
                            Haptics.tick()
                            messenger.show("All redactions cleared")
                        }
                    },
                    enabled = redactions.isNotEmpty(),
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("markup_clear_button")
                ) {
                    Icon(
                        Icons.Default.LayersClear,
                        contentDescription = "Clear All",
                        tint = if (redactions.isNotEmpty()) VColor.Danger else VColor.TextTertiary
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Save Copy Button
                Button(
                    onClick = {
                        if (item == null || sourceBitmap == null || isSaving) return@Button
                        isSaving = true
                        coroutineScope.launch {
                            val originalBmp = sourceBitmap!!
                            val outputBmp = withContext(Dispatchers.Default) {
                                renderFinalRedactedBitmap(originalBmp, redactions, activeFilter)
                            }
                            isSaving = false
                            onSaveRedacted(item, outputBmp)
                        }
                    },
                    enabled = !isSaving && (redactions.isNotEmpty() || activeFilter != PhotoFilter.ORIGINAL),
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
                        Text("Save Copy", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
            color = VColor.Surface1.copy(alpha = 0.95f),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
