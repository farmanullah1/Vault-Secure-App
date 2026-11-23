package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.EphemeralShareBridge
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.PhoneLockGuard
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ZoomableImage per Code Pack I1. Double-tap zoom (2.8x), pinch zoom (1x..8x),
 * pan offset bounding, and pointer event consumption only while scaled > 1.05x.
 */
@Composable
fun ZoomableImage(
    model: Any?,
    onZoomChange: (Boolean) -> Unit,
    onScaleChange: (Float) -> Unit = {},
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    mediaId: Long = -1L
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var loadFailed by remember(model) { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val animScale by animateFloatAsState(scale, Motion.spring(), label = "zoom")

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.8f
                            offset = (Offset(size.width / 2f, size.height / 2f) - tap) * 1.8f
                        }
                        onZoomChange(scale > 1.05f)
                        onScaleChange(scale)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val ev = awaitPointerEvent()
                        val zoom = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        val newScale = (scale * zoom).coerceIn(1f, 8f)
                        if (newScale > 1f || scale > 1f) {
                            scale = newScale
                            val maxX = (size.width * (scale - 1f)) / 2f
                            val maxY = (size.height * (scale - 1f)) / 2f
                            offset = Offset(
                                (offset.x + pan.x * scale).coerceIn(-maxX, maxX),
                                (offset.y + pan.y * scale).coerceIn(-maxY, maxY)
                            )
                            // Consume pointer events only while zoomed so the parent HorizontalPager can swipe at 1x
                            ev.changes.forEach { it.consume() }
                            onZoomChange(scale > 1.05f)
                            onScaleChange(scale)
                        }
                    } while (ev.changes.any { it.pressed })

                    if (scale <= 1.02f) {
                        scale = 1f
                        offset = Offset.Zero
                        onZoomChange(false)
                        onScaleChange(1f)
                    }
                }
            }
    ) {
        key(retryNonce) {
            AsyncImage(
                model = model,
                contentDescription = "Protected photo",
                contentScale = ContentScale.Fit,
                onLoading = { loadFailed = false },
                onSuccess = { loadFailed = false },
                onError = {
                    loadFailed = true
                    DiagLog.w("PhotoViewer", "Image load failed id=$mediaId")
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animScale
                        scaleY = animScale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }

        if (loadFailed) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(VColor.Surface1.copy(alpha = 0.9f))
                    .border(1.dp, VColor.Outline, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = null,
                    tint = VColor.Danger,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Unable to display image",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "The file may have been moved or is unavailable.",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        loadFailed = false
                        retryNonce++
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("photo_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry")
                }
            }
        }
    }
}

