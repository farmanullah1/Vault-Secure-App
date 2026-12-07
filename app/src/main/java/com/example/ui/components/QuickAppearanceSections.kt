package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.Dimens
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatClockMinutes

@Composable
internal fun QuickTextScaleAndPaletteSection(
    isDark: Boolean,
    textScalePreset: TextScalePreset,
    onSelectTextScalePreset: (TextScalePreset) -> Unit,
    activePalette: VaultPalette,
    onSelectPalette: (VaultPalette) -> Unit
) {
    // Reading Text Size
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
                        color = if (selected) onAccentSolid() else VColor.TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Accent Swatches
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
                val swatchCheckTint = contrastingOnColor(if (isDark) palette.secondaryAccent else palette.lightSolidAccent)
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
                        .background(palette.adaptiveBrush(isDark))
                        .clickable {
                            Haptics.tick()
                            onSelectPalette(palette)
                        }
                        .testTag("quick_palette_${palette.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = palette.displayName, tint = swatchCheckTint, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickOledExtraDimCard(
    oledExtraDimPercent: Float,
    onOledExtraDimChange: (Float) -> Unit
) {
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
            val onAccent = onAccentSolid()
            Button(
                onClick = { onConfirm(startMin, endMin) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccent
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Apply", color = onAccent, fontWeight = FontWeight.SemiBold)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
internal fun SurfaceTonePill(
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
