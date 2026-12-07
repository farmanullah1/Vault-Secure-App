package com.example.ui.player

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlin.math.roundToInt

enum class EqPreset(
    val id: String,
    val title: String,
    val bandLevelsNormalized: List<Float>,
    val boostGainMb: Int
) {
    FLAT("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f), 0),
    BASS_BOOST("bass", "Bass Boost", listOf(0.85f, 0.55f, 0.05f, -0.10f, 0.0f), 400),
    VOCAL_CLARITY("vocal", "Vocal Clarity", listOf(-0.25f, 0.15f, 0.65f, 0.70f, 0.30f), 450),
    LATE_NIGHT("night", "Late Night", listOf(-0.35f, 0.25f, 0.45f, 0.20f, -0.30f), 300),
    CINEMA("cinema", "Cinema", listOf(0.60f, 0.25f, 0.0f, 0.35f, 0.55f), 500)
}

data class EqUiState(
    val preset: EqPreset = EqPreset.FLAT,
    val bandLabelsHz: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"),
    val bandNormalized: List<Float> = List(5) { 0f },
    val loudnessBoostEnabled: Boolean = false,
    val hardwareEqSupported: Boolean = true
)

/**
 * Hardware 5-band Equalizer + LoudnessEnhancer controller wrapped safely for all Android devices.
 */
class PlayerEqualizerManager {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    var currentState: EqUiState = EqUiState()
        private set

    fun attachToSession(sessionId: Int) {
        if (sessionId == 0) return
        if (attachedSessionId == sessionId && (equalizer != null || loudnessEnhancer != null)) {
            applyCurrentSettings()
            return
        }
        release()
        attachedSessionId = sessionId

        var eqSupported = false
        val labels = mutableListOf<String>()
        runCatching {
            val eq = Equalizer(0, sessionId)
            val bands = eq.numberOfBands.toInt().coerceAtLeast(0)
            if (bands > 0) {
                eqSupported = true
                for (i in 0 until bands.coerceAtMost(5)) {
                    val hz = eq.getCenterFreq(i.toShort()) / 1000
                    labels += if (hz >= 1000) String.format(java.util.Locale.US, "%.1fkHz", hz / 1000f) else "${hz}Hz"
                }
                while (labels.size < 5) labels += "${labels.size + 1}"
                equalizer = eq
            } else {
                eq.release()
            }
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId)
        }
        if (labels.size == 5) {
            currentState = currentState.copy(bandLabelsHz = labels, hardwareEqSupported = eqSupported)
        } else {
            currentState = currentState.copy(hardwareEqSupported = eqSupported)
        }
        applyCurrentSettings()
    }

    fun selectPreset(preset: EqPreset): EqUiState {
        currentState = currentState.copy(
            preset = preset,
            bandNormalized = preset.bandLevelsNormalized,
            loudnessBoostEnabled = preset.boostGainMb > 0
        )
        applyCurrentSettings()
        return currentState
    }

    fun setBandLevel(index: Int, normalized: Float): EqUiState {
        if (index !in 0..4) return currentState
        val updated = currentState.bandNormalized.toMutableList()
        updated[index] = normalized.coerceIn(-1f, 1f)
        currentState = currentState.copy(bandNormalized = updated)
        applyCurrentSettings()
        return currentState
    }

    fun setLoudnessBoost(enabled: Boolean): EqUiState {
        currentState = currentState.copy(loudnessBoostEnabled = enabled)
        applyCurrentSettings()
        return currentState
    }

    fun disableBoostOnDisconnect(): EqUiState {
        currentState = currentState.copy(loudnessBoostEnabled = false)
        runCatching { loudnessEnhancer?.enabled = false }
        return currentState
    }

    private fun applyCurrentSettings() {
        runCatching {
            val eq = equalizer
            if (eq != null) {
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val numBands = eq.numberOfBands.toInt().coerceAtMost(5)
                val active = currentState.bandNormalized.any { kotlin.math.abs(it) > 0.02f }
                eq.enabled = active
                for (i in 0 until numBands) {
                    val norm = currentState.bandNormalized.getOrElse(i) { 0f }.coerceIn(-1f, 1f)
                    val target = if (norm >= 0f) {
                        (norm * maxMb).roundToInt()
                    } else {
                        (-norm * minMb).roundToInt()
                    }.coerceIn(minMb, maxMb)
                    eq.setBandLevel(i.toShort(), target.toShort())
                }
            }
        }
        runCatching {
            val le = loudnessEnhancer
            if (le != null) {
                val gain = when {
                    currentState.loudnessBoostEnabled && currentState.preset.boostGainMb > 0 ->
                        currentState.preset.boostGainMb.coerceAtLeast(700)
                    currentState.loudnessBoostEnabled -> 1000
                    else -> 0
                }
                le.setTargetGain(gain)
                le.enabled = currentState.loudnessBoostEnabled && gain > 0
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }
}
