package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlin.math.abs

@Composable
internal fun VideoSpeedAndFrameRail(
    playbackSpeed: Float,
    onStepFrame: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onPokeControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current
    val speeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpeedRailPill(
            label = "◀ 1F",
            selected = false,
            mono = mono,
            onClick = { onStepFrame(-33L); onPokeControls() }
        )
        speeds.forEach { speed ->
            val selected = abs(playbackSpeed - speed) < 0.04f
            SpeedRailPill(
                label = "${formatPlaybackSpeed(speed)}×",
                selected = selected,
                mono = mono,
                onClick = {
                    Haptics.tick()
                    onSetSpeed(speed)
                    onPokeControls()
                }
            )
        }
        SpeedRailPill(
            label = "1F ▶",
            selected = false,
            mono = mono,
            onClick = { onStepFrame(33L); onPokeControls() }
        )
    }
}

@Composable
private fun SpeedRailPill(
    label: String,
    selected: Boolean,
    mono: FontFamily,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) VColor.AccentSolid else Color.White.copy(alpha = 0.14f),
            border = BorderStroke(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f)
            )
        ) {
            Text(
                text = label,
                fontFamily = mono,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
internal fun VideoBottomActionStrip(
    loopMode: LoopMode,
    hasBookmarks: Boolean,
    hasEqualizerActive: Boolean,
    hasExternalSubtitles: Boolean,
    onCycleLoopMode: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleOrientation: () -> Unit,
    onLockScreen: () -> Unit,
    onOpenTrim: () -> Unit,
    onOpenTracks: () -> Unit,
    onPokeControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VideoActionIcon(
            icon = if (loopMode == LoopMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            contentDescription = "Loop Mode (${loopMode.label})",
            active = loopMode != LoopMode.OFF,
            tint = if (loopMode != LoopMode.OFF) VColor.AccentB else Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onCycleLoopMode(); onPokeControls() }
        )
        VideoActionIcon(
            icon = if (hasBookmarks) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = "Bookmarks",
            active = hasBookmarks,
            tint = if (hasBookmarks) VColor.Warning else Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onOpenBookmarks(); onPokeControls() },
            modifier = Modifier.testTag("video_bookmarks_button")
        )
        VideoActionIcon(
            icon = Icons.Default.GraphicEq,
            contentDescription = "Equalizer",
            active = hasEqualizerActive,
            tint = if (hasEqualizerActive) VColor.AccentB else Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onOpenEqualizer(); onPokeControls() },
            modifier = Modifier.testTag("video_equalizer_button")
        )
        VideoActionIcon(
            icon = Icons.Default.ScreenRotation,
            contentDescription = "Rotate Screen",
            active = false,
            tint = Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onToggleOrientation(); onPokeControls() }
        )
        VideoActionIcon(
            icon = Icons.Default.Lock,
            contentDescription = "Lock Screen",
            active = false,
            tint = Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onLockScreen() }
        )
        VideoActionIcon(
            icon = Icons.Default.ContentCut,
            contentDescription = "Trim Clip",
            active = true,
            tint = VColor.AccentB,
            onClick = { Haptics.tick(); onOpenTrim() },
            modifier = Modifier.testTag("action_trim_video_button")
        )
        VideoActionIcon(
            icon = Icons.Default.Subtitles,
            contentDescription = "Audio and Subtitle Tracks",
            active = hasExternalSubtitles,
            tint = if (hasExternalSubtitles) VColor.AccentB else Color.White.copy(alpha = 0.78f),
            onClick = { Haptics.tick(); onOpenTracks(); onPokeControls() },
            modifier = Modifier.testTag("video_tracks_button")
        )
    }
}

@Composable
private fun VideoActionIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
