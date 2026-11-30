package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import coil.request.ImageRequest
import com.example.core.DiagLog
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.security.EphemeralShareBridge
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.WatermarkOverlay
import com.example.ui.player.PhoneLockGuard
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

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
    var isZoomed by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var isFillScale by remember { mutableStateOf(false) }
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
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { Haptics.tick(); onBack() },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_back_button")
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
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = mono, fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isZoomed) {
                            Box(
                                modifier = Modifier.clip(CircleShape).background(VColor.AccentSolid.copy(alpha = 0.85f)).padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", zoomScale)}×",
                                    color = Color.White, fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            isFillScale = !isFillScale
                            messenger.show(if (isFillScale) "Fill Screen" else "Fit Screen")
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_fit_fill_button")
                    ) {
                        Icon(
                            Icons.Default.AspectRatio,
                            contentDescription = if (isFillScale) "Fit screen" else "Fill screen",
                            tint = if (isFillScale) VColor.AccentB else Color.White
                        )
                    }
                    IconButton(
                        onClick = { Haptics.tick(); currentItem?.let { onMarkupPhoto?.invoke(it) } },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_markup_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit & Redact", tint = Color.White)
                    }
                    IconButton(
                        onClick = { Haptics.tick(); showInfoSheet = true },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_info_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White)
                    }
                }
            }
        }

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
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { Haptics.tick(); rotationAngle = (rotationAngle + 90) % 360 },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate preview", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            if (onStartSlideshow != null && currentItem != null) onStartSlideshow(currentItem.id)
                            else { isSlideshow = !isSlideshow; messenger.show(if (isSlideshow) "Slideshow started" else "Slideshow stopped") }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Slideshow, contentDescription = "Slideshow", tint = if (isSlideshow) VColor.AccentB else Color.White)
                    }
                    if (onMoveToAlbum != null || onLinkToAlbum != null) {
                        IconButton(
                            onClick = { Haptics.tick(); if (currentItem != null) showAlbumPicker = true },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_album_button")
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "Move or Link to Album", tint = Color.White)
                        }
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
                        onClick = { Haptics.tick(); if (currentItem != null) showShareWarning = true },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }
                    if (currentItem?.isTrash == true && onRestoreFromTrash != null) {
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                onRestoreFromTrash(currentItem)
                                messenger.show("Restored from Recycle Bin")
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_restore_trash_button")
                        ) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore from Recycle Bin", tint = VColor.AccentB)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                Haptics.heavy()
                                currentItem?.let { item ->
                                    onDelete(item)
                                    messenger.show("Moved to trash", "Undo") { onRestore?.invoke(item, Uri.parse(item.uriString)) }
                                }
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                        }
                    }
                }
            }
        }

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

@Composable
private fun PhotoAlbumAssignDialog(
    availableFolders: List<String>,
    currentFolder: String,
    onMove: (String) -> Unit,
    onLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var folderInput by remember { mutableStateOf(currentFolder) }
    val presets = (listOf("Default", "Favorites", "Private") + availableFolders).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Move or Link to Album", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Move changes the primary folder; Link adds an album cross-reference without duplicating the encrypted blob.",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { folder ->
                        FilterChip(
                            selected = folderInput.equals(folder, ignoreCase = true),
                            onClick = { folderInput = folder },
                            label = { Text(folder, maxLines = 1) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text("Album Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (folderInput.isNotBlank()) onLink(folderInput.trim()) },
                        enabled = folderInput.isNotBlank(),
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("photo_link_album_confirm")
                    ) {
                        Text("Link", color = VColor.AccentB)
                    }
                    Button(
                        onClick = { if (folderInput.isNotBlank()) onMove(folderInput.trim()) },
                        enabled = folderInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("photo_move_album_confirm")
                    ) {
                        Text("Move")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}
