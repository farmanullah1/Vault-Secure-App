package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatShapes
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.CornerProfile
import com.example.security.DensityProfile
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.util.Haptics
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun AppearanceCustomizationSection(
    onMessage: (String) -> Unit
) {
    val state by VaultCustomizationStore.state.collectAsState()
    val isDark = LocalVaultColors.current.isDark
    val (previewPrimary, previewSecondary) = VaultCustomizationRules.customAccentColors(
        hueDegrees = state.customAccentHueDegrees,
        isDark = isDark,
        saturation = state.extras.accentSaturation
    )
    val onPreview = contrastingOnColor(previewPrimary)
    val hexLabel = String.format(Locale.US, "#%06X", 0xFFFFFF and previewPrimary.toArgb())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appearance_customization_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        // Custom Accent Hue
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.cust_custom_hue_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = if (state.customAccentHueEnabled) {
                            stringResource(R.string.cust_custom_hue_on_fmt, state.customAccentHueDegrees.roundToInt())
                        } else {
                            stringResource(R.string.cust_custom_hue_off)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
            }
            Switch(
                checked = state.customAccentHueEnabled,
                onCheckedChange = { enabled ->
                    Haptics.tick()
                    VaultCustomizationStore.update { it.copy(customAccentHueEnabled = enabled) }
                },
                modifier = Modifier.testTag("custom_accent_hue_switch")
            )
        }

        if (state.customAccentHueEnabled) {
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(previewPrimary, previewSecondary)))
                                    .border(1.dp, VColor.OutlineStrong, CircleShape)
                            ) {
                                Text(
                                    text = "Aa",
                                    color = onPreview,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = "Hue ${state.customAccentHueDegrees.roundToInt()}°",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary
                                )
                                Text(
                                    text = hexLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextSecondary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = previewPrimary
                        ) {
                            Text(
                                text = "Preview",
                                color = onPreview,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val rainbow = rememberRainbowBrush()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(rainbow)
                            .padding(horizontal = 2.dp)
                    ) {
                        Slider(
                            value = state.customAccentHueDegrees,
                            onValueChange = { deg ->
                                VaultCustomizationStore.update { it.copy(customAccentHueDegrees = deg) }
                            },
                            valueRange = 0f..360f,
                            colors = SliderDefaults.colors(
                                thumbColor = previewPrimary,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_accent_hue_slider")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.cust_accent_saturation),
                            style = MaterialTheme.typography.labelMedium,
                            color = VColor.TextSecondary
                        )
                        Text(
                            text = "${(state.extras.accentSaturation * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                    }
                    Slider(
                        value = state.extras.accentSaturation,
                        onValueChange = { sat ->
                            VaultCustomizationStore.updateExtras { it.copy(accentSaturation = sat) }
                        },
                        valueRange = 0.35f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = previewPrimary,
                            activeTrackColor = previewPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_accent_saturation_slider")
                    )
                }
            }
        }

        // Corner Profile
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.FormatShapes, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.cust_corner_radius_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CornerProfile.entries.forEach { profile ->
                    val selected = state.cornerProfile == profile
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update { it.copy(cornerProfile = profile) }
                        },
                        label = { Text(profile.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = RoundedCornerShape(profile.chipRadius),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VColor.AccentContainer,
                            selectedLabelColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("corner_profile_${profile.name.lowercase()}")
                    )
                }
            }
        }

        // Density Profile
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ViewCompact, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.cust_density_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DensityProfile.entries.forEach { density ->
                    val selected = state.densityProfile == density
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update { it.copy(densityProfile = density) }
                        },
                        label = { Text(density.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VColor.AccentContainer,
                            selectedLabelColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("density_profile_${density.name.lowercase()}")
                    )
                }
            }
        }

        val resetDoneMsg = stringResource(R.string.cust_reset_done)
        OutlinedButton(
            onClick = {
                Haptics.tick()
                VaultCustomizationStore.resetAll()
                onMessage(resetDoneMsg)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.Touch)
                .testTag("reset_all_customizations_button")
        ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.cust_reset_all_btn), color = VColor.TextPrimary)
        }
    }
}

private fun rememberRainbowBrush(): Brush = Brush.horizontalGradient(
    colors = listOf(
        Color.hsl(0f, 0.85f, 0.55f),
        Color.hsl(60f, 0.85f, 0.50f),
        Color.hsl(120f, 0.78f, 0.45f),
        Color.hsl(180f, 0.80f, 0.48f),
        Color.hsl(240f, 0.82f, 0.60f),
        Color.hsl(300f, 0.80f, 0.56f),
        Color.hsl(360f, 0.85f, 0.55f)
    )
)
