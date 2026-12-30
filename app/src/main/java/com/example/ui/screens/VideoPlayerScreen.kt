package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.example.core.findActivity
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.ResumeMode
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.ResumeChip
import com.example.ui.player.DecoderMode
import com.example.ui.player.Hud
import com.example.ui.player.LoopMode
import com.example.ui.player.VideoPlayerControlsOverlay
import com.example.ui.player.VideoPlayerLifecycleEffects
import com.example.ui.player.VideoPlayerModalsHost
import com.example.ui.player.VideoPlayerStageOverlays
import com.example.ui.player.VideoPlayerStageSurface
import com.example.ui.player.rememberSubtitleFileLauncher
import com.example.ui.player.rememberVideoPlayerSessionState
import com.example.ui.theme.Motion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

data class ResumeChipState(val positionMs: Long, val mode: ResumeMode)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    item: VaultMediaItem,
    mediaList: List<VaultMediaItem> = listOf(item),
    onBack: () -> Unit,
    onSavePlaybackPosition: ((Long, Long) -> Unit)? = null,
    onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)? = null,
    onSavePlaybackState: ((Long, Long, Long, Float, Int) -> Unit)? = null,
    observeBookmarks: ((Long) -> Flow<List<MediaBookmarkEntity>>)? = null,
    onAddBookmark: ((Long, Long, String) -> Unit)? = null,
    onDeleteBookmark: ((Long) -> Unit)? = null,
    isWatermarkEnabled: Boolean = false,
    onSaveTrimmedClip: ((VaultMediaItem, Long, Long, String) -> Unit)? = null,
    isInPip: Boolean = false,
    onPlayingChanged: ((Boolean) -> Unit)? = null,
    onRequestPip: (() -> Unit)? = null,
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current

    val safeList = remember(mediaList, item) { if (mediaList.isNotEmpty()) mediaList else listOf(item) }
    var currentIndex by remember(safeList, item.id) {
        val idx = safeList.indexOfFirst { it.id == item.id }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    val currentItem = safeList.getOrNull(currentIndex) ?: item
    val db = remember { VaultDatabase.getInstance(context) }
    val memoryDao = remember { db.playbackMemoryDao() }
    val bookmarksFlow = remember(currentItem.id, observeBookmarks) {
        observeBookmarks?.invoke(currentItem.id) ?: flowOf(emptyList())
    }
    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())

    val prefs = remember { context.getSharedPreferences("vault_player_prefs", Context.MODE_PRIVATE) }
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 130.dp.toPx() } }
    var bottomControlsClearance by remember { mutableStateOf(168.dp) }
    var showDetailsSheet by remember { mutableStateOf(false) }

    val state = rememberVideoPlayerSessionState(
        context = context,
        activity = activity,
        messenger = messenger,
        memoryDao = memoryDao,
        prefs = prefs,
        dismissThresholdPx = dismissThresholdPx,
        onBack = onBack,
        onPlayingChanged = onPlayingChanged,
        onSavePlaybackPosition = onSavePlaybackPosition,
        onSaveFullPlaybackPosition = onSaveFullPlaybackPosition,
        onSavePlaybackState = onSavePlaybackState
    )

    val subtitleFileLauncher = rememberSubtitleFileLauncher(
        context = context,
        scope = scope,
        messenger = messenger
    ) { parsed, label ->
        state.externalSubCues = parsed
        state.externalSubLabel = label
        state.subOffsetMs = 0L
    }

    val animatedDismissY by animateFloatAsState(
        targetValue = if (state.isDraggingDismiss) state.dismissDragY else 0f,
        animationSpec = Motion.spring(),
        label = "video_dismiss_y"
    )
    val effectiveDismissY = if (state.isDraggingDismiss) state.dismissDragY else animatedDismissY
    val dismissProgress = (effectiveDismissY / (dismissThresholdPx * 1.4f)).coerceIn(0f, 1f)

    LaunchedEffect(currentItem.id) {
        state.showEndCard = false
        state.errorMessage = null
        state.loopA = -1L
        state.loopB = -1L
        state.loopModeState = LoopMode.OFF
        state.initializePlayer(currentItem)
        state.pokeControls()
    }

    VideoPlayerLifecycleEffects(
        context = context,
        activity = activity,
        messenger = messenger,
        windowControls = state.windowControls,
        controlsVisible = state.controlsVisible,
        isPlaying = state.isPlaying,
        getPlayer = { state.exoPlayer },
        getLoopController = { state.loopController },
        eqManager = state.eqManager,
        onEqStateChanged = { state.eqUiState = it },
        onPositionTick = { pos, dur, buffered ->
            state.currentPosition = pos
            state.totalDuration = dur
            state.bufferedPosition = buffered
        },
        onPersistPosition = { pos, dur -> state.persistPosition(currentItem.id, pos, dur) }
    )

    BackHandler {
        when {
            state.showTrackSheet -> state.showTrackSheet = false
            state.showEqualizerSheet -> state.showEqualizerSheet = false
            state.showBookmarksSheet -> state.showBookmarksSheet = false
            showDetailsSheet -> showDetailsSheet = false
            state.isLocked -> state.showHud(Hud.Text("Locked · Long-press the lock icon to unlock"))
            else -> {
                state.exoPlayer?.let { state.persistPosition(currentItem.id, it.currentPosition, it.duration) }
                onBack()
            }
        }
    }

    val gestureCallbacks = remember(currentItem.id) {
        state.createGestureCallbacks { currentItem.id }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - dismissProgress * 0.65f).coerceIn(0.25f, 1f)))
            .testTag("video_player_screen")
    ) {
        VideoPlayerStageSurface(
            exoPlayer = state.exoPlayer,
            aspectMode = state.aspectMode,
            isLocked = state.isLocked,
            zoomScale = state.zoomScale,
            panOffset = state.panOffset,
            effectiveDismissY = effectiveDismissY,
            dismissProgress = dismissProgress,
            isDraggingDismiss = state.isDraggingDismiss,
            dismissDragY = state.dismissDragY,
            passedDismissThreshold = state.passedDismissThreshold,
            isWatermarkEnabled = isWatermarkEnabled,
            gestureCallbacks = gestureCallbacks
        )

        VideoPlayerControlsOverlay(
            visible = state.controlsVisible && !state.isLocked && !state.isDraggingDismiss && !isInPip,
            title = currentItem.fileName,
            decoderMode = state.decoderMode,
            aspectMode = state.aspectMode,
            isPlaying = state.isPlaying,
            isBoosted = state.eqUiState.loudnessBoostEnabled,
            resumeMode = state.resumeMode,
            playbackSpeed = state.playbackSpeed,
            currentPosition = state.currentPosition,
            totalDuration = state.totalDuration,
            bufferedPosition = state.bufferedPosition,
            loopMode = state.loopModeState,
            loopA = state.loopA,
            loopB = state.loopB,
            bookmarkPositions = bookmarks.map { it.positionMs },
            hasExternalSubtitles = state.externalSubCues.isNotEmpty(),
            canPrevious = currentIndex > 0,
            canNext = currentIndex < safeList.lastIndex,
            onBack = { state.exoPlayer?.let { state.persistPosition(currentItem.id, it.currentPosition, it.duration) }; onBack() },
            onCycleDecoder = { state.cycleDecoder(currentItem) },
            onCycleAspect = { state.cycleAspectMode(); state.pokeControls() },
            onRequestPip = onRequestPip?.let { cb ->
                { state.exoPlayer?.let { state.persistPosition(currentItem.id, it.currentPosition, it.duration) }; cb() }
            },
            onToggleBoost = { state.setVolumeBoost(!state.eqUiState.loudnessBoostEnabled) },
            onCycleResumeMode = { state.cycleResumeMode() },
            onSetSpeed = { nextSpeed -> state.setSpeed(currentItem.id, nextSpeed) },
            onOpenTracks = { state.showTrackSheet = true },
            onOpenEqualizer = { state.showEqualizerSheet = true },
            onOpenBookmarks = { state.showBookmarksSheet = true },
            onCaptureFrame = { state.captureFrame(currentItem) },
            onSeekStart = { state.pokeControls() },
            onSeek = { target -> state.currentPosition = target; state.pokeControls() },
            onSeekEnd = { target -> state.exoPlayer?.seekTo(target); state.pokeControls() },
            onPrevious = { if (currentIndex > 0) { currentIndex--; state.pokeControls() } },
            onNext = { if (currentIndex < safeList.lastIndex) { currentIndex++; state.pokeControls() } },
            onRewind10s = { state.seekRelative(-10_000L, "−10 s") },
            onForward10s = { state.seekRelative(10_000L, "+10 s") },
            onTogglePlayPause = {
                val p = state.exoPlayer ?: return@VideoPlayerControlsOverlay
                if (p.isPlaying) p.pause() else p.play()
            },
            onStepFrame = { delta -> state.stepFrame(delta) },
            onCycleLoopMode = { state.cycleLoopMode() },
            onSetLoopA = { state.setLoopA() },
            onSetLoopB = { state.setLoopB() },
            onClearAbLoop = { state.clearAbLoop() },
            onToggleOrientation = { state.toggleOrientation() },
            onLockScreen = { state.isLocked = true; state.controlsVisible = false; messenger.show("Screen locked. Long-press padlock to unlock.") },
            onOpenTrim = { state.exoPlayer?.pause(); state.showTrimDialog = true },
            onOpenDetails = { state.exoPlayer?.pause(); showDetailsSheet = true },
            onPokeControls = { state.pokeControls() },
            onBottomControlsClearanceChanged = { bottomControlsClearance = it }
        )

        VideoPlayerStageOverlays(
            isInPip = isInPip,
            isLocked = state.isLocked,
            showEndCard = state.showEndCard,
            hasNext = currentIndex < safeList.lastIndex,
            errorMessage = state.errorMessage,
            canTrySwDecoder = state.decoderMode != DecoderMode.SW,
            controlsVisible = state.controlsVisible,
            currentPosition = state.currentPosition,
            externalSubCues = state.externalSubCues,
            subOffsetMs = state.subOffsetMs,
            hud = state.hud,
            subtitleBottomClearance = bottomControlsClearance,
            onTapWhileLocked = { state.showHud(Hud.Text("Press and hold 1s to unlock")) },
            onUnlock = { state.isLocked = false; state.pokeControls(); messenger.show("Screen unlocked") },
            onReplay = { state.showEndCard = false; state.exoPlayer?.seekTo(0L); state.exoPlayer?.play() },
            onNext = { state.showEndCard = false; currentIndex++ },
            onDone = { state.showEndCard = false; onBack() },
            onRetryError = { state.errorMessage = null; state.initializePlayer(currentItem) },
            onTrySwDecoder = {
                state.decoderMode = DecoderMode.SW
                prefs.edit().putString("decoder_mode", DecoderMode.SW.name).apply()
                state.errorMessage = null
                state.initializePlayer(currentItem)
            },
            onErrorBack = onBack,
            resumeChipContent = {
                state.resumeChip?.let { chip ->
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = if (state.controlsVisible && !state.isLocked) 76.dp else 20.dp)
                    ) {
                        ResumeChip(
                            positionMs = chip.positionMs,
                            mode = chip.mode,
                            onResume = { state.resumeChip = null },
                            onStartOver = { state.exoPlayer?.seekTo(0L); state.resumeChip = null; messenger.show("Starting over from beginning") },
                            onDone = { state.resumeChip = null }
                        )
                    }
                }
            }
        )

        VideoPlayerModalsHost(
            currentItem = currentItem,
            currentPosition = state.currentPosition,
            totalDuration = state.totalDuration,
            showTrimDialog = state.showTrimDialog,
            onDismissTrim = { state.showTrimDialog = false },
            onSaveClip = { startMs, endMs, clipName ->
                onSaveTrimmedClip?.invoke(currentItem, startMs, endMs, clipName)
                messenger.show("Clip extracted successfully")
            },
            showTrackSheet = state.showTrackSheet,
            currentTracks = state.currentTracks,
            hasExternalSubtitles = state.externalSubCues.isNotEmpty(),
            externalSubLabel = state.externalSubLabel,
            subOffsetMs = state.subOffsetMs,
            onSelectAudioTrack = { override, label -> state.selectAudioTrack(override, label) },
            onDisableSubtitles = { state.disableSubtitles() },
            onSelectSubtitleTrack = { override, label -> state.selectSubtitleTrack(override, label) },
            onLoadExternalSubtitle = { subtitleFileLauncher.launch(arrayOf("*/*")) },
            onAdjustSubOffset = { delta -> state.subOffsetMs += delta },
            onDismissTrackSheet = { state.showTrackSheet = false },
            showEqualizerSheet = state.showEqualizerSheet,
            eqUiState = state.eqUiState,
            onSelectEqPreset = { preset ->
                state.exoPlayer?.let { state.eqManager.attachToSession(it.audioSessionId) }
                state.eqUiState = state.eqManager.selectPreset(preset)
            },
            onEqBandChange = { idx, value ->
                state.exoPlayer?.let { state.eqManager.attachToSession(it.audioSessionId) }
                state.eqUiState = state.eqManager.setBandLevel(idx, value)
            },
            onToggleLoudnessBoost = { enable -> state.setVolumeBoost(enable) },
            onDismissEqualizerSheet = { state.showEqualizerSheet = false },
            showBookmarksSheet = state.showBookmarksSheet,
            bookmarks = bookmarks,
            onAddBookmark = { pos, label -> onAddBookmark?.invoke(currentItem.id, pos, label) },
            onSeekToBookmark = { target -> state.exoPlayer?.seekTo(target); state.currentPosition = target },
            onDeleteBookmark = { id -> onDeleteBookmark?.invoke(id) },
            onDismissBookmarksSheet = { state.showBookmarksSheet = false }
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
}
