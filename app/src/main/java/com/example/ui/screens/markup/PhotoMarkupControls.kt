package com.example.ui.screens.markup

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import kotlin.math.roundToInt

@Composable
internal fun MarkupTransformTabContent(
    hasBitmap: Boolean,
    onRotateCcw: () -> Unit,
    onRotateCw: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onEnterCrop: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            TransformActionButton(
                label = stringResource(R.string.markup_rotate_ccw),
                icon = Icons.AutoMirrored.Filled.RotateLeft,
                enabled = hasBitmap,
                testTag = "markup_rotate_ccw_button",
                onClick = onRotateCcw
            )
        }
        item {
            TransformActionButton(
                label = stringResource(R.string.markup_rotate_cw),
                icon = Icons.AutoMirrored.Filled.RotateRight,
                enabled = hasBitmap,
                testTag = "markup_rotate_button",
                onClick = onRotateCw
            )
        }
        item {
            TransformActionButton(
                label = stringResource(R.string.markup_flip_h),
                icon = Icons.Default.Flip,
                enabled = hasBitmap,
                testTag = "markup_flip_h_button",
                onClick = onFlipH
            )
        }
        item {
            TransformActionButton(
                label = stringResource(R.string.markup_flip_v),
                icon = Icons.Default.SwapVert,
                enabled = hasBitmap,
                testTag = "markup_flip_v_button",
                onClick = onFlipV
            )
        }
        item {
            TransformActionButton(
                label = stringResource(R.string.markup_crop_btn),
                icon = Icons.Default.Crop,
                enabled = hasBitmap,
                testTag = "markup_crop_button",
                onClick = onEnterCrop
            )
        }
    }
}

@Composable
private fun TransformActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = { Haptics.tick(); onClick() },
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.RadiusButton),
        modifier = Modifier.heightIn(min = Dimens.Touch).testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = VColor.TextPrimary, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
internal fun MarkupAdjustTabContent(
    adjustments: PhotoAdjustments,
    onAdjustmentsChange: (PhotoAdjustments) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AdjustSliderRow(
            label = stringResource(R.string.markup_adj_bright_fmt, (adjustments.brightness * 100).roundToInt()),
            value = adjustments.brightness,
            range = -0.35f..0.35f
        ) { onAdjustmentsChange(adjustments.copy(brightness = it)) }
        AdjustSliderRow(
            label = stringResource(R.string.markup_adj_contrast_fmt, (adjustments.contrast * 100).roundToInt()),
            value = adjustments.contrast,
            range = 0.55f..1.75f
        ) { onAdjustmentsChange(adjustments.copy(contrast = it)) }
        AdjustSliderRow(
            label = stringResource(R.string.markup_adj_sat_fmt, (adjustments.saturation * 100).roundToInt()),
            value = adjustments.saturation,
            range = 0f..2.0f
        ) { onAdjustmentsChange(adjustments.copy(saturation = it)) }
        AdjustSliderRow(
            label = stringResource(R.string.markup_adj_warmth_fmt, (adjustments.warmth * 100).roundToInt()),
            value = adjustments.warmth,
            range = -0.5f..0.5f
        ) { onAdjustmentsChange(adjustments.copy(warmth = it)) }
        AdjustSliderRow(
            label = stringResource(R.string.markup_adj_sharpen_fmt, (adjustments.sharpness * 100).roundToInt()),
            value = adjustments.sharpness,
            range = 0f..1.0f
        ) { onAdjustmentsChange(adjustments.copy(sharpness = it)) }
        if (!adjustments.isDefault) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = { onAdjustmentsChange(PhotoAdjustments()) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.markup_reset_adjustments), color = VColor.AccentB, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AdjustSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = VColor.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(86.dp),
            maxLines = 1
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = VColor.AccentSolid, activeTrackColor = VColor.AccentSolid),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun MarkupResizeTabContent(
    sourceWidth: Int,
    sourceHeight: Int,
    selectedPreset: ResizePreset,
    onSelectPreset: (ResizePreset) -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val (targetW, targetH) = computeTargetDimensions(sourceWidth, sourceHeight, selectedPreset)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.markup_output_resolution), color = VColor.TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (targetW > 0 && targetH > 0) "${targetW} × ${targetH} px" else "—",
                color = VColor.AccentB,
                fontFamily = mono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ResizePreset.entries, key = { it.name }) { preset ->
                val selected = selectedPreset == preset
                FilterChip(
                    selected = selected,
                    onClick = { Haptics.tick(); onSelectPreset(preset) },
                    label = { Text(preset.label) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = VColor.Outline,
                        selectedBorderColor = VColor.AccentSolid
                    ),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("resize_${preset.name.lowercase()}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PenColorPickerRow(
    selectedColorArgb: Long,
    onSelectColor: (Long) -> Unit
) {
    val palette = listOf(0xFFEF4444L, 0xFFF59E0BL, 0xFF10B981L, 0xFF38BDF8L, 0xFFFFFFFFL, 0xFF111827L)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.heightIn(min = Dimens.Touch)
        ) {
            Icon(Icons.Default.Brush, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.markup_ink_label), color = VColor.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        palette.forEach { argb ->
            val selected = argb == selectedColorArgb
            Box(
                modifier = Modifier
                    .size(Dimens.Touch)
                    .clip(CircleShape)
                    .clickable { Haptics.tick(); onSelectColor(argb) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) VColor.AccentB else VColor.Outline,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@Composable
fun PhotoSaveChoiceDialog(
    onSaveNewCopy: () -> Unit,
    onReplaceOriginal: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.markup_save_edited_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.markup_save_edited_desc),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSaveNewCopy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    shape = RoundedCornerShape(Dimens.RadiusButton),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("save_copy_button")
                ) {
                    Text(stringResource(R.string.markup_save_new_copy), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onReplaceOriginal,
                    border = BorderStroke(1.dp, VColor.Warning.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(Dimens.RadiusButton),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("replace_original_button")
                ) {
                    Text(stringResource(R.string.markup_replace_original), color = VColor.Warning, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
