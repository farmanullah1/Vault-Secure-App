package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.Outcome
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.model.ResumeMode
import com.example.data.model.ResumePolicy
import com.example.data.model.VaultMediaItem
import com.example.ui.components.TransientMessenger
import com.example.ui.screens.ResumeChipState
import com.example.ui.theme.Motion
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class VideoPlayerSessionState(
    private val context: Context,
    private val activity: Activity?,
    private val scope: CoroutineScope,
    private val messenger: TransientMessenger,
    private val memoryDao: PlaybackMemoryDao,
    private val prefs: SharedPreferences,
    val windowControls: WindowControls?,
    private val dismissThresholdPx: Float,
    private val onBack: () -> Unit,
    private val onPlayingChanged: ((Boolean) -> Unit)?,
    private val onSavePlaybackPosition: ((Long, Long) -> Unit)?,
    private val onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)?,
    private val onSavePlaybackState: ((Long, Long, Long, Float, Int) -> Unit)?
) {
    var resumeMode by mutableStateOf(
        runCatching {
            ResumeMode.valueOf(prefs.getString("resume_mode", ResumeMode.ASK.name) ?: ResumeMode.ASK.name)
        }.getOrDefault(ResumeMode.ASK)
    )
    var decoderMode by mutableStateOf(
        runCatching {
            DecoderMode.valueOf(prefs.getString("decoder_mode", DecoderMode.AUTO.name) ?: DecoderMode.AUTO.name)
        }.getOrDefault(DecoderMode.AUTO)
    )

    var exoPlayer by mutableStateOf<ExoPlayer?>(null)
    var loopController by mutableStateOf<LoopController?>(null)
    val eqManager = PlayerEqualizerManager()
    var eqUiState by mutableStateOf(eqManager.currentState)

    var isPlaying by mutableStateOf(true)
    var currentPosition by mutableLongStateOf(0L)
    var totalDuration by mutableLongStateOf(0L)
    var bufferedPosition by mutableLongStateOf(0L)
    var playbackSpeed by mutableFloatStateOf(com.example.security.VaultCustomizationStore.current.extras.defaultPlaybackSpeed)
    var aspectMode by mutableStateOf(
        when (com.example.security.VaultCustomizationStore.current.extras.defaultVideoAspect) {
            com.example.security.VideoAspectMode.ZOOM -> AspectMode.FILL
            com.example.security.VideoAspectMode.STRETCH -> AspectMode.STRETCH
            com.example.security.VideoAspectMode.FIT -> AspectMode.FIT
        }
    )
    var loopModeState by mutableStateOf(LoopMode.OFF)
    var loopA by mutableLongStateOf(-1L)
    var loopB by mutableLongStateOf(-1L)

    var isLocked by mutableStateOf(false)
    var showTrimDialog by mutableStateOf(false)
    var showTrackSheet by mutableStateOf(false)
    var showEqualizerSheet by mutableStateOf(false)
    var showBookmarksSheet by mutableStateOf(false)
    var currentTracks by mutableStateOf(Tracks.EMPTY)
    var externalSubCues by mutableStateOf<List<Cue>>(emptyList())
    var externalSubLabel by mutableStateOf<String?>(null)
    var subOffsetMs by mutableLongStateOf(0L)
    var controlsVisible by mutableStateOf(true)
    var showEndCard by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    var resumeChip by mutableStateOf<ResumeChipState?>(null)
    var hud by mutableStateOf<Hud?>(null)
    private var hudJob: Job? = null
    private var hideControlsJob: Job? = null
    private var restoreJob: Job? = null
    private var speedBeforeLongPress by mutableFloatStateOf(1f)
    var zoomScale by mutableFloatStateOf(1f)
    var panOffset by mutableStateOf(Offset.Zero)

    var dismissDragY by mutableFloatStateOf(0f)
    var isDraggingDismiss by mutableStateOf(false)
    var passedDismissThreshold by mutableStateOf(false)

    fun showHud(h: Hud) {
        hud = h
        hudJob?.cancel()
        hudJob = scope.launch {
            delay(Motion.HUD_FADE_MS.toLong())
            hud = null
        }
    }

    fun pokeControls() {
        controlsVisible = true
        hideControlsJob?.cancel()
        val hideSec = com.example.security.VaultCustomizationStore.current.extras.playerControlsHideSec
        if (hideSec > 0) {
            hideControlsJob = scope.launch {
                delay(hideSec * 1000L)
                if (exoPlayer?.isPlaying == true) controlsVisible = false
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun setVolumeBoost(enable: Boolean) {
        val player = exoPlayer ?: return
        eqManager.attachToSession(player.audioSessionId)
        eqUiState = eqManager.setLoudnessBoost(enable)
        showHud(Hud.Volume(if (enable) 1.5f else 1.0f, isBoosted = enable))
    }

    fun persistPosition(mediaId: Long, pos: Long, dur: Long) {
        if (dur <= 0) return
        val finished = ResumePolicy.shouldMarkFinished(pos, dur)
        val savedPos = if (finished) 0L else pos.coerceAtLeast(0L)
        onSavePlaybackPosition?.invoke(mediaId, savedPos)
        onSaveFullPlaybackPosition?.invoke(mediaId, savedPos, dur)
        onSavePlaybackState?.invoke(mediaId, savedPos, dur, playbackSpeed, loopModeState.ordinal)
        scope.launch {
            saveVideoPlaybackMemory(
                memoryDao = memoryDao,
                mediaId = mediaId,
                pos = pos,
                dur = dur,
                playbackSpeed = playbackSpeed,
                aspectMode = aspectMode,
                loopMode = loopModeState,
                onSavePlaybackPosition = null,
                onSaveFullPlaybackPosition = null,
                onSavePlaybackState = null
            )
        }
    }

    @OptIn(UnstableApi::class)
    fun initializePlayer(item: VaultMediaItem, startPosition: Long = -1L, playWhenReady: Boolean = true) {
        restoreJob?.cancel()
        exoPlayer?.release()
        eqManager.release()

        lateinit var createdPlayer: ExoPlayer
        val (player, _) = createVaultVideoPlayer(
            context = context,
            item = item,
            decoderMode = decoderMode,
            onLoopCreated = { loopController = it },
            onReady = { readyPlayer, duration ->
                if (exoPlayer !== readyPlayer) return@createVaultVideoPlayer
                totalDuration = duration
                errorMessage = null
                eqManager.attachToSession(readyPlayer.audioSessionId)
                eqUiState = eqManager.currentState
            },
            onEnded = { pos, dur ->
                if (exoPlayer !== createdPlayer) return@createVaultVideoPlayer
                persistPosition(item.id, pos, dur)
                showEndCard = true
            },
            onIsPlayingChanged = { playing, pos, dur ->
                if (exoPlayer !== createdPlayer) return@createVaultVideoPlayer
                isPlaying = playing
                onPlayingChanged?.invoke(playing)
                if (!playing) persistPosition(item.id, pos, dur)
            },
            onTracksChanged = { tracks ->
                if (exoPlayer === createdPlayer) currentTracks = tracks
            },
            onError = { msg ->
                if (exoPlayer !== createdPlayer) return@createVaultVideoPlayer
                errorMessage = msg
                messenger.show("Playback error encountered. Try SW decoder or retry.", isError = true)
            }
        )
        createdPlayer = player
        exoPlayer = player

        restoreJob = scope.launch {
            val savedMemory = runCatching {
                withContext(Dispatchers.IO) { memoryDao.get(item.id) }
            }.getOrNull()
            if (exoPlayer !== player) return@launch
            val resumeAt = if (startPosition >= 0) startPosition else ResumePolicy.resumePosition(savedMemory, item.durationMs)
            if (resumeAt != null && resumeMode != ResumeMode.NEVER) {
                player.seekTo(resumeAt)
                resumeChip = ResumeChipState(resumeAt, resumeMode)
            } else if (startPosition >= 0) {
                player.seekTo(startPosition)
            }
            val restoredSpeed = savedMemory?.speed?.takeIf { it in 0.25f..3f } ?: 1f
            playbackSpeed = restoredSpeed
            player.setPlaybackSpeed(restoredSpeed)
            aspectMode = savedMemory?.aspectMode?.let { AspectMode.entries.getOrNull(it) } ?: AspectMode.FIT
            player.playWhenReady = playWhenReady
        }
    }

    fun cycleDecoder(currentItem: VaultMediaItem) {
        val nextMode = when (decoderMode) {
            DecoderMode.AUTO -> DecoderMode.HW
            DecoderMode.HW -> DecoderMode.SW
            DecoderMode.SW -> DecoderMode.AUTO
        }
        decoderMode = nextMode
        prefs.edit().putString("decoder_mode", nextMode.name).apply()
        initializePlayer(currentItem, startPosition = exoPlayer?.currentPosition ?: 0L, playWhenReady = exoPlayer?.isPlaying ?: true)
        messenger.show("Decoder switched to ${nextMode.label}")
    }

    fun cycleAspectMode(): AspectMode {
        aspectMode = when (aspectMode) {
            AspectMode.FIT -> AspectMode.FILL
            AspectMode.FILL -> AspectMode.STRETCH
            AspectMode.STRETCH -> AspectMode.FIT
        }
        return aspectMode
    }

    fun cycleResumeMode() {
        val nextMode = when (resumeMode) {
            ResumeMode.ASK -> ResumeMode.ALWAYS
            ResumeMode.ALWAYS -> ResumeMode.NEVER
            ResumeMode.NEVER -> ResumeMode.ASK
        }
        resumeMode = nextMode
        prefs.edit().putString("resume_mode", nextMode.name).apply()
        messenger.show("Resume behavior set to ${nextMode.name}")
    }

    fun setSpeed(mediaId: Long, nextSpeed: Float) {
        playbackSpeed = nextSpeed
        exoPlayer?.setPlaybackSpeed(nextSpeed)
        persistPosition(mediaId, exoPlayer?.currentPosition ?: currentPosition, exoPlayer?.duration ?: totalDuration)
        showHud(Hud.Speed(nextSpeed))
    }

    fun seekRelative(deltaMs: Long, hudText: String) {
        exoPlayer?.let { p ->
            val maxDur = p.duration.coerceAtLeast(0L)
            val target = (p.currentPosition + deltaMs).coerceIn(0L, maxDur)
            p.seekTo(target)
            showHud(Hud.Text(hudText))
            pokeControls()
        }
    }

    fun stepFrame(delta: Long) {
        Haptics.tick()
        exoPlayer?.let { p ->
            val target = (p.currentPosition + delta).coerceIn(0L, p.duration.coerceAtLeast(0L))
            p.seekTo(target)
            currentPosition = target
            showHud(Hud.Text(if (delta < 0) "◀ -1 Frame" else "+1 Frame ▶"))
            pokeControls()
        }
    }

    fun cycleLoopMode() {
        val next = when (loopModeState) {
            LoopMode.OFF -> LoopMode.ONE
            LoopMode.ONE -> LoopMode.ALL
            LoopMode.ALL -> LoopMode.AB
            LoopMode.AB -> LoopMode.COUNTED
            LoopMode.COUNTED -> LoopMode.OFF
        }
        loopModeState = next
        loopController?.mode = next
        loopController?.apply()
        if (next != LoopMode.AB) {
            loopController?.a = -1L
            loopController?.b = -1L
            loopA = -1L
            loopB = -1L
        }
        showHud(Hud.Text("Loop: ${next.label}"))
        pokeControls()
    }

    fun setLoopA() {
        val pos = exoPlayer?.currentPosition ?: currentPosition
        loopA = pos
        loopController?.a = pos
        if (loopB <= pos) {
            loopB = -1L
            loopController?.b = -1L
        }
        showHud(Hud.Text("Point A: ${formatDuration(pos)}"))
    }

    fun setLoopB() {
        val pos = exoPlayer?.currentPosition ?: currentPosition
        if (loopA < 0L) {
            loopA = 0L
            loopController?.a = 0L
        }
        if (pos > loopA) {
            loopB = pos
            loopController?.b = pos
            showHud(Hud.Text("A-B Loop Active"))
        } else {
            messenger.show("Move past Point A before setting B")
        }
    }

    fun clearAbLoop() {
        loopA = -1L
        loopB = -1L
        loopController?.a = -1L
        loopController?.b = -1L
        loopModeState = LoopMode.OFF
        loopController?.mode = LoopMode.OFF
        loopController?.apply()
    }

    fun toggleOrientation() {
        activity?.let { act ->
            val isLand = act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            act.requestedOrientation = if (isLand) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        pokeControls()
    }

    fun captureFrame(item: VaultMediaItem) {
        val pos = exoPlayer?.currentPosition ?: currentPosition
        scope.launch {
            val res = FrameCapture(context).capture(Uri.parse(item.uriString), pos)
            when (res) {
                is Outcome.Ok -> messenger.show("Frame saved to Captures (${formatDuration(pos)})")
                is Outcome.Fail -> messenger.show("Couldn't capture this frame")
            }
        }
    }

    fun selectAudioTrack(override: TrackSelectionOverride, label: String) {
        exoPlayer?.let { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(override).build()
            messenger.show("Audio: $label")
        }
    }

    fun disableSubtitles() {
        exoPlayer?.let { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        }
        externalSubCues = emptyList()
        externalSubLabel = null
        messenger.show("Subtitles off")
    }

    fun selectSubtitleTrack(override: TrackSelectionOverride, label: String) {
        externalSubCues = emptyList()
        exoPlayer?.let { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(override).build()
            messenger.show("Subtitles: $label")
        }
    }

    fun createGestureCallbacks(getCurrentMediaId: () -> Long): GestureCallbacks {
        return buildVideoGestureCallbacks(
            isLocked = { isLocked },
            isControlsVisible = { controlsVisible },
            hideControls = { controlsVisible = false },
            pokeControls = ::pokeControls,
            getPlayer = { exoPlayer },
            showHud = ::showHud,
            cycleAspectMode = ::cycleAspectMode,
            getPlaybackSpeed = { playbackSpeed },
            saveSpeedBeforeLongPress = { speedBeforeLongPress = it },
            getSpeedBeforeLongPress = { speedBeforeLongPress },
            getWindowControls = { windowControls },
            isLoudnessBoosted = { eqUiState.loudnessBoostEnabled },
            onSetVolumeBoost = ::setVolumeBoost,
            onPinchZoomPan = { zoom, pan ->
                zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                panOffset += pan
                showHud(Hud.Zoom(zoomScale))
            },
            onDismissDrag = { totalDyPx ->
                if (isLocked || zoomScale > 1.05f) return@buildVideoGestureCallbacks
                isDraggingDismiss = true
                dismissDragY = totalDyPx.coerceAtLeast(0f)
                val nowPassed = dismissDragY >= dismissThresholdPx
                if (nowPassed && !passedDismissThreshold) {
                    passedDismissThreshold = true
                    Haptics.tick()
                } else if (!nowPassed) {
                    passedDismissThreshold = false
                }
            },
            onDismissEnd = {
                val shouldClose = dismissDragY >= dismissThresholdPx
                isDraggingDismiss = false
                dismissDragY = 0f
                passedDismissThreshold = false
                if (shouldClose && !isLocked) {
                    Haptics.tick()
                    exoPlayer?.let { persistPosition(getCurrentMediaId(), it.currentPosition, it.duration) }
                    onBack()
                }
            }
        )
    }
}

@Composable
fun rememberVideoPlayerSessionState(
    context: Context,
    activity: Activity?,
    messenger: TransientMessenger,
    memoryDao: PlaybackMemoryDao,
    prefs: SharedPreferences,
    dismissThresholdPx: Float,
    onBack: () -> Unit,
    onPlayingChanged: ((Boolean) -> Unit)?,
    onSavePlaybackPosition: ((Long, Long) -> Unit)?,
    onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)?,
    onSavePlaybackState: ((Long, Long, Long, Float, Int) -> Unit)?
): VideoPlayerSessionState {
    val scope = rememberCoroutineScope()
    val windowControls = remember(activity) { activity?.let { WindowControls(it) } }
    return remember {
        VideoPlayerSessionState(
            context = context,
            activity = activity,
            scope = scope,
            messenger = messenger,
            memoryDao = memoryDao,
            prefs = prefs,
            windowControls = windowControls,
            dismissThresholdPx = dismissThresholdPx,
            onBack = onBack,
            onPlayingChanged = onPlayingChanged,
            onSavePlaybackPosition = onSavePlaybackPosition,
            onSaveFullPlaybackPosition = onSaveFullPlaybackPosition,
            onSavePlaybackState = onSavePlaybackState
        )
    }
}
