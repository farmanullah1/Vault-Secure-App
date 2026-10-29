package com.example.ui.util

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReduceMotion(settingOverride: Boolean): Boolean {
    val ctx = LocalContext.current
    return remember(settingOverride) {
        settingOverride || runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

fun Modifier.a11yToggle(label: String, on: Boolean) = semantics {
    contentDescription = label
    stateDescription = if (on) "On" else "Off"
    role = Role.Switch
}

fun Modifier.a11ySeek(position: Long, duration: Long, onSeek: (Long) -> Unit) = semantics {
    progressBarRangeInfo = ProgressBarRangeInfo(position.toFloat(), 0f..duration.toFloat().coerceAtLeast(1f))
    setProgress { target ->
        onSeek(target.toLong())
        true
    }
    contentDescription = "Seek bar, ${formatDuration(position)} of ${formatDuration(duration)}"
}
