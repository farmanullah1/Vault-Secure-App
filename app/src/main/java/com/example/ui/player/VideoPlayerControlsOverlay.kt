package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import androidx.compose.runtime.Composable
import kotlin.math.abs

@Composable
fun VideoPlayerControlsOverlay(
    visible: Boolean,
    title: String,
    decoderMode: DecoderMode,
    aspectMode: AspectMode,
    isPlaying: Boolean,
    isBoosted: Boolean,
    resumeMode: ResumeMode,
    playbackSpeed: Float,
    currentPosition: Long,
    totalDuration: Long,
    bufferedPosition: Long,
    loopMode: LoopMode,
    loopA: Long,
    loopB: Long,
    bookmarkPositions: List<Long>,
    hasExternalSubtitles: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    onBack: () -> Unit,
    onCycleDecoder: () -> Unit,
    onCycleAspect: () -> Unit,
    onRequestPip: (() -> Unit)?,
    onToggleBoost: () -> Unit,
    onCycleResumeMode: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onOpenTracks: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onCaptureFrame: () -> Unit,
    onSeekStart: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekEnd: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStepFrame: (deltaMs: Long) -> Unit,
    onCycleLoopMode: () -> Unit,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearAbLoop: () -> Unit,
    onToggleOrientation: () -> Unit,
    onLockScreen: () -> Unit,
    onOpenTrim: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    onPokeControls: () -> Unit,
    onBottomControlsClearanceChanged: (Dp) -> Unit = {}
) {
    var showSpeedRail by remember { mutableStateOf(false) }
    var showAbLoopDock by remember { mutableStateOf(false) }

    LaunchedEffect(loopMode) {
        if (loopMode == LoopMode.AB) {
            showAbLoopDock = true
            showSpeedRail = false
        } else {
            showAbLoopDock = false
        }
    }

    LaunchedEffect(visible) {
        if (!visible) onBottomControlsClearanceChanged(28.dp)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Directional gradient scrims preserve video clarity in the center frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.34f),
                                Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
            ) {
                val isCompactHeight = maxHeight < 460.dp
                val mono = LocalMonoFontFamily.current
                val density = LocalDensity.current

                VideoPlayerTopBar(
                    title = title,
                    decoderMode = decoderMode,
                    aspectMode = aspectMode,
                    isBoosted = isBoosted,
                    resumeMode = resumeMode,
                    playbackSpeed = playbackSpeed,
                    onBack = onBack,
                    onCycleDecoder = onCycleDecoder,
                    onCycleAspect = onCycleAspect,
                    onRequestPip = onRequestPip,
                    onLockScreen = onLockScreen,
                    onToggleBoost = onToggleBoost,
                    onCycleResumeMode = onCycleResumeMode,
                    onCaptureFrame = onCaptureFrame,
                    onOpenDetails = onOpenDetails,
                    onPokeControls = onPokeControls,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 820.dp)
                )

                VideoCenterTransportCluster(
                    isPlaying = isPlaying,
                    canPrevious = canPrevious,
                    canNext = canNext,
                    compact = isCompactHeight,
                    onPrevious = onPrevious,
                    onRewind10s = onRewind10s,
                    onTogglePlayPause = onTogglePlayPause,
                    onForward10s = onForward10s,
                    onNext = onNext,
                    onPokeControls = onPokeControls,
                    modifier = Modifier.align(Alignment.Center)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            val measuredDp = with(density) { size.height.toDp() } + 16.dp
                            onBottomControlsClearanceChanged(measuredDp)
                        },
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.64f))
                            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(20.dp))
                            .padding(
                                horizontal = if (isCompactHeight) 10.dp else 12.dp,
                                vertical = if (isCompactHeight) 4.dp else 6.dp
                            )
                    ) {
                        AnimatedVisibility(
                            visible = loopMode == LoopMode.AB && showAbLoopDock && !showSpeedRail,
                            enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AbLoopControlPill(
                                    aMs = loopA,
                                    bMs = loopB,
                                    onSetA = { onSetLoopA(); onPokeControls() },
                                    onSetB = { onSetLoopB(); onPokeControls() },
                                    onClear = { onClearAbLoop(); onPokeControls() }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showSpeedRail,
                            enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                        ) {
                            VideoSpeedAndFrameRail(
                                playbackSpeed = playbackSpeed,
                                onStepFrame = onStepFrame,
                                onSetSpeed = onSetSpeed,
                                onPokeControls = onPokeControls,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        PlayerSeekBar(
                            positionMs = currentPosition,
                            durationMs = totalDuration,
                            bufferedMs = bufferedPosition,
                            a = loopA,
                            b = loopB,
                            bookmarks = bookmarkPositions,
                            onSeekStart = onSeekStart,
                            onSeek = onSeek,
                            onSeekEnd = onSeekEnd
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDuration(currentPosition),
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = mono,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (loopMode != LoopMode.OFF) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = loopMode == LoopMode.AB) {
                                                Haptics.tick()
                                                showAbLoopDock = !showAbLoopDock
                                                if (showAbLoopDock) showSpeedRail = false
                                                onPokeControls()
                                            }
                                            .padding(horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (loopMode == LoopMode.AB && showAbLoopDock) {
                                                VColor.AccentB.copy(alpha = 0.34f)
                                            } else {
                                                VColor.AccentB.copy(alpha = 0.22f)
                                            },
                                            border = BorderStroke(1.dp, VColor.AccentB.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = loopMode.label,
                                                color = VColor.AccentB,
                                                fontFamily = mono,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                val isNonDefaultSpeed = abs(playbackSpeed - 1.0f) >= 0.04f
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            Haptics.tick()
                                            val next = !showSpeedRail
                                            showSpeedRail = next
                                            if (next) showAbLoopDock = false
                                            onPokeControls()
                                        }
                                        .testTag("video_speed_pill_button")
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            showSpeedRail -> VColor.AccentSolid
                                            isNonDefaultSpeed -> VColor.AccentSolid.copy(alpha = 0.28f)
                                            else -> Color.White.copy(alpha = 0.14f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (showSpeedRail || isNonDefaultSpeed) VColor.AccentB.copy(alpha = 0.55f)
                                            else Color.White.copy(alpha = 0.14f)
                                        )
                                    ) {
                                        Text(
                                            text = "${formatPlaybackSpeed(playbackSpeed)}× · 1F",
                                            fontFamily = mono,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = formatDuration(totalDuration),
                                color = Color.White.copy(alpha = 0.74f),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = mono,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }

                        VideoBottomActionStrip(
                            loopMode = loopMode,
                            hasBookmarks = bookmarkPositions.isNotEmpty(),
                            hasEqualizerActive = isBoosted,
                            hasExternalSubtitles = hasExternalSubtitles,
                            onCycleLoopMode = onCycleLoopMode,
                            onOpenBookmarks = onOpenBookmarks,
                            onOpenEqualizer = onOpenEqualizer,
                            onToggleOrientation = onToggleOrientation,
                            onOpenTrim = onOpenTrim,
                            onOpenTracks = onOpenTracks,
                            onPokeControls = onPokeControls
                        )
                    }
                }
            }
        }
    }
}
