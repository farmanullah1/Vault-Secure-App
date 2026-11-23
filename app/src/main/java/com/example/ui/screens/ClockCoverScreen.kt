package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.prefs.SavedClockAlarm
import com.example.security.BiometricHelper
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ClockMode(val label: String) {
    CLOCK("Clock"),
    ALARM("Alarm"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch")
}

private data class StopwatchLap(val index: Int, val lapMillis: Long, val totalMillis: Long)

/**
 * Interactive Bedside Digital Clock, Alarm, Timer & Stopwatch Cover Screen.
 * Secret unlock triggers preserved:
 * 1. Long-press on the Clock icon / title header (`clock_secret_longpress_header`).
 * 2. Tapping the seconds indicator 4 times in under 2.5s (`clock_seconds_tappable`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockCoverScreen(
    viewModel: VaultViewModel,
    onNavigateToPin: () -> Unit
) {
    val context = LocalContext.current
    val miniAppStore = viewModel.miniAppStateStore

    var activeMode by remember { mutableStateOf(ClockMode.CLOCK) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var alarms by remember { mutableStateOf(miniAppStore.getClockAlarms()) }
    var editingAlarm by remember { mutableStateOf<SavedClockAlarm?>(null) }
    var showAddAlarmSheet by remember { mutableStateOf(false) }

    // Timer state
    var timerPresetSeconds by remember { mutableIntStateOf(miniAppStore.clockTimerPresetSeconds) }
    var timerRemainingSeconds by remember { mutableIntStateOf(timerPresetSeconds) }
    var isTimerRunning by remember { mutableStateOf(false) }

    // Stopwatch state
    var isStopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchElapsedMs by remember { mutableLongStateOf(0L) }
    var stopwatchLastTickMs by remember { mutableLongStateOf(0L) }
    var stopwatchLaps by remember { mutableStateOf<List<StopwatchLap>>(emptyList()) }

    LaunchedEffect(Unit) {
        when (viewModel.consumePendingCoverAction()) {
            "clock_timer" -> activeMode = ClockMode.TIMER
            "clock_stopwatch" -> activeMode = ClockMode.STOPWATCH
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(500L)
        }
    }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning && timerRemainingSeconds > 0) {
            delay(1000L)
            if (timerRemainingSeconds > 0) {
                timerRemainingSeconds--
                if (timerRemainingSeconds == 0) {
                    isTimerRunning = false
                    Haptics.confirmStrong()
                    viewModel.messenger.show("Timer finished")
                }
            }
        }
    }

    LaunchedEffect(isStopwatchRunning) {
        if (isStopwatchRunning) {
            stopwatchLastTickMs = System.currentTimeMillis()
        }
        while (isStopwatchRunning) {
            delay(40L)
            val now = System.currentTimeMillis()
            stopwatchElapsedMs += (now - stopwatchLastTickMs).coerceAtLeast(0L)
            stopwatchLastTickMs = now
        }
    }

    val timeFormat = remember { SimpleDateFormat("hh:mm", Locale.getDefault()) }
    val secondsFormat = remember { SimpleDateFormat("ss", Locale.getDefault()) }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }

    val formattedTime = timeFormat.format(Date(currentTimeMillis))
    val formattedSeconds = secondsFormat.format(Date(currentTimeMillis))
    val formattedAmPm = amPmFormat.format(Date(currentTimeMillis))
    val formattedDate = dateFormat.format(Date(currentTimeMillis))

    // Multi-tap trigger on seconds display
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    fun registerSecretTap() {
        val now = System.currentTimeMillis()
        if (now - lastTapTime > 2500L) {
            tapCount = 1
        } else {
            tapCount++
        }
        lastTapTime = now

        if (tapCount >= 4) {
            Haptics.confirmStrong()
            tapCount = 0
            onNavigateToPin()
        }
    }

    fun updateAlarms(updated: List<SavedClockAlarm>) {
        alarms = updated
        miniAppStore.saveClockAlarms(updated)
    }

    val nextAlarmLabel = remember(alarms, currentTimeMillis) {
        val enabled = alarms.filter { it.isEnabled }
        if (enabled.isEmpty()) {
            "No active alarms"
        } else {
            val cal = Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
            val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val minDiff = enabled.minOf { a ->
                val targetMin = a.hour24 * 60 + a.minute
                var diff = targetMin - nowMin
                if (diff <= 0) diff += 24 * 60
                diff
            }
            val hrs = minDiff / 60
            val mins = minDiff % 60
            if (hrs > 0) "Next alarm in ${hrs}h ${mins}m" else "Next alarm in ${mins}m"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "clock_colon")
    val colonAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "colon_alpha"
    )

    BackHandler {
        when {
            showAddAlarmSheet || editingAlarm != null -> {
                showAddAlarmSheet = false
                editingAlarm = null
            }
            activeMode != ClockMode.CLOCK -> activeMode = ClockMode.CLOCK
            else -> (context as? Activity)?.finish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("clock_cover_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    Haptics.confirmStrong()
                                    onNavigateToPin()
                                }
                            )
                        }
                        .padding(horizontal = 4.dp)
                        .testTag("clock_secret_longpress_header")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VColor.Surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Clock",
                            tint = VColor.AccentB,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Desk Clock",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (viewModel.securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                        IconButton(
                            onClick = {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricHelper.showBiometricPrompt(
                                        activity = activity,
                                        title = "Unlock Private Vault",
                                        subtitle = "Verify biometric identity to open vault",
                                        onSuccess = { viewModel.unlockVault() },
                                        onError = { onNavigateToPin() },
                                        onFallbackToPin = { onNavigateToPin() }
                                    )
                                } else {
                                    onNavigateToPin()
                                }
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("action_clock_biometric_shortcut")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Quick Biometric Unlock",
                                tint = VColor.TextSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            showAddAlarmSheet = true
                        },
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Alarm",
                            tint = VColor.AccentSolid
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode switcher strip
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ClockMode.entries) { mode ->
                    val selected = activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            activeMode = mode
                        },
                        label = {
                            Text(
                                mode.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeMode) {
                ClockMode.CLOCK -> {
                    // Main Digital Clock Display
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, VColor.Outline, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val mono = LocalMonoFontFamily.current
                                val parts = formattedTime.split(":")
                                val hours = parts.getOrNull(0) ?: "12"
                                val minutes = parts.getOrNull(1) ?: "00"

                                Text(
                                    text = hours,
                                    fontSize = 64.sp,
                                    fontWeight = FontWeight.Light,
                                    fontFamily = mono,
                                    color = VColor.TextPrimary,
                                    letterSpacing = (-2).sp
                                )

                                Text(
                                    text = ":",
                                    fontSize = 64.sp,
                                    fontWeight = FontWeight.Light,
                                    fontFamily = mono,
                                    color = VColor.AccentB.copy(alpha = colonAlpha),
                                    letterSpacing = (-2).sp
                                )

                                Text(
                                    text = minutes,
                                    fontSize = 64.sp,
                                    fontWeight = FontWeight.Light,
                                    fontFamily = mono,
                                    color = VColor.TextPrimary,
                                    letterSpacing = (-2).sp
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(
                                    horizontalAlignment = Alignment.Start,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                ) {
                                    Text(
                                        text = formattedAmPm,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VColor.AccentB
                                    )

                                    // Interactive Tappable Seconds (Secret Trigger 2)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { registerSecretTap() }
                                            .testTag("clock_seconds_tappable")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(VColor.Surface2)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = formattedSeconds,
                                                fontSize = 14.sp,
                                                fontFamily = mono,
                                                fontWeight = FontWeight.SemiBold,
                                                color = VColor.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = formattedDate,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = VColor.TextSecondary
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(VColor.Surface2)
                                    .clickable { activeMode = ClockMode.ALARM }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = null,
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = nextAlarmLabel,
                                    fontSize = 12.sp,
                                    color = VColor.TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Alarm summary section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCHEDULED ALARMS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextSecondary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${alarms.count { it.isEnabled }} Active",
                            fontSize = 12.sp,
                            color = VColor.AccentB,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    alarms.forEach { alarm ->
                        AlarmCardRow(
                            alarm = alarm,
                            onToggle = { checked ->
                                Haptics.tick()
                                updateAlarms(alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it })
                            },
                            onClick = { editingAlarm = alarm }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick utility chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeMode = ClockMode.TIMER },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Timer", fontSize = 13.sp, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeMode = ClockMode.STOPWATCH },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Alarm, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Stopwatch", fontSize = 13.sp, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                ClockMode.ALARM -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Alarms", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                            Text(nextAlarmLabel, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        }
                        Button(
                            onClick = { showAddAlarmSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Alarm", color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (alarms.isEmpty()) {
                        Text(
                            text = "No alarms set. Tap New Alarm to create one.",
                            color = VColor.TextSecondary,
                            modifier = Modifier.padding(vertical = 32.dp)
                        )
                    } else {
                        alarms.forEach { alarm ->
                            AlarmCardRow(
                                alarm = alarm,
                                onToggle = { checked ->
                                    Haptics.tick()
                                    updateAlarms(alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it })
                                },
                                onClick = { editingAlarm = alarm }
                            )
                        }
                    }
                }

                ClockMode.TIMER -> {
                    val mono = LocalMonoFontFamily.current
                    val progress = if (timerPresetSeconds > 0) {
                        timerRemainingSeconds.toFloat() / timerPresetSeconds.toFloat()
                    } else 0f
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
                                    onClick = {
                                        val next = (timerRemainingSeconds - 60).coerceAtLeast(10)
                                        timerRemainingSeconds = next
                                        if (!isTimerRunning) {
                                            timerPresetSeconds = next
                                            miniAppStore.clockTimerPresetSeconds = next
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                ) {
                                    Text("-1m", color = VColor.TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = (timerRemainingSeconds + 60).coerceAtMost(35999)
                                        timerRemainingSeconds = next
                                        if (!isTimerRunning) {
                                            timerPresetSeconds = next
                                            miniAppStore.clockTimerPresetSeconds = next
                                        }
                                    },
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
                                    onClick = {
                                        isTimerRunning = false
                                        timerRemainingSeconds = timerPresetSeconds
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Dimens.Touch)
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null, tint = VColor.TextSecondary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset", color = VColor.TextPrimary)
                                }
                                Button(
                                    onClick = {
                                        if (timerRemainingSeconds == 0) {
                                            timerRemainingSeconds = timerPresetSeconds
                                        }
                                        isTimerRunning = !isTimerRunning
                                    },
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
                                onClick = {
                                    isTimerRunning = false
                                    timerPresetSeconds = sec
                                    timerRemainingSeconds = sec
                                    miniAppStore.clockTimerPresetSeconds = sec
                                },
                                label = { Text(label) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            )
                        }
                    }
                }

                ClockMode.STOPWATCH -> {
                    val mono = LocalMonoFontFamily.current
                    val totalCs = (stopwatchElapsedMs / 10L)
                    val cs = (totalCs % 100L).toInt()
                    val totalSec = (stopwatchElapsedMs / 1000L)
                    val sec = (totalSec % 60L).toInt()
                    val min = (totalSec / 60L).toInt()
                    val formattedSw = String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)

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
                                    onClick = {
                                        if (isStopwatchRunning) {
                                            val prevTotal = stopwatchLaps.firstOrNull()?.totalMillis ?: 0L
                                            val lapTime = (stopwatchElapsedMs - prevTotal).coerceAtLeast(0L)
                                            stopwatchLaps = listOf(
                                                StopwatchLap(
                                                    index = stopwatchLaps.size + 1,
                                                    lapMillis = lapTime,
                                                    totalMillis = stopwatchElapsedMs
                                                )
                                            ) + stopwatchLaps
                                        } else {
                                            stopwatchElapsedMs = 0L
                                            stopwatchLaps = emptyList()
                                        }
                                    },
                                    enabled = isStopwatchRunning || stopwatchElapsedMs > 0L,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Dimens.Touch)
                                ) {
                                    Icon(
                                        if (isStopwatchRunning) Icons.Default.Flag else Icons.Default.Replay,
                                        contentDescription = null,
                                        tint = VColor.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isStopwatchRunning) "Lap" else "Reset", color = VColor.TextPrimary)
                                }

                                Button(
                                    onClick = { isStopwatchRunning = !isStopwatchRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Dimens.Touch)
                                ) {
                                    Icon(
                                        if (isStopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isStopwatchRunning) "Pause" else "Start", color = Color.White)
                                }
                            }
                        }
                    }

                    if (stopwatchLaps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(stopwatchLaps, key = { it.index }) { lap ->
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
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    val sheetAlarm = editingAlarm ?: if (showAddAlarmSheet) {
        SavedClockAlarm(
            id = (alarms.maxOfOrNull { it.id } ?: 0) + 1,
            hour24 = 7,
            minute = 0,
            label = "Alarm",
            days = "Every day",
            isEnabled = true
        )
    } else null

    if (sheetAlarm != null) {
        val isNew = editingAlarm == null
        var hour by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.hour24) }
        var minute by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.minute) }
        var label by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.label) }
        var days by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.days) }

        VaultModalBottomSheet(
            onDismissRequest = {
                editingAlarm = null
                showAddAlarmSheet = false
            }
        ) {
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
                            onClick = {
                                updateAlarms(alarms.filterNot { it.id == sheetAlarm.id })
                                editingAlarm = null
                            },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = VColor.Danger)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", color = VColor.Danger)
                        }
                    }
                    Button(
                        onClick = {
                            val saved = sheetAlarm.copy(
                                hour24 = hour,
                                minute = minute,
                                label = label.trim().ifBlank { "Alarm" },
                                days = days,
                                isEnabled = true
                            )
                            if (isNew) {
                                updateAlarms(alarms + saved)
                            } else {
                                updateAlarms(alarms.map { if (it.id == saved.id) saved else it })
                            }
                            editingAlarm = null
                            showAddAlarmSheet = false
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
}

@Composable
private fun AlarmCardRow(
    alarm: SavedClockAlarm,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = alarm.displayTime12,
                        fontSize = 28.sp,
                        fontFamily = LocalMonoFontFamily.current,
                        fontWeight = FontWeight.SemiBold,
                        color = if (alarm.isEnabled) VColor.TextPrimary else VColor.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = alarm.period,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled) VColor.AccentB else VColor.TextSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${alarm.label} • ${alarm.days}",
                    fontSize = 12.sp,
                    color = VColor.TextSecondary
                )
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
                colors = VaultThemeDefaults.switchColors()
            )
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
