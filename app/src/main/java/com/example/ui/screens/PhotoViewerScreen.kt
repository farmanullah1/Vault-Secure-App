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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.PhoneLockGuard
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import kotlinx.coroutines.delay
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
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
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
                        }
                    } while (ev.changes.any { it.pressed })

                    if (scale <= 1.02f) {
                        scale = 1f
                        offset = Offset.Zero
                        onZoomChange(false)
                    }
                }
            }
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Fit,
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
    onRestore: ((VaultMediaItem, Uri) -> Unit)? = null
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
    var chromeVisible by remember { mutableStateOf(true) }
    var rotationAngle by remember { mutableIntStateOf(0) }
    var isSlideshow by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showShareWarning by remember { mutableStateOf(false) }

    val currentItem = safeList.getOrNull(pagerState.currentPage)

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

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("photo_viewer_screen")
    ) {
        // Main Horizontal Pager with ZoomableImage
        if (safeList.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed,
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
                    onTap = { chromeVisible = !chromeVisible },
                    modifier = Modifier.graphicsLayer {
                        rotationZ = if (page == pagerState.currentPage) rotationAngle.toFloat() else 0f
                    }
                )
            }
        }

        // Top Chrome Bar (Back, Count, Info)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("photo_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    Text(
                        text = if (safeList.isNotEmpty()) "${pagerState.currentPage + 1} / ${safeList.size}" else "",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = { showInfoSheet = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White)
                    }
                }
            }
        }

        // Bottom Chrome Bar (Rotate, Slideshow, Favorite, Share, Delete)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rotate
                    IconButton(onClick = { rotationAngle = (rotationAngle + 90) % 360 }) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotate", tint = Color.White)
                    }

                    // Slideshow
                    IconButton(
                        onClick = {
                            isSlideshow = !isSlideshow
                            messenger.show(if (isSlideshow) "Slideshow started" else "Slideshow stopped")
                        }
                    ) {
                        Icon(
                            Icons.Default.Slideshow,
                            contentDescription = "Slideshow",
                            tint = if (isSlideshow) VColor.AccentB else Color.White
                        )
                    }

                    // Favorite Toggle
                    IconButton(
                        onClick = {
                            currentItem?.let { item ->
                                onToggleFavorite(item)
                                messenger.show(if (item.isFavorite) "Removed from favorites" else "Added to favorites")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (currentItem?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (currentItem?.isFavorite == true) Color(0xFFFF5252) else Color.White
                        )
                    }

                    // Share (Spec 04 §X-25, SH-01)
                    IconButton(
                        onClick = {
                            if (currentItem != null) {
                                showShareWarning = true
                            }
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }

                    // Delete to Trash with Undo Action
                    IconButton(
                        onClick = {
                            currentItem?.let { item ->
                                onDelete(item)
                                messenger.show("Moved to trash", "Undo") {
                                    onRestore?.invoke(item, Uri.parse(item.uriString))
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                    }
                }
            }
        }

        // Photo Info Sheet
        if (showInfoSheet && currentItem != null) {
            val sheetState = rememberModalBottomSheetState()
            ModalBottomSheet(
                onDismissRequest = { showInfoSheet = false },
                sheetState = sheetState,
                containerColor = VColor.Surface2
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        "Photo Details",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(16.dp))

                    DetailRow("File Name", currentItem.fileName)
                    DetailRow("Size", formatFileSize(currentItem.fileSizeBytes))
                    val dateFormatted = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
                        .format(Date(currentItem.dateAdded))
                    DetailRow("Date Added", dateFormatted)
                    DetailRow("Folder", currentItem.folderName)
                    DetailRow("Source", currentItem.sourceId)

                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        // Share-Out Safety Dialog (Spec 04 §X-25, SH-01)
        if (showShareWarning && currentItem != null) {
            AlertDialog(
                onDismissRequest = { showShareWarning = false },
                title = { Text("Share out of vault", color = Color.White) },
                text = {
                    Text(
                        "This leaves the vault. Others will see the file name and content.",
                        color = VColor.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showShareWarning = false
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(currentItem.uriString))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share image"))
                            }.onFailure {
                                messenger.show("Unable to share photo", isError = true)
                            }
                        },
                        modifier = Modifier.testTag("share_warning_confirm")
                    ) {
                        Text("Continue", color = VColor.AccentA)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showShareWarning = false },
                        modifier = Modifier.testTag("share_warning_cancel")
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
        Text(value, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
