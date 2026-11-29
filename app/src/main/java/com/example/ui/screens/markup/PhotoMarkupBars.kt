package com.example.ui.screens.markup

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
fun PhotoMarkupTopBar(
    isCropMode: Boolean,
    redactionCount: Int,
    rotationCount: Int,
    cropCount: Int,
    canUndo: Boolean,
    hasEdits: Boolean,
    canSave: Boolean,
    isSaving: Boolean,
    isComparingOriginal: Boolean = false,
    onCompareHoldChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onClearAll: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = VColor.Surface1.copy(alpha = 0.95f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("markup_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
            }

            val hasTransformEdits = rotationCount > 0 || cropCount > 0
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    if (isCropMode) "Crop Photo" else "Photo Editor & Redact",
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    when {
                        isCropMode -> "Drag crop frame or pick preset"
                        redactionCount == 0 && !hasTransformEdits -> "Drag to mask or use crop & rotate"
                        else -> "$redactionCount masks" + if (hasTransformEdits) " • ${rotationCount * 90}°/$cropCount crop" else ""
                    },
                    color = VColor.TextSecondary,
                    fontSize = 11.sp
                )
            }

            if (canSave || hasEdits) {
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusChip),
                    color = if (isComparingOriginal) VColor.AccentSolid else VColor.Surface2,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onCompareHoldChanged(true)
                                    tryAwaitRelease()
                                    onCompareHoldChanged(false)
                                }
                            )
                        }
                        .testTag("markup_compare_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Compare,
                        contentDescription = "Hold to compare original",
                        tint = if (isComparingOriginal) Color.White else VColor.AccentB,
                        modifier = Modifier.padding(12.dp).size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("markup_undo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) VColor.TextPrimary else VColor.TextTertiary
                )
            }

            IconButton(
                onClick = onClearAll,
                enabled = hasEdits,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("markup_clear_button")
            ) {
                Icon(
                    Icons.Default.LayersClear,
                    contentDescription = "Clear All",
                    tint = if (hasEdits) VColor.Danger else VColor.TextTertiary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Button(
                onClick = onSave,
                enabled = !isSaving && canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = Color.White,
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                shape = RoundedCornerShape(Dimens.RadiusButton),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("markup_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = VColor.TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun PhotoMarkupBottomPanel(
    isCropMode: Boolean,
    cropAspect: CropAspectPreset,
    activeFilter: PhotoFilter,
    activeTool: RedactionTool,
    redactionStrength: Float = 0.85f,
    hasBitmap: Boolean,
    onSelectCropPreset: (CropAspectPreset) -> Unit,
    onCancelCrop: () -> Unit,
    onApplyCrop: () -> Unit,
    onRotate90: () -> Unit,
    onEnterCrop: () -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectTool: (RedactionTool) -> Unit,
    onRedactionStrengthChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = VColor.Surface1.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isCropMode) {
                Text(
                    "CROP ASPECT RATIO",
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CropAspectPreset.entries) { preset ->
                        val selected = cropAspect == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                Haptics.tick()
                                onSelectCropPreset(preset)
                            },
                            label = { Text(preset.label) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("crop_preset_${preset.name.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancelCrop,
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("crop_cancel_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = VColor.TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel", color = VColor.TextSecondary)
                    }
                    Button(
                        onClick = onApplyCrop,
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("crop_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Crop", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRotate90,
                        enabled = hasBitmap,
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("markup_rotate_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rotate 90°", color = VColor.TextPrimary, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onEnterCrop,
                        enabled = hasBitmap,
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("markup_crop_button")
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Crop", color = VColor.TextPrimary, fontSize = 13.sp)
                    }
                }

                Text(
                    "PHOTO FILTER PRESET",
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PhotoFilter.entries) { filter ->
                        val isSelected = activeFilter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelectFilter(filter)
                                Haptics.tick()
                            },
                            label = { Text(filter.label) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }

                Text(
                    "CHOOSE REDACTION STYLE",
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isPixelBlur = activeTool == RedactionTool.PIXEL_BLUR
                    FilterChip(
                        selected = isPixelBlur,
                        onClick = {
                            onSelectTool(RedactionTool.PIXEL_BLUR)
                            Haptics.tick()
                        },
                        label = { Text("Pixel Blur") },
                        leadingIcon = { Icon(Icons.Default.BlurOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isPixelBlur,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("tool_pixel_blur")
                    )

                    val isBlackout = activeTool == RedactionTool.BLACKOUT
                    FilterChip(
                        selected = isBlackout,
                        onClick = {
                            onSelectTool(RedactionTool.BLACKOUT)
                            Haptics.tick()
                        },
                        label = { Text("Blackout") },
                        leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isBlackout,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("tool_blackout")
                    )

                    val isTape = activeTool == RedactionTool.TAPE_YELLOW
                    FilterChip(
                        selected = isTape,
                        onClick = {
                            onSelectTool(RedactionTool.TAPE_YELLOW)
                            Haptics.tick()
                        },
                        label = { Text("Tape Mask") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface2,
                            selectedContainerColor = Color(0xFFFFD54F),
                            selectedLabelColor = Color.Black,
                            selectedIconColor = Color.Black
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isTape,
                            borderColor = VColor.Outline,
                            selectedBorderColor = Color(0xFFB45309)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("tool_tape_mask")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "STRENGTH ${(redactionStrength * 100).toInt()}%",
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
        }
    }
}
