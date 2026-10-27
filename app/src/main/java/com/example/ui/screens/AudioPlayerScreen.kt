package com.example.ui.screens

import android.app.Activity
import android.content.Context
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
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.HeadphoneGuard
import com.example.ui.player.PlayerSeekBar
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.util.formatDuration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Production Audio Player Screen conforming to Code Pack H and Spec v6 §11 / v5 §42.
 * Pure dark AMOLED layout, rotating Vinyl disc, LoudnessEnhancer +12dB boost toggle,
 * sleep timer with 10s volume fadeout, headphone guard, and zero Toasts.
 */
@OptIn(UnstableApi::class)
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

    val safeList = remember(mediaList) {
        mediaList.ifEmpty { emptyList() }
    }

    var currentIndex by remember(safeList, initialMediaId) {
        val idx = safeList.indexOfFirst { it.id == initialMediaId }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    val currentItem = safeList.getOrNull(currentIndex)

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var isBoosted by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var isShuffle by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    // Sleep Timer
    var sleepTimerJob by remember { mutableStateOf<Job?>(null) }
    var sleepTimerMinutesRemaining by remember { mutableIntStateOf(0) }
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

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepTimerMinutesRemaining = 0
            messenger.show("Sleep timer cancelled")
            return
        }
        sleepTimerMinutesRemaining = minutes
        messenger.show("Sleep timer set for $minutes minutes")
        sleepTimerJob = scope.launch {
            val totalMs = minutes * 60_000L
            val fadeStartMs = (totalMs - 10_000L).coerceAtLeast(0L)
            delay(fadeStartMs)

            // 10s gentle volume fadeout
            val initialVol = exoPlayer?.volume ?: 1f
            repeat(10) { i ->
                exoPlayer?.volume = initialVol * (1f - (i + 1) / 10f)
                delay(1000L)
            }
            exoPlayer?.pause()
            exoPlayer?.volume = initialVol
            sleepTimerMinutesRemaining = 0
            messenger.show("Sleep timer finished: playback paused")
        }
    }

    // Initialize audio player
    fun prepareAudioPlayer() {
        val item = currentItem ?: return
        exoPlayer?.release()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null

        val player = ExoPlayer.Builder(context)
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
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        })
    }

    LaunchedEffect(currentIndex) {
        if (currentItem != null) {
            prepareAudioPlayer()
        }
    }

    // Keep screen on
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val headphoneGuard = HeadphoneGuard(
            ctx = context,
            player = exoPlayer ?: ExoPlayer.Builder(context).build().also { it.release() },
            messenger = messenger,
            enabled = { true },
            onResetBoost = {
                runCatching { loudnessEnhancer?.enabled = false }
                isBoosted = false
            }
        ).also { it.start() }

        onDispose {
            headphoneGuard.stop()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            sleepTimerJob?.cancel()
            runCatching { loudnessEnhancer?.release() }
            exoPlayer?.release()
        }
    }

    // Position ticker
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
        if (showSleepTimerDialog) {
            showSleepTimerDialog = false
        } else {
            onBack()
        }
    }

    // Vinyl Rotation Animation
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing)
        ),
        label = "vinyl_rotate"
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp)
            .testTag("audio_player_screen")
    ) {
        // Top Bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("audio_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Spacer(Modifier.weight(1f))

            // Sleep Timer Action
            IconButton(onClick = { showSleepTimerDialog = true }) {
                Icon(
                    Icons.Default.Bedtime,
                    contentDescription = "Sleep Timer",
                    tint = if (sleepTimerMinutesRemaining > 0) VColor.AccentB else Color.White.copy(alpha = 0.7f)
                )
            }

            // More Menu (Speed, Volume Boost)
            var showMenu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White.copy(alpha = 0.7f))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Volume Boost: ${if (isBoosted) "ON (+12dB)" else "OFF"}") },
                        onClick = {
                            showMenu = false
                            setVolumeBoost(!isBoosted)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Speed: ${playbackSpeed}x") },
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

        // Vinyl Art (Rotates when playing)
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth(0.75f)
                .aspectRatio(1f)
                .clip(CircleShape)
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
            // Vinyl grooves simulation
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentB.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        // Title and Source/Duration Info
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
                text = currentItem?.folderName ?: "Vault Audio",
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

        Spacer(Modifier.height(20.dp))

        // Scrubber
        PlayerSeekBar(
            positionMs = currentPosition,
            durationMs = totalDuration,
            bufferedMs = bufferedPosition,
            onSeekEnd = { exoPlayer?.seekTo(it) }
        )

        // Time Labels
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatDuration(currentPosition), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Text(formatDuration(totalDuration), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(24.dp))

        // Transport Controls
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shuffle
            IconButton(
                onClick = {
                    isShuffle = !isShuffle
                    exoPlayer?.shuffleModeEnabled = isShuffle
                    messenger.show(if (isShuffle) "Shuffle ON" else "Shuffle OFF")
                }
            ) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffle) VColor.AccentB else VColor.TextSecondary
                )
            }

            // Previous
            IconButton(
                onClick = {
                    if (currentIndex > 0) {
                        currentIndex--
                    }
                },
                enabled = currentIndex > 0
            ) {
                Icon(
                    Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(32.dp)
                )
            }

            // Primary Play / Pause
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

            // Next
            IconButton(
                onClick = {
                    if (currentIndex < safeList.lastIndex) {
                        currentIndex++
                    }
                },
                enabled = currentIndex < safeList.lastIndex
            ) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = if (currentIndex < safeList.lastIndex) Color.White else Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(32.dp)
                )
            }

            // Repeat (Off -> One -> All)
            IconButton(
                onClick = {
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
                }
            ) {
                Icon(
                    imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = "Repeat Mode",
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) VColor.AccentB else VColor.TextSecondary
                )
            }
        }

        Spacer(Modifier.height(32.dp))
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        val timerOptions = listOf(0, 5, 10, 15, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = { Text("Sleep Timer", color = Color.White) },
            text = {
                Column {
                    timerOptions.forEach { mins ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    startSleepTimer(mins)
                                    showSleepTimerDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = sleepTimerMinutesRemaining == mins,
                                onClick = {
                                    startSleepTimer(mins)
                                    showSleepTimerDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VColor.AccentB)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (mins == 0) "Turn Off" else "$mins minutes",
                                color = Color.White
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("Cancel", color = VColor.AccentB)
                }
            },
            containerColor = VColor.Surface2
        )
    }
}
