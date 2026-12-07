package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.DiagLog
import com.example.data.model.MediaType
import com.example.ui.components.WatermarkOverlay
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.delay

/**
 * Fullscreen ambient photo slideshow viewer with crossfade transitions,
 * auto-advancing timer, shuffle playback, and Ken-Burns slow zoom effect.
 */
@Composable
fun PhotoSlideshowScreen(
    initialMediaId: Long,
    viewModel: VaultViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val allMedia by viewModel.allMedia.collectAsState()
    val isWatermarkEnabled = viewModel.securityManager.isWatermarkEnabled

    val resolvedFallback by androidx.compose.runtime.produceState<com.example.data.model.VaultMediaItem?>(initialValue = null, initialMediaId) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            viewModel.repository.getMediaById(initialMediaId)
        }
    }

    val photoItems = remember(allMedia, resolvedFallback) {
        val list = allMedia.filter { it.mediaType == MediaType.PHOTO.name }
        if (list.isEmpty() && resolvedFallback?.mediaType == MediaType.PHOTO.name) {
            listOfNotNull(resolvedFallback)
        } else {
            list
        }
    }

    var emptyGraceElapsed by remember { mutableStateOf(false) }
    LaunchedEffect(photoItems.isEmpty()) {
        if (photoItems.isEmpty()) {
            emptyGraceElapsed = false
            delay(300L)
            emptyGraceElapsed = true
            onClose()
        } else {
            emptyGraceElapsed = false
        }
    }

    if (photoItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("photo_slideshow_screen"),
            contentAlignment = Alignment.Center
        ) {
            if (!emptyGraceElapsed) {
                androidx.compose.material3.CircularProgressIndicator(color = VColor.AccentSolid)
            }
        }
        return
    }

    val initialIndex = remember(initialMediaId, photoItems) {
        val found = photoItems.indexOfFirst { it.id == initialMediaId }
        if (found >= 0) found else 0
    }

    var currentIndex by remember { mutableIntStateOf(initialIndex) }
    var isPlaying by remember { mutableStateOf(true) }
    var intervalSeconds by remember { mutableIntStateOf(4) }
    var isShuffle by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    // Auto-advance loop
    LaunchedEffect(isPlaying, intervalSeconds, currentIndex, isShuffle) {
        if (isPlaying && photoItems.isNotEmpty()) {
            delay(intervalSeconds * 1000L)
            if (isShuffle) {
                var next = (0 until photoItems.size).random()
                if (photoItems.size > 1 && next == currentIndex) {
                    next = (next + 1) % photoItems.size
                }
                currentIndex = next
            } else {
                currentIndex = (currentIndex + 1) % photoItems.size
            }
        }
    }

    // Auto-hide controls after 3.5s
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3500L)
            showControls = false
        }
    }

    BackHandler {
        onClose()
    }

    val currentPhoto = photoItems.getOrNull(currentIndex) ?: photoItems.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        showControls = !showControls
                    }
                )
            }
            .testTag("photo_slideshow_screen")
    ) {
        // Crossfading photo container
        Crossfade(
            targetState = currentPhoto,
            animationSpec = tween(durationMillis = 700),
            modifier = Modifier.fillMaxSize()
        ) { photo ->
            val scaleAnim = remember { Animatable(1.0f) }
            var slideLoadFailed by remember(photo.id) { mutableStateOf(false) }
            LaunchedEffect(photo.id) {
                scaleAnim.snapTo(1.0f)
                scaleAnim.animateTo(
                    targetValue = 1.06f,
                    animationSpec = tween(durationMillis = intervalSeconds * 1000, easing = LinearEasing)
                )
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(photo.uriString))
                        .crossfade(true)
                        .build(),
                    contentDescription = photo.fileName,
                    contentScale = ContentScale.Fit,
                    onLoading = { slideLoadFailed = false },
                    onSuccess = { slideLoadFailed = false },
                    onError = {
                        slideLoadFailed = true
                        DiagLog.w("PhotoSlideshow", "Slide load failed id=${photo.id}")
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scaleAnim.value
                            scaleY = scaleAnim.value
                        }
                )
                if (slideLoadFailed) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(VColor.Surface1.copy(alpha = 0.85f))
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = null,
                            tint = VColor.Warning,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Unable to load slide",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Anti-Leak Watermark Overlay
        if (isWatermarkEnabled) {
            WatermarkOverlay(alpha = 0.07f)
        }

        // Overlay Controls
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp)
                        .align(Alignment.TopCenter)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("slideshow_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Slideshow", tint = Color.White)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "${currentIndex + 1} of ${photoItems.size}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentPhoto.fileName,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { isShuffle = !isShuffle },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("slideshow_shuffle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuffle) VColor.AccentB else Color.White
                            )
                        }
                    }
                }

                // Bottom gradient bar with playback controls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 16.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Interval speed selector chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
                            listOf(2, 4, 6, 10).forEach { sec ->
                                val isSelected = intervalSeconds == sec
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { intervalSeconds = sec },
                                    label = { Text("${sec}s", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VColor.AccentSolid,
                                        selectedLabelColor = onAccentSolid(),
                                        containerColor = Color.Black.copy(alpha = 0.65f),
                                        labelColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = if (isSelected) VColor.AccentSolid else Color.White.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                )
                            }
                        }

                        // Playback transport buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Previous
                            IconButton(
                                onClick = {
                                    if (photoItems.isNotEmpty()) {
                                        currentIndex = if (currentIndex - 1 < 0) photoItems.size - 1 else currentIndex - 1
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.FastRewind, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
                            }

                            // Play / Pause
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(VColor.AccentSolid)
                                    .clickable { isPlaying = !isPlaying }
                                    .testTag("slideshow_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = onAccentSolid(),
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Next
                            IconButton(
                                onClick = {
                                    if (photoItems.isNotEmpty()) {
                                        currentIndex = (currentIndex + 1) % photoItems.size
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.FastForward, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
