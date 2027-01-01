package com.example.ui.screens

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.core.findActivity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.AudioWaveformCanvas
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.AbLoopControlPill
import com.example.ui.player.AudioPlaybackController
import com.example.ui.player.AudioPlaybackErrorCard
import com.example.ui.player.AudioPlayerModalsHost
import com.example.ui.player.AudioPlayerTopBar
import com.example.ui.player.AudioQuickControlsBar
import com.example.ui.player.AudioTransportRow
import com.example.ui.player.AudioVinylArtwork
import com.example.ui.player.PlayerSeekBar
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.util.formatDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@OptIn(UnstableApi::class)
@Composable
fun AudioPlayerScreen(
    controller: AudioPlaybackController,
    mediaList: List<VaultMediaItem>,
    initialMediaId: Long,
    observeBookmarks: ((Long) -> Flow<List<MediaBookmarkEntity>>)? = null,
    onAddBookmark: ((Long, Long, String) -> Unit)? = null,
    onDeleteBookmark: ((Long) -> Unit)? = null,
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val messenger = LocalTransientMessenger.current
    val state by controller.state.collectAsState()

    LaunchedEffect(initialMediaId, mediaList) {
        controller.playFromQueue(mediaList, initialMediaId)
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller.persistCurrentState()
        }
    }

    val currentItem = state.activeItem
    val bookmarksFlow = remember(currentItem?.id, observeBookmarks) {
        val id = currentItem?.id
        if (id != null && observeBookmarks != null) observeBookmarks(id) else flowOf(emptyList())
    }
    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())

    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showDetailsSheet by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showDetailsSheet -> showDetailsSheet = false
            showBookmarksSheet -> showBookmarksSheet = false
            showEqualizerSheet -> showEqualizerSheet = false
            showQueueSheet -> showQueueSheet = false
            showSleepTimerDialog -> showSleepTimerDialog = false
            else -> {
                controller.persistCurrentState()
                onBack()
            }
        }
    }

    val audioWave2 = com.example.security.LocalVaultCustomization.current.wave2.screens
    val ambientTint = if (audioWave2.audioTintUsesCategory) VColor.Audio else VColor.AccentSolid
    VaultAmbientBackground(tintColor = ambientTint, modifier = Modifier.fillMaxSize().testTag("audio_player_screen")) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            AudioPlayerTopBar(
                sleepTimerActive = state.sleepTimerActive,
                sleepTimerFormatted = controller.formatSleepRemaining(),
                hasBookmarks = bookmarks.isNotEmpty(),
                eqUiState = state.eqUiState,
                abLoopEnabled = state.abLoopEnabled,
                onBack = { controller.persistCurrentState(); onBack() },
                onOpenBookmarks = { showBookmarksSheet = true },
                onOpenQueue = { showQueueSheet = true },
                onOpenSleepTimer = { showSleepTimerDialog = true },
                onOpenEqualizer = { showEqualizerSheet = true },
                onToggleVolumeBoost = { controller.setLoudnessBoost(!state.eqUiState.loudnessBoostEnabled) },
                onToggleAbLoop = { controller.toggleAbLoop() },
                onOpenDetails = if (currentItem != null) { { showDetailsSheet = true } } else null
            )

            when (audioWave2.audioStageStyle) {
                com.example.security.AudioStageStyle.VINYL_DISC -> {
                    Spacer(Modifier.height(16.dp))
                    AudioVinylArtwork(isPlaying = state.isPlaying, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(22.dp))
                }
                com.example.security.AudioStageStyle.CLEAN_CARD -> {
                    Spacer(Modifier.height(16.dp))
                    GlassPanel(radius = 20.dp, modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            androidx.compose.material3.Text(
                                text = currentItem?.fileName?.substringBeforeLast('.') ?: "♪",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ambientTint,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
                com.example.security.AudioStageStyle.MINIMAL_BAR -> {
                    Spacer(Modifier.height(12.dp))
                }
            }

            Text(
                text = currentItem?.fileName ?: "No Audio Playing",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee()
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${currentItem?.folderName ?: "Vault Audio"} • Track ${state.currentIndex + 1}/${state.queue.size.coerceAtLeast(1)}",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (state.eqUiState.loudnessBoostEnabled) {
                    Spacer(Modifier.width(8.dp))
                    GlassPanel(radius = 8.dp) {
                        Text("+12dB Boost", color = VColor.AccentB, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val currentPlaybackError = state.errorMessage
            if (currentPlaybackError != null) {
                AudioPlaybackErrorCard(
                    errorMessage = currentPlaybackError,
                    onRetry = { controller.retryCurrent() }
                )
            } else if (audioWave2.audioShowVisualizer) {
                AudioWaveformCanvas(isPlaying = state.isPlaying, barCount = 38, height = 54.dp, modifier = Modifier.padding(horizontal = 4.dp))
            }

            if (state.abLoopEnabled) {
                Spacer(Modifier.height(8.dp))
                AbLoopControlPill(
                    aMs = state.loopA,
                    bMs = state.loopB,
                    onSetA = { controller.setLoopA() },
                    onSetB = { controller.setLoopB() },
                    onClear = { controller.clearAbLoop() },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(Modifier.height(10.dp))
            PlayerSeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                bufferedMs = state.bufferedMs,
                a = state.loopA,
                b = state.loopB,
                bookmarks = bookmarks.map { it.positionMs },
                onSeekEnd = { controller.seekTo(it) }
            )

            val mono = LocalMonoFontFamily.current
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(state.positionMs), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum"))
                Text(formatDuration(state.durationMs), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum"))
            }

            Spacer(Modifier.height(12.dp))
            AudioQuickControlsBar(
                playbackSpeed = state.playbackSpeed,
                eqUiState = state.eqUiState,
                bookmarkCount = bookmarks.size,
                abLoopEnabled = state.abLoopEnabled,
                sleepTimerActive = state.sleepTimerActive,
                sleepTimerFormatted = controller.formatSleepRemaining(),
                onCycleSpeed = {
                    val next = controller.cycleSpeed()
                    messenger.show("Playback speed ${next}×")
                },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenBookmarks = { showBookmarksSheet = true },
                onToggleAbLoop = { controller.toggleAbLoop() },
                onOpenSleepTimer = { showSleepTimerDialog = true }
            )

            Spacer(Modifier.height(16.dp))
            AudioTransportRow(
                isPlaying = state.isPlaying,
                isShuffle = state.isShuffle,
                repeatMode = state.repeatMode,
                canPrevious = state.currentIndex > 0,
                canNext = state.currentIndex < state.queue.lastIndex,
                onToggleShuffle = {
                    val next = controller.toggleShuffle()
                    messenger.show(if (next) "Shuffle ON" else "Shuffle OFF")
                },
                onPrevious = { controller.playPrevious() },
                onTogglePlayPause = { controller.togglePlayPause() },
                onNext = { controller.playNext() },
                onCycleRepeat = {
                    val nextRepeat = controller.cycleRepeatMode()
                    messenger.show(
                        when (nextRepeat) {
                            Player.REPEAT_MODE_ONE -> "Repeat: Track"
                            Player.REPEAT_MODE_ALL -> "Repeat: All"
                            else -> "Repeat: Off"
                        }
                    )
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    AudioPlayerModalsHost(
        currentItem = currentItem,
        currentPosition = state.positionMs,
        queueList = state.queue,
        currentIndex = state.currentIndex,
        showQueueSheet = showQueueSheet,
        onResetOrder = { controller.updateQueue(mediaList, currentItem?.id) },
        onSelectQueueIndex = { controller.selectQueueIndex(it) },
        onUpdateQueue = { list, activeId -> controller.updateQueue(list, activeId) },
        onDismissQueue = { showQueueSheet = false },
        showSleepTimerDialog = showSleepTimerDialog,
        sleepTimerActive = state.sleepTimerActive,
        sleepTimerRemainingSeconds = state.sleepTimerRemainingSeconds.toLong(),
        onSelectSleepMinutes = { controller.setSleepTimerMinutes(it) },
        onDismissSleepTimer = { showSleepTimerDialog = false },
        showEqualizerSheet = showEqualizerSheet,
        eqUiState = state.eqUiState,
        onSelectEqPreset = { controller.selectEqPreset(it) },
        onEqBandChange = { idx, value -> controller.setEqBandLevel(idx, value) },
        onToggleLoudnessBoost = { enable -> controller.setLoudnessBoost(enable) },
        onDismissEqualizer = { showEqualizerSheet = false },
        showBookmarksSheet = showBookmarksSheet,
        bookmarks = bookmarks,
        onAddBookmark = { pos, label -> currentItem?.let { onAddBookmark?.invoke(it.id, pos, label) } },
        onSeekToBookmark = { target -> controller.seekTo(target) },
        onDeleteBookmark = { id -> onDeleteBookmark?.invoke(id) },
        onDismissBookmarks = { showBookmarksSheet = false }
    )

    if (showDetailsSheet) {
        com.example.ui.components.VaultMediaDetailsWithQuickActionsHost(
            item = currentItem,
            onRenameItem = onRenameItem,
            onUpdateTags = onUpdateTags,
            onDismiss = { showDetailsSheet = false }
        )
    }
}
