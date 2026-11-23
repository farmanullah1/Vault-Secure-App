package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumeMode
import com.example.data.model.ResumePolicy
import com.example.data.model.VaultMediaItem
import com.example.security.VaultMediaDataSourceFactory
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.ResumeChip
import com.example.ui.player.Cue
import com.example.ui.player.GestureCallbacks
import com.example.ui.player.GestureConfig
import com.example.ui.player.GestureLayer
import com.example.ui.player.HeadphoneGuard
import com.example.ui.player.Hud
import com.example.ui.player.LoopController
import com.example.ui.player.LoopMode
import com.example.ui.player.PhoneLockGuard
import com.example.ui.player.PlayerHudView
import com.example.ui.player.PlayerSeekBar
import com.example.ui.player.SubtitleParser
import com.example.ui.player.WindowControls
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill / Zoom"),
    STRETCH("Stretch")
}

enum class DecoderMode(val label: String) {
    AUTO("Auto"),
    HW("HW"),
    SW("SW")
}

data class ResumeChipState(val positionMs: Long, val mode: ResumeMode)

/**
 * Production Video Player Screen conforming to Code Pack G and Spec v6 §11 / v5 §42.
 * Pure black AMOLED surfaces, HW/SW decoder switching, LoudnessEnhancer volume boost (+12dB),
 * resume chips with 4s auto-resolve, gestures, loop modes, and zero Toasts.
 */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    item: VaultMediaItem,
    mediaList: List<VaultMediaItem> = listOf(item),
    onBack: () -> Unit,
    onSavePlaybackPosition: ((Long, Long) -> Unit)? = null,
    onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)? = null,
    isWatermarkEnabled: Boolean = false,
    onSaveTrimmedClip: ((VaultMediaItem, Long, Long, String) -> Unit)? = null,
    isInPip: Boolean = false,
    onPlayingChanged: ((Boolean) -> Unit)? = null,
    onRequestPip: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current

    val safeList = remember(mediaList, item) {
        if (mediaList.isNotEmpty()) mediaList else listOf(item)
    }

    var currentIndex by remember(safeList, item.id) {
        val idx = safeList.indexOfFirst { it.id == item.id }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    val currentItem = safeList.getOrNull(currentIndex) ?: item
    val db = remember { VaultDatabase.getInstance(context) }
    val memoryDao = remember { db.playbackMemoryDao() }

    // Settings (Resume Mode, Decoder)
    val prefs = remember { context.getSharedPreferences("vault_player_prefs", Context.MODE_PRIVATE) }
    var resumeMode by remember {
        val saved = prefs.getString("resume_mode", ResumeMode.ASK.name) ?: ResumeMode.ASK.name
        mutableStateOf(runCatching { ResumeMode.valueOf(saved) }.getOrDefault(ResumeMode.ASK))
    }
    var decoderMode by remember {
        val saved = prefs.getString("decoder_mode", DecoderMode.AUTO.name) ?: DecoderMode.AUTO.name
        mutableStateOf(runCatching { DecoderMode.valueOf(saved) }.getOrDefault(DecoderMode.AUTO))
    }

    // Player State
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var loopController by remember { mutableStateOf<LoopController?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var isBoosted by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var aspectMode by remember { mutableStateOf(AspectMode.FIT) }
    var isLocked by remember { mutableStateOf(false) }
    var showTrimDialog by remember { mutableStateOf(false) }
    var showTrackSheet by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf<Tracks>(Tracks.EMPTY) }
    var externalSubCues by remember { mutableStateOf<List<Cue>>(emptyList()) }
    var externalSubLabel by remember { mutableStateOf<String?>(null) }
    var subOffsetMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showEndCard by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val subtitleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()?.let { SubtitleParser.parse(it) }.orEmpty()
                }
                if (parsed.isNotEmpty()) {
                    externalSubCues = parsed
                    externalSubLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "External Subtitle"
                    subOffsetMs = 0L
                    messenger.show("Loaded ${parsed.size} subtitle cue(s)")
                } else {
                    messenger.show("No valid SRT/VTT cues found in file", isError = true)
                }
            }
        }
    }

    var resumeChip by remember { mutableStateOf<ResumeChipState?>(null) }
    var hud by remember { mutableStateOf<Hud?>(null) }
    var hudJob by remember { mutableStateOf<Job?>(null) }
    var hideControlsJob by remember { mutableStateOf<Job?>(null) }
    var speedBeforeLongPress by remember { mutableFloatStateOf(1f) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 130.dp.toPx() } }
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var isDraggingDismiss by remember { mutableStateOf(false) }
    var passedDismissThreshold by remember { mutableStateOf(false) }
    val animatedDismissY by animateFloatAsState(
        targetValue = if (isDraggingDismiss) dismissDragY else 0f,
        animationSpec = Motion.spring(),
        label = "video_dismiss_y"
    )
    val effectiveDismissY = if (isDraggingDismiss) dismissDragY else animatedDismissY
    val dismissProgress = (effectiveDismissY / (dismissThresholdPx * 1.4f)).coerceIn(0f, 1f)

    val windowControls = remember(activity) { activity?.let { WindowControls(it) } }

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
        hideControlsJob = scope.launch {
            delay(Motion.CONTROLS_HIDE_MS)
            if (exoPlayer?.isPlaying == true) {
                controlsVisible = false
            }
        }
    }

    fun setVolumeBoost(enable: Boolean, gainMb: Int = 1000) {
        val player = exoPlayer ?: return
        runCatching {
            val sessionId = player.audioSessionId
            if (sessionId != 0) {
                if (loudnessEnhancer == null) {
                    loudnessEnhancer = LoudnessEnhancer(sessionId)
                }
                loudnessEnhancer?.setTargetGain(if (enable) gainMb else 0)
                loudnessEnhancer?.enabled = enable
                isBoosted = enable
                showHud(Hud.Volume(if (enable) 1.5f else 1.0f, isBoosted = enable))
            }
        }.onFailure {
            messenger.show("Volume boost is not available on this device", isError = true)
            isBoosted = false
        }
    }

    fun resetBoostOnDisconnect() {
        runCatching {
            loudnessEnhancer?.enabled = false
        }
        isBoosted = false
    }

    fun persistPosition(pos: Long, dur: Long) {
        if (dur <= 0) return
        val id = currentItem.id
        val finished = ResumePolicy.shouldMarkFinished(pos, dur)
        scope.launch {
            memoryDao.upsert(
                PlaybackMemoryEntity(
                    mediaId = id,
                    positionMs = if (finished) 0L else pos,
                    durationMs = dur,
                    finished = finished,
                    speed = playbackSpeed,
                    aspectMode = aspectMode.ordinal,
                    updatedAt = System.currentTimeMillis()
                )
            )
            onSavePlaybackPosition?.invoke(id, if (finished) 0L else pos)
            onSaveFullPlaybackPosition?.invoke(id, if (finished) 0L else pos, dur)
        }
    }

    // Helper to build RenderersFactory with actual HW/SW selector per Code Pack G2
    fun buildRenderersFactory(mode: DecoderMode): DefaultRenderersFactory {
        return DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            .setMediaCodecSelector(
                when (mode) {
                    DecoderMode.AUTO -> MediaCodecSelector.DEFAULT
                    DecoderMode.HW -> MediaCodecSelector { mime, sec, tun ->
                        MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).filter { it.hardwareAccelerated }
                    }
                    DecoderMode.SW -> MediaCodecSelector { mime, sec, tun ->
                        MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).sortedBy { it.hardwareAccelerated }
                    }
                }
            )
    }

    // Create and configure player
    fun initializePlayer(startPosition: Long = -1L, playWhenReady: Boolean = true) {
        exoPlayer?.release()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null

        val renderersFactory = buildRenderersFactory(decoderMode)
        val player = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(VaultMediaDataSourceFactory(context)))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val loop = LoopController(player)
        loopController = loop
        exoPlayer = player

        val parsedClip = com.example.data.model.MediaClipUri.parse(currentItem.uriString)
        val mediaUri = Uri.parse(parsedClip.baseUriString)
        val mediaItem = if (parsedClip.isClipped && parsedClip.clipStartMs != null) {
            val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(parsedClip.clipStartMs)
            if (parsedClip.clipEndMs != null) {
                clipBuilder.setEndPositionMs(parsedClip.clipEndMs)
            }
            MediaItem.Builder()
                .setUri(mediaUri)
                .setClippingConfiguration(clipBuilder.build())
                .build()
        } else {
            MediaItem.fromUri(mediaUri)
        }
        player.setMediaItem(mediaItem)
        player.prepare()

        scope.launch {
            val savedMemory = memoryDao.get(currentItem.id)
            val resumeAt = if (startPosition >= 0) startPosition else ResumePolicy.resumePosition(savedMemory, currentItem.durationMs)

            if (resumeAt != null && resumeMode != ResumeMode.NEVER) {
                player.seekTo(resumeAt)
                resumeChip = ResumeChipState(resumeAt, resumeMode)
            } else if (startPosition >= 0) {
                player.seekTo(startPosition)
            }

            savedMemory?.let {
                if (it.speed in 0.25f..3f) {
                    playbackSpeed = it.speed
                    player.setPlaybackSpeed(it.speed)
                }
            }

            player.playWhenReady = playWhenReady
        }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    totalDuration = player.duration.coerceAtLeast(0L)
                    errorMessage = null
                } else if (state == Player.STATE_ENDED) {
                    if (!loop.onEnded()) {
                        persistPosition(player.currentPosition, player.duration)
                        showEndCard = true
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                onPlayingChanged?.invoke(playing)
                if (!playing) {
                    persistPosition(player.currentPosition, player.duration)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                DiagLog.e("VideoPlayer", "Playback failed id=${currentItem.id}", error)
                errorMessage = "Playback error: ${error.localizedMessage ?: "Codec or source issue"}"
                messenger.show("Playback error encountered. Try SW decoder or retry.", isError = true)
            }
        })
    }

    // Initialize player on startup or when item changes
    LaunchedEffect(currentItem.id) {
        showEndCard = false
        errorMessage = null
        initializePlayer()
        pokeControls()
    }

    // Keep screen on while playing
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val headphoneGuard = HeadphoneGuard(
            ctx = context,
            playerProvider = { exoPlayer },
            messenger = messenger,
            enabled = { true },
            onResetBoost = ::resetBoostOnDisconnect
        ).also { it.start() }

        val lockGuard = PhoneLockGuard(context) {
            exoPlayer?.pause()
            exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
        }.also { it.start() }

        onDispose {
            headphoneGuard.stop()
            lockGuard.stop()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            windowControls?.restore()
            exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
            runCatching { loudnessEnhancer?.release() }
            exoPlayer?.release()
        }
    }

    // Position ticker: 4Hz while controls visible, 1Hz otherwise
    LaunchedEffect(controlsVisible, isPlaying) {
        while (isActive) {
            val player = exoPlayer
            if (player != null) {
                currentPosition = player.currentPosition
                totalDuration = player.duration.coerceAtLeast(0L)
                bufferedPosition = player.bufferedPosition
                loopController?.onTick(currentPosition)
            }
            delay(if (controlsVisible) 250 else 1000)
        }
    }

    // Periodic position saver (every 5s while playing)
    LaunchedEffect(isPlaying) {
        while (isActive && isPlaying) {
            delay(ResumePolicy.SAVE_EVERY_MS)
            val player = exoPlayer
            if (player != null && player.duration > 0) {
                persistPosition(player.currentPosition, player.duration)
            }
        }
    }

    BackHandler {
        if (isLocked) {
            showHud(Hud.Text("Locked · Long-press the lock icon to unlock"))
        } else {
            exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
            onBack()
        }
    }

    val gestureCallbacks = remember {
        object : GestureCallbacks {
            override fun onTap() {
                if (isLocked) {
                    showHud(Hud.Text("Locked · Long-press the lock to unlock"))
                } else {
                    if (controlsVisible) {
                        controlsVisible = false
                    } else {
                        pokeControls()
                    }
                }
            }

            override fun onDoubleTap(zone: Int) {
                if (isLocked) return
                pokeControls()
                val player = exoPlayer ?: return
                when (zone) {
                    0 -> {
                        val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                        player.seekTo(target)
                        showHud(Hud.Text("−10 s"))
                    }
                    2 -> {
                        val target = (player.currentPosition + 10_000L).coerceAtMost(player.duration.coerceAtLeast(0L))
                        player.seekTo(target)
                        showHud(Hud.Text("+10 s"))
                    }
                    else -> {
                        aspectMode = when (aspectMode) {
                            AspectMode.FIT -> AspectMode.FILL
                            AspectMode.FILL -> AspectMode.STRETCH
                            AspectMode.STRETCH -> AspectMode.FIT
                        }
                        showHud(Hud.Text("Aspect: ${aspectMode.label}"))
                    }
                }
            }

            override fun onLongPressStart() {
                if (isLocked) return
                val player = exoPlayer ?: return
                speedBeforeLongPress = playbackSpeed
                player.setPlaybackSpeed(2.0f)
                showHud(Hud.Speed(2.0f))
            }

            override fun onLongPressEnd() {
                if (isLocked) return
                val player = exoPlayer ?: return
                player.setPlaybackSpeed(speedBeforeLongPress)
                showHud(Hud.Speed(speedBeforeLongPress))
            }

            override fun onSeekDrag(dxPx: Float, widthPx: Float) {
                if (isLocked) return
                val player = exoPlayer ?: return
                val dur = player.duration.coerceAtLeast(0L)
                if (dur <= 0) return
                val delta = ((dxPx / widthPx) * 90_000L).toLong()
                val target = (player.currentPosition + delta).coerceIn(0L, dur)
                player.seekTo(target)
                showHud(Hud.Seek(target, delta))
            }

            override fun onBrightnessDrag(dyPx: Float, heightPx: Float) {
                if (isLocked) return
                val win = windowControls ?: return
                val newB = win.addBrightness(-dyPx / heightPx)
                showHud(Hud.Brightness(newB))
            }

            override fun onVolumeDrag(dyPx: Float, heightPx: Float) {
                if (isLocked) return
                val win = windowControls ?: return
                val currentVolFrac = win.volumeFraction()
                if (-dyPx > 0 && currentVolFrac >= 0.99f && !isBoosted) {
                    setVolumeBoost(true)
                } else if (-dyPx < 0 && isBoosted) {
                    setVolumeBoost(false)
                } else {
                    val newV = win.addVolume(-dyPx / heightPx)
                    showHud(Hud.Volume(newV, isBoosted = isBoosted))
                }
            }

            override fun onPinch(zoom: Float, pan: Offset) {
                if (isLocked) return
                zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                panOffset += pan
                showHud(Hud.Zoom(zoomScale))
            }

            override fun onDismissDrag(totalDyPx: Float) {
                if (isLocked || zoomScale > 1.05f) return
                isDraggingDismiss = true
                dismissDragY = totalDyPx.coerceAtLeast(0f)
                val nowPassed = dismissDragY >= dismissThresholdPx
                if (nowPassed && !passedDismissThreshold) {
                    passedDismissThreshold = true
                    Haptics.tick()
                } else if (!nowPassed) {
                    passedDismissThreshold = false
                }
            }

            override fun onDismissEnd() {
                val shouldClose = dismissDragY >= dismissThresholdPx
                isDraggingDismiss = false
                dismissDragY = 0f
                passedDismissThreshold = false
                if (shouldClose && !isLocked) {
                    Haptics.tick()
                    exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
                    onBack()
                }
            }

            override fun onGestureEnd() {}
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - dismissProgress * 0.65f).coerceIn(0.25f, 1f)))
            .testTag("video_player_screen")
    ) {
        // Video Surface with Gesture Detection
        GestureLayer(
            cfg = GestureConfig(
                doubleTapSeekSec = 10,
                longPressSpeed = 2f,
                swipeDownDismiss = !isLocked && zoomScale <= 1.05f
            ),
            enabled = !isLocked,
            cb = gestureCallbacks,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = effectiveDismissY
                    val dismissScale = 1f - (dismissProgress * 0.14f)
                    scaleX = dismissScale
                    scaleY = dismissScale
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = exoPlayer
                        setKeepContentOnPlayerReset(true)
                    }
                },
                update = { view ->
                    view.player = exoPlayer
                    view.resizeMode = when (aspectMode) {
                        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            )

            if (isWatermarkEnabled) {
                com.example.ui.components.WatermarkOverlay()
            }
        }

        // Pull-down to close pill feedback
        if (isDraggingDismiss && dismissDragY > 18f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 18.dp)
                    .clip(CircleShape)
                    .background(
                        if (passedDismissThreshold) VColor.AccentSolid.copy(alpha = 0.92f)
                        else Color.Black.copy(alpha = 0.72f)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (passedDismissThreshold) "Release to close" else "Pull down to close",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Controls Overlay (cutout-safe padding, fades smoothly; suppressed in PiP)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isDraggingDismiss && !isInPip,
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
                // Top Bar: Floating translucent pill bar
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
                        onClick = {
                            Haptics.tick()
                            exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
                            onBack()
                        },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("player_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = currentItem.fileName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .basicMarquee()
                    )

                    Spacer(Modifier.width(8.dp))

                    // Decoder Chip (Auto / HW / SW)
                    GlassPanel(
                        radius = 12.dp,
                        modifier = Modifier.pressable(onClick = {
                            val nextMode = when (decoderMode) {
                                DecoderMode.AUTO -> DecoderMode.HW
                                DecoderMode.HW -> DecoderMode.SW
                                DecoderMode.SW -> DecoderMode.AUTO
                            }
                            decoderMode = nextMode
                            prefs.edit().putString("decoder_mode", nextMode.name).apply()
                            val cur = exoPlayer?.currentPosition ?: 0L
                            val wasP = exoPlayer?.isPlaying ?: true
                            initializePlayer(startPosition = cur, playWhenReady = wasP)
                            messenger.show("Decoder switched to ${nextMode.label}")
                        })
                    ) {
                        Text(
                            text = decoderMode.label,
                            color = if (decoderMode == DecoderMode.HW) VColor.AccentB else Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Aspect ratio toggle chip
                    GlassPanel(
                        radius = 12.dp,
                        modifier = Modifier.pressable(onClick = {
                            aspectMode = when (aspectMode) {
                                AspectMode.FIT -> AspectMode.FILL
                                AspectMode.FILL -> AspectMode.STRETCH
                                AspectMode.STRETCH -> AspectMode.FIT
                            }
                            pokeControls()
                        })
                    ) {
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
                            onClick = {
                                Haptics.tick()
                                exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
                                onRequestPip()
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("video_pip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureInPictureAlt,
                                contentDescription = "Picture in Picture",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(Modifier.width(2.dp))

                    // More Menu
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
                                onClick = {
                                    showMoreMenu = false
                                    setVolumeBoost(!isBoosted)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Resume Mode: ${resumeMode.name}", color = VColor.TextPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    val nextMode = when (resumeMode) {
                                        ResumeMode.ASK -> ResumeMode.ALWAYS
                                        ResumeMode.ALWAYS -> ResumeMode.NEVER
                                        ResumeMode.NEVER -> ResumeMode.ASK
                                    }
                                    resumeMode = nextMode
                                    prefs.edit().putString("resume_mode", nextMode.name).apply()
                                    messenger.show("Resume behavior set to ${nextMode.name}")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Speed: ${playbackSpeed}x", color = VColor.TextPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    val nextSpeed = when (playbackSpeed) {
                                        1f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2f
                                        2f -> 0.75f
                                        else -> 1f
                                    }
                                    playbackSpeed = nextSpeed
                                    exoPlayer?.setPlaybackSpeed(nextSpeed)
                                    showHud(Hud.Speed(nextSpeed))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Audio & Subtitles", color = VColor.TextPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    showTrackSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Capture Frame", color = VColor.TextPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    val pos = exoPlayer?.currentPosition ?: currentPosition
                                    scope.launch {
                                        val capturer = com.example.ui.player.FrameCapture(context)
                                        val res = capturer.capture(android.net.Uri.parse(currentItem.uriString), pos)
                                        when (res) {
                                            is com.example.core.Outcome.Ok -> {
                                                messenger.show("Frame saved to Captures (${com.example.ui.util.formatDuration(pos)})")
                                            }
                                            is com.example.core.Outcome.Fail -> {
                                                messenger.show("Couldn't capture this frame")
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom Controls: Floating dark pill surface for legible controls
                val mono = LocalMonoFontFamily.current
                Column(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.70f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Scrubber Bar
                    PlayerSeekBar(
                        positionMs = currentPosition,
                        durationMs = totalDuration,
                        bufferedMs = bufferedPosition,
                        a = loopController?.a ?: -1L,
                        b = loopController?.b ?: -1L,
                        onSeekStart = { pokeControls() },
                        onSeek = { target ->
                            currentPosition = target
                            pokeControls()
                        },
                        onSeekEnd = { target ->
                            exoPlayer?.seekTo(target)
                            pokeControls()
                        }
                    )

                    // Time Row
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(currentPosition),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = mono,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = formatDuration(totalDuration),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = mono,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Transport Actions
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous Video
                        IconButton(
                            onClick = {
                                if (currentIndex > 0) {
                                    currentIndex--
                                    pokeControls()
                                }
                            },
                            enabled = currentIndex > 0,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }

                        // Rewind -10s
                        IconButton(
                            onClick = {
                                exoPlayer?.let {
                                    val target = (it.currentPosition - 10_000L).coerceAtLeast(0L)
                                    it.seekTo(target)
                                    showHud(Hud.Text("−10 s"))
                                    pokeControls()
                                }
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.FastRewind, contentDescription = "Rewind 10s", tint = Color.White)
                        }

                        // Play / Pause (72dp primary button)
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(VColor.Accent)
                                .clickable {
                                    val player = exoPlayer ?: return@clickable
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                    pokeControls()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        // Forward +10s
                        IconButton(
                            onClick = {
                                exoPlayer?.let {
                                    val target = (it.currentPosition + 10_000L).coerceAtMost(it.duration.coerceAtLeast(0L))
                                    it.seekTo(target)
                                    showHud(Hud.Text("+10 s"))
                                    pokeControls()
                                }
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.FastForward, contentDescription = "Forward 10s", tint = Color.White)
                        }

                        // Next Video
                        IconButton(
                            onClick = {
                                if (currentIndex < safeList.lastIndex) {
                                    currentIndex++
                                    pokeControls()
                                }
                            },
                            enabled = currentIndex < safeList.lastIndex,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = if (currentIndex < safeList.lastIndex) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Frame Scrubber Step Buttons & Playback Speed Presets
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Step Back -1 Frame (approx 33ms)
                        TextButton(
                            onClick = {
                                Haptics.tick()
                                exoPlayer?.let { p ->
                                    val target = (p.currentPosition - 33L).coerceAtLeast(0L)
                                    p.seekTo(target)
                                    currentPosition = target
                                    showHud(Hud.Text("◀ -1 Frame"))
                                    pokeControls()
                                }
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .padding(horizontal = 2.dp)
                        ) {
                            Text("◀ 1F", color = Color.White.copy(alpha = 0.88f), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.width(2.dp))

                        // Speed Preset Chips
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
                                        playbackSpeed = speed
                                        exoPlayer?.setPlaybackSpeed(speed)
                                        showHud(Hud.Speed(speed))
                                        pokeControls()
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

                        // Step Forward +1 Frame (approx 33ms)
                        TextButton(
                            onClick = {
                                Haptics.tick()
                                exoPlayer?.let { p ->
                                    val target = (p.currentPosition + 33L).coerceAtMost(p.duration.coerceAtLeast(0L))
                                    p.seekTo(target)
                                    currentPosition = target
                                    showHud(Hud.Text("+1 Frame ▶"))
                                    pokeControls()
                                }
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .padding(horizontal = 2.dp)
                        ) {
                            Text("1F ▶", color = Color.White.copy(alpha = 0.88f), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Secondary Action Rail: Loop, Screen Rotation, Touch Lock
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Loop toggle
                        val currentLoop = loopController?.mode ?: LoopMode.OFF
                        IconButton(
                            onClick = {
                                val next = when (currentLoop) {
                                    LoopMode.OFF -> LoopMode.ONE
                                    LoopMode.ONE -> LoopMode.ALL
                                    LoopMode.ALL -> LoopMode.AB
                                    LoopMode.AB -> LoopMode.COUNTED
                                    LoopMode.COUNTED -> LoopMode.OFF
                                }
                                loopController?.mode = next
                                loopController?.apply()
                                showHud(Hud.Text("Loop: ${next.label}"))
                                pokeControls()
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (currentLoop == LoopMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = "Loop Mode",
                                tint = if (currentLoop != LoopMode.OFF) VColor.AccentB else Color.White.copy(alpha = 0.6f)
                            )
                        }

                        // Orientation toggle
                        IconButton(
                            onClick = {
                                activity?.let { act ->
                                    val isLand = act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                                            act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    act.requestedOrientation = if (isLand) {
                                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                                }
                                pokeControls()
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White.copy(alpha = 0.6f))
                        }

                        // Padlock / Touch Lock
                        // Screen Lock
                        IconButton(
                            onClick = {
                                isLocked = true
                                controlsVisible = false
                                messenger.show("Screen locked. Long-press padlock to unlock.")
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock Screen", tint = Color.White.copy(alpha = 0.6f))
                        }

                        // Trim Video Action
                        IconButton(
                            onClick = {
                                exoPlayer?.pause()
                                showTrimDialog = true
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("action_trim_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCut,
                                contentDescription = "Trim Clip",
                                tint = VColor.AccentB
                            )
                        }

                        // Audio & Subtitle Tracks
                        IconButton(
                            onClick = {
                                showTrackSheet = true
                                pokeControls()
                            },
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("video_tracks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Subtitles,
                                contentDescription = "Audio and Subtitle Tracks",
                                tint = if (externalSubCues.isNotEmpty()) VColor.AccentB else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }
        }

        // Resume Chip (Code Pack F2: 4s auto-resolve in ASK mode, informational in ALWAYS mode)
        if (!isInPip) {
            resumeChip?.let { chip ->
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 140.dp)
                ) {
                    ResumeChip(
                        positionMs = chip.positionMs,
                        mode = chip.mode,
                        onResume = { resumeChip = null },
                        onStartOver = {
                            exoPlayer?.seekTo(0L)
                            resumeChip = null
                            messenger.show("Starting over from beginning")
                        },
                        onDone = { resumeChip = null }
                    )
                }
            }

            // External SRT/VTT Subtitle Caption Pill
            if (externalSubCues.isNotEmpty()) {
                val activeCue = remember(externalSubCues, currentPosition, subOffsetMs) {
                    SubtitleParser.activeCue(externalSubCues, currentPosition, subOffsetMs)
                }
                if (activeCue != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                bottom = if (controlsVisible && !isLocked) 236.dp else 40.dp
                            )
                    ) {
                        Text(
                            text = activeCue.text,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Gesture HUD view (Brightness, Volume, Seek, Speed, Zoom)
            Box(Modifier.align(Alignment.Center)) {
                PlayerHudView(hud)
            }
        }

        // Lock Overlay (requires 1s long-press on lock icon to unlock)
        if (isLocked && !isInPip) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                showHud(Hud.Text("Locked · Long-press the lock icon to unlock"))
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    radius = 28.dp,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(VColor.AccentB.copy(alpha = 0.3f))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onLongPress = {
                                            isLocked = false
                                            pokeControls()
                                            messenger.show("Screen unlocked")
                                        },
                                        onTap = {
                                            showHud(Hud.Text("Press and hold 1s to unlock"))
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LockOpen,
                                contentDescription = "Unlock",
                                tint = VColor.AccentB,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Long-press to unlock",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // End Card
        if (showEndCard) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(radius = 24.dp) {
                    Column(
                        Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Playback Finished",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(
                                onClick = {
                                    showEndCard = false
                                    exoPlayer?.seekTo(0L)
                                    exoPlayer?.play()
                                }
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null, tint = VColor.AccentB)
                                Spacer(Modifier.width(6.dp))
                                Text("Replay", color = VColor.AccentB)
                            }

                            if (currentIndex < safeList.lastIndex) {
                                TextButton(
                                    onClick = {
                                        showEndCard = false
                                        currentIndex++
                                    }
                                ) {
                                    Text("Next Video", color = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White)
                                }
                            }

                            TextButton(
                                onClick = {
                                    showEndCard = false
                                    onBack()
                                }
                            ) {
                                Text("Done", color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }

        // Playback Error Overlay with Retry & SW Decoder fallback
        val currentError = errorMessage
        if (currentError != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = VColor.Surface1,
                    border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.testTag("video_error_card")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = VColor.Danger,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Unable to Play Video",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentError,
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    initializePlayer()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VColor.AccentSolid,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("video_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                            if (decoderMode != DecoderMode.SW) {
                                OutlinedButton(
                                    onClick = {
                                        decoderMode = DecoderMode.SW
                                        prefs.edit().putString("decoder_mode", DecoderMode.SW.name).apply()
                                        errorMessage = null
                                        initializePlayer()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("video_try_sw_button")
                                ) {
                                    Text("Try SW Decoder", color = VColor.TextPrimary)
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Go Back", color = VColor.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Video Trim Dialog
        if (showTrimDialog) {
            com.example.ui.components.VideoTrimDialog(
                item = currentItem,
                totalDurationMs = if (totalDuration > 0) totalDuration else currentItem.durationMs,
                onDismiss = { showTrimDialog = false },
                onSaveClip = { startMs, endMs, clipName ->
                    onSaveTrimmedClip?.invoke(currentItem, startMs, endMs, clipName)
                    messenger.show("Clip extracted successfully")
                }
            )
        }

        // Audio & Subtitles Track Selector Bottom Sheet
        if (showTrackSheet) {
            VaultModalBottomSheet(onDismissRequest = { showTrackSheet = false }) {
                val audioGroups = remember(currentTracks) {
                    currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                }
                val textGroups = remember(currentTracks) {
                    currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Audio & Subtitles",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Audiotrack, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = VColor.TextPrimary)
                    }
                    if (audioGroups.isEmpty()) {
                        Text("Default audio stream", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                    } else {
                        audioGroups.forEachIndexed { gIdx, group ->
                            for (tIdx in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIdx)
                                val lang = fmt.language?.uppercase() ?: "UND"
                                val label = fmt.label ?: "Audio ${gIdx + 1} ($lang)"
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
                                            val p = exoPlayer ?: return@clickable
                                            p.trackSelectionParameters = p.trackSelectionParameters
                                                .buildUpon()
                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                                .build()
                                            messenger.show("Audio: $label")
                                            showTrackSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                                        if (isSelected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = VColor.AccentSolid)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Subtitles, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                            Text("Subtitles", style = MaterialTheme.typography.titleSmall, color = VColor.TextPrimary)
                        }
                        TextButton(
                            onClick = { subtitleFileLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Text("Load .SRT / .VTT", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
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
                                val p = exoPlayer
                                if (p != null) {
                                    p.trackSelectionParameters = p.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                }
                                externalSubCues = emptyList()
                                externalSubLabel = null
                                messenger.show("Subtitles off")
                                showTrackSheet = false
                            }
                    ) {
                        Text(
                            "Off / Disable Subtitles",
                            color = VColor.TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }

                    textGroups.forEachIndexed { gIdx, group ->
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val lang = fmt.language?.uppercase() ?: "CC"
                            val label = fmt.label ?: "Track ${gIdx + 1} ($lang)"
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
                                        val p = exoPlayer ?: return@clickable
                                        externalSubCues = emptyList()
                                        p.trackSelectionParameters = p.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                            .build()
                                        messenger.show("Subtitles: $label")
                                        showTrackSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                                    if (isSelected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = VColor.AccentSolid)
                                }
                            }
                        }
                    }

                    if (externalSubCues.isNotEmpty()) {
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
                                Text(
                                    text = "${externalSubLabel ?: "Subtitle"} (${if (subOffsetMs >= 0) "+" else ""}${subOffsetMs}ms)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VColor.TextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { subOffsetMs -= 500L },
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                ) { Text("-0.5s", color = VColor.AccentSolid) }
                                TextButton(
                                    onClick = { subOffsetMs += 500L },
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                ) { Text("+0.5s", color = VColor.AccentSolid) }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
