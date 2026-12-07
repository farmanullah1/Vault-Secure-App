package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.DisguiseMode
import com.example.ui.components.CustomScheduleWindowDialog
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics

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
    var showScheduleDialog by remember { mutableStateOf(false) }

    AppearanceStudioLivePreviewCard(
        darkSurfaceStyle = darkSurfaceStyle,
        lightSurfaceStyle = lightSurfaceStyle,
        typographyStyle = typographyStyle,
        textScalePreset = textScalePreset
    )

    if (showThemePolarity) {
        AppearanceThemePolaritySection(
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            darkSurfaceStyle = darkSurfaceStyle,
            onSelectDarkSurfaceStyle = onSelectDarkSurfaceStyle,
            lightSurfaceStyle = lightSurfaceStyle,
            onSelectLightSurfaceStyle = onSelectLightSurfaceStyle,
            scheduleStartMinutes = scheduleStartMinutes,
            scheduleEndMinutes = scheduleEndMinutes,
            onSelectScheduleWindow = onSelectScheduleWindow,
            onOpenScheduleDialog = { showScheduleDialog = true }
        )
    }

    if (showHighContrast) {
        AppearanceHighContrastAndDimSection(
            highContrastDaylight = highContrastDaylight,
            onToggleHighContrast = onToggleHighContrast,
            ambientTintEnabled = ambientTintEnabled,
            onToggleAmbientTint = onToggleAmbientTint,
            oledExtraDimPercent = oledExtraDimPercent,
            onOledExtraDimChange = onOledExtraDimChange
        )
    }

    if (showCoverPolicy) {
        AppearanceCoverPolicySection(
            coverPolicy = coverPolicy,
            onSelectCoverPolicy = onSelectCoverPolicy,
            perCoverPolicies = perCoverPolicies,
            onSetPerCoverPolicy = onSetPerCoverPolicy,
            disguiseIconStyleId = disguiseIconStyleId,
            onSelectDisguiseIconStyle = onSelectDisguiseIconStyle
        )
    }

    if (showTypography) {
        AppearanceTypographySection(
            typographyStyle = typographyStyle,
            onSelectTypographyStyle = onSelectTypographyStyle,
            textScalePreset = textScalePreset,
            onSelectTextScalePreset = onSelectTextScalePreset
        )
    }

    if (showPalette) {
        AppearancePaletteSection(
            activePalette = activePalette,
            onSelectPalette = onSelectPalette
        )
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

@Composable
private fun AppearanceCoverPolicySection(
    coverPolicy: CoverThemePolicy,
    onSelectCoverPolicy: (CoverThemePolicy) -> Unit,
    perCoverPolicies: Map<DisguiseMode, CoverThemePolicy>,
    onSetPerCoverPolicy: (DisguiseMode, CoverThemePolicy?) -> Unit,
    disguiseIconStyleId: String,
    onSelectDisguiseIconStyle: (DisguiseMode?) -> Unit
) {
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
                            Icon(Icons.Default.Check, contentDescription = null, tint = onAccentSolid(), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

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
                        color = if (active) onAccentSolid() else VColor.TextPrimary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceTypographySection(
    typographyStyle: TypographyStyle,
    onSelectTypographyStyle: (TypographyStyle) -> Unit,
    textScalePreset: TextScalePreset,
    onSelectTextScalePreset: (TextScalePreset) -> Unit
) {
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
                        color = if (selected) onAccentSolid() else VColor.TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearancePaletteSection(
    activePalette: VaultPalette,
    onSelectPalette: (VaultPalette) -> Unit
) {
    val colors = LocalVaultColors.current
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
                            Icon(Icons.Default.Check, contentDescription = null, tint = contrastingOnColor(ringColor), modifier = Modifier.size(15.dp))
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
