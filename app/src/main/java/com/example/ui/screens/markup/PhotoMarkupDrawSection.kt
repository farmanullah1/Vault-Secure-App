package com.example.ui.screens.markup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

private data class QuickMaskPreset(
    val tag: String,
    val labelRes: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

@Composable
internal fun DrawMaskTabSection(
    drawMode: MarkupDrawMode,
    penColorArgb: Long,
    redactionStrength: Float,
    onSelectDrawMode: (MarkupDrawMode) -> Unit,
    onSelectPenColor: (Long) -> Unit,
    onRedactionStrengthChange: (Float) -> Unit,
    onAddQuickRedaction: ((Float, Float, Float, Float) -> Unit)? = null
) {
    val chips = listOf(
        Triple(MarkupDrawMode.BOX_PIXEL_BLUR, stringResource(R.string.w3_markup_mode_pixel), Icons.Default.BlurOn),
        Triple(MarkupDrawMode.BOX_BLACKOUT, stringResource(R.string.w3_markup_mode_blackout), Icons.Default.VisibilityOff),
        Triple(MarkupDrawMode.BOX_TAPE_YELLOW, stringResource(R.string.w3_markup_mode_tape), Icons.Default.Edit),
        Triple(MarkupDrawMode.FREEHAND_PEN, stringResource(R.string.w3_markup_mode_pen), Icons.Default.Brush),
        Triple(MarkupDrawMode.FREEHAND_MOSAIC, stringResource(R.string.w3_markup_mode_mosaic), Icons.Default.GridOn)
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

    if (onAddQuickRedaction != null) {
        val quickMasks = listOf(
            QuickMaskPreset("header", R.string.w3_markup_quick_header, 0.02f, 0.02f, 0.98f, 0.16f),
            QuickMaskPreset("footer", R.string.w3_markup_quick_footer, 0.02f, 0.84f, 0.98f, 0.98f),
            QuickMaskPreset("id", R.string.w3_markup_quick_id, 0.15f, 0.44f, 0.85f, 0.56f),
            QuickMaskPreset("face", R.string.w3_markup_quick_face, 0.30f, 0.20f, 0.70f, 0.56f)
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "quick_label") {
                Text(
                    text = stringResource(R.string.w3_markup_quick_label),
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(quickMasks, key = { it.tag }) { mask ->
                val icon = when (mask.tag) {
                    "header" -> Icons.Default.VerticalAlignTop
                    "footer" -> Icons.Default.VerticalAlignBottom
                    "id" -> Icons.Default.Badge
                    else -> Icons.Default.Face
                }
                AssistChip(
                    onClick = {
                        onAddQuickRedaction(mask.left, mask.top, mask.right, mask.bottom)
                        Haptics.tick()
                    },
                    label = { Text(stringResource(mask.labelRes), fontSize = 12.sp) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = VColor.AccentSolid) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = VColor.Surface2,
                        labelColor = VColor.TextPrimary
                    ),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = VColor.Outline
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("quick_mask_${mask.tag}")
                )
            }
        }
    }

    if (drawMode == MarkupDrawMode.FREEHAND_PEN) {
        PenColorPickerRow(selectedColorArgb = penColorArgb, onSelectColor = onSelectPenColor)
    }

    val strengthPct = (redactionStrength * 100).toInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (drawMode == MarkupDrawMode.FREEHAND_PEN) {
                stringResource(R.string.w3_markup_brush_fmt, strengthPct)
            } else {
                stringResource(R.string.w3_markup_strength_fmt, strengthPct)
            },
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
