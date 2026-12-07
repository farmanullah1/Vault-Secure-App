package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DARK_SCHEDULE_PRESETS
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatClockMinutes

@Composable
internal fun AppearanceStudioLivePreviewCard(
    darkSurfaceStyle: DarkSurfaceStyle,
    lightSurfaceStyle: LightSurfaceStyle,
    typographyStyle: TypographyStyle,
    textScalePreset: TextScalePreset
) {
    val colors = LocalVaultColors.current
    val mono = LocalMonoFontFamily.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VColor.Bg)
            .border(1.dp, VColor.Outline, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(VColor.Accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = contrastingOnColor(colors.accentA), modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            text = "Private Vault",
                            style = MaterialTheme.typography.titleMedium,
                            color = VColor.TextPrimary
                        )
                        val activeSurfaceLabel = if (colors.isDark) darkSurfaceStyle.label else lightSurfaceStyle.label
                        Text(
                            text = "$activeSurfaceLabel • ${typographyStyle.label} (${textScalePreset.label})",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(VColor.AccentSolid)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "24 ITEMS • 01:42",
                        fontFamily = mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = onAccentSolid()
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VColor.Surface2)
                    .border(1.dp, VColor.Outline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Live preview updates surface warmth, text scale, and accent highlights across every vault screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }
        }
    }
}

@Composable
internal fun AppearanceThemePolaritySection(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    darkSurfaceStyle: DarkSurfaceStyle,
    onSelectDarkSurfaceStyle: (DarkSurfaceStyle) -> Unit,
    lightSurfaceStyle: LightSurfaceStyle,
    onSelectLightSurfaceStyle: (LightSurfaceStyle) -> Unit,
    scheduleStartMinutes: Int,
    scheduleEndMinutes: Int,
    onSelectScheduleWindow: (Int, Int) -> Unit,
    onOpenScheduleDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Theme Polarity & Schedule",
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
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                        .border(
                            width = 1.dp,
                            color = if (selected) VColor.AccentSolid else VColor.Outline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .pressable(onClick = {
                            Haptics.tick()
                            onSelectThemeMode(mode)
                        })
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("theme_mode_${mode.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val onAccent = onAccentSolid()
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = if (selected) onAccent else VColor.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) onAccent else VColor.TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(visible = themeMode == ThemeMode.SCHEDULED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VColor.Surface2)
                    .border(1.dp, VColor.Outline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dark Mode Window",
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.TextPrimary
                    )
                    TextButton(onClick = onOpenScheduleDialog) {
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
                        val selected = scheduleStartMinutes == startMin && scheduleEndMinutes == endMin
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) VColor.AccentSolid else VColor.Surface1)
                                .border(
                                    1.dp,
                                    if (selected) VColor.AccentSolid else VColor.Outline,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    Haptics.tick()
                                    onSelectScheduleWindow(startMin, endMin)
                                }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.replace(" PM", "p").replace(" AM", "a"),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (selected) onAccentSolid() else VColor.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Low-Glare Comfort Finishes",
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DarkSurfaceStyle.entries.forEach { style ->
                val selected = darkSurfaceStyle == style
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) VColor.Surface3 else VColor.Surface2)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) VColor.AccentSolid else VColor.Outline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            Haptics.tick()
                            onSelectDarkSurfaceStyle(style)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("dark_surface_${style.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (style == DarkSurfaceStyle.AMOLED) Color.Black else Color(0xFF131A29))
                            .border(1.dp, VColor.OutlineStrong, CircleShape)
                    )
                    Text(
                        text = if (style == DarkSurfaceStyle.AMOLED) "AMOLED" else "Midnight Dusk",
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LightSurfaceStyle.entries.forEach { style ->
                val selected = lightSurfaceStyle == style
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) VColor.Surface3 else VColor.Surface2)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) VColor.AccentSolid else VColor.Outline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            Haptics.tick()
                            onSelectLightSurfaceStyle(style)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("light_surface_${style.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (style == LightSurfaceStyle.DAYLIGHT) Color(0xFFF4F7FB) else Color(0xFFFBF5E8))
                            .border(1.dp, VColor.OutlineStrong, CircleShape)
                    )
                    Text(
                        text = if (style == LightSurfaceStyle.DAYLIGHT) "Daylight" else "Warm Sepia",
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppearanceHighContrastAndDimSection(
    highContrastDaylight: Boolean,
    onToggleHighContrast: (Boolean) -> Unit,
    ambientTintEnabled: Boolean,
    onToggleAmbientTint: (Boolean) -> Unit,
    oledExtraDimPercent: Float,
    onOledExtraDimChange: (Float) -> Unit
) {
    SettingsSwitchRow(
        title = "High-Contrast Mode",
        subtitle = "Crisper borders and higher-contrast ink in both Dark & Daylight modes",
        checked = highContrastDaylight,
        onCheckedChange = onToggleHighContrast,
        icon = Icons.Default.Contrast,
        testTag = "high_contrast_daylight_switch"
    )
    SettingsSwitchRow(
        title = "Ambient Category Tints",
        subtitle = "Subtle top wash tinted by the active tab, album, or audio player",
        checked = ambientTintEnabled,
        onCheckedChange = onToggleAmbientTint,
        icon = Icons.Default.WaterDrop,
        testTag = "ambient_tint_switch"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VColor.Surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp)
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
            modifier = Modifier.testTag("studio_oled_extra_dim_slider")
        )
    }
}
