package com.example.core

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.SecondaryButton
import com.example.ui.theme.VColor

class CrashGuard(private val context: Context) {
    private val prefs = context.getSharedPreferences("crash_guard", Context.MODE_PRIVATE)
    private val crashSpool = PreUnlockCrashSpool(context)
    val window = 2 * 60_000L
    val limit = 3

    private class CrashSpoolHandler(
        val guard: CrashGuard,
        val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            runCatching {
                guard.record()
                guard.crashSpool.writeSpoolRecord(
                    threadName = t.name,
                    throwable = e,
                    isFatal = true
                )
                DiagLog.e("crash", "uncaught", e)
            }
            previous?.uncaughtException(t, e)
        }
    }

    fun install() {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is CrashSpoolHandler) return
        Thread.setDefaultUncaughtExceptionHandler(CrashSpoolHandler(this, current))
    }

    fun record(timestamp: Long = System.currentTimeMillis()) {
        val list = (prefs.getString("times", "") ?: "")
            .split(",")
            .mapNotNull { it.toLongOrNull() }
            .filter { timestamp - it < window } + timestamp
        prefs.edit().putString("times", list.joinToString(",")).commit()
    }

    /** Call once in Application.onCreate AFTER install(). */
    fun shouldEnterSafeMode(currentTime: Long = System.currentTimeMillis()): Boolean {
        val recent = (prefs.getString("times", "") ?: "")
            .split(",")
            .mapNotNull { it.toLongOrNull() }
            .count { currentTime - it < window }
        return recent >= limit
    }

    fun clear() {
        prefs.edit().remove("times").apply()
    }
}

object SafeMode {
    @Volatile var active = false
    val thumbnailsAllowed get() = !active
    val backgroundScanAllowed get() = !active
    val playerExtrasAllowed get() = !active
}

@Composable
fun SafeModeBanner(onDiagnostics: () -> Unit, onExit: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier.fillMaxWidth().padding(Dimens.EdgeMargin), radius = 16.dp) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, null, tint = VColor.Warning)
                Spacer(Modifier.width(8.dp))
                Text("Safe mode is on", color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text("The app restarted after errors. Some features are paused.", color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Diagnostics", onDiagnostics, Modifier.weight(1f))
                PrimaryButton("Exit safe mode", onExit, Modifier.weight(1f))
            }
        }
    }
}
