package com.example.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.example.core.DiagLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Cross-app secure clipboard utility:
 * - Tags sensitive clips with EXTRA_IS_SENSITIVE (Android 13+ obfuscates preview).
 * - Schedules automatic timed wipe when timeoutSeconds > 0.
 * - Verifies clipboard content still matches before clearing so unrelated user clips are preserved.
 * - Supports immediate wipe on vault lock or PanicController trigger.
 */
object SensitiveClipboardManager {

    private const val EXTRA_IS_SENSITIVE_LEGACY = "android.content.extra.IS_SENSITIVE"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var clearJob: Job? = null
    private var lastSensitiveText: String? = null
    private var appContext: Context? = null

    private val _remainingClearSeconds = MutableStateFlow(0)
    val remainingClearSeconds: StateFlow<Int> = _remainingClearSeconds.asStateFlow()

    private val _totalClearSeconds = MutableStateFlow(30)
    val totalClearSeconds: StateFlow<Int> = _totalClearSeconds.asStateFlow()

    fun copySensitive(
        context: Context,
        label: String,
        secret: String,
        timeoutSeconds: Int = 30
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return

        val clip = ClipData.newPlainText(label, secret).apply {
            val extras = PersistableBundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                } else {
                    putBoolean(EXTRA_IS_SENSITIVE_LEGACY, true)
                }
            }
            description.extras = extras
        }

        runCatching {
            clipboard.setPrimaryClip(clip)
        }.onFailure {
            DiagLog.w("ClipboardGuard", "Failed setting primary clip: ${it.javaClass.simpleName}")
            return
        }

        lastSensitiveText = secret
        clearJob?.cancel()

        if (timeoutSeconds <= 0) {
            _remainingClearSeconds.value = 0
            return
        }

        _totalClearSeconds.value = timeoutSeconds
        _remainingClearSeconds.value = timeoutSeconds
        clearJob = scope.launch {
            var remaining = timeoutSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _remainingClearSeconds.value = remaining
            }
            clearIfMatches(ctx, secret)
        }
    }

    fun cycleTimerPreset(context: Context? = appContext): Int {
        val currentTotal = _totalClearSeconds.value
        val nextPreset = when (currentTotal) {
            30 -> 15
            15 -> 5
            else -> 30
        }
        setTimerSeconds(nextPreset, context)
        return nextPreset
    }

    fun setTimerSeconds(seconds: Int, context: Context? = appContext) {
        val secret = lastSensitiveText ?: return
        val ctx = (context ?: appContext)?.applicationContext ?: return
        val safeSec = seconds.coerceIn(1, 120)
        clearJob?.cancel()
        _totalClearSeconds.value = safeSec
        _remainingClearSeconds.value = safeSec
        clearJob = scope.launch {
            var remaining = safeSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _remainingClearSeconds.value = remaining
            }
            clearIfMatches(ctx, secret)
        }
    }

    fun clearNow(context: Context? = appContext) {
        clearJob?.cancel()
        clearJob = null
        _remainingClearSeconds.value = 0
        val expected = lastSensitiveText ?: return
        val ctx = context?.applicationContext ?: return
        clearIfMatches(ctx, expected)
    }

    private fun clearIfMatches(context: Context, expectedText: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        runCatching {
            val currentClip = clipboard.primaryClip
            val currentText = if (currentClip != null && currentClip.itemCount > 0) {
                currentClip.getItemAt(0)?.text?.toString()
            } else {
                null
            }
            if (currentText == null || currentText == expectedText) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        }.onFailure {
            DiagLog.w("ClipboardGuard", "Clipboard clear failed: ${it.javaClass.simpleName}")
        }
        lastSensitiveText = null
        _remainingClearSeconds.value = 0
    }
}
