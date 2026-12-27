package com.example.ui.screens.cover

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.tabular
import com.example.ui.util.LocalReduceMotion
import java.util.Locale

@Composable
fun ClockTimerTabContent(
    timerPresetSeconds: Int,
    timerRemainingSeconds: Int,
    isTimerRunning: Boolean,
    onAdjustMinutes: (Int) -> Unit,
    onReset: () -> Unit,
    onToggleRun: () -> Unit,
    onSelectPreset: (Int) -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val progress = if (timerPresetSeconds > 0) timerRemainingSeconds.toFloat() / timerPresetSeconds.toFloat() else 0f
    val hrs = timerRemainingSeconds / 3600
    val mins = (timerRemainingSeconds % 3600) / 60
    val secs = timerRemainingSeconds % 60
    val formattedTimer = if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, VColor.Outline, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.cover_countdown_timer), color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                text = formattedTimer,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light
                ).tabular(mono),
                color = if (timerRemainingSeconds == 0) VColor.Danger else VColor.TextPrimary
            )
            val reduceMotion = LocalReduceMotion.current
            val animatedProgress by animateFloatAsState(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = com.example.ui.theme.Motion.standard(reduceMotion),
                label = "timer_progress"
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = VColor.AccentSolid,
                trackColor = VColor.Surface3
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onAdjustMinutes(-60) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("-1m", color = VColor.TextPrimary)
                }
                OutlinedButton(
                    onClick = { onAdjustMinutes(60) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("+1m", color = VColor.TextPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, tint = VColor.TextSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset", color = VColor.TextPrimary)
                }
                Button(
                    onClick = onToggleRun,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(
                        if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTimerRunning) "Pause" else "Start")
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("QUICK PRESETS", color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    Spacer(modifier = Modifier.height(8.dp))

    val presets = listOf(60 to "1 min", 300 to "5 min", 600 to "10 min", 1500 to "25 min", 2700 to "45 min")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets, key = { it.first }) { (sec, label) ->
            FilterChip(
                selected = timerPresetSeconds == sec,
                onClick = { onSelectPreset(sec) },
                label = { Text(label) },
                colors = VaultThemeDefaults.filterChipColors(),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            )
        }
    }
}

@Composable
fun ClockStopwatchTabContent(
    elapsedMs: Long,
    isRunning: Boolean,
    laps: List<StopwatchLap>,
    onLapOrReset: () -> Unit,
    onToggleRun: () -> Unit,
    onClearLaps: () -> Unit = {}
) {
    val mono = LocalMonoFontFamily.current
    val clipboardManager = LocalClipboardManager.current
    var copiedLaps by remember { mutableStateOf(false) }
    LaunchedEffect(copiedLaps) {
        if (copiedLaps) {
            delay(1500)
            copiedLaps = false
        }
    }
    val formattedSw = formatMillisLap(elapsedMs)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, VColor.Outline, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.cover_stopwatch).uppercase(Locale.getDefault()), color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                text = formattedSw,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light
                ).tabular(mono),
                color = VColor.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLapOrReset,
                    enabled = isRunning || elapsedMs > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(
                        if (isRunning) Icons.Default.Flag else Icons.Default.Replay,
                        contentDescription = null,
                        tint = VColor.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Lap" else "Reset", color = VColor.TextPrimary)
                }

                Button(
                    onClick = onToggleRun,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(
                        if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
            }
        }
    }

    if (laps.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LAPS (${laps.size})",
                color = VColor.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val summary = laps.sortedBy { it.index }.joinToString("\n") { lap ->
                            "Lap ${lap.index}: +${formatMillisLap(lap.lapMillis)} (Total ${formatMillisLap(lap.totalMillis)})"
                        }
                        clipboardManager.setText(AnnotatedString(summary))
                        copiedLaps = true
                    },
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("stopwatch_copy_laps_button")
                ) {
                    Icon(
                        if (copiedLaps) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy laps",
                        tint = if (copiedLaps) VColor.Success else VColor.AccentSolid,
                        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (copiedLaps) "Copied" else "Copy",
                        color = if (copiedLaps) VColor.Success else VColor.AccentSolid,
                        fontSize = 12.sp
                    )
                }
                TextButton(
                    onClick = onClearLaps,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("stopwatch_clear_laps_button")
                ) {
                    Icon(
                        Icons.Default.ClearAll,
                        contentDescription = "Clear laps",
                        tint = VColor.TextSecondary,
                        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.cover_clear), color = VColor.TextSecondary, fontSize = 12.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(laps, key = { it.index }) { lap ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lap ${lap.index}", fontWeight = FontWeight.SemiBold, color = VColor.TextSecondary)
                        Text(formatMillisLap(lap.lapMillis), style = MaterialTheme.typography.bodyMedium.tabular(mono), color = VColor.AccentSolid)
                        Text(formatMillisLap(lap.totalMillis), style = MaterialTheme.typography.bodyMedium.tabular(mono), color = VColor.TextPrimary)
                    }
                }
            }
        }
    }
}

private fun formatMillisLap(ms: Long): String {
    val totalCs = ms / 10L
    val cs = (totalCs % 100L).toInt()
    val totalSec = ms / 1000L
    val sec = (totalSec % 60L).toInt()
    val min = (totalSec / 60L).toInt()
    return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
}
