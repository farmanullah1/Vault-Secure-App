package com.example.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.ResumeMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.formatDuration
import kotlinx.coroutines.delay

/**
 * Resume Chip per Code Pack F2 (4s auto-resolve in ASK mode, 3.5s informational in ALWAYS mode).
 */
@Composable
fun ResumeChip(
    positionMs: Long,
    mode: ResumeMode,
    onResume: () -> Unit,
    onStartOver: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(mode) {
        delay(if (mode == ResumeMode.ASK) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
        if (mode == ResumeMode.ASK) onResume()
        onDone()
    }

    GlassPanel(
        modifier = modifier.padding(horizontal = Dimens.EdgeMargin),
        radius = 20.dp
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (mode == ResumeMode.ASK) "Resume from ${formatDuration(positionMs)}?" else "Resumed at ${formatDuration(positionMs)}",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Start over",
                color = VColor.AccentB,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .pressable({
                        onStartOver()
                        onDone()
                    })
                    .padding(8.dp)
            )
        }
    }
}
