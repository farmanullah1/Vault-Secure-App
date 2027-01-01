package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.findActivity
import com.example.core.findFragmentActivity
import com.example.data.prefs.SavedClockAlarm
import com.example.security.BiometricHelper
import com.example.ui.screens.cover.AlarmEditorBottomSheet
import com.example.ui.screens.cover.ClockAlarmTabContent
import com.example.ui.screens.cover.ClockFaceTabContent
import com.example.ui.screens.cover.ClockMode
import com.example.ui.screens.cover.ClockStopwatchTabContent
import com.example.ui.screens.cover.ClockTimerTabContent
import com.example.ui.screens.cover.StopwatchLap
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.ui.util.LocalReduceMotion
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Interactive Bedside Digital Clock, Alarm, Timer & Stopwatch Cover Screen.
 */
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

    var timerPresetSeconds by remember { mutableIntStateOf(miniAppStore.clockTimerPresetSeconds) }
    var timerRemainingSeconds by remember { mutableIntStateOf(timerPresetSeconds) }
    var isTimerRunning by remember { mutableStateOf(false) }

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
        if (isStopwatchRunning) stopwatchLastTickMs = System.currentTimeMillis()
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

    val customization = com.example.security.LocalVaultCustomization.current
    val requiredTaps = customization.clockUnlockTapCount.coerceIn(3, 6)
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    fun registerSecretTap() {
        val now = System.currentTimeMillis()
        tapCount = if (now - lastTapTime > 2500L) 1 else tapCount + 1
        lastTapTime = now
        if (tapCount >= requiredTaps) {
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
        if (enabled.isEmpty()) "No active alarms" else {
            val cal = Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
            val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val minDiff = enabled.minOf { a ->
                var diff = (a.hour24 * 60 + a.minute) - nowMin
                if (diff <= 0) diff += 24 * 60
                diff
            }
            val hrs = minDiff / 60
            val mins = minDiff % 60
            if (hrs > 0) "Next alarm in ${hrs}h ${mins}m" else "Next alarm in ${mins}m"
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val colonAlpha = if (reduceMotion) {
        1f
    } else {
        val animated by rememberInfiniteTransition(label = "clock_colon").animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 800), repeatMode = RepeatMode.Reverse),
            label = "colon_alpha"
        )
        animated
    }

    BackHandler {
        when {
            showAddAlarmSheet || editingAlarm != null -> { showAddAlarmSheet = false; editingAlarm = null }
            activeMode != ClockMode.CLOCK -> activeMode = ClockMode.CLOCK
            else -> context.findActivity()?.finish()
        }
    }

    val clockSkin = com.example.security.LocalVaultCustomization.current.wave2.disguise.clockCoverSkin
    val clockBg = when (clockSkin) {
        com.example.security.ClockCoverSkin.ANALOG -> VColor.Bg
        com.example.security.ClockCoverSkin.DIGITAL_OLED -> Color(0xFF000000)
        com.example.security.ClockCoverSkin.FLIP_DESK -> Color(0xFF14161B)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(clockBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("clock_cover_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(onLongPress = { Haptics.confirmStrong(); onNavigateToPin() })
                        }
                        .padding(horizontal = 4.dp)
                        .testTag("clock_secret_longpress_header")
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(VColor.Surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = "Clock", tint = VColor.AccentB, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        customization.coverTitleOverrides[com.example.security.DisguiseMode.CLOCK.name]?.ifBlank { null }
                            ?: "Desk Clock",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (viewModel.securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                        IconButton(
                            onClick = {
                                val activity = context.findFragmentActivity()
                                if (activity != null) {
                                    BiometricHelper.showBiometricPrompt(
                                        activity = activity,
                                        title = "Unlock Private Vault",
                                        subtitle = "Verify biometric identity to open vault",
                                        onSuccess = { viewModel.unlockVault() },
                                        onError = { onNavigateToPin() },
                                        onFallbackToPin = { onNavigateToPin() }
                                    )
                                } else onNavigateToPin()
                            },
                            modifier = Modifier.size(Dimens.Touch).testTag("action_clock_biometric_shortcut")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = "Quick Biometric Unlock", tint = VColor.TextSecondary.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                        }
                    }

                    IconButton(onClick = { showAddAlarmSheet = true }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Add, contentDescription = "Add Alarm", tint = VColor.AccentSolid)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ClockMode.entries, key = { it.name }) { mode ->
                    val selected = activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { Haptics.tick(); activeMode = mode },
                        label = { Text(mode.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeMode) {
                ClockMode.CLOCK -> ClockFaceTabContent(
                    formattedTime = formattedTime,
                    formattedSeconds = formattedSeconds,
                    formattedAmPm = formattedAmPm,
                    formattedDate = formattedDate,
                    colonAlpha = colonAlpha,
                    nextAlarmLabel = nextAlarmLabel,
                    alarms = alarms,
                    onRegisterSecretTap = ::registerSecretTap,
                    onSwitchMode = { activeMode = it },
                    onToggleAlarm = { alarm, checked -> updateAlarms(alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it }) },
                    onEditAlarm = { editingAlarm = it }
                )

                ClockMode.ALARM -> ClockAlarmTabContent(
                    nextAlarmLabel = nextAlarmLabel,
                    alarms = alarms,
                    onNewAlarmClick = { showAddAlarmSheet = true },
                    onToggleAlarm = { alarm, checked -> updateAlarms(alarms.map { if (it.id == alarm.id) it.copy(isEnabled = checked) else it }) },
                    onEditAlarm = { editingAlarm = it }
                )

                ClockMode.TIMER -> ClockTimerTabContent(
                    timerPresetSeconds = timerPresetSeconds,
                    timerRemainingSeconds = timerRemainingSeconds,
                    isTimerRunning = isTimerRunning,
                    onAdjustMinutes = { delta ->
                        val next = (timerRemainingSeconds + delta).coerceIn(10, 35999)
                        timerRemainingSeconds = next
                        if (!isTimerRunning) {
                            timerPresetSeconds = next
                            miniAppStore.clockTimerPresetSeconds = next
                        }
                    },
                    onReset = { isTimerRunning = false; timerRemainingSeconds = timerPresetSeconds },
                    onToggleRun = {
                        if (timerRemainingSeconds == 0) timerRemainingSeconds = timerPresetSeconds
                        isTimerRunning = !isTimerRunning
                    },
                    onSelectPreset = { sec ->
                        isTimerRunning = false
                        timerPresetSeconds = sec
                        timerRemainingSeconds = sec
                        miniAppStore.clockTimerPresetSeconds = sec
                    }
                )

                ClockMode.STOPWATCH -> ClockStopwatchTabContent(
                    elapsedMs = stopwatchElapsedMs,
                    isRunning = isStopwatchRunning,
                    laps = stopwatchLaps,
                    onLapOrReset = {
                        if (isStopwatchRunning) {
                            val prevTotal = stopwatchLaps.firstOrNull()?.totalMillis ?: 0L
                            val lapTime = (stopwatchElapsedMs - prevTotal).coerceAtLeast(0L)
                            stopwatchLaps = listOf(StopwatchLap(stopwatchLaps.size + 1, lapTime, stopwatchElapsedMs)) + stopwatchLaps
                        } else {
                            stopwatchElapsedMs = 0L
                            stopwatchLaps = emptyList()
                        }
                    },
                    onToggleRun = { isStopwatchRunning = !isStopwatchRunning },
                    onClearLaps = { stopwatchLaps = emptyList() }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    val sheetAlarm = editingAlarm ?: if (showAddAlarmSheet) {
        SavedClockAlarm(id = (alarms.maxOfOrNull { it.id } ?: 0) + 1, hour24 = 7, minute = 0, label = "Alarm", days = "Every day", isEnabled = true)
    } else null

    if (sheetAlarm != null) {
        val isNew = editingAlarm == null
        AlarmEditorBottomSheet(
            sheetAlarm = sheetAlarm,
            isNew = isNew,
            onDismiss = { editingAlarm = null; showAddAlarmSheet = false },
            onDelete = { id -> updateAlarms(alarms.filterNot { it.id == id }); editingAlarm = null },
            onSave = { saved ->
                updateAlarms(if (isNew) alarms + saved else alarms.map { if (it.id == saved.id) saved else it })
                editingAlarm = null
                showAddAlarmSheet = false
            }
        )
    }
}
