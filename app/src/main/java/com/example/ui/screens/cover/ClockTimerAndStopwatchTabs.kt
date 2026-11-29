package com.example.ui.screens.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.data.prefs.SavedClockAlarm
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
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
            Text("COUNTDOWN TIMER", color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                text = formattedTimer,
                fontFamily = mono,
                fontSize = 56.sp,
                fontWeight = FontWeight.Light,
                color = if (timerRemainingSeconds == 0) VColor.Danger else VColor.TextPrimary
            )
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(
                        if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTimerRunning) "Pause" else "Start", color = Color.White)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text("QUICK PRESETS", color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    Spacer(modifier = Modifier.height(8.dp))

    val presets = listOf(60 to "1 min", 300 to "5 min", 600 to "10 min", 1500 to "25 min", 2700 to "45 min")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets) { (sec, label) ->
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
            Text("STOPWATCH", color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                text = formattedSw,
                fontFamily = mono,
                fontSize = 48.sp,
                fontWeight = FontWeight.Light,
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
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Icon(
                        if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start", color = Color.White)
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
                    Text("Clear", color = VColor.TextSecondary, fontSize = 12.sp)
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
                        Text(formatMillisLap(lap.lapMillis), fontFamily = mono, color = VColor.AccentSolid)
                        Text(formatMillisLap(lap.totalMillis), fontFamily = mono, color = VColor.TextPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorBottomSheet(
    sheetAlarm: SavedClockAlarm,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onDelete: (Int) -> Unit,
    onSave: (SavedClockAlarm) -> Unit
) {
    var hour by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.hour24) }
    var minute by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.minute) }
    var label by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.label) }
    var days by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.days) }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isNew) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Hour", fontSize = 12.sp, color = VColor.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { hour = (hour + 23) % 24 }, modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)) {
                            Text("−", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                        Text(
                            text = String.format(Locale.US, "%02d", hour),
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        TextButton(onClick = { hour = (hour + 1) % 24 }, modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)) {
                            Text("+", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Minute", fontSize = 12.sp, color = VColor.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { minute = (minute + 55) % 60 }, modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)) {
                            Text("−", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                        Text(
                            text = String.format(Locale.US, "%02d", minute),
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        TextButton(onClick = { minute = (minute + 5) % 60 }, modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)) {
                            Text("+", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val dayPresets = listOf("Every day", "Mon–Fri", "Sat, Sun", "Once")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayPresets) { preset ->
                    FilterChip(
                        selected = days == preset,
                        onClick = { days = preset },
                        label = { Text(preset) },
                        colors = VaultThemeDefaults.filterChipColors()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isNew) {
                    OutlinedButton(
                        onClick = { onDelete(sheetAlarm.id) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = VColor.Danger)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = VColor.Danger)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            sheetAlarm.copy(
                                hour24 = hour,
                                minute = minute,
                                label = label.trim().ifBlank { "Alarm" },
                                days = days,
                                isEnabled = true
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Text("Save Alarm", color = Color.White)
                }
            }
            HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(8.dp))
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
