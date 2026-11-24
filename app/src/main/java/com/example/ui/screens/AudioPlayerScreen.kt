package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.PinSecurityManager
import com.example.ui.components.AudioWaveformCanvas
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.player.AbLoopControlPill
import com.example.ui.player.AudioPlaybackErrorCard
import com.example.ui.player.AudioPlayerModalsHost
import com.example.ui.player.AudioPlayerTopBar
import com.example.ui.player.AudioQuickControlsBar
import com.example.ui.player.AudioTransportRow
import com.example.ui.player.AudioVinylArtwork
import com.example.ui.player.HeadphoneGuard
import com.example.ui.player.LoopController
import com.example.ui.player.LoopMode
import com.example.ui.player.PlayerEqualizerManager
import com.example.ui.player.PlayerSeekBar
import com.example.ui.player.SleepTimerManager
import com.example.ui.player.createVaultAudioPlayer
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.util.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun AudioPlayerScreen(
    mediaList: List<VaultMediaItem>,
    initialMediaId: Long,
    observeBookmarks: ((Long) -> Flow<List<MediaBookmarkEntity>>)? = null,
    onAddBookmark: ((Long, Long, String) -> Unit)? = null,
    onDeleteBookmark: ((Long) -> Unit)? = null,
    onSavePlaybackState: ((Long, Long, Long, Float, Int) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current
    val miniAppStore = remember(context) { MiniAppStateStore(context) }
    val securityManager = remember(context) { PinSecurityManager(context) }
    val memoryDao = remember(context) { VaultDatabase.getInstance(context).playbackMemoryDao() }

    var queueList by remember(mediaList, initialMediaId) {
        val byId = mediaList.associateBy { it.id }
        val savedIds = miniAppStore.getAudioQueueIds()
        val ordered = if (savedIds.isNotEmpty()) {
            val restored = savedIds.mapNotNull { byId[it] }
            val remaining = mediaList.filter { item -> restored.none { it.id == item.id } }
            val combined = (restored + remaining).ifEmpty { mediaList }
            if (combined.any { it.id == initialMediaId }) combined else mediaList
        } else mediaList
        mutableStateOf(ordered)
    }

    var currentIndex by remember(initialMediaId) {
        val idx = queueList.indexOfFirst { it.id == initialMediaId }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    val currentItem = queueList.getOrNull(currentIndex)
    val bookmarksFlow = remember(currentItem?.id, observeBookmarks) {
        val id = currentItem?.id
        if (id != null && observeBookmarks != null) observeBookmarks(id) else flowOf(emptyList())
    }
    val bookmarks by bookmarksFlow.collectAsState(initial = emptyList())

    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }

    fun updateQueue(newQueue: List<VaultMediaItem>, activeId: Long? = currentItem?.id) {
        queueList = newQueue
        miniAppStore.saveAudioQueueIds(newQueue.map { it.id })
        currentIndex = if (activeId != null) newQueue.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        else currentIndex.coerceIn(0, (newQueue.size - 1).coerceAtLeast(0))
    }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var loopController by remember { mutableStateOf<LoopController?>(null) }
    val eqManager = remember { PlayerEqualizerManager() }
    var eqUiState by remember { mutableStateOf(eqManager.currentState) }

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
    var abLoopEnabled by remember { mutableStateOf(false) }
    var loopA by remember { mutableLongStateOf(-1L) }
    var loopB by remember { mutableLongStateOf(-1L) }
    var isShuffle by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val sleepTimer = remember(scope) { SleepTimerManager(scope) }
    val sleepTimerActive by sleepTimer.isActive.collectAsState()
    val sleepTimerRemainingSeconds by sleepTimer.remainingSeconds.collectAsState()

    fun persistTrackState() {
        val item = currentItem ?: return
        val pos = exoPlayer?.currentPosition ?: currentPosition
        val dur = exoPlayer?.duration?.coerceAtLeast(0L) ?: totalDuration
        onSavePlaybackState?.invoke(item.id, pos, dur, playbackSpeed, repeatMode)
    }

    fun startSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            sleepTimer.cancel(exoPlayer)
            messenger.show("Sleep timer cancelled")
        } else {
            sleepTimer.start(minutes, exoPlayer) { messenger.show("Sleep timer finished: playback paused") }
            messenger.show("Sleep timer set for $minutes minutes")
        }
    }

    fun prepareAudioPlayer() {
        val item = currentItem ?: return
        playbackError = null
        abLoopEnabled = false
        loopA = -1L
        loopB = -1L
        exoPlayer?.release()
        eqManager.release()

        val player = createVaultAudioPlayer(
            context = context,
            item = item,
            repeatMode = repeatMode,
            isShuffle = isShuffle,
            loopControllerOut = { loopController = it },
            onReady = { readyPlayer, duration ->
                totalDuration = duration
                playbackError = null
                eqManager.attachToSession(readyPlayer.audioSessionId)
                eqUiState = eqManager.currentState
            },
            onEnded = {
                if (!abLoopEnabled && repeatMode != Player.REPEAT_MODE_ONE && currentIndex < queueList.lastIndex) {
                    currentIndex++
                }
            },
            onIsPlayingChanged = { playing, _, _ ->
                isPlaying = playing
                if (!playing) persistTrackState()
            },
            onError = { err ->
                playbackError = err
                isPlaying = false
            }
        )
        exoPlayer = player

        scope.launch {
            val saved = memoryDao.get(item.id)
            if (saved != null && saved.speed in 0.25f..3.0f) {
                playbackSpeed = saved.speed
            }
            player.setPlaybackSpeed(playbackSpeed)
            player.playWhenReady = true
        }
    }

    LaunchedEffect(currentItem?.id) {
        if (currentItem != null) prepareAudioPlayer()
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val headphoneGuard = HeadphoneGuard(
            ctx = context,
            playerProvider = { exoPlayer },
            messenger = messenger,
            enabled = { securityManager.isStopOnHeadphoneDisconnectEnabled },
            onResetBoost = { eqUiState = eqManager.disableBoostOnDisconnect() }
        ).also { it.start() }

        onDispose {
            headphoneGuard.stop()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            persistTrackState()
            sleepTimer.cancel(exoPlayer)
            eqManager.release()
            exoPlayer?.release()
        }
    }

    LaunchedEffect(isPlaying, abLoopEnabled) {
        while (isActive) {
            exoPlayer?.let { player ->
                currentPosition = player.currentPosition
                totalDuration = player.duration.coerceAtLeast(0L)
                bufferedPosition = player.bufferedPosition
                loopController?.onTick(currentPosition)
            }
            delay(if (abLoopEnabled) 250 else 500)
        }
    }

    BackHandler {
        when {
            showBookmarksSheet -> showBookmarksSheet = false
            showEqualizerSheet -> showEqualizerSheet = false
            showQueueSheet -> showQueueSheet = false
            showSleepTimerDialog -> showSleepTimerDialog = false
            else -> {
                persistTrackState()
                onBack()
            }
        }
    }

    VaultAmbientBackground(tintColor = VColor.Audio, modifier = Modifier.fillMaxSize().testTag("audio_player_screen")) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
        ) {
            AudioPlayerTopBar(
                sleepTimerActive = sleepTimerActive,
                sleepTimerFormatted = sleepTimer.formatRemainingTime(),
                hasBookmarks = bookmarks.isNotEmpty(),
                eqUiState = eqUiState,
                abLoopEnabled = abLoopEnabled,
                onBack = { persistTrackState(); onBack() },
                onOpenBookmarks = { showBookmarksSheet = true },
                onOpenQueue = { showQueueSheet = true },
                onOpenSleepTimer = { showSleepTimerDialog = true },
                onOpenEqualizer = { showEqualizerSheet = true },
                onToggleVolumeBoost = {
                    exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
                    eqUiState = eqManager.setLoudnessBoost(!eqUiState.loudnessBoostEnabled)
                },
                onToggleAbLoop = {
                    abLoopEnabled = !abLoopEnabled
                    if (abLoopEnabled) {
                        loopController?.mode = LoopMode.AB
                    } else {
                        loopA = -1L; loopB = -1L
                        loopController?.a = -1L; loopController?.b = -1L; loopController?.mode = LoopMode.OFF
                    }
                }
            )

            Spacer(Modifier.weight(0.3f))
            AudioVinylArtwork(isPlaying = isPlaying, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(22.dp))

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
                if (eqUiState.loudnessBoostEnabled) {
                    Spacer(Modifier.width(8.dp))
                    GlassPanel(radius = 8.dp) {
                        Text("+12dB Boost", color = VColor.AccentB, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val currentPlaybackError = playbackError
            if (currentPlaybackError != null) {
                AudioPlaybackErrorCard(
                    errorMessage = currentPlaybackError,
                    onRetry = { prepareAudioPlayer() }
                )
            } else {
                AudioWaveformCanvas(isPlaying = isPlaying, barCount = 38, height = 54.dp, modifier = Modifier.padding(horizontal = 4.dp))
            }

            if (abLoopEnabled) {
                Spacer(Modifier.height(8.dp))
                AbLoopControlPill(
                    aMs = loopA,
                    bMs = loopB,
                    onSetA = {
                        loopA = currentPosition
                        loopController?.a = currentPosition
                        if (loopB <= loopA) { loopB = -1L; loopController?.b = -1L }
                    },
                    onSetB = {
                        if (loopA < 0L) { loopA = 0L; loopController?.a = 0L }
                        if (currentPosition > loopA) { loopB = currentPosition; loopController?.b = currentPosition }
                    },
                    onClear = {
                        abLoopEnabled = false; loopA = -1L; loopB = -1L
                        loopController?.a = -1L; loopController?.b = -1L; loopController?.mode = LoopMode.OFF
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(Modifier.height(10.dp))
            PlayerSeekBar(
                positionMs = currentPosition,
                durationMs = totalDuration,
                bufferedMs = bufferedPosition,
                a = loopA,
                b = loopB,
                bookmarks = bookmarks.map { it.positionMs },
                onSeekEnd = { exoPlayer?.seekTo(it) }
            )

            val mono = LocalMonoFontFamily.current
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(currentPosition), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum"))
                Text(formatDuration(totalDuration), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum"))
            }

            Spacer(Modifier.height(12.dp))
            AudioQuickControlsBar(
                playbackSpeed = playbackSpeed,
                eqUiState = eqUiState,
                bookmarkCount = bookmarks.size,
                abLoopEnabled = abLoopEnabled,
                sleepTimerActive = sleepTimerActive,
                sleepTimerFormatted = sleepTimer.formatRemainingTime(),
                onCycleSpeed = {
                    val next = when (playbackSpeed) { 1.0f -> 1.25f; 1.25f -> 1.5f; 1.5f -> 0.75f; else -> 1.0f }
                    playbackSpeed = next
                    exoPlayer?.setPlaybackSpeed(next)
                    persistTrackState()
                    messenger.show("Playback speed ${next}×")
                },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenBookmarks = { showBookmarksSheet = true },
                onToggleAbLoop = {
                    abLoopEnabled = !abLoopEnabled
                    if (abLoopEnabled) loopController?.mode = LoopMode.AB
                    else {
                        loopA = -1L; loopB = -1L
                        loopController?.a = -1L; loopController?.b = -1L; loopController?.mode = LoopMode.OFF
                    }
                },
                onOpenSleepTimer = { showSleepTimerDialog = true }
            )

            Spacer(Modifier.height(16.dp))
            AudioTransportRow(
                isPlaying = isPlaying,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                canPrevious = currentIndex > 0,
                canNext = currentIndex < queueList.lastIndex,
                onToggleShuffle = {
                    isShuffle = !isShuffle
                    exoPlayer?.shuffleModeEnabled = isShuffle
                    messenger.show(if (isShuffle) "Shuffle ON" else "Shuffle OFF")
                },
                onPrevious = { if (currentIndex > 0) { persistTrackState(); currentIndex-- } },
                onTogglePlayPause = {
                    val player = exoPlayer ?: return@AudioTransportRow
                    if (player.isPlaying) player.pause() else player.play()
                },
                onNext = { if (currentIndex < queueList.lastIndex) { persistTrackState(); currentIndex++ } },
                onCycleRepeat = {
                    val nextRepeat = when (repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                        Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                        else -> Player.REPEAT_MODE_OFF
                    }
                    repeatMode = nextRepeat
                    exoPlayer?.repeatMode = nextRepeat
                    messenger.show(when (nextRepeat) { Player.REPEAT_MODE_ONE -> "Repeat: Track"; Player.REPEAT_MODE_ALL -> "Repeat: All"; else -> "Repeat: Off" })
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    AudioPlayerModalsHost(
        currentItem = currentItem,
        currentPosition = currentPosition,
        queueList = queueList,
        currentIndex = currentIndex,
        showQueueSheet = showQueueSheet,
        onResetOrder = { updateQueue(mediaList, currentItem?.id) },
        onSelectQueueIndex = { persistTrackState(); currentIndex = it },
        onUpdateQueue = { list, activeId -> updateQueue(list, activeId) },
        onDismissQueue = { showQueueSheet = false },
        showSleepTimerDialog = showSleepTimerDialog,
        sleepTimerActive = sleepTimerActive,
        sleepTimerRemainingSeconds = sleepTimerRemainingSeconds.toLong(),
        onSelectSleepMinutes = { startSleepTimer(it) },
        onDismissSleepTimer = { showSleepTimerDialog = false },
        showEqualizerSheet = showEqualizerSheet,
        eqUiState = eqUiState,
        onSelectEqPreset = { preset ->
            exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
            eqUiState = eqManager.selectPreset(preset)
        },
        onEqBandChange = { idx, value ->
            exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
            eqUiState = eqManager.setBandLevel(idx, value)
        },
        onToggleLoudnessBoost = { enable ->
            exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
            eqUiState = eqManager.setLoudnessBoost(enable)
        },
        onDismissEqualizer = { showEqualizerSheet = false },
        showBookmarksSheet = showBookmarksSheet,
        bookmarks = bookmarks,
        onAddBookmark = { pos, label -> currentItem?.let { onAddBookmark?.invoke(it.id, pos, label) } },
        onSeekToBookmark = { target -> exoPlayer?.seekTo(target); currentPosition = target },
        onDeleteBookmark = { id -> onDeleteBookmark?.invoke(id) },
        onDismissBookmarks = { showBookmarksSheet = false }
    )
}
