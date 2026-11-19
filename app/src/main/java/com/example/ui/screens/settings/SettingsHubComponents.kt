package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.security.DisguiseMode
import com.example.ui.components.CustomScheduleWindowDialog
import com.example.ui.components.DARK_SCHEDULE_PRESETS
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatClockMinutes

@Composable
fun SettingsCategoryHub(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    accentColor: Color = VColor.AccentSolid,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable {
                        Haptics.tick()
                        onToggleExpand()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = VColor.TextTertiary,
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable {
                Haptics.tick()
                onCheckedChange(!checked)
            }
            .padding(vertical = 2.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = VColor.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                Haptics.tick()
                onCheckedChange(it)
            },
            colors = VaultThemeDefaults.switchColors()
        )
    }
}

@Composable
fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    trailingText: String? = null,
    buttonLabel: String? = null,
    iconTint: Color = VColor.AccentSolid,
    valueColor: Color = VColor.AccentSolid,
    trailingTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                Haptics.tick()
                onClick()
            }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = VColor.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }
        }
        if (buttonLabel != null) {
            Button(
                onClick = {
                    Haptics.tick()
                    onClick()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Surface3,
                    contentColor = VColor.TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(buttonLabel, color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium)
            }
        } else if (trailingText != null) {
            Text(
                text = trailingText,
                color = valueColor,
                style = MaterialTheme.typography.labelLarge,
                modifier = if (trailingTag != null) Modifier.testTag(trailingTag) else Modifier
            )
        }
    }
}

