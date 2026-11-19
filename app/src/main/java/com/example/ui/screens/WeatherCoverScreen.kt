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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricHelper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

data class HourlyForecast(val time: String, val temp: String, val icon: ImageVector, val pop: String)

/**
 * Realistic Weather Forecast Cover / Disguise Screen.
 * Secret trigger: Long-press the temperature degree or tap the city title 4 times to unlock the PIN entry screen.
 */
@Composable
fun WeatherCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler {
        (context as? Activity)?.finish()
    }

    var secretTapCount by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "weather_pulse")
    val sunGlow by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_pulse"
    )

    val hourlyList = remember {
        listOf(
            HourlyForecast("Now", "24°", Icons.Default.WbSunny, "0%"),
            HourlyForecast("14:00", "25°", Icons.Default.WbSunny, "0%"),
            HourlyForecast("15:00", "26°", Icons.Default.Cloud, "10%"),
            HourlyForecast("16:00", "25°", Icons.Default.Cloud, "20%"),
            HourlyForecast("17:00", "23°", Icons.Default.WaterDrop, "40%"),
            HourlyForecast("18:00", "21°", Icons.Default.Cloud, "20%"),
            HourlyForecast("19:00", "20°", Icons.Default.WbSunny, "0%")
        )
    }

    val isDark = LocalVaultColors.current.isDark
    val sunColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val skyColors = if (isDark) {
        listOf(Color(0xFF0B192C), Color(0xFF0F172A), Color(0xFF000000))
    } else {
        listOf(Color(0xFFD6E8FA), Color(0xFFEAF3FC), Color(0xFFF4F7FB))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(skyColors))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("weather_cover_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with City and secret tap
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(Dimens.RadiusButton))
                        .clickable {
                            secretTapCount++
                            Haptics.tick()
                            if (secretTapCount >= 4) {
                                secretTapCount = 0
                                viewModel.navigateTo(Screen.PinEntry)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("weather_location_header")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = VColor.AccentB,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sunnyvale, CA",
                        color = VColor.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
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
                                        onError = { viewModel.navigateTo(Screen.PinEntry) },
                                        onFallbackToPin = { viewModel.navigateTo(Screen.PinEntry) }
                                    )
                                } else {
                                    viewModel.navigateTo(Screen.PinEntry)
                                }
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("action_weather_biometric_shortcut")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Quick Biometric Unlock",
                                tint = VColor.TextSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            isRefreshing = !isRefreshing
                            Haptics.tick()
                        },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("weather_refresh_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = VColor.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Main Weather Visual Icon
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer {
                        scaleX = sunGlow
                        scaleY = sunGlow
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    sunColor.copy(alpha = 0.4f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    tint = sunColor,
                    modifier = Modifier.size(72.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Secret Long-press trigger on Temperature
            Text(
                text = "24°",
                fontSize = 72.sp,
                fontFamily = LocalMonoFontFamily.current,
                fontWeight = FontWeight.Light,
                color = VColor.TextPrimary,
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                Haptics.tick()
                                viewModel.navigateTo(Screen.PinEntry)
                            }
                        )
                    }
                    .testTag("weather_temperature_display")
            )

            Text(
                text = "Mostly Clear",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = VColor.TextSecondary
            )

            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("H: 26°", color = VColor.TextTertiary, fontSize = 13.sp)
                Text("L: 15°", color = VColor.TextTertiary, fontSize = 13.sp)
                Text("Air Quality: 34 (Good)", color = VColor.Success, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Hourly Forecast Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VColor.Outline, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VColor.Surface2.copy(alpha = 0.75f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "HOURLY FORECAST",
                        color = VColor.TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(hourlyList) { forecast ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(forecast.time, color = VColor.TextSecondary, fontSize = 12.sp)
                                Icon(forecast.icon, contentDescription = null, tint = sunColor, modifier = Modifier.size(24.dp))
                                Text(forecast.temp, color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (forecast.pop != "0%") {
                                    Text(forecast.pop, color = VColor.AccentB, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                } else {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Weather Details Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeatherMetricCard(
                    title = "HUMIDITY",
                    value = "48%",
                    detail = "Dew point is 12°",
                    icon = Icons.Default.WaterDrop,
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricCard(
                    title = "WIND",
                    value = "12 km/h",
                    detail = "NW gusting to 18",
                    icon = Icons.Default.Air,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeatherMetricCard(
                    title = "UV INDEX",
                    value = "3 Moderate",
                    detail = "Low risk until 11am",
                    icon = Icons.Default.WbSunny,
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricCard(
                    title = "PRESSURE",
                    value = "1014 hPa",
                    detail = "Steady barometric",
                    icon = Icons.Default.Thermostat,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeatherMetricCard(
    title: String,
    value: String,
    detail: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(1.dp, VColor.Outline, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = VColor.TextTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Icon(icon, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                value,
                color = VColor.TextPrimary,
                fontSize = 18.sp,
                fontFamily = LocalMonoFontFamily.current,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(detail, color = VColor.TextSecondary, fontSize = 11.sp)
        }
    }
}
