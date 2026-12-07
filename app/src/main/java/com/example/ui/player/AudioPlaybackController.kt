package com.example.ui.player

import android.app.Application
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.PinSecurityManager
import com.example.security.VaultMediaDataSourceFactory
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AudioMiniPlayerState(
    val activeItem: VaultMediaItem? = null,
    val queue: List<VaultMediaItem> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isShuffle: Boolean = false,
    val abLoopEnabled: Boolean = false,
    val loopA: Long = -1L,
    val loopB: Long = -1L,
    val eqUiState: EqUiState = EqUiState(),
    val sleepTimerActive: Boolean = false,
    val sleepTimerRemainingSeconds: Int = 0,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * ViewModel-scoped persistent audio playback controller powering both AudioPlayerScreen
 * and the docked AudioMiniPlayerBar across vault screens. Stopped & wiped cleanly on lockVault().
 */
@OptIn(UnstableApi::class)
class AudioPlaybackController(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val miniAppStateStore: MiniAppStateStore,
    private val securityManager: PinSecurityManager,
    private val messenger: TransientMessenger,
    private val onSavePlaybackState: (mediaId: Long, positionMs: Long, durationMs: Long, speed: Float, loopMode: Int) -> Unit
) {
    private val _state = MutableStateFlow(AudioMiniPlayerState())
    val state: StateFlow<AudioMiniPlayerState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var loopController: LoopController? = null
    private val eqManager = PlayerEqualizerManager()
    private val sleepTimer = SleepTimerManager(scope)
    private var headphoneGuard: HeadphoneGuard? = null
    private var tickerJob: Job? = null
    private var prepareJob: Job? = null

    init {
        scope.launch {
            sleepTimer.isActive.collect { active ->
                _state.value = _state.value.copy(sleepTimerActive = active)
            }
        }
        scope.launch {
            sleepTimer.remainingSeconds.collect { secs ->
                _state.value = _state.value.copy(sleepTimerRemainingSeconds = secs)
            }
        }
    }

    fun playFromQueue(tracks: List<VaultMediaItem>, startMediaId: Long) {
        if (tracks.isEmpty()) return
        val byId = tracks.associateBy { it.id }
        val savedIds = miniAppStateStore.getAudioQueueIds()
        val ordered = if (savedIds.isNotEmpty()) {
            val restored = savedIds.mapNotNull { byId[it] }
            val remaining = tracks.filter { item -> restored.none { it.id == item.id } }
            val combined = (restored + remaining).ifEmpty { tracks }
            if (combined.any { it.id == startMediaId }) combined else tracks
        } else tracks

        val current = _state.value
        val existingIdx = ordered.indexOfFirst { it.id == startMediaId }.coerceAtLeast(0)
        if (current.activeItem?.id == startMediaId && exoPlayer != null) {
            _state.value = current.copy(queue = ordered, currentIndex = existingIdx)
            return
        }

        val initialRepeat = when (securityManager.defaultLoopMode) {
            1 -> Player.REPEAT_MODE_ONE
            2 -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        _state.value = current.copy(
            queue = ordered,
            currentIndex = existingIdx,
            activeItem = ordered[existingIdx],
            repeatMode = initialRepeat
        )
        prepareTrack(ordered[existingIdx])
    }

    fun startSingleOrOpen(item: VaultMediaItem, allAudioTracks: List<VaultMediaItem>) {
        val list = allAudioTracks.ifEmpty { listOf(item) }
        playFromQueue(list, item.id)
    }

    fun updateQueue(newQueue: List<VaultMediaItem>, activeId: Long? = _state.value.activeItem?.id) {
        if (newQueue.isEmpty()) {
            stopAndClear()
            return
        }
        miniAppStateStore.saveAudioQueueIds(newQueue.map { it.id })
        val nextIdx = if (activeId != null) {
            newQueue.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        } else {
            _state.value.currentIndex.coerceIn(0, newQueue.lastIndex)
        }
        val active = newQueue[nextIdx]
        val changedTrack = active.id != _state.value.activeItem?.id
        _state.value = _state.value.copy(queue = newQueue, currentIndex = nextIdx, activeItem = active)
        if (changedTrack) prepareTrack(active)
    }

    fun selectQueueIndex(index: Int) {
        val q = _state.value.queue
        if (index !in q.indices) return
        persistCurrentState()
        val track = q[index]
        _state.value = _state.value.copy(currentIndex = index, activeItem = track)
        prepareTrack(track)
    }

    fun retryCurrent() {
        _state.value.activeItem?.let { prepareTrack(it) }
    }

    private fun prepareTrack(item: VaultMediaItem) {
        releasePlayerOnly()
        ensureHeadphoneGuard()

        val cur = _state.value
        _state.value = cur.copy(
            activeItem = item,
            errorMessage = null,
            abLoopEnabled = false,
            loopA = -1L,
            loopB = -1L,
            positionMs = 0L,
            durationMs = item.durationMs.coerceAtLeast(0L)
        )

        val player = ExoPlayer.Builder(application)
            .setMediaSourceFactory(DefaultMediaSourceFactory(VaultMediaDataSourceFactory(application)))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        loopController = LoopController(player)
        player.setMediaItem(MediaItem.fromUri(Uri.parse(item.uriString)))
        player.repeatMode = cur.repeatMode
        player.shuffleModeEnabled = cur.isShuffle
        player.prepare()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(stateInt: Int) {
                if (exoPlayer !== player) return
                if (stateInt == Player.STATE_READY) {
                    eqManager.attachToSession(player.audioSessionId)
                    _state.value = _state.value.copy(
                        durationMs = player.duration.coerceAtLeast(0L),
                        errorMessage = null,
                        eqUiState = eqManager.currentState
                    )
                } else if (stateInt == Player.STATE_ENDED) {
                    val s = _state.value
                    if (!s.abLoopEnabled && s.repeatMode != Player.REPEAT_MODE_ONE && s.currentIndex < s.queue.lastIndex) {
                        selectQueueIndex(s.currentIndex + 1)
                    } else {
                        _state.value = s.copy(isPlaying = false)
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                if (exoPlayer !== player) return
                _state.value = _state.value.copy(isPlaying = playing)
                if (!playing) persistCurrentState()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (exoPlayer !== player) return
                DiagLog.e("AudioController", "Playback failed id=${item.id}", error)
                _state.value = _state.value.copy(
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Unable to decode audio track"
                )
            }
        })

        exoPlayer = player
        startProgressTicker()

        prepareJob = scope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    database.playbackMemoryDao().get(item.id)
                }
                if (exoPlayer !== player) return@launch
                val restoredSpeed = saved?.speed?.takeIf { it in 0.25f..3.0f } ?: 1.0f
                _state.value = _state.value.copy(playbackSpeed = restoredSpeed)
                player.setPlaybackSpeed(restoredSpeed)
                player.playWhenReady = true
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("AudioController", "Failed restoring speed: ${e.javaClass.simpleName}")
                if (exoPlayer === player) {
                    player.playWhenReady = true
                }
            }
        }
    }

    private fun startProgressTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                exoPlayer?.let { player ->
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    val buf = player.bufferedPosition.coerceAtLeast(0L)
                    loopController?.onTick(pos)
                    _state.value = _state.value.copy(positionMs = pos, durationMs = dur, bufferedMs = buf)
                }
                delay(if (_state.value.abLoopEnabled) 250L else 500L)
            }
        }
    }

    private fun ensureHeadphoneGuard() {
        if (headphoneGuard == null) {
            headphoneGuard = HeadphoneGuard(
                ctx = application,
                playerProvider = { exoPlayer },
                messenger = messenger,
                enabled = { securityManager.isStopOnHeadphoneDisconnectEnabled },
                onResetBoost = {
                    val updated = eqManager.disableBoostOnDisconnect()
                    _state.value = _state.value.copy(eqUiState = updated)
                }
            ).also { it.start() }
        }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: run {
            _state.value.activeItem?.let { prepareTrack(it) }
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    fun playNext() {
        val s = _state.value
        if (s.currentIndex < s.queue.lastIndex) selectQueueIndex(s.currentIndex + 1)
    }

    fun playPrevious() {
        val s = _state.value
        if (s.currentIndex > 0) selectQueueIndex(s.currentIndex - 1)
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.seekTo(positionMs.coerceAtLeast(0L))
        _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
    }

    fun cycleSpeed(): Float {
        val cur = _state.value.playbackSpeed
        val next = when (cur) { 1.0f -> 1.25f; 1.25f -> 1.5f; 1.5f -> 0.75f; else -> 1.0f }
        exoPlayer?.setPlaybackSpeed(next)
        _state.value = _state.value.copy(playbackSpeed = next)
        persistCurrentState()
        return next
    }

    fun toggleShuffle(): Boolean {
        val next = !_state.value.isShuffle
        exoPlayer?.shuffleModeEnabled = next
        _state.value = _state.value.copy(isShuffle = next)
        return next
    }

    fun cycleRepeatMode(): Int {
        val nextRepeat = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        exoPlayer?.repeatMode = nextRepeat
        _state.value = _state.value.copy(repeatMode = nextRepeat)
        return nextRepeat
    }

    fun toggleAbLoop() {
        val next = !_state.value.abLoopEnabled
        if (next) {
            loopController?.mode = LoopMode.AB
            _state.value = _state.value.copy(abLoopEnabled = true)
        } else {
            clearAbLoop()
        }
    }

    fun setLoopA() {
        val pos = _state.value.positionMs
        val currentB = _state.value.loopB
        loopController?.a = pos
        val nextB = if (currentB <= pos) { loopController?.b = -1L; -1L } else currentB
        _state.value = _state.value.copy(loopA = pos, loopB = nextB)
    }

    fun setLoopB() {
        var curA = _state.value.loopA
        val pos = _state.value.positionMs
        if (curA < 0L) {
            curA = 0L
            loopController?.a = 0L
        }
        if (pos > curA) {
            loopController?.b = pos
            _state.value = _state.value.copy(loopA = curA, loopB = pos)
        }
    }

    fun clearAbLoop() {
        loopController?.a = -1L
        loopController?.b = -1L
        loopController?.mode = LoopMode.OFF
        _state.value = _state.value.copy(abLoopEnabled = false, loopA = -1L, loopB = -1L)
    }

    fun selectEqPreset(preset: EqPreset) {
        exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
        _state.value = _state.value.copy(eqUiState = eqManager.selectPreset(preset))
    }

    fun setEqBandLevel(idx: Int, db: Float) {
        exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
        _state.value = _state.value.copy(eqUiState = eqManager.setBandLevel(idx, db))
    }

    fun setLoudnessBoost(enabled: Boolean) {
        exoPlayer?.let { eqManager.attachToSession(it.audioSessionId) }
        _state.value = _state.value.copy(eqUiState = eqManager.setLoudnessBoost(enabled))
    }

    fun setSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            sleepTimer.cancel(exoPlayer)
            messenger.show("Sleep timer cancelled")
        } else {
            sleepTimer.start(minutes, exoPlayer) { messenger.show("Sleep timer finished: playback paused") }
            messenger.show("Sleep timer set for $minutes minutes")
        }
    }

    fun formatSleepRemaining(): String = sleepTimer.formatRemainingTime()

    fun persistCurrentState() {
        val s = _state.value
        val item = s.activeItem ?: return
        val pos = exoPlayer?.currentPosition ?: s.positionMs
        val dur = exoPlayer?.duration?.coerceAtLeast(0L) ?: s.durationMs
        onSavePlaybackState(item.id, pos, dur, s.playbackSpeed, s.repeatMode)
    }

    private fun releasePlayerOnly() {
        prepareJob?.cancel()
        prepareJob = null
        tickerJob?.cancel()
        tickerJob = null
        eqManager.release()
        runCatching { exoPlayer?.release() }
        exoPlayer = null
        loopController = null
    }

    fun stopAndClear() {
        persistCurrentState()
        sleepTimer.cancel(exoPlayer)
        headphoneGuard?.stop()
        headphoneGuard = null
        releasePlayerOnly()
        _state.value = AudioMiniPlayerState()
    }
}
