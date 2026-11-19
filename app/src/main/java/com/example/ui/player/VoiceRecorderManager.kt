package com.example.ui.player

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Manages confidential in-app voice note recording directly to private storage.
 * Provides real-time amplitude polling (0.0..1.0) and second-precision duration tracking.
 */
class VoiceRecorderManager(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private var recorder: MediaRecorder? = null
    private var tempOutputFile: File? = null
    private var pollingJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0)
    val durationSeconds: StateFlow<Int> = _durationSeconds.asStateFlow()

    private val _amplitude = MutableStateFlow(0f) // 0.0f .. 1.0f
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    fun startRecording(): Boolean {
        try {
            stopRecording(discard = true)

            val cacheFile = File(context.cacheDir, "vault_voice_${System.currentTimeMillis()}.m4a")
            tempOutputFile = cacheFile

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(128000)
            mr.setOutputFile(cacheFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            _isRecording.value = true
            _isPaused.value = false
            _durationSeconds.value = 0
            _amplitude.value = 0f

            startAmplitudePolling()
            return true
        } catch (e: Exception) {
            cleanup()
            return false
        }
    }

    fun pauseRecording() {
        if (_isRecording.value && !_isPaused.value) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    recorder?.pause()
                    _isPaused.value = true
                }
            } catch (e: Exception) {}
        }
    }

    fun resumeRecording() {
        if (_isRecording.value && _isPaused.value) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    recorder?.resume()
                    _isPaused.value = false
                }
            } catch (e: Exception) {}
        }
    }

    fun stopRecording(discard: Boolean = false): File? {
        pollingJob?.cancel()
        pollingJob = null

        val outputFile = tempOutputFile
        try {
            if (_isRecording.value) {
                recorder?.stop()
            }
        } catch (e: Exception) {
            // Ignore stop errors if recording was empty
        } finally {
            cleanup()
        }

        if (discard) {
            outputFile?.delete()
            return null
        }
        return if (outputFile != null && outputFile.exists() && outputFile.length() > 0) outputFile else null
    }

    private fun startAmplitudePolling() {
        pollingJob?.cancel()
        pollingJob = scope.launch(Dispatchers.Default) {
            var elapsedMs = 0L
            while (isActive && _isRecording.value) {
                delay(100L)
                if (!_isPaused.value) {
                    elapsedMs += 100L
                    _durationSeconds.value = (elapsedMs / 1000L).toInt()

                    try {
                        val maxAmp = recorder?.maxAmplitude ?: 0
                        val normalized = (maxAmp.toFloat() / 32767f).coerceIn(0f, 1f)
                        _amplitude.value = normalized
                    } catch (e: Exception) {
                        _amplitude.value = 0f
                    }
                }
            }
        }
    }

    private fun cleanup() {
        try {
            recorder?.release()
        } catch (e: Exception) {}
        recorder = null
        _isRecording.value = false
        _isPaused.value = false
        _amplitude.value = 0f
    }
}
