package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.CardBorderStyle
import com.example.security.SavedVaultPreset
import com.example.security.VaultCustomizationPresets
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemePresetsAndAtmosphereCard(
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by VaultCustomizationStore.state.collectAsState()
    val userPresets by VaultCustomizationStore.savedPresets.collectAsState()
    val extras = state.extras

    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var renamingPreset by remember { mutableStateOf<SavedVaultPreset?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var pendingExportName by remember { mutableStateOf("SIM Service Theme") }

    val msgSavedFmt = stringResource(R.string.cust_preset_saved_fmt)
    val msgAppliedFmt = stringResource(R.string.cust_preset_applied_fmt)
    val msgExportOk = stringResource(R.string.cust_preset_export_ok)
    val msgExportFail = stringResource(R.string.cust_preset_export_fail)
    val msgImportOkFmt = stringResource(R.string.cust_preset_import_ok_fmt)
    val msgImportFail = stringResource(R.string.cust_preset_import_fail)
    val msgDeleted = stringResource(R.string.cust_preset_deleted)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = VaultCustomizationPresets.exportPresetJson(pendingExportName, VaultCustomizationStore.current)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Stream unavailable")
                }.isSuccess
            }
            onMessage(if (ok) msgExportOk else msgExportFail)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(VaultCustomizationPresets.MAX_JSON_BYTES + 1)
                        val count = input.read(buffer)
                        if (count <= 0) "" else String(buffer, 0, count, Charsets.UTF_8)
                    }.orEmpty()
                }.getOrDefault("")
            }
            val result = VaultCustomizationStore.importPresetFromJson(raw, applyImmediately = true)
            result.onSuccess { imported ->
                Haptics.tick()
                onMessage(String.format(Locale.getDefault(), msgImportOkFmt, imported.name))
            }.onFailure {
                onMessage(msgImportFail)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_presets_atmosphere_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        // Presets header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.cust_presets_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VColor.AccentSolid
            )
        }
        Text(
            text = stringResource(R.string.cust_presets_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary
        )

        // Built-in presets
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VaultCustomizationPresets.BUILT_IN.forEach { preset ->
                val label = builtInPresetLabel(preset)
                FilterChip(
                    selected = false,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.applyPresetSnapshot(preset.snapshot)
                        onMessage(String.format(Locale.getDefault(), msgAppliedFmt, label))
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("preset_builtin_${preset.id}")
                )
            }
        }

        // User-saved presets
        if (userPresets.isNotEmpty()) {
            Text(
                text = stringResource(R.string.cust_presets_saved_label),
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                userPresets.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(state.cornerProfile.chipRadius),
                        color = VColor.Surface2,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = VColor.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    Haptics.tick()
                                    VaultCustomizationStore.applyPresetSnapshot(preset.snapshot)
                                    onMessage(String.format(Locale.getDefault(), msgAppliedFmt, preset.name))
                                },
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            ) {
                                Text(stringResource(R.string.cust_preset_apply), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    renameInput = preset.name
                                    renamingPreset = preset
                                },
                                modifier = Modifier.testTag("preset_rename_${preset.id}")
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.action_rename),
                                    tint = VColor.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    VaultCustomizationStore.deletePreset(preset.id)
                                    onMessage(msgDeleted)
                                }
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.cust_preset_delete_cd),
                                    tint = VColor.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Save / Export / Import actions
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    presetNameInput = ""
                    showSaveDialog = true
                },
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("preset_save_button")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cust_preset_save_btn), color = VColor.TextPrimary)
            }
            OutlinedButton(
                onClick = {
                    pendingExportName = "SIM Service Theme"
                    exportLauncher.launch("sim_service_theme.json")
                },
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("preset_export_button")
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cust_preset_export_btn), color = VColor.TextPrimary)
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("preset_import_button")
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cust_preset_import_btn), color = VColor.TextPrimary)
            }
        }

        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        // Surface atmosphere & motion
        Text(
            text = stringResource(R.string.cust_atmosphere_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.BlurOn, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.cust_glass_intensity), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                }
                Text(
                    text = "${(extras.glassIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = VColor.AccentSolid,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = extras.glassIntensity,
                onValueChange = { v -> VaultCustomizationStore.updateExtras { it.copy(glassIntensity = v) } },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = VColor.AccentSolid, activeTrackColor = VColor.AccentSolid),
                modifier = Modifier.testTag("glass_intensity_slider")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.BorderStyle, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.cust_border_style), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardBorderStyle.entries.forEach { border ->
                    val label = stringResource(
                        when (border) {
                            CardBorderStyle.HAIRLINE -> R.string.cust_border_hairline
                            CardBorderStyle.SUBTLE_GLOW -> R.string.cust_border_glow
                            CardBorderStyle.BORDERLESS -> R.string.cust_border_none
                        }
                    )
                    FilterChip(
                        selected = extras.cardBorderStyle == border,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.updateExtras { it.copy(cardBorderStyle = border) }
                        },
                        label = { Text(label) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("border_style_${border.id}")
                    )
                }
            }
        }

        CustomizationSwitchItem(
            title = stringResource(R.string.cust_gradient_mesh_title),
            subtitle = stringResource(R.string.cust_gradient_mesh_sub),
            checked = extras.gradientMeshHeaderEnabled,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(gradientMeshHeaderEnabled = on) } },
            icon = Icons.Default.Gradient,
            testTag = "gradient_mesh_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_reduce_motion_title),
            subtitle = stringResource(R.string.cust_reduce_motion_sub),
            checked = extras.reduceMotionEnabled,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(reduceMotionEnabled = on) } },
            icon = Icons.Default.MotionPhotosOff,
            testTag = "reduce_motion_switch"
        )
    }

    if (showSaveDialog) {
        PresetSaveDialog(
            nameInput = presetNameInput,
            onNameChange = { presetNameInput = it },
            onConfirm = {
                val saved = VaultCustomizationStore.saveCurrentPreset(presetNameInput)
                showSaveDialog = false
                if (saved != null) {
                    Haptics.tick()
                    onMessage(String.format(Locale.getDefault(), msgSavedFmt, saved.name))
                }
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    renamingPreset?.let { target ->
        PresetRenameDialog(
            nameInput = renameInput,
            onNameChange = { renameInput = it },
            onConfirm = {
                if (VaultCustomizationStore.renamePreset(target.id, renameInput)) {
                    Haptics.tick()
                    onMessage(String.format(Locale.getDefault(), msgSavedFmt, renameInput.trim().take(32)))
                }
                renamingPreset = null
            },
            onDismiss = { renamingPreset = null }
        )
    }
}

@Composable
internal fun CustomizationSwitchItem(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.Touch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = VColor.TextPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                Haptics.tick()
                onCheckedChange(it)
            },
            colors = VaultThemeDefaults.switchColors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun builtInPresetLabel(preset: SavedVaultPreset): String = when (preset.id) {
    "builtin_obsidian" -> stringResource(R.string.cust_preset_obsidian)
    "builtin_minimal_paper" -> stringResource(R.string.cust_preset_minimal_paper)
    "builtin_cyber_neon" -> stringResource(R.string.cust_preset_cyber_neon)
    "builtin_warm_study" -> stringResource(R.string.cust_preset_warm_study)
    "builtin_stealth_mono" -> stringResource(R.string.cust_preset_stealth_mono)
    else -> preset.name
}
