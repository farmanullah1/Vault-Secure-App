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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.prefs.MiniAppStateStore
import com.example.security.BiometricHelper
import com.example.ui.screens.cover.WeatherCityPickerSheet
import com.example.ui.screens.cover.WeatherHourlyForecastCard
import com.example.ui.screens.cover.WeatherMetricCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class HourlyForecast(val time: String, val temp: String, val icon: ImageVector, val pop: String)

/**
 * Interactive Weather Forecast Cover / Disguise Screen.
 * Secret triggers: Long-press the temperature degree OR tap the city header 4 times to unlock.
 */
@Composable
fun WeatherCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val miniAppStore = viewModel.miniAppStateStore

    var customCities by remember { mutableStateOf(miniAppStore.getCustomWeatherCities()) }
    val allCities = remember(customCities) { MiniAppStateStore.PRESET_CITIES + customCities }
    var selectedCityName by remember { mutableStateOf(miniAppStore.selectedWeatherCityName) }
    var useFahrenheit by remember { mutableStateOf(miniAppStore.weatherUseFahrenheit) }
    var showCitySheet by remember { mutableStateOf(false) }

    val activeCity = remember(allCities, selectedCityName) {
        allCities.find { it.name.equals(selectedCityName, ignoreCase = true) }
            ?: MiniAppStateStore.PRESET_CITIES.first()
    }

    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastRefreshMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var refreshDelta by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (viewModel.consumePendingCoverAction() == "weather_city") {
            showCitySheet = true
        }
    }

    BackHandler {
        if (showCitySheet) {
            showCitySheet = false
        } else {
            (context as? Activity)?.finish()
        }
    }

    fun formatTemp(tempC: Int): String {
        val value = if (useFahrenheit) ((tempC * 9.0 / 5.0) + 32.0).roundToInt() else tempC
        return "${value}°"
    }

    fun formatWind(kmh: Int): String {
        return if (useFahrenheit) "${(kmh * 0.621371).roundToInt()} mph" else "$kmh km/h"
    }

    val refreshTimeLabel = remember(lastRefreshMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastRefreshMillis))
    }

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

    val currentTempC = activeCity.baseTempC + refreshDelta
    val hourlyList = remember(activeCity, useFahrenheit, refreshDelta) {
        val offsets = listOf(0, 1, 2, 1, -1, -3, -4)
        val times = listOf("Now", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00")
        val icons = listOf(
            Icons.Default.WbSunny,
            Icons.Default.WbSunny,
            Icons.Default.Cloud,
            Icons.Default.Cloud,
            Icons.Default.WaterDrop,
            Icons.Default.Cloud,
            Icons.Default.WbSunny
        )
        val pops = listOf("0%", "0%", "10%", "20%", "35%", "15%", "0%")
        times.indices.map { i ->
            HourlyForecast(
                time = times[i],
                temp = formatTemp(currentTempC + offsets[i]),
                icon = icons[i],
                pop = pops[i]
            )
        }
    }

    val isDark = LocalVaultColors.current.isDark
    val sunColor = if (isDark) VColor.Warning else VColor.AccentSolid
    val skyColors = if (isDark) {
        listOf(VColor.Surface2, VColor.Surface1, VColor.Bg)
    } else {
        listOf(VColor.AccentContainer, VColor.Surface1, VColor.Bg)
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
            // Top Bar with City and secret tap + city switcher + unit toggle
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
                        .weight(1f, fill = false)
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
                        text = "${activeCity.name}, ${activeCity.region}",
                        color = VColor.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Unit toggle °C / °F
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VColor.Surface2.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                Haptics.tick()
                                useFahrenheit = !useFahrenheit
                                miniAppStore.weatherUseFahrenheit = useFahrenheit
                            }
                            .testTag("weather_unit_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (useFahrenheit) "°F" else "°C",
                                fontFamily = LocalMonoFontFamily.current,
                                fontWeight = FontWeight.Bold,
                                color = VColor.AccentSolid,
                                fontSize = 13.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            Haptics.tick()
                            showCitySheet = true
                        },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("weather_city_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch City",
                            tint = VColor.TextPrimary
                        )
                    }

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
                                tint = VColor.TextSecondary.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            lastRefreshMillis = System.currentTimeMillis()
                            refreshDelta = if (refreshDelta == 0) 1 else 0
                            Haptics.tick()
                            viewModel.messenger.show("Updated forecast at $refreshTimeLabel")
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

            Spacer(modifier = Modifier.height(22.dp))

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
                                    sunColor.copy(alpha = 0.35f),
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

            Spacer(modifier = Modifier.height(12.dp))

            // Secret Long-press trigger on Temperature
            Text(
                text = formatTemp(currentTempC),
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
                text = activeCity.condition,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = VColor.TextSecondary
            )

            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("H: ${formatTemp(activeCity.highC)}", color = VColor.TextTertiary, fontSize = 13.sp)
                Text("L: ${formatTemp(activeCity.lowC)}", color = VColor.TextTertiary, fontSize = 13.sp)
                Text(
                    "AQI: ${activeCity.aqi}",
                    color = if (activeCity.aqi < 50) VColor.Success else VColor.Warning,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Updated $refreshTimeLabel",
                color = VColor.TextTertiary,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Hourly Forecast Card
            WeatherHourlyForecastCard(
                hourlyList = hourlyList,
                sunColor = sunColor
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Weather Details Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeatherMetricCard(
                    title = "HUMIDITY",
                    value = "${activeCity.humidityPercent}%",
                    detail = "Dew point ${formatTemp(currentTempC - 9)}",
                    icon = Icons.Default.WaterDrop,
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricCard(
                    title = "WIND",
                    value = formatWind(activeCity.windKmh),
                    detail = "Gusts ${formatWind(activeCity.windKmh + 6)}",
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
                    value = activeCity.uvLabel,
                    detail = "Peak midday exposure",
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
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCitySheet) {
        WeatherCityPickerSheet(
            allCities = allCities,
            activeCity = activeCity,
            formatTemp = ::formatTemp,
            onAddCity = { created ->
                miniAppStore.addCustomWeatherCity(created)
                customCities = miniAppStore.getCustomWeatherCities()
                selectedCityName = created.name
                miniAppStore.selectedWeatherCityName = created.name
                showCitySheet = false
            },
            onSelectCity = { city ->
                selectedCityName = city.name
                miniAppStore.selectedWeatherCityName = city.name
                showCitySheet = false
            },
            onDismiss = { showCitySheet = false }
        )
    }
}
