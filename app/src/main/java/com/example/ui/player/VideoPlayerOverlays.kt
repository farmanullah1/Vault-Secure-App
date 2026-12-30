package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.onAccentSolid

enum class AspectMode(val label: String, val shortLabel: String) {
    FIT("Fit", "Fit"),
    FILL("Fill / Zoom", "Fill"),
    STRETCH("Stretch", "Stretch")
}

enum class DecoderMode(val label: String) {
    AUTO("Auto"),
    HW("HW"),
    SW("SW")
}

@Composable
fun VideoLockOverlay(
    onTapWhileLocked: () -> Unit,
    onUnlock: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTapWhileLocked() })
            },
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(radius = 28.dp, modifier = Modifier.padding(16.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentB.copy(alpha = 0.3f))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { onUnlock() },
                                onTap = { onTapWhileLocked() }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = stringResource(R.string.video_unlock_cd), tint = VColor.AccentB, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.video_long_press_unlock), color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoEndCardOverlay(
    hasNext: Boolean,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(radius = 24.dp, modifier = Modifier.widthIn(max = 420.dp)) {
            Column(
                Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.video_playback_finished), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onReplay, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                        Icon(Icons.Default.Replay, contentDescription = null, tint = VColor.AccentB)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.video_replay), color = VColor.AccentB)
                    }
                    if (hasNext) {
                        TextButton(onClick = onNext, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                            Text(stringResource(R.string.video_next_video), color = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White)
                        }
                    }
                    TextButton(onClick = onDone, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                        Text(stringResource(R.string.video_done), color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoErrorOverlay(
    errorMessage: String,
    canTrySwDecoder: Boolean,
    onRetry: () -> Unit,
    onTrySwDecoder: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.84f)).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VColor.Surface1,
            border = BorderStroke(1.dp, VColor.Outline),
            modifier = Modifier.widthIn(max = 420.dp).testTag("video_error_card")
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(40.dp))
                Text(stringResource(R.string.video_unable_to_play), color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(errorMessage, color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("video_retry_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_retry))
                    }
                    if (canTrySwDecoder) {
                        OutlinedButton(
                            onClick = onTrySwDecoder,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("video_try_sw_button")
                        ) {
                            Text(stringResource(R.string.video_try_sw_decoder), color = VColor.TextPrimary)
                        }
                    }
                    OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.video_go_back), color = VColor.TextSecondary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoTrackSelectorSheet(
    currentTracks: Tracks,
    hasExternalSubtitles: Boolean,
    externalSubLabel: String?,
    subOffsetMs: Long,
    onSelectAudioTrack: (TrackSelectionOverride, String) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitleTrack: (TrackSelectionOverride, String) -> Unit,
    onLoadExternalSubtitle: () -> Unit,
    onAdjustSubOffset: (deltaMs: Long) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        val audioGroups = remember(currentTracks) { currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO } }
        val textGroups = remember(currentTracks) { currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT } }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.video_audio_subtitles), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.video_audio_tracks), style = MaterialTheme.typography.titleSmall, color = VColor.TextPrimary)
            }
            if (audioGroups.isEmpty()) {
                Text(stringResource(R.string.video_default_audio_stream), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            } else {
                audioGroups.forEachIndexed { gIdx, group ->
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.uppercase() ?: "UND"
                        val label = fmt.label ?: stringResource(R.string.video_audio_track_fmt, gIdx + 1, lang)
                        val isSelected = group.isTrackSelected(tIdx)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) VColor.AccentContainer else VColor.Surface2,
                            border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectAudioTrack(TrackSelectionOverride(group.mediaTrackGroup, tIdx), label)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                                if (isSelected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_selected), tint = VColor.AccentSolid)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = VColor.Outline.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Subtitles, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.video_subtitles), style = MaterialTheme.typography.titleSmall, color = VColor.TextPrimary)
                }
                TextButton(onClick = onLoadExternalSubtitle, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text(stringResource(R.string.video_load_srt_vtt), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDisableSubtitles()
                        onDismiss()
                    }
            ) {
                Text(stringResource(R.string.video_subtitles_off), color = VColor.TextSecondary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
            }

            textGroups.forEachIndexed { gIdx, group ->
                for (tIdx in 0 until group.length) {
                    val fmt = group.getTrackFormat(tIdx)
                    val lang = fmt.language?.uppercase() ?: "CC"
                    val label = fmt.label ?: stringResource(R.string.video_subtitle_track_fmt, gIdx + 1, lang)
                    val isSelected = group.isTrackSelected(tIdx)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) VColor.AccentContainer else VColor.Surface2,
                        border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectSubtitleTrack(TrackSelectionOverride(group.mediaTrackGroup, tIdx), label)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                            if (isSelected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_selected), tint = VColor.AccentSolid)
                        }
                    }
                }
            }

            if (hasExternalSubtitles) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val subFallback = externalSubLabel ?: stringResource(R.string.video_subtitle_default)
                        Text(
                            text = "$subFallback (${if (subOffsetMs >= 0) "+" else ""}${subOffsetMs}ms)",
                            style = MaterialTheme.typography.labelMedium,
                            color = VColor.TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = { onAdjustSubOffset(-500L) }, modifier = Modifier.heightIn(min = Dimens.Touch)) { Text("-0.5s", color = VColor.AccentSolid) }
                        TextButton(onClick = { onAdjustSubOffset(500L) }, modifier = Modifier.heightIn(min = Dimens.Touch)) { Text("+0.5s", color = VColor.AccentSolid) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
