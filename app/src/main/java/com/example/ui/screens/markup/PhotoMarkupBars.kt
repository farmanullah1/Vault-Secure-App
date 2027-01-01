package com.example.ui.screens.markup

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

@Composable
fun PhotoMarkupTopBar(
    isCropMode: Boolean,
    redactionCount: Int,
    strokeCount: Int,
    rotationDegrees: Int,
    cropCount: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    hasEdits: Boolean,
    canSave: Boolean,
    isSaving: Boolean,
    isComparingOriginal: Boolean = false,
    onCompareHoldChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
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
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("markup_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = VColor.TextPrimary)
            }

            val normalizedDeg = ((rotationDegrees % 360) + 360) % 360
            Column(modifier = Modifier.weight(1f).padding(start = 2.dp)) {
                Text(
                    stringResource(if (isCropMode) R.string.markup_crop_photo else R.string.markup_photo_studio),
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val maskLabel = stringResource(R.string.markup_status_mask_fmt, redactionCount)
                val inkLabel = stringResource(R.string.markup_status_ink_fmt, strokeCount)
                val cropLabel = stringResource(R.string.markup_status_crop_fmt, cropCount)
                val statusParts = buildList {
                    if (redactionCount > 0) add(maskLabel)
                    if (strokeCount > 0) add(inkLabel)
                    if (normalizedDeg != 0) add("${normalizedDeg}°")
                    if (cropCount > 0) add(cropLabel)
                }
                Text(
                    text = when {
                        isCropMode -> stringResource(R.string.markup_crop_hint)
                        statusParts.isEmpty() -> stringResource(R.string.markup_default_subtitle)
                        else -> statusParts.joinToString(" • ")
                    },
                    color = VColor.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                        contentDescription = stringResource(R.string.markup_compare_cd),
                        tint = if (isComparingOriginal) onAccentSolid() else VColor.AccentB,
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
                    contentDescription = stringResource(R.string.action_undo),
                    tint = if (canUndo) VColor.TextPrimary else VColor.TextTertiary
                )
            }

            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("markup_redo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Redo,
                    contentDescription = stringResource(R.string.markup_redo_cd),
                    tint = if (canRedo) VColor.TextPrimary else VColor.TextTertiary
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
                    contentDescription = stringResource(R.string.markup_reset_all_cd),
                    tint = if (hasEdits) VColor.Danger else VColor.TextTertiary
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Button(
                onClick = onSave,
                enabled = !isSaving && canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid(),
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(Dimens.RadiusButton),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("markup_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = onAccentSolid(), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun PhotoMarkupBottomPanel(
    isCropMode: Boolean,
    cropAspect: CropAspectPreset,
    activeTab: EditorTab,
    activeFilter: PhotoFilter,
    adjustments: PhotoAdjustments,
    drawMode: MarkupDrawMode,
    penColorArgb: Long,
    redactionStrength: Float,
    resizePreset: ResizePreset,
    sourceWidth: Int,
    sourceHeight: Int,
    hasBitmap: Boolean,
    onSelectTab: (EditorTab) -> Unit,
    onSelectCropPreset: (CropAspectPreset) -> Unit,
    onCancelCrop: () -> Unit,
    onApplyCrop: () -> Unit,
    onRotateCcw: () -> Unit,
    onRotateCw: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onEnterCrop: () -> Unit,
    onAdjustmentsChange: (PhotoAdjustments) -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectDrawMode: (MarkupDrawMode) -> Unit,
    onSelectPenColor: (Long) -> Unit,
    onRedactionStrengthChange: (Float) -> Unit,
    onSelectResizePreset: (ResizePreset) -> Unit,
    onAddQuickRedaction: ((Float, Float, Float, Float) -> Unit)? = null,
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
                .heightIn(max = 264.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isCropMode) {
                Text(
                    stringResource(R.string.markup_crop_aspect_ratio),
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CropAspectPreset.entries, key = { it.name }) { preset ->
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
                        Text(stringResource(R.string.action_cancel), color = VColor.TextSecondary)
                    }
                    Button(
                        onClick = onApplyCrop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VColor.AccentSolid,
                            contentColor = onAccentSolid()
                        ),
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("crop_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.markup_apply_crop), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EditorTab.entries, key = { it.name }) { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = {
                                Haptics.tick()
                                onSelectTab(tab)
                            },
                            label = { Text(tab.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("editor_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                when (activeTab) {
                    EditorTab.TRANSFORM -> {
                        MarkupTransformTabContent(
                            hasBitmap = hasBitmap,
                            onRotateCcw = onRotateCcw,
                            onRotateCw = onRotateCw,
                            onFlipH = onFlipH,
                            onFlipV = onFlipV,
                            onEnterCrop = onEnterCrop
                        )
                    }

                    EditorTab.ADJUST -> {
                        MarkupAdjustTabContent(
                            adjustments = adjustments,
                            onAdjustmentsChange = onAdjustmentsChange
                        )
                    }

                    EditorTab.FILTERS -> {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PhotoFilter.entries, key = { it.name }) { filter ->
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
                    }

                    EditorTab.DRAW_MASK -> {
                        DrawMaskTabSection(
                            drawMode = drawMode,
                            penColorArgb = penColorArgb,
                            redactionStrength = redactionStrength,
                            onSelectDrawMode = onSelectDrawMode,
                            onSelectPenColor = onSelectPenColor,
                            onRedactionStrengthChange = onRedactionStrengthChange,
                            onAddQuickRedaction = onAddQuickRedaction
                        )
                    }

                    EditorTab.RESIZE -> {
                        MarkupResizeTabContent(
                            sourceWidth = sourceWidth,
                            sourceHeight = sourceHeight,
                            selectedPreset = resizePreset,
                            onSelectPreset = onSelectResizePreset
                        )
                    }
                }
            }
        }
    }
}
