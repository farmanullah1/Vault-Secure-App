package com.example.ui.player

import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResumeMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration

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
    onPokeControls: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { Haptics.tick(); onBack() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("player_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).basicMarquee()
                )
                Spacer(Modifier.width(8.dp))
                GlassPanel(radius = 12.dp, modifier = Modifier.pressable(onClick = onCycleDecoder)) {
                    Text(
                        text = decoderMode.label,
                        color = if (decoderMode == DecoderMode.HW) VColor.AccentB else Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                GlassPanel(radius = 12.dp, modifier = Modifier.pressable(onClick = onCycleAspect)) {
                    Text(
                        text = aspectMode.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (onRequestPip != null) {
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { Haptics.tick(); onRequestPip() },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("video_pip_button")
                    ) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                    }
                }
                Spacer(Modifier.width(2.dp))
                var showMoreMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(VColor.Surface1)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Volume Boost: ${if (isBoosted) "ON (+12dB)" else "OFF"}", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onToggleBoost() }
                        )
                        DropdownMenuItem(
                            text = { Text("5-Band Equalizer", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onOpenEqualizer() }
                        )
                        DropdownMenuItem(
                            text = { Text("Timestamp Bookmarks (${bookmarkPositions.size})", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onOpenBookmarks() }
                        )
                        DropdownMenuItem(
                            text = { Text("Resume Mode: ${resumeMode.name}", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onCycleResumeMode() }
                        )
                        DropdownMenuItem(
                            text = { Text("Speed: ${playbackSpeed}x", color = VColor.TextPrimary) },
                            onClick = {
                                showMoreMenu = false
                                val nextSpeed = when (playbackSpeed) {
                                    1f -> 1.25f; 1.25f -> 1.5f; 1.5f -> 2f; 2f -> 0.75f; else -> 1f
                                }
                                onSetSpeed(nextSpeed)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Audio & Subtitles", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onOpenTracks() }
                        )
                        DropdownMenuItem(
                            text = { Text("Capture Frame", color = VColor.TextPrimary) },
                            onClick = { showMoreMenu = false; onCaptureFrame() }
                        )
                    }
                }
            }

            val mono = LocalMonoFontFamily.current
            Column(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (loopMode == LoopMode.AB) {
                    AbLoopControlPill(
                        aMs = loopA,
                        bMs = loopB,
                        onSetA = { onSetLoopA(); onPokeControls() },
                        onSetB = { onSetLoopB(); onPokeControls() },
                        onClear = { onClearAbLoop(); onPokeControls() },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.70f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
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
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(currentPosition),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = formatDuration(totalDuration),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum")
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevious, enabled = canPrevious, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = if (canPrevious) Color.White else Color.White.copy(alpha = 0.3f))
                        }
                        IconButton(onClick = onRewind10s, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.FastRewind, contentDescription = "Rewind 10s", tint = Color.White)
                        }
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(VColor.Accent)
                                .clickable { onTogglePlayPause(); onPokeControls() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(onClick = onForward10s, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.FastForward, contentDescription = "Forward 10s", tint = Color.White)
                        }
                        IconButton(onClick = onNext, enabled = canNext, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = if (canNext) Color.White else Color.White.copy(alpha = 0.3f))
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onStepFrame(-33L) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 2.dp)
                        ) {
                            Text("◀ 1F", color = Color.White.copy(alpha = 0.88f), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(2.dp))
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            val isSelected = kotlin.math.abs(playbackSpeed - speed) < 0.05f
                            Box(
                                modifier = Modifier
                                    .sizeIn(minHeight = 36.dp)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) VColor.AccentSolid else Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        Haptics.tick()
                                        onSetSpeed(speed)
                                        onPokeControls()
                                    }
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${speed}x",
                                    fontSize = 11.sp,
                                    fontFamily = mono,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.82f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                        TextButton(
                            onClick = { onStepFrame(33L) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 2.dp)
                        ) {
                            Text("1F ▶", color = Color.White.copy(alpha = 0.88f), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCycleLoopMode, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(
                                imageVector = if (loopMode == LoopMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Loop Mode",
                                tint = if (loopMode != LoopMode.OFF) VColor.AccentB else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = { onOpenBookmarks(); onPokeControls() },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("video_bookmarks_button")
                        ) {
                            Icon(
                                imageVector = if (bookmarkPositions.isNotEmpty()) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmarks",
                                tint = if (bookmarkPositions.isNotEmpty()) VColor.Warning else Color.White.copy(alpha = 0.72f)
                            )
                        }
                        IconButton(
                            onClick = { onOpenEqualizer(); onPokeControls() },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("video_equalizer_button")
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Equalizer", tint = Color.White.copy(alpha = 0.72f))
                        }
                        IconButton(onClick = onToggleOrientation, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White.copy(alpha = 0.6f))
                        }
                        IconButton(onClick = onLockScreen, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock Screen", tint = Color.White.copy(alpha = 0.6f))
                        }
                        IconButton(
                            onClick = onOpenTrim,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("action_trim_video_button")
                        ) {
                            Icon(Icons.Default.ContentCut, contentDescription = "Trim Clip", tint = VColor.AccentB)
                        }
                        IconButton(
                            onClick = { onOpenTracks(); onPokeControls() },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("video_tracks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Subtitles,
                                contentDescription = "Audio and Subtitle Tracks",
                                tint = if (hasExternalSubtitles) VColor.AccentB else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }
    }
}
