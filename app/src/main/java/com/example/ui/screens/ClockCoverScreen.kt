package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricHelper
import com.example.ui.theme.CoverBackground
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AlarmItem(
    val id: Int,
    val time: String,
    val period: String,
    val label: String,
    val days: String,
    var isEnabled: Boolean
)

/**
 * Realistic Bedside Digital Clock & Alarm Cover / Disguise Screen.
 * Secret unlock triggers:
 * 1. Long-press on the Clock icon / Alarm badge header for 2.0s.
 * 2. Tapping the seconds indicator 4 times in under 2.5s.
 */
@Composable
fun ClockCoverScreen(
    viewModel: VaultViewModel,
    onNavigateToPin: () -> Unit
) {
    val context = LocalContext.current

    // Live clock states
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(500L)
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

    // Default mock alarms for realism
    var alarms by remember {
        mutableStateOf(
            listOf(
                AlarmItem(1, "06:30", "AM", "Morning Routine", "Mon, Tue, Wed, Thu, Fri", true),
                AlarmItem(2, "08:15", "AM", "Weekend Workout", "Sat, Sun", false),
                AlarmItem(3, "10:45", "PM", "Nightly Wind Down", "Every day", true)
            )
        )
    }

    // Gentle blinking colon animation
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
        (context as? Activity)?.finish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CoverBackground)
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
                            .background(VColor.Surface3),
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
                        onClick = {},
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Settings",
                            tint = VColor.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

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
                        .padding(vertical = 32.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Time and AM/PM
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
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = mono,
                            color = VColor.TextPrimary,
                            letterSpacing = (-2).sp
                        )

                        Text(
                            text = ":",
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = mono,
                            color = VColor.AccentB.copy(alpha = colonAlpha),
                            letterSpacing = (-2).sp
                        )

                        Text(
                            text = minutes,
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = mono,
                            color = VColor.TextPrimary,
                            letterSpacing = (-2).sp
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = formattedAmPm,
                                fontSize = 16.sp,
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
                                        .background(VColor.Surface3)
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = formattedDate,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = VColor.TextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(VColor.Surface2)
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
                            text = "Next alarm in 7 hours 45 mins",
                            fontSize = 12.sp,
                            color = VColor.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Alarm section header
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

            Spacer(modifier = Modifier.height(12.dp))

            // Alarm Items
            alarms.forEach { alarm ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = alarm.time,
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
                            onCheckedChange = { checked ->
                                Haptics.tick()
                                alarms = alarms.map {
                                    if (it.id == alarm.id) it.copy(isEnabled = checked) else it
                                }
                            },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                        .clickable {},
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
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
                        .clickable {},
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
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

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
