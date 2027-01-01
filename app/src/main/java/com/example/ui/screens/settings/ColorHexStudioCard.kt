package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.ColorHexUtils
import com.example.security.ColorOverridesConfig
import com.example.security.VaultCustomizationStore
import com.example.security.WcagLevel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.contrastingOnColor
import java.util.Locale

private enum class HexTokenKey(val labelRes: Int) {
    PRIMARY(R.string.w2_col_primary),
    SECONDARY(R.string.w2_col_secondary),
    BG(R.string.w2_col_bg),
    SURFACE(R.string.w2_col_surface),
    TEXT(R.string.w2_col_text),
    PHOTOS(R.string.w2_col_photos),
    VIDEOS(R.string.w2_col_videos),
    AUDIO(R.string.w2_col_audio),
    FILES(R.string.w2_col_files),
    NOTES(R.string.w2_col_notes)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorHexStudioCard(onMessage: (String) -> Unit = {}) {
    val state by VaultCustomizationStore.state.collectAsState()
    val colors = state.wave2.colors
    var editingToken by remember { mutableStateOf<HexTokenKey?>(null) }
    val clearedMsg = stringResource(R.string.w2_col_cleared_all)

    val wcag = ColorHexUtils.wcagLevel(VColor.TextPrimary, VColor.Bg)
    val ratio = ColorHexUtils.contrastRatio(VColor.TextPrimary, VColor.Bg)
    val wcagColor = when (wcag) {
        WcagLevel.AAA -> VColor.Success
        WcagLevel.AA -> VColor.AccentSolid
        WcagLevel.LOW -> VColor.Warning
    }
    val wcagLabel = when (wcag) {
        WcagLevel.AAA -> stringResource(R.string.w2_wcag_aaa_fmt, ratio)
        WcagLevel.AA -> stringResource(R.string.w2_wcag_aa_fmt, ratio)
        WcagLevel.LOW -> stringResource(R.string.w2_wcag_low_fmt, ratio)
    }

    SettingsGroupCard(
        title = stringResource(R.string.w2_color_studio_title),
        icon = Icons.Default.Colorize
    ) {
        Text(
            text = stringResource(R.string.w2_color_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Live mini-vault preview with contrast badge
        Surface(
            color = VColor.Bg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, VColor.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = VColor.Surface1,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(VColor.AccentSolid))
                        Text(
                            text = stringResource(R.string.w2_preview_sample),
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    color = wcagColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = wcagLabel,
                        color = wcagColor,
                        fontFamily = LocalMonoFontFamily.current,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_amoled_title),
            subtitle = stringResource(R.string.w2_amoled_sub),
            checked = colors.amoledPureBlackOverride,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w ->
                    w.copy(colors = w.colors.copy(amoledPureBlackOverride = on))
                }
            },
            testTag = "w2_amoled_switch"
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.w2_col_core_label),
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(HexTokenKey.PRIMARY, HexTokenKey.SECONDARY, HexTokenKey.BG, HexTokenKey.SURFACE, HexTokenKey.TEXT).forEach { key ->
                val currentHex = colors.hexFor(key)
                val swatch = ColorHexUtils.parseHexColorOrNull(currentHex) ?: fallbackColorFor(key)
                ColorTokenChip(
                    label = stringResource(key.labelRes),
                    color = swatch,
                    isOverridden = currentHex != null,
                    onClick = { editingToken = key },
                    testTag = "w2_col_${key.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.w2_col_media_label),
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(HexTokenKey.PHOTOS, HexTokenKey.VIDEOS, HexTokenKey.AUDIO, HexTokenKey.FILES, HexTokenKey.NOTES).forEach { key ->
                val currentHex = colors.hexFor(key)
                val swatch = ColorHexUtils.parseHexColorOrNull(currentHex) ?: fallbackColorFor(key)
                ColorTokenChip(
                    label = stringResource(key.labelRes),
                    color = swatch,
                    isOverridden = currentHex != null,
                    onClick = { editingToken = key },
                    testTag = "w2_col_${key.name.lowercase()}"
                )
            }
        }

        if (colors.activeOverrideCount > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    VaultCustomizationStore.updateWave2 { w -> w.copy(colors = ColorOverridesConfig()) }
                    onMessage(clearedMsg)
                },
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("w2_col_clear_all")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.w2_col_clear_all_btn))
            }
        }
    }

    editingToken?.let { token ->
        val currentHex = colors.hexFor(token)
        val initial = ColorHexUtils.parseHexColorOrNull(currentHex) ?: fallbackColorFor(token)
        HexColorPickerDialog(
            title = stringResource(token.labelRes),
            initialColor = initial,
            hasOverride = currentHex != null,
            onDismiss = { editingToken = null },
            onClear = {
                VaultCustomizationStore.updateWave2 { w -> w.copy(colors = w.colors.withHex(token, null)) }
                editingToken = null
            },
            onApply = { hex ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(colors = w.colors.withHex(token, hex)) }
                editingToken = null
            }
        )
    }
}

@Composable
private fun ColorTokenChip(
    label: String,
    color: Color,
    isOverridden: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isOverridden) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isOverridden) VColor.AccentSolid else VColor.Outline),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, VColor.OutlineStrong, CircleShape)
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = VColor.TextPrimary)
        }
    }
}

