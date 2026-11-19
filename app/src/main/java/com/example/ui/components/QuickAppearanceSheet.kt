package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatClockMinutes

internal val DARK_SCHEDULE_PRESETS: List<Triple<String, Int, Int>> = listOf(
    Triple("7 PM – 7 AM", 19 * 60, 7 * 60),
    Triple("8 PM – 7 AM", 20 * 60, 7 * 60),
    Triple("9 PM – 6:30 AM", 21 * 60, 6 * 60 + 30),
    Triple("10 PM – 6 AM", 22 * 60, 6 * 60)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAppearanceSheet(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    darkSurfaceStyle: DarkSurfaceStyle,
    onSelectDarkSurfaceStyle: (DarkSurfaceStyle) -> Unit,
    lightSurfaceStyle: LightSurfaceStyle,
    onSelectLightSurfaceStyle: (LightSurfaceStyle) -> Unit,
    textScalePreset: TextScalePreset,
    onSelectTextScalePreset: (TextScalePreset) -> Unit,
    activePalette: VaultPalette,
    onSelectPalette: (VaultPalette) -> Unit,
    scheduleStartMinutes: Int,
    scheduleEndMinutes: Int,
    onSelectScheduleWindow: (Int, Int) -> Unit,
    ambientTintEnabled: Boolean,
    onToggleAmbientTint: (Boolean) -> Unit,
    oledExtraDimPercent: Float = 0f,
    onOledExtraDimChange: (Float) -> Unit = {},
    onOpenFullSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVaultColors.current
    var showCustomScheduleDialog by remember { mutableStateOf(false) }

    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("quick_appearance_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VColor.AccentSolid.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = "Quick Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        val activeSurfaceLabel = if (colors.isDark) darkSurfaceStyle.label else lightSurfaceStyle.label
                        Text(
                            text = "${themeMode.label} • $activeSurfaceLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                }
                TextButton(
                    onClick = {
                        Haptics.tick()
                        onDismiss()
                        onOpenFullSettings()
                    },
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("quick_appearance_all_settings")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = VColor.AccentSolid)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Studio", color = VColor.AccentSolid, style = MaterialTheme.typography.labelMedium)
                }
            }

            // 1. Polarity selector (System / Dark / Light / Scheduled)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        val modeIcon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                            ThemeMode.DARK -> Icons.Default.DarkMode
                            ThemeMode.LIGHT -> Icons.Default.LightMode
                            ThemeMode.SCHEDULED -> Icons.Default.Schedule
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) VColor.AccentSolid else VColor.Outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .pressable(onClick = {
                                    Haptics.tick()
                                    onSelectThemeMode(mode)
                                })
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("quick_theme_mode_${mode.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = if (selected) Color.White else VColor.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else VColor.TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Scheduled Window Picker (when Scheduled is selected)
            AnimatedVisibility(visible = themeMode == ThemeMode.SCHEDULED) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VColor.Surface2)
                        .border(1.dp, VColor.Outline, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bedtime Dark Schedule",
                            style = MaterialTheme.typography.labelMedium,
                            color = VColor.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { showCustomScheduleDialog = true },
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("quick_custom_schedule_button")
                        ) {
                            Text(
                                text = "${formatClockMinutes(scheduleStartMinutes)} – ${formatClockMinutes(scheduleEndMinutes)} • Edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.AccentSolid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DARK_SCHEDULE_PRESETS.forEach { (label, startMin, endMin) ->
                            val isSelected = scheduleStartMinutes == startMin && scheduleEndMinutes == endMin
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.Touch)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) VColor.AccentSolid else VColor.Surface1)
                                    .border(
                                        1.dp,
                                        if (isSelected) VColor.AccentSolid else VColor.Outline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        Haptics.tick()
                                        onSelectScheduleWindow(startMin, endMin)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label.replace(" PM", "p").replace(" AM", "a"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (isSelected) Color.White else VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Comfort Surfaces (Dark & Light finish)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Comfort Surfaces",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SurfaceTonePill(
                        title = "AMOLED",
                        dotColor = Color(0xFF000000),
                        selected = darkSurfaceStyle == DarkSurfaceStyle.AMOLED,
                        onClick = { Haptics.tick(); onSelectDarkSurfaceStyle(DarkSurfaceStyle.AMOLED) },
                        modifier = Modifier.weight(1f).testTag("quick_surface_amoled")
                    )
                    SurfaceTonePill(
                        title = "Midnight Dusk",
                        dotColor = Color(0xFF131A29),
                        selected = darkSurfaceStyle == DarkSurfaceStyle.MIDNIGHT_DUSK,
                        onClick = { Haptics.tick(); onSelectDarkSurfaceStyle(DarkSurfaceStyle.MIDNIGHT_DUSK) },
                        modifier = Modifier.weight(1f).testTag("quick_surface_dusk")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SurfaceTonePill(
                        title = "Daylight",
                        dotColor = Color(0xFFF4F7FB),
                        selected = lightSurfaceStyle == LightSurfaceStyle.DAYLIGHT,
                        onClick = { Haptics.tick(); onSelectLightSurfaceStyle(LightSurfaceStyle.DAYLIGHT) },
                        modifier = Modifier.weight(1f).testTag("quick_surface_daylight")
                    )
                    SurfaceTonePill(
                        title = "Warm Sepia",
                        dotColor = Color(0xFFFBF5E8),
                        selected = lightSurfaceStyle == LightSurfaceStyle.WARM_SEPIA,
                        onClick = { Haptics.tick(); onSelectLightSurfaceStyle(LightSurfaceStyle.WARM_SEPIA) },
                        modifier = Modifier.weight(1f).testTag("quick_surface_sepia")
                    )
                }
            }

            // 3. Reading Text Size
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.TextFields, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(17.dp))
                    Text(
                        text = "Reading Text Size",
                        style = MaterialTheme.typography.labelLarge,
                        color = VColor.TextPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextScalePreset.entries.forEach { preset ->
                        val selected = textScalePreset == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                                .border(
                                    1.dp,
                                    if (selected) VColor.AccentSolid else VColor.Outline,
                                    RoundedCornerShape(12.dp)
                                )
                                .pressable(onClick = {
                                    Haptics.tick()
                                    onSelectTextScalePreset(preset)
                                })
                                .padding(horizontal = 6.dp)
                                .testTag("quick_text_scale_${preset.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else VColor.TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 4. Accent Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VaultPalette.entries.forEach { palette ->
                        val isSelected = activePalette == palette
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) VColor.TextPrimary else VColor.Outline,
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(palette.adaptiveBrush(colors.isDark))
                                .clickable {
                                    Haptics.tick()
                                    onSelectPalette(palette)
                                }
                                .testTag("quick_palette_${palette.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = palette.displayName, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // 5. Ambient Tints Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.Surface2)
                    .clickable {
                        Haptics.tick()
                        onToggleAmbientTint(!ambientTintEnabled)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ambient Category Tints",
                            style = MaterialTheme.typography.labelLarge,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "Soft background wash tinted by active tab or audio artwork",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                }
                Switch(
                    checked = ambientTintEnabled,
                    onCheckedChange = {
                        Haptics.tick()
                        onToggleAmbientTint(it)
                    },
                    colors = VaultThemeDefaults.switchColors(),
                    modifier = Modifier.testTag("quick_ambient_tint_switch")
                )
            }

            // 6. OLED Extra-Dim Bedtime Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.Surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.BrightnessLow, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Text("OLED Extra-Dim", style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    }
                    Text(
                        if (oledExtraDimPercent <= 0.01f) "Off" else "${(oledExtraDimPercent * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.AccentB,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = oledExtraDimPercent,
                    onValueChange = onOledExtraDimChange,
                    valueRange = 0f..0.65f,
                    colors = SliderDefaults.colors(
                        thumbColor = VColor.AccentSolid,
                        activeTrackColor = VColor.AccentSolid
                    ),
                    modifier = Modifier.testTag("quick_oled_extra_dim_slider")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showCustomScheduleDialog) {
        CustomScheduleWindowDialog(
            initialStartMinutes = scheduleStartMinutes,
            initialEndMinutes = scheduleEndMinutes,
            onDismiss = { showCustomScheduleDialog = false },
            onConfirm = { s, e ->
                onSelectScheduleWindow(s, e)
                showCustomScheduleDialog = false
            }
        )
    }
}

@Composable
fun CustomScheduleWindowDialog(
    initialStartMinutes: Int,
    initialEndMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var startMin by remember { mutableIntStateOf(initialStartMinutes) }
    var endMin by remember { mutableIntStateOf(initialEndMinutes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Custom Dark Schedule", color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ScheduleTimeStepperRow(
                    label = "Turn Dark On",
                    minutes = startMin,
                    onDelta = { delta -> startMin = ((startMin + delta) % 1440 + 1440) % 1440 }
                )
                ScheduleTimeStepperRow(
                    label = "Turn Light Back On",
                    minutes = endMin,
                    onDelta = { delta -> endMin = ((endMin + delta) % 1440 + 1440) % 1440 }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startMin, endMin) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Apply", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
private fun ScheduleTimeStepperRow(
    label: String,
    minutes: Int,
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = VColor.TextSecondary)
            Text(formatClockMinutes(minutes), style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
                onClick = { onDelta(-30) },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("-30m", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = { onDelta(30) },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("+30m", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SurfaceTonePill(
    title: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) VColor.Surface3 else VColor.Surface2)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(dotColor)
                .border(1.dp, VColor.OutlineStrong, CircleShape)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = VColor.TextPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
        }
    }
}
