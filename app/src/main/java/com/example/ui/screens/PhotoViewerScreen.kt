package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.request.ImageRequest
import com.example.core.DiagLog
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.security.EphemeralShareBridge
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.WatermarkOverlay
import com.example.ui.player.PhoneLockGuard
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    availableFolders: List<String> = emptyList(),
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef> = emptyList(),
    onViewedItem: ((VaultMediaItem) -> Unit)? = null,
    onMoveToAlbum: ((VaultMediaItem, String) -> Unit)? = null,
    onLinkToAlbum: ((VaultMediaItem, String) -> Unit)? = null,
    onRestoreFromTrash: ((VaultMediaItem) -> Unit)? = null,
    isWatermarkEnabled: Boolean = false
) {
    val context = LocalContext.current
    val messenger = LocalTransientMessenger.current

    val safeList = remember(mediaList) { mediaList.ifEmpty { emptyList() } }
    val startIndex = remember(safeList, initialMediaId) {
        val idx = safeList.indexOfFirst { it.id == initialMediaId }
        if (idx >= 0) idx else 0
    }

    val pagerState = rememberPagerState(initialPage = startIndex) { safeList.size }
    var didSyncInitialPage by remember(initialMediaId) { mutableStateOf(false) }
    LaunchedEffect(safeList, initialMediaId) {
        if (!didSyncInitialPage && safeList.isNotEmpty()) {
            val targetIdx = safeList.indexOfFirst { it.id == initialMediaId }
            if (targetIdx >= 0) {
                if (pagerState.currentPage != targetIdx) {
                    pagerState.scrollToPage(targetIdx)
                }
                didSyncInitialPage = true
            }
        }
    }
    val viewerExtras = com.example.security.LocalVaultCustomization.current.extras
    var isZoomed by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var isFillScale by remember(viewerExtras.defaultImageFit) {
        mutableStateOf(viewerExtras.defaultImageFit == com.example.security.ImageFitMode.FILL_CROP)
    }
    var chromeVisible by remember { mutableStateOf(true) }
    var rotationAngle by remember { mutableIntStateOf(0) }
    var isSlideshow by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showShareWarning by remember { mutableStateOf(false) }
    var showAlbumPicker by remember { mutableStateOf(false) }

    val currentItem = safeList.getOrNull(pagerState.currentPage)
    val mono = LocalMonoFontFamily.current
    val shareScope = rememberCoroutineScope()

    LaunchedEffect(currentItem?.id) {
        currentItem?.let { onViewedItem?.invoke(it) }
    }

    LaunchedEffect(isSlideshow, pagerState.currentPage, viewerExtras.slideshowIntervalSec, viewerExtras.slideshowTransition) {
        if (isSlideshow) {
            delay(viewerExtras.slideshowIntervalSec * 1000L)
            if (pagerState.currentPage < safeList.lastIndex) {
                if (viewerExtras.slideshowTransition == com.example.security.SlideshowTransition.INSTANT || viewerExtras.reduceMotionEnabled) {
                    pagerState.scrollToPage(pagerState.currentPage + 1)
                } else {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            } else {
                isSlideshow = false
                messenger.show("Slideshow ended")
            }
        }
    }

    LaunchedEffect(chromeVisible, isSlideshow, viewerExtras.viewerBarsAutoHideSec) {
        if (chromeVisible && !isSlideshow && viewerExtras.viewerBarsAutoHideSec > 0) {
            delay(viewerExtras.viewerBarsAutoHideSec * 1000L)
            chromeVisible = false
        }
    }

    DisposableEffect(viewerExtras.keepScreenAwakeViewer) {
        val window = (context as? android.app.Activity)?.window
        if (viewerExtras.keepScreenAwakeViewer) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (viewerExtras.keepScreenAwakeViewer) {
                window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    val lockGuard = remember { PhoneLockGuard(context) { isSlideshow = false } }
    LaunchedEffect(Unit) { lockGuard.start() }
    DisposableEffect(Unit) { onDispose { lockGuard.stop() } }

    BackHandler {
        when {
            showInfoSheet -> showInfoSheet = false
            showAlbumPicker -> showAlbumPicker = false
            isSlideshow -> isSlideshow = false
            else -> onBack()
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
        if (safeList.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isZoomed, showInfoSheet, showShareWarning, showAlbumPicker) {
                        if (!isZoomed && !showInfoSheet && !showShareWarning && !showAlbumPicker) {
                            detectVerticalDragGestures(
                                onDragStart = { isDraggingDismiss = true; passedDismissThreshold = false },
                                onDragEnd = {
                                    isDraggingDismiss = false
                                    if (dismissDragY >= dismissThresholdPx) { Haptics.tick(); onBack() }
                                    dismissDragY = 0f; passedDismissThreshold = false
                                },
                                onDragCancel = { isDraggingDismiss = false; dismissDragY = 0f; passedDismissThreshold = false },
                                onVerticalDrag = { _, dragAmount ->
                                    val next = (dismissDragY + dragAmount).coerceAtLeast(0f)
                                    dismissDragY = next
                                    val nowPassed = next >= dismissThresholdPx
                                    if (nowPassed && !passedDismissThreshold) { passedDismissThreshold = true; Haptics.tick() }
                                    else if (!nowPassed) passedDismissThreshold = false
                                }
                            )
                        }
                    }
                    .graphicsLayer {
                        translationY = effectiveDismissY
                        val scale = 1f - (dismissProgress * 0.14f)
                        scaleX = scale; scaleY = scale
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
                        ImageRequest.Builder(context).data(Uri.parse(item.uriString)).crossfade(true).build()
                    }
                    ZoomableImage(
                        model = imageRequest,
                        onZoomChange = { isZoomed = it },
                        onScaleChange = { zoomScale = it },
                        onTap = { chromeVisible = !chromeVisible },
                        contentScale = if (isFillScale) ContentScale.Crop else ContentScale.Fit,
                        mediaId = item.id,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = if (page == pagerState.currentPage) rotationAngle.toFloat() else 0f
                        }
                    )
                }
            }
        }

        if (isWatermarkEnabled) WatermarkOverlay()

        if (isDraggingDismiss && dismissDragY > 18f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 18.dp)
                    .clip(CircleShape)
                    .background(if (passedDismissThreshold) VColor.AccentSolid.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (passedDismissThreshold) "Release to close" else "Pull down to close",
                    color = if (passedDismissThreshold) com.example.ui.theme.onAccentSolid() else Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        PhotoViewerTopBar(
            visible = chromeVisible && !isDraggingDismiss,
            currentPage = pagerState.currentPage,
            totalCount = safeList.size,
            isZoomed = isZoomed,
            zoomScale = zoomScale,
            isFillScale = isFillScale,
            mono = mono,
            currentItem = currentItem,
            onBack = onBack,
            onToggleFillScale = {
                isFillScale = !isFillScale
                messenger.show(if (isFillScale) "Fill Screen" else "Fit Screen")
            },
            onMarkupPhoto = onMarkupPhoto,
            onShowInfo = { showInfoSheet = true },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        PhotoViewerBottomBar(
            visible = chromeVisible && !isDraggingDismiss,
            currentItem = currentItem,
            isSlideshow = isSlideshow,
            hasAlbumActions = onMoveToAlbum != null || onLinkToAlbum != null,
            onRotate = { rotationAngle = (rotationAngle + 90) % 360 },
            onSlideshowClick = {
                if (onStartSlideshow != null && currentItem != null) onStartSlideshow(currentItem.id)
                else {
                    isSlideshow = !isSlideshow
                    messenger.show(if (isSlideshow) "Slideshow started" else "Slideshow stopped")
                }
            },
            onOpenAlbumPicker = { showAlbumPicker = true },
            onToggleFavorite = onToggleFavorite,
            onRequestShare = { showShareWarning = true },
            onRestoreFromTrash = onRestoreFromTrash,
            onDelete = onDelete,
            onRestore = onRestore,
            messenger = messenger,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showInfoSheet && currentItem != null) {
            val linked = remember(currentItem.id, mediaAlbumRefs) {
                mediaAlbumRefs.filter { it.mediaId == currentItem.id }.map { it.albumFolderName }
            }
            PhotoDetailsBottomSheet(
                item = currentItem,
                linkedAlbums = linked,
                onSanitizeExif = { onSanitizeExif?.invoke(it) },
                onDismiss = { showInfoSheet = false }
            )
        }

        if (showAlbumPicker && currentItem != null) {
            PhotoAlbumAssignDialog(
                availableFolders = availableFolders,
                currentFolder = currentItem.folderName,
                onMove = { folder ->
                    showAlbumPicker = false
                    onMoveToAlbum?.invoke(currentItem, folder)
                },
                onLink = { folder ->
                    showAlbumPicker = false
                    onLinkToAlbum?.invoke(currentItem, folder)
                },
                onDismiss = { showAlbumPicker = false }
            )
        }

        if (showShareWarning && currentItem != null) {
            PhotoShareWarningDialog(
                onConfirmShare = {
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
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share image")) }
                            .onFailure { err ->
                                DiagLog.e("PhotoViewer", "Share intent failed id=${targetItem.id}", err)
                                messenger.show("Unable to share photo", isError = true)
                            }
                    }
                },
                onDismiss = { showShareWarning = false }
            )
        }
    }
}
