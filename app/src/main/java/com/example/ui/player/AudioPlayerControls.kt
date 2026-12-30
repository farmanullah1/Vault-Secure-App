package com.example.ui.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.core.DiagLog
import com.example.security.VaultMediaDataSourceFactory
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@Composable
fun AudioPlayerTopBar(
    sleepTimerActive: Boolean,
    sleepTimerFormatted: String,
    hasBookmarks: Boolean,
    eqUiState: EqUiState,
    abLoopEnabled: Boolean,
    onBack: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleVolumeBoost: () -> Unit,
    onToggleAbLoop: () -> Unit,
    onOpenDetails: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { Haptics.tick(); onBack() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("audio_back_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = VColor.TextPrimary)
        }
        Spacer(Modifier.weight(1f))
        if (sleepTimerActive) {
            GlassPanel(radius = 8.dp) {
                Text(
                    text = sleepTimerFormatted,
                    color = VColor.AccentB,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LocalMonoFontFamily.current, fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        IconButton(
            onClick = { Haptics.tick(); onOpenBookmarks() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("audio_bookmarks_button")
        ) {
            Icon(
                if (hasBookmarks) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = stringResource(R.string.audio_bookmarks_cd),
                tint = if (hasBookmarks) VColor.Warning else VColor.TextSecondary
            )
        }
        IconButton(
            onClick = { Haptics.tick(); onOpenQueue() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("audio_queue_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.audio_queue_cd), tint = VColor.TextSecondary)
        }
        IconButton(
            onClick = { Haptics.tick(); onOpenSleepTimer() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Bedtime, contentDescription = stringResource(R.string.audio_sleep_timer_cd), tint = if (sleepTimerActive) VColor.AccentB else VColor.TextSecondary)
        }
        IconButton(
            onClick = { Haptics.tick(); onOpenEqualizer() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("action_audio_equalizer_button")
        ) {
            Icon(
                Icons.Default.GraphicEq,
                contentDescription = stringResource(R.string.audio_eq_cd),
                tint = if (eqUiState.preset != EqPreset.FLAT || eqUiState.loudnessBoostEnabled) VColor.AccentB else VColor.TextSecondary
            )
        }
        var showMenu by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { Haptics.tick(); showMenu = true }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_options), tint = VColor.TextSecondary)
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(VColor.Surface1)) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                R.string.video_volume_boost_fmt,
                                stringResource(if (eqUiState.loudnessBoostEnabled) R.string.video_boost_on else R.string.video_boost_off)
                            ),
                            color = VColor.TextPrimary
                        )
                    },
                    onClick = {
                        showMenu = false
                        onToggleVolumeBoost()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (abLoopEnabled) R.string.audio_ab_loop_exit else R.string.audio_ab_loop_enter), color = VColor.TextPrimary) },
                    onClick = {
                        showMenu = false
                        onToggleAbLoop()
                    }
                )
                if (onOpenDetails != null) {
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.media_details_title), color = VColor.TextPrimary) },
                        onClick = {
                            showMenu = false
                            onOpenDetails()
                        },
                        modifier = Modifier.testTag("audio_menu_details_button")
                    )
                }
            }
        }
    }
}

@Composable
fun AudioPlaybackErrorCard(
    errorMessage: String,
    onRetry: () -> Unit
) {
    Surface(
        color = VColor.Danger.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("audio_error_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = VColor.Danger)
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.audio_playback_error), color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(errorMessage, color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("audio_retry_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
fun AudioQuickControlsBar(
    playbackSpeed: Float,
    eqUiState: EqUiState,
    bookmarkCount: Int,
    abLoopEnabled: Boolean,
    sleepTimerActive: Boolean,
    sleepTimerFormatted: String,
    onCycleSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onToggleAbLoop: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("audio_quick_controls_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AudioQuickPill(
            icon = Icons.Default.Speed,
            label = "${playbackSpeed}×",
            active = playbackSpeed != 1.0f,
            onClick = { Haptics.tick(); onCycleSpeed() }
        )
        AudioQuickPill(
            icon = Icons.Default.GraphicEq,
            label = eqUiState.preset.title,
            active = eqUiState.preset != EqPreset.FLAT || eqUiState.loudnessBoostEnabled,
            onClick = { Haptics.tick(); onOpenEqualizer() }
        )
        AudioQuickPill(
            icon = Icons.Default.Bookmark,
            label = if (bookmarkCount == 0) stringResource(R.string.audio_pill_bookmark) else stringResource(R.string.audio_pill_marks_fmt, bookmarkCount),
            active = bookmarkCount > 0,
            onClick = { Haptics.tick(); onOpenBookmarks() }
        )
        AudioQuickPill(
            icon = Icons.Default.Repeat,
            label = stringResource(if (abLoopEnabled) R.string.audio_pill_ab_on else R.string.audio_pill_ab),
            active = abLoopEnabled,
            onClick = { Haptics.tick(); onToggleAbLoop() }
        )
        AudioQuickPill(
            icon = Icons.Default.Bedtime,
            label = if (sleepTimerActive) sleepTimerFormatted else stringResource(R.string.audio_pill_sleep),
            active = sleepTimerActive,
            onClick = { Haptics.tick(); onOpenSleepTimer() }
        )
    }
}

@Composable
fun AudioTransportRow(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    canPrevious: Boolean,
    canNext: Boolean,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { Haptics.tick(); onToggleShuffle() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Shuffle, contentDescription = stringResource(R.string.audio_shuffle_cd), tint = if (isShuffle) VColor.AccentB else VColor.TextSecondary)
        }
        IconButton(
            onClick = { Haptics.tick(); onPrevious() },
            enabled = canPrevious,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.audio_prev_cd), tint = if (canPrevious) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f), modifier = Modifier.size(32.dp))
        }
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(VColor.Accent)
                .clickable { Haptics.tick(); onTogglePlayPause() },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play), tint = Color.White, modifier = Modifier.size(36.dp))
        }
        IconButton(
            onClick = { Haptics.tick(); onNext() },
            enabled = canNext,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.audio_next_cd), tint = if (canNext) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f), modifier = Modifier.size(32.dp))
        }
        IconButton(
            onClick = { Haptics.tick(); onCycleRepeat() },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, contentDescription = stringResource(R.string.audio_repeat_cd), tint = if (repeatMode != Player.REPEAT_MODE_OFF) VColor.AccentB else VColor.TextSecondary)
        }
    }
}

