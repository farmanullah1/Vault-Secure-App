package com.example.ui.screens.markup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
internal fun DrawMaskTabSection(
    drawMode: MarkupDrawMode,
    penColorArgb: Long,
    redactionStrength: Float,
    onSelectDrawMode: (MarkupDrawMode) -> Unit,
    onSelectPenColor: (Long) -> Unit,
    onRedactionStrengthChange: (Float) -> Unit
) {
    val chips = listOf(
        Triple(MarkupDrawMode.BOX_PIXEL_BLUR, "Pixel Blur", Icons.Default.BlurOn),
        Triple(MarkupDrawMode.BOX_BLACKOUT, "Blackout", Icons.Default.VisibilityOff),
        Triple(MarkupDrawMode.BOX_TAPE_YELLOW, "Tape Mask", Icons.Default.Edit),
        Triple(MarkupDrawMode.FREEHAND_PEN, "Freehand Pen", Icons.Default.Brush),
        Triple(MarkupDrawMode.FREEHAND_MOSAIC, "Mosaic Brush", Icons.Default.GridOn)
    )
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(chips, key = { it.first.name }) { (mode, label, icon) ->
            val selected = drawMode == mode
            val isTape = mode == MarkupDrawMode.BOX_TAPE_YELLOW
            FilterChip(
                selected = selected,
                onClick = { onSelectDrawMode(mode); Haptics.tick() },
                label = { Text(label) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = if (isTape) {
                    VaultThemeDefaults.filterChipColors(
                        containerColor = VColor.Surface2,
                        selectedContainerColor = Color(0xFFFFD54F),
                        selectedLabelColor = Color.Black,
                        selectedIconColor = Color.Black
                    )
                } else {
                    VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2)
                },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = VColor.Outline,
                    selectedBorderColor = if (isTape) Color(0xFFB45309) else VColor.AccentSolid
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("tool_${mode.name.lowercase()}")
            )
        }
    }

    if (drawMode == MarkupDrawMode.FREEHAND_PEN) {
        PenColorPickerRow(selectedColorArgb = penColorArgb, onSelectColor = onSelectPenColor)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (drawMode == MarkupDrawMode.FREEHAND_PEN) "BRUSH ${(redactionStrength * 100).toInt()}%"
            else "STRENGTH ${(redactionStrength * 100).toInt()}%",
            color = VColor.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Slider(
            value = redactionStrength,
            onValueChange = onRedactionStrengthChange,
            valueRange = 0.25f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = VColor.AccentSolid,
                activeTrackColor = VColor.AccentSolid
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("markup_strength_slider")
        )
    }
}