@Composable
fun SettingsNavigationButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = VColor.AccentSolid
) {
    Button(
        onClick = {
            Haptics.tick()
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface2)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AppearanceStudioContent(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    highContrastDaylight: Boolean,
    onToggleHighContrast: (Boolean) -> Unit,
    coverPolicy: CoverThemePolicy,
    onSelectCoverPolicy: (CoverThemePolicy) -> Unit,
    typographyStyle: TypographyStyle,
    onSelectTypographyStyle: (TypographyStyle) -> Unit,
    activePalette: VaultPalette,
    onSelectPalette: (VaultPalette) -> Unit,
    darkSurfaceStyle: DarkSurfaceStyle = DarkSurfaceStyle.AMOLED,
    onSelectDarkSurfaceStyle: (DarkSurfaceStyle) -> Unit = {},
    lightSurfaceStyle: LightSurfaceStyle = LightSurfaceStyle.DAYLIGHT,
    onSelectLightSurfaceStyle: (LightSurfaceStyle) -> Unit = {},
    textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
    onSelectTextScalePreset: (TextScalePreset) -> Unit = {},
    scheduleStartMinutes: Int = 20 * 60,
    scheduleEndMinutes: Int = 7 * 60,
    onSelectScheduleWindow: (Int, Int) -> Unit = { _, _ -> },
    ambientTintEnabled: Boolean = true,
    onToggleAmbientTint: (Boolean) -> Unit = {},
    oledExtraDimPercent: Float = 0f,
    onOledExtraDimChange: (Float) -> Unit = {},
    perCoverPolicies: Map<DisguiseMode, CoverThemePolicy> = emptyMap(),
    onSetPerCoverPolicy: (DisguiseMode, CoverThemePolicy?) -> Unit = { _, _ -> },
    disguiseIconStyleId: String = "",
    onSelectDisguiseIconStyle: (DisguiseMode?) -> Unit = {},
    showThemePolarity: Boolean = true,
    showHighContrast: Boolean = true,
    showCoverPolicy: Boolean = true,
    showTypography: Boolean = true,
    showPalette: Boolean = true
) {
    val colors = LocalVaultColors.current
    val mono = LocalMonoFontFamily.current
    var showScheduleDialog by remember { mutableStateOf(false) }

    // Live Studio Preview Card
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
                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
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
                        color = Color.White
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

    if (showThemePolarity) {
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
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = null,
                            tint = if (selected) Color.White else VColor.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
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
                        TextButton(onClick = { showScheduleDialog = true }) {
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
                                    color = if (selected) Color.White else VColor.TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Comfort Surface Finishes (Dark: AMOLED vs Midnight Dusk, Light: Daylight vs Warm Sepia)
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

    if (showHighContrast) {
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

    if (showCoverPolicy) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Cover Disguise Polarity",
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CoverThemePolicy.entries.forEach { policy ->
                    val selected = coverPolicy == policy
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                onSelectCoverPolicy(policy)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("cover_policy_${policy.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = policy.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = VColor.TextPrimary
                            )
                            Text(
                                text = policy.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(VColor.AccentSolid),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // Per-Cover Theme Override
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Per-Cover Theme Overrides",
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
            Text(
                text = "Tap a disguise cover to cycle its independent Light/Dark override.",
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DisguiseMode.entries.forEach { mode ->
                    val overridePolicy = perCoverPolicies[mode]
                    val nextPolicy: CoverThemePolicy? = when (overridePolicy) {
                        null -> CoverThemePolicy.ALWAYS_DARK
                        CoverThemePolicy.ALWAYS_DARK -> CoverThemePolicy.ALWAYS_LIGHT
                        CoverThemePolicy.ALWAYS_LIGHT -> CoverThemePolicy.SYNC_VAULT
                        CoverThemePolicy.SYNC_VAULT -> CoverThemePolicy.MATCH_SYSTEM
                        CoverThemePolicy.MATCH_SYSTEM -> null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VColor.Surface2)
                            .clickable {
                                Haptics.tick()
                                onSetPerCoverPolicy(mode, nextPolicy)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("per_cover_policy_${mode.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelLarge,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = overridePolicy?.label ?: "Follow Default",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overridePolicy != null) VColor.AccentB else VColor.TextSecondary
                        )
                    }
                }
            }

            // Launcher App Icon Style
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Launcher App Icon Style",
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DisguiseMode.entries.forEach { mode ->
                    val active = if (disguiseIconStyleId.isBlank()) mode == DisguiseMode.SIM_SERVICE else disguiseIconStyleId == mode.name
                    val label = when (mode) {
                        DisguiseMode.SIM_SERVICE -> "SIM"
                        DisguiseMode.CALCULATOR -> "Calc"
                        DisguiseMode.NOTES -> "Notes"
                        DisguiseMode.WEATHER -> "Sky"
                        DisguiseMode.CLOCK -> "Clock"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) VColor.AccentSolid else VColor.Surface2)
                            .border(1.dp, if (active) VColor.AccentSolid else VColor.Outline, RoundedCornerShape(10.dp))
                            .clickable {
                                Haptics.tick()
                                onSelectDisguiseIconStyle(mode)
                            }
                            .testTag("icon_style_${mode.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else VColor.TextPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }

    if (showTypography) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.TextFields, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Font Pairing",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypographyStyle.entries.forEach { style ->
                    val selected = typographyStyle == style
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) VColor.Surface3 else VColor.Surface2)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VColor.AccentSolid else VColor.Outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pressable(onClick = {
                                Haptics.tick()
                                onSelectTypographyStyle(style)
                            })
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("font_style_${style.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) VColor.AccentSolid else VColor.TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = style.subtitle.substringBefore(" +"),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "Reading Text Size",
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextScalePreset.entries.forEach { preset ->
                    val selected = textScalePreset == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                            .border(
                                width = 1.dp,
                                color = if (selected) VColor.AccentSolid else VColor.Outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pressable(onClick = {
                                Haptics.tick()
                                onSelectTextScalePreset(preset)
                            })
                            .padding(horizontal = 6.dp)
                            .testTag("text_scale_${preset.id}"),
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
    }

    if (showPalette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_palette_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Accent Palette",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultPalette.entries.forEach { palette ->
                    val isSelected = activePalette == palette
                    val ringColor = if (colors.isDark) palette.secondaryAccent else palette.lightSolidAccent
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) VColor.Surface3 else VColor.Surface2)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ringColor else VColor.Outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                Haptics.tick()
                                onSelectPalette(palette)
                            }
                            .padding(vertical = 10.dp, horizontal = 2.dp)
                            .testTag("palette_chip_${palette.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(palette.adaptiveBrush(colors.isDark)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                        Text(
                            text = palette.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) VColor.TextPrimary else VColor.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        CustomScheduleWindowDialog(
            initialStartMinutes = scheduleStartMinutes,
            initialEndMinutes = scheduleEndMinutes,
            onDismiss = { showScheduleDialog = false },
            onConfirm = { s, e ->
                onSelectScheduleWindow(s, e)
                showScheduleDialog = false
            }
        )
    }
}
