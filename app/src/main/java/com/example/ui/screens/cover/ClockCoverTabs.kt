package com.example.ui.screens.cover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.SavedClockAlarm
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics

enum class ClockMode(val label: String) {
    CLOCK("Clock"),
    ALARM("Alarm"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch")
}

data class StopwatchLap(val index: Int, val lapMillis: Long, val totalMillis: Long)

@Composable
fun ClockFaceTabContent(
    formattedTime: String,
    formattedSeconds: String,
    formattedAmPm: String,
    formattedDate: String,
    colonAlpha: Float,
    nextAlarmLabel: String,
    alarms: List<SavedClockAlarm>,
    onRegisterSecretTap: () -> Unit,
    onSwitchMode: (ClockMode) -> Unit,
    onToggleAlarm: (SavedClockAlarm, Boolean) -> Unit,
    onEditAlarm: (SavedClockAlarm) -> Unit
) {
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
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val secondsInt = formattedSeconds.toIntOrNull() ?: 0
            ClockPrecisionBezel(
                secondsValue = secondsInt,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 22.dp, horizontal = 12.dp)
                ) {
                    val mono = LocalMonoFontFamily.current
                    val parts = formattedTime.split(":")
                    val hours = parts.getOrNull(0) ?: "12"
                    val minutes = parts.getOrNull(1) ?: "00"

                    Text(
                        text = hours,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp
                        ).tabular(mono),
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp
                        ).tabular(mono),
                        color = VColor.AccentB.copy(alpha = colonAlpha)
                    )
                    Text(
                        text = minutes,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp
                        ).tabular(mono),
                        color = VColor.TextPrimary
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

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRegisterSecretTap() }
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
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ).tabular(mono),
                                    color = VColor.TextSecondary
                                )
                            }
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
                    .clickable { onSwitchMode(ClockMode.ALARM) }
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
                onToggleAlarm(alarm, checked)
            },
            onClick = { onEditAlarm(alarm) }
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = Dimens.Touch)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSwitchMode(ClockMode.TIMER) },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.cover_timer), fontSize = 13.sp, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = Dimens.Touch)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSwitchMode(ClockMode.STOPWATCH) },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.cover_stopwatch), fontSize = 13.sp, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ClockAlarmTabContent(
    nextAlarmLabel: String,
    alarms: List<SavedClockAlarm>,
    onNewAlarmClick: () -> Unit,
    onToggleAlarm: (SavedClockAlarm, Boolean) -> Unit,
    onEditAlarm: (SavedClockAlarm) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(stringResource(R.string.cover_alarms), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
            Text(nextAlarmLabel, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
        }
        Button(
            onClick = onNewAlarmClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = VColor.AccentSolid,
                contentColor = com.example.ui.theme.onAccentSolid()
            ),
            modifier = Modifier.heightIn(min = Dimens.Touch)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.cover_new_alarm))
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
                    onToggleAlarm(alarm, checked)
                },
                onClick = { onEditAlarm(alarm) }
            )
        }
    }
}

@Composable
fun AlarmCardRow(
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
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold
                        ).tabular(LocalMonoFontFamily.current),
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
