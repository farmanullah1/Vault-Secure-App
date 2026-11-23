package com.example.ui.screens

import android.app.Activity
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.PinSecurityManager
import com.example.security.VaultMediaDataSourceFactory
import com.example.ui.components.AudioWaveformCanvas
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.HeadphoneGuard
import com.example.ui.player.PlayerSeekBar
import com.example.ui.player.SleepTimerManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Production Audio Player Screen with persistent Up-Next Queue management,
 * Sound Profiles/Equalizer, Sleep Timer with fadeout, and Headphone Guard.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    mediaList: List<VaultMediaItem>,
    initialMediaId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current
    val miniAppStore = remember(context) { MiniAppStateStore(context) }
    val securityManager = remember(context) { PinSecurityManager(context) }

    var queueList by remember(mediaList, initialMediaId) {
        val byId = mediaList.associateBy { it.id }
        val savedIds = miniAppStore.getAudioQueueIds()
        val ordered = if (savedIds.isNotEmpty()) {
            val restored = savedIds.mapNotNull { byId[it] }
            val remaining = mediaList.filter { item -> restored.none { it.id == item.id } }
            val combined = (restored + remaining).ifEmpty { mediaList }
            if (combined.any { it.id == initialMediaId }) combined else mediaList
        } else {
            mediaList
        }
        mutableStateOf(ordered)
    }

    var currentIndex by remember(initialMediaId) {
        val idx = queueList.indexOfFirst { it.id == initialMediaId }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    val currentItem = queueList.getOrNull(currentIndex)
    var showQueueSheet by remember { mutableStateOf(false) }

    fun updateQueue(newQueue: List<VaultMediaItem>, activeId: Long? = currentItem?.id) {
        queueList = newQueue
        miniAppStore.saveAudioQueueIds(newQueue.map { it.id })
        if (activeId != null) {
            val idx = newQueue.indexOfFirst { it.id == activeId }
            currentIndex = if (idx >= 0) idx else 0
        } else {
            currentIndex = currentIndex.coerceIn(0, (newQueue.size - 1).coerceAtLeast(0))
        }
    }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var isBoosted by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }
    var repeatMode by remember {
        mutableIntStateOf(
            when (securityManager.defaultLoopMode) {
                1 -> Player.REPEAT_MODE_ONE
                2 -> Player.REPEAT_MODE_ALL
                else -> Player.REPEAT_MODE_OFF
            }
        )
    }
    var isShuffle by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    // Sleep Timer
    val sleepTimer = remember(scope) { SleepTimerManager(scope) }
    val sleepTimerActive by sleepTimer.isActive.collectAsState()
    val sleepTimerRemainingSeconds by sleepTimer.remainingSeconds.collectAsState()
    var showSleepTimerDialog by remember { mutableStateOf(false) }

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
                messenger.show(if (enable) "Volume boost ON (+12dB)" else "Volume boost OFF")
            }
        }.onFailure {
            messenger.show("Volume boost is not available on this device", isError = true)
            isBoosted = false
        }
    }

    var showEqualizerDialog by remember { mutableStateOf(false) }
    var currentProfile by remember { mutableStateOf(com.example.ui.components.AudioProfile.BALANCED) }

    fun applyAudioProfile(profile: com.example.ui.components.AudioProfile) {
        currentProfile = profile
        val player = exoPlayer ?: return
        runCatching {
            val sessionId = player.audioSessionId
            if (sessionId != 0) {
                if (loudnessEnhancer == null) {
                    loudnessEnhancer = LoudnessEnhancer(sessionId)
                }
                val enable = profile.gainMb > 0
                loudnessEnhancer?.setTargetGain(profile.gainMb)
                loudnessEnhancer?.enabled = enable
                isBoosted = profile == com.example.ui.components.AudioProfile.MAX_LOUDNESS
                messenger.show("Sound profile: ${profile.title}")
            }
        }.onFailure {
            messenger.show("Sound enhancement not supported on this device", isError = true)
        }
    }

    fun startSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            sleepTimer.cancel(exoPlayer)
            messenger.show("Sleep timer cancelled")
        } else {
            sleepTimer.start(minutes, exoPlayer) {
                messenger.show("Sleep timer finished: playback paused")
            }
            messenger.show("Sleep timer set for $minutes minutes")
        }
    }

    fun prepareAudioPlayer() {
        val item = currentItem ?: return
        playbackError = null
        exoPlayer?.release()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null

        val player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(VaultMediaDataSourceFactory(context)))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer = player
        val mediaUri = Uri.parse(item.uriString)
        val mediaItem = MediaItem.fromUri(mediaUri)
        player.setMediaItem(mediaItem)
        player.repeatMode = repeatMode
        player.shuffleModeEnabled = isShuffle
        player.setPlaybackSpeed(playbackSpeed)
        player.prepare()
        player.playWhenReady = true

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    totalDuration = player.duration.coerceAtLeast(0L)
                    playbackError = null
                } else if (state == Player.STATE_ENDED) {
                    if (repeatMode != Player.REPEAT_MODE_ONE && currentIndex < queueList.lastIndex) {
                        currentIndex++
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                DiagLog.e("AudioPlayer", "Playback failed id=${item.id}", error)
                playbackError = error.localizedMessage ?: "Unable to decode audio track"
                isPlaying = false
            }
        })
    }

    LaunchedEffect(currentItem?.id) {
        if (currentItem != null) {
            prepareAudioPlayer()
        }
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val headphoneGuard = HeadphoneGuard(
            ctx = context,
            playerProvider = { exoPlayer },
            messenger = messenger,
            enabled = { securityManager.isStopOnHeadphoneDisconnectEnabled },
            onResetBoost = {
                runCatching { loudnessEnhancer?.enabled = false }
                isBoosted = false
            }
        ).also { it.start() }

        onDispose {
            headphoneGuard.stop()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            sleepTimer.cancel(exoPlayer)
            runCatching { loudnessEnhancer?.release() }
            exoPlayer?.release()
        }
    }

    LaunchedEffect(isPlaying) {
        while (isActive) {
            val player = exoPlayer
            if (player != null) {
                currentPosition = player.currentPosition
                totalDuration = player.duration.coerceAtLeast(0L)
                bufferedPosition = player.bufferedPosition
            }
            delay(500)
        }
    }

    BackHandler {
        when {
            showQueueSheet -> showQueueSheet = false
            showSleepTimerDialog -> showSleepTimerDialog = false
            else -> onBack()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing)
        ),
        label = "vinyl_rotate"
    )

    VaultAmbientBackground(
        tintColor = VColor.Audio,
        modifier = Modifier
            .fillMaxSize()
            .testTag("audio_player_screen")
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
        ) {
            // Top Bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { Haptics.tick(); onBack() },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("audio_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                }

                Spacer(Modifier.weight(1f))

                if (sleepTimerActive) {
                    GlassPanel(radius = 8.dp) {
                        Text(
                            text = sleepTimer.formatRemainingTime(),
                            color = VColor.AccentB,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LocalMonoFontFamily.current,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }

                IconButton(
                    onClick = { Haptics.tick(); showQueueSheet = true },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("audio_queue_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Up Next Queue",
                        tint = VColor.TextSecondary
                    )
                }

                IconButton(
                    onClick = { Haptics.tick(); showSleepTimerDialog = true },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        Icons.Default.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = if (sleepTimerActive) VColor.AccentB else VColor.TextSecondary
                    )
                }

                IconButton(
                    onClick = { Haptics.tick(); showEqualizerDialog = true },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("action_audio_equalizer_button")
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = "Equalizer & Sound Profiles",
                        tint = if (currentProfile != com.example.ui.components.AudioProfile.BALANCED) VColor.AccentB else VColor.TextSecondary
                    )
                }

                var showMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { Haptics.tick(); showMenu = true },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = VColor.TextSecondary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(VColor.Surface1)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Volume Boost: ${if (isBoosted) "ON (+12dB)" else "OFF"}", color = VColor.TextPrimary) },
                            onClick = {
                                showMenu = false
                                setVolumeBoost(!isBoosted)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Speed: ${playbackSpeed}x", color = VColor.TextPrimary) },
                            onClick = {
                                showMenu = false
                                val next = when (playbackSpeed) {
                                    1f -> 1.25f
                                    1.25f -> 1.5f
                                    1.5f -> 0.75f
                                    else -> 1f
                                }
                                playbackSpeed = next
                                exoPlayer?.setPlaybackSpeed(next)
                                messenger.show("Speed set to ${next}x")
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.3f))

            // Vinyl Art
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth(0.76f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    VColor.Audio.copy(alpha = if (isPlaying) 0.30f else 0.14f),
                                    VColor.AccentB.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxSize(0.86f)
                        .clip(CircleShape)
                        .border(1.5.dp, VColor.OutlineStrong.copy(alpha = 0.55f), CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2C2D30),
                                    Color(0xFF141517),
                                    Color(0xFF0A0A0C)
                                )
                            )
                        )
                        .rotate(if (isPlaying) vinylAngle else 0f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .fillMaxSize(0.68f)
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(108.dp)
                                .clip(CircleShape)
                                .background(VColor.Audio.copy(alpha = 0.90f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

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

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${currentItem?.folderName ?: "Vault Audio"} • Track ${currentIndex + 1}/${queueList.size.coerceAtLeast(1)}",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isBoosted) {
                    Spacer(Modifier.width(8.dp))
                    GlassPanel(radius = 8.dp) {
                        Text(
                            "+12dB Boost",
                            color = VColor.AccentB,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val currentPlaybackError = playbackError
            if (currentPlaybackError != null) {
                Surface(
                    color = VColor.Danger.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_error_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = VColor.Danger)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Playback error",
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentPlaybackError,
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { prepareAudioPlayer() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VColor.Danger,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audio_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry")
                        }
                    }
                }
            } else {
                AudioWaveformCanvas(
                    isPlaying = isPlaying,
                    barCount = 38,
                    height = 54.dp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            PlayerSeekBar(
                positionMs = currentPosition,
                durationMs = totalDuration,
                bufferedMs = bufferedPosition,
                onSeekEnd = { exoPlayer?.seekTo(it) }
            )

            val mono = LocalMonoFontFamily.current
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatDuration(currentPosition),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    formatDuration(totalDuration),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_quick_controls_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AudioQuickPill(
                    icon = Icons.Default.Speed,
                    label = "${playbackSpeed}×",
                    active = playbackSpeed != 1.0f,
                    onClick = {
                        Haptics.tick()
                        val next = when (playbackSpeed) {
                            1.0f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 0.75f
                            else -> 1.0f
                        }
                        playbackSpeed = next
                        exoPlayer?.setPlaybackSpeed(next)
                        messenger.show("Playback speed ${next}×")
                    }
                )
                AudioQuickPill(
                    icon = Icons.Default.GraphicEq,
                    label = currentProfile.title,
                    active = currentProfile != com.example.ui.components.AudioProfile.BALANCED,
                    onClick = {
                        Haptics.tick()
                        showEqualizerDialog = true
                    }
                )
                AudioQuickPill(
                    icon = Icons.Default.Bedtime,
                    label = if (sleepTimerActive) sleepTimer.formatRemainingTime() else "Sleep",
                    active = sleepTimerActive,
                    onClick = {
                        Haptics.tick()
                        showSleepTimerDialog = true
                    }
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        Haptics.tick()
                        isShuffle = !isShuffle
                        exoPlayer?.shuffleModeEnabled = isShuffle
                        messenger.show(if (isShuffle) "Shuffle ON" else "Shuffle OFF")
                    },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) VColor.AccentB else VColor.TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        Haptics.tick()
                        if (currentIndex > 0) currentIndex--
                    },
                    enabled = currentIndex > 0,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = if (currentIndex > 0) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(VColor.Accent)
                        .clickable {
                            Haptics.tick()
                            val player = exoPlayer ?: return@clickable
                            if (player.isPlaying) player.pause() else player.play()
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

                IconButton(
                    onClick = {
                        Haptics.tick()
                        if (currentIndex < queueList.lastIndex) currentIndex++
                    },
                    enabled = currentIndex < queueList.lastIndex,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = if (currentIndex < queueList.lastIndex) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(
                    onClick = {
                        Haptics.tick()
                        val nextRepeat = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                            else -> Player.REPEAT_MODE_OFF
                        }
                        repeatMode = nextRepeat
                        exoPlayer?.repeatMode = nextRepeat
                        val label = when (nextRepeat) {
                            Player.REPEAT_MODE_ONE -> "Repeat: Track"
                            Player.REPEAT_MODE_ALL -> "Repeat: All"
                            else -> "Repeat: Off"
                        }
                        messenger.show(label)
                    },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat Mode",
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) VColor.AccentB else VColor.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // Playlist / Up Next Queue Bottom Sheet
    if (showQueueSheet) {
        VaultModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = VColor.Surface1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Playing Queue (${queueList.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { updateQueue(mediaList, currentItem?.id) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text("Reset Order", color = VColor.AccentSolid)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(queueList, key = { _, item -> item.id }) { idx, track ->
                        val isCurrent = idx == currentIndex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) VColor.AccentContainer else VColor.Surface2,
                            border = BorderStroke(1.dp, if (isCurrent) VColor.AccentSolid else VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    currentIndex = idx
                                    showQueueSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    color = if (isCurrent) VColor.AccentSolid else VColor.TextTertiary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.fileName,
                                        color = VColor.TextPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDuration(track.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextSecondary
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(
                                        onClick = {
                                            val mutable = queueList.toMutableList()
                                            val swapped = mutable[idx]
                                            mutable[idx] = mutable[idx - 1]
                                            mutable[idx - 1] = swapped
                                            updateQueue(mutable, currentItem?.id)
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = VColor.TextSecondary)
                                    }
                                }
                                if (idx < queueList.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val mutable = queueList.toMutableList()
                                            val swapped = mutable[idx]
                                            mutable[idx] = mutable[idx + 1]
                                            mutable[idx + 1] = swapped
                                            updateQueue(mutable, currentItem?.id)
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = VColor.TextSecondary)
                                    }
                                }
                                if (queueList.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val remaining = queueList.toMutableList().apply { removeAt(idx) }
                                            updateQueue(remaining, if (isCurrent) null else currentItem?.id)
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove from queue", tint = VColor.Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSleepTimerDialog) {
        val timerOptions = listOf(0, 5, 10, 15, 30, 45, 60)
        VaultModalBottomSheet(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = VColor.Surface1
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Sleep Timer",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Playback fades down smoothly and pauses automatically when the timer ends.",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                timerOptions.forEach { mins ->
                    val isSelected = if (mins == 0) !sleepTimerActive else (sleepTimerRemainingSeconds in ((mins - 1) * 60 + 1)..(mins * 60))
                    Surface(
                        color = if (isSelected) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) VColor.AccentSolid else VColor.Outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                Haptics.tick()
                                startSleepTimer(mins)
                                showSleepTimerDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (mins == 0) "Off (Play continuously)" else "$mins minutes",
                                color = if (isSelected) VColor.AccentB else VColor.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showEqualizerDialog) {
        com.example.ui.components.AudioEqualizerDialog(
            currentProfile = currentProfile,
            onSelectProfile = { profile ->
                applyAudioProfile(profile)
            },
            onDismiss = { showEqualizerDialog = false }
        )
    }
}

@Composable
private fun AudioQuickPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) VColor.Audio.copy(alpha = 0.16f) else VColor.Surface2,
        shape = CircleShape,
        border = BorderStroke(
            1.dp,
            if (active) VColor.Audio else VColor.Outline
        ),
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) VColor.Audio else VColor.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (active) VColor.Audio else VColor.TextPrimary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