@Composable
fun AudioPlayerModalsHost(
    currentItem: VaultMediaItem?,
    currentPosition: Long,
    queueList: List<VaultMediaItem>,
    currentIndex: Int,
    showQueueSheet: Boolean,
    onResetOrder: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onUpdateQueue: (List<VaultMediaItem>, Long?) -> Unit,
    onDismissQueue: () -> Unit,
    showSleepTimerDialog: Boolean,
    sleepTimerActive: Boolean,
    sleepTimerRemainingSeconds: Long,
    onSelectSleepMinutes: (Int) -> Unit,
    onDismissSleepTimer: () -> Unit,
    showEqualizerSheet: Boolean,
    eqUiState: EqUiState,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onToggleLoudnessBoost: (Boolean) -> Unit,
    onDismissEqualizer: () -> Unit,
    showBookmarksSheet: Boolean,
    bookmarks: List<MediaBookmarkEntity>,
    onAddBookmark: (Long, String) -> Unit,
    onSeekToBookmark: (Long) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismissBookmarks: () -> Unit
) {
    if (showQueueSheet) {
        AudioQueueSheet(
            queueList = queueList,
            currentIndex = currentIndex,
            onResetOrder = onResetOrder,
            onSelectIndex = onSelectQueueIndex,
            onUpdateQueue = onUpdateQueue,
            onDismiss = onDismissQueue
        )
    }

    if (showSleepTimerDialog) {
        AudioSleepTimerSheet(
            sleepTimerActive = sleepTimerActive,
            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
            onSelectMinutes = onSelectSleepMinutes,
            onDismiss = onDismissSleepTimer
        )
    }

    if (showEqualizerSheet) {
        PlayerEqualizerSheet(
            state = eqUiState,
            onSelectPreset = onSelectEqPreset,
            onBandChange = onEqBandChange,
            onToggleLoudnessBoost = onToggleLoudnessBoost,
            onDismiss = onDismissEqualizer
        )
    }

    if (showBookmarksSheet && currentItem != null) {
        PlayerBookmarksSheet(
            currentPositionMs = currentPosition,
            bookmarks = bookmarks,
            onAddBookmark = onAddBookmark,
            onSeekTo = onSeekToBookmark,
            onDeleteBookmark = onDeleteBookmark,
            onDismiss = onDismissBookmarks
        )
    }
}

@OptIn(UnstableApi::class)
fun createVaultAudioPlayer(
    context: Context,
    item: VaultMediaItem,
    repeatMode: Int,
    isShuffle: Boolean,
    loopControllerOut: (LoopController) -> Unit,
    onReady: (ExoPlayer, Long) -> Unit,
    onEnded: () -> Unit,
    onIsPlayingChanged: (Boolean, Long, Long) -> Unit,
    onError: (String) -> Unit
): ExoPlayer {
    val player = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(VaultMediaDataSourceFactory(context)))
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    loopControllerOut(LoopController(player))
    player.setMediaItem(MediaItem.fromUri(Uri.parse(item.uriString)))
    player.repeatMode = repeatMode
    player.shuffleModeEnabled = isShuffle
    player.prepare()

    player.addListener(object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_READY) {
                onReady(player, player.duration.coerceAtLeast(0L))
            } else if (state == Player.STATE_ENDED) {
                onEnded()
            }
        }

        override fun onIsPlayingChanged(playing: Boolean) {
            onIsPlayingChanged(playing, player.currentPosition, player.duration.coerceAtLeast(0L))
        }

        override fun onPlayerError(error: PlaybackException) {
            DiagLog.e("AudioPlayer", "Playback failed id=${item.id}", error)
            onError(error.localizedMessage ?: "Unable to decode audio track")
        }
    })
    return player
}

