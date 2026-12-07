package com.example.ui.player

import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Reusable sleep timer with gradual volume attenuation.
 * Counts down seconds, smoothly fades volume to 0 over the final 30 seconds,
 * pauses playback upon expiration, and restores base volume.
 */
class SleepTimerManager(private val scope: CoroutineScope) {

    private val _remainingSeconds = MutableStateFlow(0)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private var timerJob: Job? = null
    private var baseVolume: Float = 1.0f

    fun start(minutes: Int, player: ExoPlayer?, onExpired: () -> Unit = {}) {
        cancel(player)
        if (minutes <= 0) return

        val totalSeconds = minutes * 60
        _remainingSeconds.value = totalSeconds
        _isActive.value = true
        baseVolume = player?.volume ?: 1.0f

        timerJob = scope.launch {
            var currentSec = totalSeconds
            val fadeStartSec = 30 // Start gradual fade in the final 30 seconds

            while (isActive && currentSec > 0) {
                delay(1000L)
                currentSec--
                _remainingSeconds.value = currentSec

                if (currentSec in 1..fadeStartSec && player != null) {
                    val fadeRatio = currentSec.toFloat() / fadeStartSec.toFloat()
                    player.volume = (baseVolume * fadeRatio).coerceIn(0f, 1f)
                }
            }

            if (currentSec <= 0 && player != null) {
                runCatching {
                    player.volume = 0f
                    player.pause()
                    player.volume = baseVolume
                }
                _isActive.value = false
                _remainingSeconds.value = 0
                onExpired()
            }
        }
    }

    fun cancel(player: ExoPlayer?) {
        timerJob?.cancel()
        timerJob = null
        if (player != null && _isActive.value) {
            runCatching { player.volume = baseVolume }
        }
        _isActive.value = false
        _remainingSeconds.value = 0
    }

    fun formatRemainingTime(): String {
        val totalSec = _remainingSeconds.value
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }
}
