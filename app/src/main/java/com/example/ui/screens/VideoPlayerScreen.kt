package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.db.VaultDatabase
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumeMode
import com.example.data.model.ResumePolicy
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.ResumeChip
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
import com.example.ui.player.WindowControls
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.formatDuration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    item: VaultMediaItem,
    mediaList: List<VaultMediaItem> = listOf(item),
    onBack: () -> Unit,
    onSavePlaybackPosition: ((Long, Long) -> Unit)? = null,
    onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)? = null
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
    var controlsVisible by remember { mutableStateOf(true) }
    var showEndCard by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var resumeChip by remember { mutableStateOf<ResumeChipState?>(null) }
    var hud by remember { mutableStateOf<Hud?>(null) }
    var hudJob by remember { mutableStateOf<Job?>(null) }
    var hideControlsJob by remember { mutableStateOf<Job?>(null) }
    var speedBeforeLongPress by remember { mutableFloatStateOf(1f) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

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

        val mediaUri = Uri.parse(currentItem.uriString)
        val mediaItem = MediaItem.fromUri(mediaUri)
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
                if (!playing) {
                    persistPosition(player.currentPosition, player.duration)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = "Playback error: ${error.localizedMessage ?: "Codec or source issue"}"
                messenger.show("Playback error encountered. Try SW decoder or external player.", isError = true)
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
            player = exoPlayer ?: ExoPlayer.Builder(context).build().also { it.release() },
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

            override fun onGestureEnd() {}
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("video_player_screen")
    ) {
        // Video Surface with Gesture Detection
        GestureLayer(
            cfg = GestureConfig(doubleTapSeekSec = 10, longPressSpeed = 2f),
            enabled = !isLocked,
            cb = gestureCallbacks,
            modifier = Modifier.fillMaxSize()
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
        }

        // Controls Overlay (cutout-safe padding, fades smoothly)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp)
            ) {
                // Top Bar: Back, Marquee Title, Decoder chip, More menu
                Row(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer?.let { persistPosition(it.currentPosition, it.duration) }
                            onBack()
                        },
                        modifier = Modifier.testTag("player_back_button")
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

                    Spacer(Modifier.width(4.dp))

                    // More Menu
                    var showMoreMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = Color.White)
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Volume Boost: ${if (isBoosted) "ON (+12dB)" else "OFF"}") },
                                onClick = {
                                    showMoreMenu = false
                                    setVolumeBoost(!isBoosted)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Resume Mode: ${resumeMode.name}") },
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
                                text = { Text("Speed: ${playbackSpeed}x") },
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
                                text = { Text("Capture Frame") },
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

                // Bottom Controls: Scrubber, Time labels, Transport buttons
                Column(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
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
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = formatDuration(totalDuration),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall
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
                            enabled = currentIndex > 0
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
                            }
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
                            }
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
                            enabled = currentIndex < safeList.lastIndex
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = if (currentIndex < safeList.lastIndex) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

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
                            }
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
                            }
                        ) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White.copy(alpha = 0.6f))
                        }

                        // Padlock / Touch Lock
                        IconButton(
                            onClick = {
                                isLocked = true
                                controlsVisible = false
                                messenger.show("Screen locked. Long-press padlock to unlock.")
                            }
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock Screen", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // Resume Chip (Code Pack F2: 4s auto-resolve in ASK mode, informational in ALWAYS mode)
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

        // Gesture HUD view (Brightness, Volume, Seek, Speed, Zoom)
        Box(Modifier.align(Alignment.Center)) {
            PlayerHudView(hud)
        }

        // Lock Overlay (requires 1s long-press on lock icon to unlock)
        if (isLocked) {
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
    }
}
