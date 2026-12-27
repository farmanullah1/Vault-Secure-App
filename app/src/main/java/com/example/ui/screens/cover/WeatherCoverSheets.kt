package com.example.ui.screens.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.SavedWeatherCity
import com.example.ui.screens.HourlyForecast
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

internal fun weatherConditionIcon(condition: String): ImageVector {
    val c = condition.lowercase(Locale.ROOT)
    return when {
        "rain" in c || "shower" in c || "storm" in c || "drizzle" in c -> Icons.Default.WaterDrop
        "cloud" in c || "overcast" in c || "breez" in c -> Icons.Default.Cloud
        else -> Icons.Default.WbSunny
    }
}

internal fun buildHourlyForecast(
    activeCity: SavedWeatherCity,
    currentTempC: Int,
    formatTemp: (Int) -> String
): List<HourlyForecast> {
    val offsets = listOf(0, 1, 2, 1, -1, -3, -4)
    val baseHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val c = activeCity.condition.lowercase(Locale.ROOT)
    val icons: List<ImageVector>
    val pops: List<String>
    when {
        "rain" in c || "shower" in c || "storm" in c -> {
            icons = listOf(
                Icons.Default.WaterDrop,
                Icons.Default.WaterDrop,
                Icons.Default.Cloud,
                Icons.Default.WaterDrop,
                Icons.Default.Cloud,
                Icons.Default.Cloud,
                Icons.Default.WbSunny
            )
            pops = listOf("70%", "65%", "45%", "55%", "30%", "20%", "10%")
        }
        "cloud" in c || "breez" in c -> {
            icons = listOf(
                Icons.Default.Cloud,
                Icons.Default.Cloud,
                Icons.Default.WbSunny,
                Icons.Default.Cloud,
                Icons.Default.WaterDrop,
                Icons.Default.Cloud,
                Icons.Default.WbSunny
            )
            pops = listOf("15%", "20%", "10%", "20%", "30%", "15%", "0%")
        }
        else -> {
            icons = listOf(
                Icons.Default.WbSunny,
                Icons.Default.WbSunny,
                Icons.Default.WbSunny,
                Icons.Default.Cloud,
                Icons.Default.Cloud,
                Icons.Default.WbSunny,
                Icons.Default.WbSunny
            )
            pops = listOf("0%", "0%", "5%", "10%", "10%", "0%", "0%")
        }
    }
    return offsets.indices.map { i ->
        val label = if (i == 0) "Now" else String.format(Locale.US, "%02d:00", (baseHour + i) % 24)
        HourlyForecast(
            time = label,
            temp = formatTemp(currentTempC + offsets[i]),
            icon = icons[i],
            pop = pops[i]
        )
    }
}

@Composable
internal fun WeatherHourlyForecastCard(
    hourlyList: List<HourlyForecast>,
    sunColor: Color
) {
    val parsedTemps = remember(hourlyList) {
        hourlyList.map { it.temp.replace("°", "").trim().toIntOrNull() ?: 0 }
    }
    com.example.ui.theme.GlassPanel(
        radius = 18.dp,
        glowTint = sunColor.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                "HOURLY FORECAST",
                color = VColor.TextTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            WeatherHourlySparkline(
                temps = parsedTemps,
                accentColor = sunColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(hourlyList, key = { "${it.time}_${it.temp}" }) { forecast ->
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeatherCityPickerSheet(
    allCities: List<SavedWeatherCity>,
    activeCity: SavedWeatherCity,
    formatTemp: (Int) -> String,
    onAddCity: (SavedWeatherCity) -> Unit,
    onSelectCity: (SavedWeatherCity) -> Unit,
    onDismiss: () -> Unit
) {
    var customCityInput by remember { mutableStateOf("") }
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Saved Locations",
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customCityInput,
                    onValueChange = { customCityInput = it },
                    placeholder = { Text("Add city name...") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val name = customCityInput.trim()
                        if (name.isNotEmpty()) {
                            val hash = abs(name.hashCode())
                            val tempC = 14 + (hash % 20)
                            val created = SavedWeatherCity(
                                name = name,
                                region = "Saved",
                                baseTempC = tempC,
                                condition = listOf("Clear Sky", "Light Clouds", "Breezy", "Sunny")[hash % 4],
                                highC = tempC + 3,
                                lowC = tempC - 7,
                                humidityPercent = 40 + (hash % 35),
                                windKmh = 8 + (hash % 18),
                                aqi = 20 + (hash % 40),
                                uvLabel = "Moderate (${2 + (hash % 5)})"
                            )
                            customCityInput = ""
                            onAddCity(created)
                        }
                    },
                    enabled = customCityInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Icon(Icons.Default.AddLocationAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add", maxLines = 1)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(allCities, key = { "${it.name}_${it.region}" }) { city ->
                    val isSelected = city.name.equals(activeCity.name, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) VColor.AccentContainer else VColor.Surface2,
                        border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCity(city) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${city.name}, ${city.region}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = city.condition,
                                    fontSize = 12.sp,
                                    color = VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = formatTemp(city.baseTempC),
                                    fontFamily = LocalMonoFontFamily.current,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VColor.TextPrimary
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = VColor.AccentSolid)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeatherMetricCard(
    title: String,
    value: String,
    detail: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    com.example.ui.theme.GlassPanel(
        radius = 16.dp,
        modifier = modifier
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
