package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceTypographySection(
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
                text = stringResource(R.string.cust_font_pairing),
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TypographyStyle.entries.forEach { style ->
                val selected = typographyStyle == style
                Column(
                    modifier = Modifier
                        .widthIn(min = 104.dp)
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
                        .padding(horizontal = 12.dp, vertical = 10.dp)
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
            text = stringResource(R.string.cust_reading_text_size),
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
internal fun AppearancePaletteSection(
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
                text = stringResource(R.string.cust_accent_palette),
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
