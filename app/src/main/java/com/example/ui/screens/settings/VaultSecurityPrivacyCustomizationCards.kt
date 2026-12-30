package com.example.ui.screens.settings

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.DisguiseMode
import com.example.security.PanicAction
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CoverBrandingAndTriggersCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val covers = listOf(
        DisguiseMode.SIM_SERVICE to "SIM Service",
        DisguiseMode.NOTES to "My Notes",
        DisguiseMode.WEATHER to "Weather",
        DisguiseMode.CLOCK to "Desk Clock"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cover_branding_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = stringResource(R.string.settings_cust_cover_branding_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        covers.forEach { (mode, placeholder) ->
            OutlinedTextField(
                value = state.coverTitleOverrides[mode.name].orEmpty(),
                onValueChange = { VaultCustomizationStore.setCoverTitleOverride(mode, it) },
                label = { Text(stringResource(R.string.settings_cust_cover_title_fmt, placeholder)) },
                placeholder = { Text(placeholder) },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(stringResource(R.string.settings_cust_secret_tap_fmt, state.clockUnlockTapCount), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (3..6).forEach { taps ->
                FilterChip(
                    selected = state.clockUnlockTapCount == taps,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(clockUnlockTapCount = taps) }
                    },
                    label = { Text(stringResource(R.string.settings_cust_taps_chip_fmt, taps)) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
        Text(stringResource(R.string.settings_cust_long_press_fmt, state.coverLongPressMs), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Slider(
            value = state.coverLongPressMs.toFloat(),
            onValueChange = { ms ->
                VaultCustomizationStore.update { it.copy(coverLongPressMs = (ms / 100f).roundToInt() * 100L) }
            },
            valueRange = 600f..1800f,
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.settings_cust_weather_unit), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "C" to stringResource(R.string.settings_cust_unit_c),
                "F" to stringResource(R.string.settings_cust_unit_f)
            ).forEach { (u, label) ->
                FilterChip(
                    selected = state.weatherTempUnit == u,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(weatherTempUnit = u) }
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
    }
}

@Composable
internal fun WatermarkAndExportCustomizationCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val previewName = VaultCustomizationRules.formatExportName(state.exportFilePrefix, "scan_01", "pdf")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("watermark_export_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = stringResource(R.string.settings_cust_watermark_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VColor.Surface2)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paint = Paint().apply {
                    color = android.graphics.Color.argb((state.watermarkOpacity * 255 * 2.2f).toInt().coerceIn(30, 220), 255, 255, 255)
                    textSize = 26f
                    isAntiAlias = true
                    isFakeBoldText = true
                }
                val label = state.watermarkCustomText.ifBlank { "SECURE VAULT" } +
                    if (state.watermarkShowTimestamp) "  |  2026-12-22" else ""
                rotate(state.watermarkAngleDeg, pivot = Offset(size.width / 2f, size.height / 2f)) {
                    drawContext.canvas.nativeCanvas.drawText(label, 24f, size.height / 2f, paint)
                }
            }
        }
        OutlinedTextField(
            value = state.watermarkCustomText,
            onValueChange = { txt -> VaultCustomizationStore.update { it.copy(watermarkCustomText = txt) } },
            label = { Text(stringResource(R.string.settings_cust_watermark_text)) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.settings_cust_include_timestamp), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
            Switch(
                checked = state.watermarkShowTimestamp,
                onCheckedChange = { checked -> VaultCustomizationStore.update { it.copy(watermarkShowTimestamp = checked) } }
            )
        }
        Text(
            text = stringResource(R.string.settings_cust_opacity_fmt, (state.watermarkOpacity * 100f).roundToInt()),
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary
        )
        Slider(
            value = state.watermarkOpacity,
            onValueChange = { v -> VaultCustomizationStore.update { it.copy(watermarkOpacity = v) } },
            valueRange = 0.04f..0.35f
        )
        Text(
            text = stringResource(R.string.settings_cust_angle_fmt, state.watermarkAngleDeg.roundToInt()),
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary
        )
        Slider(
            value = state.watermarkAngleDeg,
            onValueChange = { v -> VaultCustomizationStore.update { it.copy(watermarkAngleDeg = v) } },
            valueRange = -45f..45f
        )
        OutlinedTextField(
            value = state.exportDefaultFolder,
            onValueChange = { f -> VaultCustomizationStore.update { it.copy(exportDefaultFolder = f) } },
            label = { Text(stringResource(R.string.settings_cust_export_folder)) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.exportFilePrefix,
            onValueChange = { p -> VaultCustomizationStore.update { it.copy(exportFilePrefix = p) } },
            label = { Text(stringResource(R.string.settings_cust_export_prefix)) },
            supportingText = { Text(stringResource(R.string.settings_cust_example_fmt, previewName)) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PanicAndHapticsCustomizationCard(hasDecoyPin: Boolean) {
    val state by VaultCustomizationStore.state.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panic_haptics_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = stringResource(R.string.settings_cust_panic_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        if (!hasDecoyPin) {
            Text(
                text = stringResource(R.string.settings_cust_decoy_fallback_note),
                style = MaterialTheme.typography.labelSmall,
                color = VColor.Warning
            )
        }
        Text(stringResource(R.string.settings_cust_shake_action), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PanicAction.entries.forEach { action ->
                FilterChip(
                    selected = state.shakePanicAction == action,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(shakePanicAction = action) }
                    },
                    label = { Text(action.label) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
        Text(stringResource(R.string.settings_cust_flip_action), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PanicAction.entries.forEach { action ->
                FilterChip(
                    selected = state.flipPanicAction == action,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(flipPanicAction = action) }
                    },
                    label = { Text(action.label) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
        Text(stringResource(R.string.settings_cust_haptic_intensity), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Haptics.Level.entries.forEach { level ->
                val label = level.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                FilterChip(
                    selected = state.hapticLevel == level,
                    onClick = {
                        VaultCustomizationStore.update { it.copy(hapticLevel = level) }
                        Haptics.tick()
                    },
                    label = { Text(label) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                )
            }
        }
        OutlinedButton(
            onClick = { Haptics.confirmStrong() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.Touch)
                .testTag("test_haptic_vibration_button")
        ) {
            Icon(Icons.Default.Vibration, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_cust_test_vibration), color = VColor.TextPrimary)
        }
    }
}
