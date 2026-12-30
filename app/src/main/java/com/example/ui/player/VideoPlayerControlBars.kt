package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ResumeMode
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlin.math.abs

internal fun formatPlaybackSpeed(speed: Float): String {
    return when {
        abs(speed - 0.5f) < 0.02f -> "0.5"
        abs(speed - 0.75f) < 0.02f -> "0.75"
        abs(speed - 1.0f) < 0.02f -> "1.0"
        abs(speed - 1.25f) < 0.02f -> "1.25"
        abs(speed - 1.5f) < 0.02f -> "1.5"
        abs(speed - 2.0f) < 0.02f -> "2.0"
        else -> String.format(java.util.Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')
    }
}

@Composable
internal fun VideoPlayerTopBar(
    title: String,
    decoderMode: DecoderMode,
    aspectMode: AspectMode,
    isBoosted: Boolean,
    resumeMode: ResumeMode,
    playbackSpeed: Float,
    onBack: () -> Unit,
    onCycleDecoder: () -> Unit,
    onCycleAspect: () -> Unit,
    onRequestPip: (() -> Unit)?,
    onLockScreen: () -> Unit,
    onToggleBoost: () -> Unit,
    onCycleResumeMode: () -> Unit,
    onCaptureFrame: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    onPokeControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current
    val statusParts = buildList {
        add(decoderMode.label)
        add("${formatPlaybackSpeed(playbackSpeed)}×")
        if (isBoosted) add("+12dB")
    }.joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.52f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { Haptics.tick(); onBack() },
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("player_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee()
            )
            Text(
                text = statusParts,
                color = Color.White.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = mono,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    Haptics.tick()
                    onCycleAspect()
                    onPokeControls()
                }
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = aspectMode.shortLabel,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        IconButton(
            onClick = { Haptics.tick(); onLockScreen() },
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("video_lock_button")
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = stringResource(R.string.video_lock_screen_cd),
                tint = Color.White
            )
        }

        if (onRequestPip != null) {
            IconButton(
                onClick = { Haptics.tick(); onRequestPip() },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("video_pip_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.video_pip_cd),
                    tint = Color.White
                )
            }
        }

        var showMoreMenu by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { Haptics.tick(); showMoreMenu = true; onPokeControls() },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("video_more_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = Color.White
                )
            }
            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
                modifier = Modifier.background(VColor.Surface1)
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.video_decoder_fmt, decoderMode.label), color = VColor.TextPrimary) },
                    onClick = { showMoreMenu = false; onCycleDecoder() }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                R.string.video_volume_boost_fmt,
                                stringResource(if (isBoosted) R.string.video_boost_on else R.string.video_boost_off)
                            ),
                            color = VColor.TextPrimary
                        )
                    },
                    onClick = { showMoreMenu = false; onToggleBoost() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.video_resume_mode_fmt, resumeMode.name), color = VColor.TextPrimary) },
                    onClick = { showMoreMenu = false; onCycleResumeMode() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.video_capture_frame), color = VColor.TextPrimary) },
                    onClick = { showMoreMenu = false; onCaptureFrame() }
                )
                if (onOpenDetails != null) {
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.media_details_title), color = VColor.TextPrimary) },
                        onClick = { showMoreMenu = false; onOpenDetails() },
                        modifier = Modifier.testTag("video_menu_details_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoCenterTransportCluster(
    isPlaying: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    compact: Boolean,
    onPrevious: () -> Unit,
    onRewind10s: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward10s: () -> Unit,
    onNext: () -> Unit,
    onPokeControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val secondarySize: Dp = if (compact) 48.dp else 52.dp
    val playSize: Dp = if (compact) 58.dp else 68.dp
    val gap: Dp = if (compact) 12.dp else 18.dp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransportCircleButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = stringResource(R.string.video_prev_cd),
            enabled = canPrevious,
            buttonSize = secondarySize,
            iconSize = 24.dp,
            onClick = { onPrevious(); onPokeControls() }
        )
        TransportCircleButton(
            icon = Icons.Default.FastRewind,
            contentDescription = stringResource(R.string.video_rewind_10s_cd),
            enabled = true,
            buttonSize = secondarySize,
            iconSize = 26.dp,
            onClick = { onRewind10s(); onPokeControls() }
        )
        Box(
            modifier = Modifier
                .size(playSize)
                .clip(CircleShape)
                .background(VColor.Accent)
                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable {
                    Haptics.tick()
                    onTogglePlayPause()
                    onPokeControls()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                tint = Color.White,
                modifier = Modifier.size(if (compact) 30.dp else 36.dp)
            )
        }
        TransportCircleButton(
            icon = Icons.Default.FastForward,
            contentDescription = stringResource(R.string.video_forward_10s_cd),
            enabled = true,
            buttonSize = secondarySize,
            iconSize = 26.dp,
            onClick = { onForward10s(); onPokeControls() }
        )
        TransportCircleButton(
            icon = Icons.Default.SkipNext,
            contentDescription = stringResource(R.string.video_next_cd),
            enabled = canNext,
            buttonSize = secondarySize,
            iconSize = 24.dp,
            onClick = { onNext(); onPokeControls() }
        )
    }
}

@Composable
private fun TransportCircleButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(buttonSize)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = if (enabled) 0.50f else 0.25f))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.16f else 0.06f), CircleShape)
            .clickable(enabled = enabled) {
                Haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.30f),
            modifier = Modifier.size(iconSize)
        )
    }
}
