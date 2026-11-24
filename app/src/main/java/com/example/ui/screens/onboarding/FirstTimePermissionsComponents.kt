package com.example.ui.screens.onboarding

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics

@Composable
internal fun OnboardingAppearanceCard(
    themeMode: ThemeMode,
    darkSurfaceStyle: DarkSurfaceStyle,
    lightSurfaceStyle: LightSurfaceStyle,
    textScalePreset: TextScalePreset,
    coverThemePolicy: CoverThemePolicy,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDarkSurfaceStyle: (DarkSurfaceStyle) -> Unit,
    onSelectLightSurfaceStyle: (LightSurfaceStyle) -> Unit,
    onSelectTextScalePreset: (TextScalePreset) -> Unit,
    onSelectCoverThemePolicy: (CoverThemePolicy) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_appearance_card"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        text = "Appearance & Comfort",
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "Pick Light, Dark, Midnight Dusk, or Warm Sepia look",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            // Theme polarity chips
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
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                            .border(
                                1.dp,
                                if (selected) VColor.AccentSolid else VColor.Outline,
                                RoundedCornerShape(12.dp)
                            )
                            .pressable(onClick = {
                                Haptics.tick()
                                onSelectThemeMode(mode)
                            })
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = null,
                            tint = if (selected) Color.White else VColor.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Comfort finish quick row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val duskSelected = darkSurfaceStyle == DarkSurfaceStyle.MIDNIGHT_DUSK
                val sepiaSelected = lightSurfaceStyle == LightSurfaceStyle.WARM_SEPIA
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (duskSelected) VColor.Surface3 else VColor.Surface2)
                        .border(
                            1.dp,
                            if (duskSelected) VColor.AccentSolid else VColor.Outline,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            Haptics.tick()
                            onSelectThemeMode(ThemeMode.DARK)
                            onSelectDarkSurfaceStyle(
                                if (duskSelected) DarkSurfaceStyle.AMOLED else DarkSurfaceStyle.MIDNIGHT_DUSK
                            )
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (duskSelected) "Midnight Dusk ✓" else "AMOLED / Dusk",
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextPrimary,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sepiaSelected) VColor.Surface3 else VColor.Surface2)
                        .border(
                            1.dp,
                            if (sepiaSelected) VColor.AccentSolid else VColor.Outline,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            Haptics.tick()
                            onSelectThemeMode(ThemeMode.LIGHT)
                            onSelectLightSurfaceStyle(
                                if (sepiaSelected) LightSurfaceStyle.DAYLIGHT else LightSurfaceStyle.WARM_SEPIA
                            )
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (sepiaSelected) "Warm Sepia ✓" else "Daylight / Sepia",
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextPrimary,
                        maxLines = 1
                    )
                }
            }

            // Text size & cover policy strip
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                            .border(
                                1.dp,
                                if (selected) VColor.AccentSolid else VColor.Outline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                Haptics.tick()
                                onSelectTextScalePreset(preset)
                            }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else VColor.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Cover theme policy mini row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoverThemePolicy.entries.forEach { policy ->
                    val selected = coverThemePolicy == policy
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) VColor.Surface3 else VColor.Surface2)
                            .border(
                                1.dp,
                                if (selected) VColor.AccentSolid else VColor.Outline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                Haptics.tick()
                                onSelectCoverThemePolicy(policy)
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = policy.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) VColor.AccentSolid else VColor.TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    badge: String,
    isGranted: Boolean,
    description: String,
    actionButton: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGranted) VColor.AccentSolid.copy(alpha = 0.16f) else VColor.Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) VColor.AccentSolid else VColor.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isGranted) VColor.Success else VColor.TextTertiary
                    )
                }

                actionButton()
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
        }
    }
}