@Composable
private fun HexColorPickerDialog(
    title: String,
    initialColor: Color,
    hasOverride: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onApply: (String) -> Unit
) {
    val initHsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initHsv[2].coerceIn(0.05f, 1f)) }
    var hexInput by remember { mutableStateOf(ColorHexUtils.colorToHex(initialColor)) }

    val previewColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    val validHex = ColorHexUtils.normalizeHexOrNull(hexInput)

    val quickSwatches = listOf(
        "#10B981", "#06B6D4", "#6366F1", "#8B5CF6", "#EC4899",
        "#F59E0B", "#EF4444", "#000000", "#0F172A", "#F8FAFC"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(title, color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = previewColor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ColorHexUtils.colorToHex(previewColor),
                            fontFamily = LocalMonoFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            color = contrastingOnColor(previewColor)
                        )
                    }
                }
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = raw.take(7)
                        ColorHexUtils.parseHexColorOrNull(raw)?.let { c ->
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                            hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                        }
                    },
                    label = { Text(stringResource(R.string.w2_hex_input_label)) },
                    singleLine = true,
                    isError = hexInput.isNotBlank() && validHex == null,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("w2_hex_input")
                )
                Text(stringResource(R.string.w2_hue_fmt, hue.toInt()), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                Slider(
                    value = hue, onValueChange = {
                        hue = it
                        hexInput = ColorHexUtils.colorToHex(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))))
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                )
                Text(
                    String.format(Locale.US, "%s %d%%", stringResource(R.string.w2_sat_label), (sat * 100).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
                Slider(
                    value = sat, onValueChange = {
                        sat = it
                        hexInput = ColorHexUtils.colorToHex(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))))
                    },
                    valueRange = 0f..1f
                )
                Text(
                    String.format(Locale.US, "%s %d%%", stringResource(R.string.w2_light_label), (value * 100).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
                Slider(
                    value = value, onValueChange = {
                        value = it
                        hexInput = ColorHexUtils.colorToHex(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))))
                    },
                    valueRange = 0f..1f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    quickSwatches.take(5).forEach { sHex ->
                        val c = ColorHexUtils.parseHexColorOrNull(sHex) ?: Color.Gray
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, VColor.OutlineStrong, CircleShape)
                                .clickable {
                                    hexInput = sHex
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                    hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                                }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    quickSwatches.drop(5).forEach { sHex ->
                        val c = ColorHexUtils.parseHexColorOrNull(sHex) ?: Color.Gray
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, VColor.OutlineStrong, CircleShape)
                                .clickable {
                                    hexInput = sHex
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                    hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                                }
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (hasOverride) {
                    TextButton(onClick = onClear) { Text(stringResource(R.string.w2_col_reset_token)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(validHex ?: ColorHexUtils.colorToHex(previewColor)) },
                enabled = hexInput.isBlank() || validHex != null
            ) {
                Text(stringResource(R.string.cust_preset_apply))
            }
        }
    )
}

@Composable
private fun fallbackColorFor(key: HexTokenKey): Color = when (key) {
    HexTokenKey.PRIMARY -> VColor.AccentSolid
    HexTokenKey.SECONDARY -> VColor.AccentB
    HexTokenKey.BG -> VColor.Bg
    HexTokenKey.SURFACE -> VColor.Surface1
    HexTokenKey.TEXT -> VColor.TextPrimary
    HexTokenKey.PHOTOS -> VColor.Photos
    HexTokenKey.VIDEOS -> VColor.Videos
    HexTokenKey.AUDIO -> VColor.Audio
    HexTokenKey.FILES -> VColor.Files
    HexTokenKey.NOTES -> VColor.AccentA
}

private fun ColorOverridesConfig.hexFor(key: HexTokenKey): String? = when (key) {
    HexTokenKey.PRIMARY -> primaryHex
    HexTokenKey.SECONDARY -> secondaryHex
    HexTokenKey.BG -> bgHex
    HexTokenKey.SURFACE -> surfaceHex
    HexTokenKey.TEXT -> textHex
    HexTokenKey.PHOTOS -> photosHex
    HexTokenKey.VIDEOS -> videosHex
    HexTokenKey.AUDIO -> audioHex
    HexTokenKey.FILES -> filesHex
    HexTokenKey.NOTES -> notesHex
}

private fun ColorOverridesConfig.withHex(key: HexTokenKey, value: String?): ColorOverridesConfig = when (key) {
    HexTokenKey.PRIMARY -> copy(primaryHex = value)
    HexTokenKey.SECONDARY -> copy(secondaryHex = value)
    HexTokenKey.BG -> copy(bgHex = value)
    HexTokenKey.SURFACE -> copy(surfaceHex = value)
    HexTokenKey.TEXT -> copy(textHex = value)
    HexTokenKey.PHOTOS -> copy(photosHex = value)
    HexTokenKey.VIDEOS -> copy(videosHex = value)
    HexTokenKey.AUDIO -> copy(audioHex = value)
    HexTokenKey.FILES -> copy(filesHex = value)
    HexTokenKey.NOTES -> copy(notesHex = value)
}