/**
 * Production Photo Viewer Screen per Code Pack I2 and Spec v6 §11.
 * Pure black AMOLED surfaces, Pager, double-tap & pinch zoom, chrome toggle,
 * rotation, slideshow, EXIF info sheet, trash with Undo, and zero Toasts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
    mediaList: List<VaultMediaItem>,
    initialMediaId: Long,
    onBack: () -> Unit,
    onDelete: (VaultMediaItem) -> Unit,
    onToggleFavorite: (VaultMediaItem) -> Unit,
    onRestore: ((VaultMediaItem, Uri) -> Unit)? = null,
    onMarkupPhoto: ((VaultMediaItem) -> Unit)? = null,
    onSanitizeExif: ((VaultMediaItem) -> Unit)? = null,
    onStartSlideshow: ((Long) -> Unit)? = null,
    isWatermarkEnabled: Boolean = false
) {
    val context = LocalContext.current
    val messenger = LocalTransientMessenger.current

    val safeList = remember(mediaList) {
        mediaList.ifEmpty { emptyList() }
    }

    val startIndex = remember(safeList, initialMediaId) {
        val idx = safeList.indexOfFirst { it.id == initialMediaId }
        if (idx >= 0) idx else 0
    }

    val pagerState = rememberPagerState(initialPage = startIndex) { safeList.size }
    var isZoomed by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var chromeVisible by remember { mutableStateOf(true) }
    var rotationAngle by remember { mutableIntStateOf(0) }
    var isSlideshow by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showShareWarning by remember { mutableStateOf(false) }

    val currentItem = safeList.getOrNull(pagerState.currentPage)
    val mono = LocalMonoFontFamily.current
    val shareScope = rememberCoroutineScope()

    // Slideshow auto-advance (3s)
    LaunchedEffect(isSlideshow, pagerState.currentPage) {
        if (isSlideshow) {
            delay(3000L)
            if (pagerState.currentPage < safeList.lastIndex) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            } else {
                isSlideshow = false
                messenger.show("Slideshow ended")
            }
        }
    }

    // Phone lock guard stops slideshow
    val lockGuard = remember {
        PhoneLockGuard(context) {
            isSlideshow = false
        }
    }
    LaunchedEffect(Unit) {
        lockGuard.start()
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            lockGuard.stop()
        }
    }

    BackHandler {
        if (showInfoSheet) {
            showInfoSheet = false
        } else if (isSlideshow) {
            isSlideshow = false
        } else {
            onBack()
        }
    }

    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 130.dp.toPx() } }
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var isDraggingDismiss by remember { mutableStateOf(false) }
    var passedDismissThreshold by remember { mutableStateOf(false) }
    val animatedDismissY by animateFloatAsState(
        targetValue = if (isDraggingDismiss) dismissDragY else 0f,
        animationSpec = Motion.spring(),
        label = "photo_dismiss_y"
    )
    val effectiveDismissY = if (isDraggingDismiss) dismissDragY else animatedDismissY
    val dismissProgress = (effectiveDismissY / (dismissThresholdPx * 1.4f)).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - dismissProgress * 0.65f).coerceIn(0.25f, 1f)))
            .testTag("photo_viewer_screen")
    ) {
        // Main Horizontal Pager with ZoomableImage & vertical swipe-down dismiss
        if (safeList.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isZoomed, showInfoSheet, showShareWarning) {
                        if (!isZoomed && !showInfoSheet && !showShareWarning) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    isDraggingDismiss = true
                                    passedDismissThreshold = false
                                },
                                onDragEnd = {
                                    isDraggingDismiss = false
                                    if (dismissDragY >= dismissThresholdPx) {
                                        Haptics.tick()
                                        onBack()
                                    }
                                    dismissDragY = 0f
                                    passedDismissThreshold = false
                                },
                                onDragCancel = {
                                    isDraggingDismiss = false
                                    dismissDragY = 0f
                                    passedDismissThreshold = false
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    val next = (dismissDragY + dragAmount).coerceAtLeast(0f)
                                    dismissDragY = next
                                    val nowPassed = next >= dismissThresholdPx
                                    if (nowPassed && !passedDismissThreshold) {
                                        passedDismissThreshold = true
                                        Haptics.tick()
                                    } else if (!nowPassed) {
                                        passedDismissThreshold = false
                                    }
                                }
                            )
                        }
                    }
                    .graphicsLayer {
                        translationY = effectiveDismissY
                        val scale = 1f - (dismissProgress * 0.14f)
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isZoomed && !isDraggingDismiss,
                    beyondViewportPageCount = 1,
                    key = { safeList[it].id },
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = safeList[page]
                    val imageRequest = remember(item.uriString) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(item.uriString))
                            .crossfade(true)
                            .build()
                    }

                    ZoomableImage(
                        model = imageRequest,
                        onZoomChange = { isZoomed = it },
                        onScaleChange = { zoomScale = it },
                        onTap = { chromeVisible = !chromeVisible },
                        mediaId = item.id,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = if (page == pagerState.currentPage) rotationAngle.toFloat() else 0f
                        }
                    )
                }
            }
        }

        if (isWatermarkEnabled) {
            com.example.ui.components.WatermarkOverlay()
        }

        // Swipe-down release hint pill
        if (isDraggingDismiss && dismissDragY > 18f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 18.dp)
                    .clip(CircleShape)
                    .background(
                        if (passedDismissThreshold) VColor.AccentSolid.copy(alpha = 0.92f)
                        else Color.Black.copy(alpha = 0.72f)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (passedDismissThreshold) "Release to close" else "Pull down to close",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top Floating Translucent Pill Bar
        AnimatedVisibility(
            visible = chromeVisible && !isDraggingDismiss,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { Haptics.tick(); onBack() },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("photo_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (safeList.isNotEmpty()) "${pagerState.currentPage + 1} / ${safeList.size}" else "",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = mono,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isZoomed) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(VColor.AccentSolid.copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", zoomScale)}×",
                                    color = Color.White,
                                    fontFamily = mono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            currentItem?.let { onMarkupPhoto?.invoke(it) }
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("photo_markup_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Redact & Markup", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            showInfoSheet = true
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White)
                    }
                }
            }
        }

        // Bottom Floating Translucent Pill Action Bar
        AnimatedVisibility(
            visible = chromeVisible && !isDraggingDismiss,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            rotationAngle = (rotationAngle + 90) % 360
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            if (onStartSlideshow != null && currentItem != null) {
                                onStartSlideshow(currentItem.id)
                            } else {
                                isSlideshow = !isSlideshow
                                messenger.show(if (isSlideshow) "Slideshow started" else "Slideshow stopped")
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Slideshow,
                            contentDescription = "Slideshow",
                            tint = if (isSlideshow) VColor.AccentB else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            currentItem?.let { item ->
                                onToggleFavorite(item)
                                messenger.show(if (item.isFavorite) "Removed from favorites" else "Added to favorites")
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (currentItem?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (currentItem?.isFavorite == true) Color(0xFFFF5252) else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            if (currentItem != null) {
                                showShareWarning = true
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            Haptics.heavy()
                            currentItem?.let { item ->
                                onDelete(item)
                                messenger.show("Moved to trash", "Undo") {
                                    onRestore?.invoke(item, Uri.parse(item.uriString))
                                }
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                    }
                }
            }
        }

        // Photo Info Sheet
        if (showInfoSheet && currentItem != null) {
            VaultModalBottomSheet(
                onDismissRequest = { showInfoSheet = false },
                containerColor = VColor.Surface1
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text(
                        "Photo Details",
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(14.dp))

                    DetailRow("File Name", currentItem.fileName)
                    DetailRow("Size", formatFileSize(currentItem.fileSizeBytes))
                    val dateFormatted = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
                        .format(Date(currentItem.dateAdded))
                    val relTime = formatRelativeTime(currentItem.dateAdded)
                    DetailRow("Added", "$dateFormatted ($relTime)")
                    DetailRow("Folder", currentItem.folderName)
                    DetailRow("Source", currentItem.sourceId)

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showInfoSheet = false
                            onSanitizeExif?.invoke(currentItem)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("strip_exif_button")
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentB)
                        Spacer(Modifier.width(8.dp))
                        Text("Strip EXIF & Clean GPS Tags", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        // Share-Out Safety Dialog (Spec 04 §X-25, SH-01)
        if (showShareWarning && currentItem != null) {
            AlertDialog(
                onDismissRequest = { showShareWarning = false },
                title = { Text("Share Outside Safe", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "This exports an unencrypted copy outside the safe so other apps can view it.",
                        color = VColor.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showShareWarning = false
                            val targetItem = currentItem
                            shareScope.launch {
                                val resolved = EphemeralShareBridge.prepareShareUri(context, targetItem)
                                if (resolved == null) {
                                    messenger.show("Could not decrypt or prepare shared copy", isError = true)
                                    return@launch
                                }
                                val (shareUri, mime) = resolved
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = mime.ifBlank { "image/*" }
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share image"))
                                }.onFailure { err ->
                                    DiagLog.e("PhotoViewer", "Share intent failed id=${targetItem.id}", err)
                                    messenger.show("Unable to share photo", isError = true)
                                }
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("share_warning_confirm")
                    ) {
                        Text("Continue", color = VColor.AccentA)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showShareWarning = false },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("share_warning_cancel")
                    ) {
                        Text("Cancel", color = VColor.TextSecondary)
                    }
                },
                containerColor = VColor.Surface2,
                modifier = Modifier.testTag("share_warning_dialog")
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
