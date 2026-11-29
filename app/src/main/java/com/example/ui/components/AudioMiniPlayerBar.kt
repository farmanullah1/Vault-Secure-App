package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.player.AudioMiniPlayerState
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration

/**
 * Persistent docked mini-player bar synced live with AudioPlaybackController.
 */
@Composable
fun AudioMiniPlayerBar(
    state: AudioMiniPlayerState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeItem ?: return
    val mono = LocalMonoFontFamily.current
    val canNext = state.currentIndex < state.queue.lastIndex

    GlassPanel(
        radius = Dimens.radiusMiniPlayer,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
            .pressable(onClick = { Haptics.tick(); onOpenFullPlayer() })
            .testTag("audio_mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active.fileName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    val timePart = if (state.durationMs > 0L) {
                        "${formatDuration(state.positionMs)} / ${formatDuration(state.durationMs)}"
                    } else {
                        "Tap for full player"
                    }
                    Text(
                        text = timePart,
                        fontSize = 11.sp,
                        fontFamily = mono,
                        color = VColor.TextSecondary,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { Haptics.tick(); onTogglePlayPause() },
                    modifier = Modifier.size(Dimens.Touch).testTag("mini_player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = VColor.AccentSolid
                    )
                }
                if (canNext) {
                    IconButton(
                        onClick = { Haptics.tick(); onNext() },
                        modifier = Modifier.size(Dimens.Touch).testTag("mini_player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next track",
                            tint = VColor.TextPrimary
                        )
                    }
                }
                IconButton(
                    onClick = { Haptics.tick(); onClose() },
                    modifier = Modifier.size(Dimens.Touch).testTag("mini_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Audio",
                        tint = VColor.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { state.progressFraction },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = VColor.AccentSolid,
                trackColor = VColor.Surface2
            )
        }
    }
}
