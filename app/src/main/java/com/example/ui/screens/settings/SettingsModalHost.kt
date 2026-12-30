package com.example.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.DisguiseLauncherManager
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.components.PinChangeDialog
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.BackupProgressState
import com.example.viewmodel.VaultViewModel

@Composable
fun EmptySearchCard(onClear: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(32.dp))
            Text(stringResource(R.string.settings_modal_no_match_title), style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
            Text(stringResource(R.string.settings_modal_no_match_desc), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cd_clear_search), color = VColor.AccentSolid)
            }
        }
    }
}

data class SettingsModalState(
    val pendingImportPassphraseUri: Uri?,
    val onDismissImportPassphrase: () -> Unit,
    val backupProgress: BackupProgressState?,
    val showAutoLockDialog: Boolean,
    val onDismissAutoLock: () -> Unit,
    val currentAutoLock: Int,
    val onUpdateAutoLock: (Int) -> Unit,
    val autoLockOptions: List<Pair<Int, String>>,
    val getAutoLockLabel: (Int) -> String,
    val showPinChangeDialog: Boolean,
    val onDismissPinChange: () -> Unit,
    val showDecoyPinDialog: Boolean,
    val onDismissDecoyPin: () -> Unit,
    val showAboutPrivacyDialog: Boolean,
    val onDismissAboutPrivacy: () -> Unit,
    val showSafeResetDialog: Boolean,
    val onDismissSafeReset: () -> Unit,
    val showHelplineDialog: Boolean,
    val onDismissHelpline: () -> Unit,
    val showDisguiseDialog: Boolean,
    val onDismissDisguise: () -> Unit,
    val currentDisguise: DisguiseMode,
    val experimentalCoversEnabled: Boolean,
    val onUpdateDisguiseState: (DisguiseMode, Boolean) -> Unit,
    val showThresholdDialog: Boolean,
    val onDismissThreshold: () -> Unit,
    val intruderThreshold: Int,
    val onUpdateThreshold: (Int) -> Unit,
    val showRetentionDialog: Boolean,
    val onDismissRetention: () -> Unit,
    val intruderRetention: Int,
    val onUpdateRetention: (Int) -> Unit,
    val showLoopDialog: Boolean,
    val onDismissLoop: () -> Unit,
    val defaultLoopMode: Int,
    val onUpdateLoopMode: (Int) -> Unit,
    val showAutoWipeDialog: Boolean,
    val onDismissAutoWipe: () -> Unit,
    val autoWipeDays: Int,
    val onUpdateAutoWipe: (Int) -> Unit,
    val showGreetingDialog: Boolean,
    val onDismissGreeting: () -> Unit,
    val dashboardGreeting: String,
    val showTrashRetentionDialog: Boolean,
    val onDismissTrashRetention: () -> Unit,
    val trashRetentionDays: Int,
    val showClipboardClearDialog: Boolean,
    val onDismissClipboardClear: () -> Unit,
    val clipboardClearSeconds: Int,
    val onUpdateClipboardClear: (Int) -> Unit,
    val showShakeSensitivityDialog: Boolean,
    val onDismissShakeSensitivity: () -> Unit,
    val shakeSensitivityLevel: Int,
    val onUpdateShakeSensitivity: (Int) -> Unit
)

@Composable
fun SettingsModalHost(
    context: Context,
    viewModel: VaultViewModel,
    securityManager: PinSecurityManager,
    state: SettingsModalState
) {
    state.pendingImportPassphraseUri?.let { uri ->
        PassphraseImportDialog(
            pendingUri = uri,
            onDismiss = state.onDismissImportPassphrase,
            onConfirmRestore = { srcUri, passphrase ->
                state.onDismissImportPassphrase()
                viewModel.importPassphraseBackup(srcUri, passphrase)
            }
        )
    }

    state.backupProgress?.let { prog ->
        if (prog.isActive) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = VColor.Surface1,
                title = {
                    Text(
                        stringResource(if (prog.isExport) R.string.settings_modal_exporting_pack else R.string.settings_modal_restoring_pack),
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (prog.total > 0) "${prog.current} / ${prog.total} • ${prog.currentFileName}" else prog.currentFileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (prog.total > 0) (prog.current.toFloat() / prog.total.toFloat()).coerceIn(0f, 1f) else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = VColor.AccentSolid
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.cancelBackupTransfer() },
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("cancel_backup_transfer_button")
                    ) {
                        Text(stringResource(R.string.action_cancel), color = VColor.Danger, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    }

    if (state.showAutoLockDialog) {
        AutoLockDialog(
            options = state.autoLockOptions,
            selectedSeconds = state.currentAutoLock,
            onSelect = { seconds ->
                securityManager.autoLockSeconds = seconds
                state.onUpdateAutoLock(seconds)
                state.onDismissAutoLock()
                viewModel.messenger.show(context.getString(R.string.settings_modal_autolock_updated_fmt, state.getAutoLockLabel(seconds)))
            },
            onDismiss = state.onDismissAutoLock
        )
    }

    if (state.showPinChangeDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = false,
            onSuccess = {
                state.onDismissPinChange()
                viewModel.messenger.show(context.getString(R.string.settings_modal_pin_updated))
            },
            onDismiss = state.onDismissPinChange
        )
    }

    if (state.showDecoyPinDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = true,
            onSuccess = {
                state.onDismissDecoyPin()
                viewModel.messenger.show(context.getString(R.string.settings_modal_decoy_updated))
            },
            onDismiss = state.onDismissDecoyPin
        )
    }

    if (state.showAboutPrivacyDialog) {
        PrivacyDisclosureDialog(onDismiss = state.onDismissAboutPrivacy)
    }

    if (state.showSafeResetDialog) {
        SafeResetDialog(
            onConfirmReset = {
                state.onDismissSafeReset()
                viewModel.safeResetApp()
                viewModel.messenger.show(context.getString(R.string.settings_modal_reset_done))
            },
            onDismiss = state.onDismissSafeReset
        )
    }

    if (state.showHelplineDialog) {
        HelplineDialog(
            initialJazz = securityManager.jazzHelpline,
            initialZong = securityManager.zongHelpline,
            onSave = { jazz, zong ->
                securityManager.jazzHelpline = jazz
                securityManager.zongHelpline = zong
                state.onDismissHelpline()
                viewModel.messenger.show(context.getString(R.string.settings_modal_helplines_updated))
            },
            onDismiss = state.onDismissHelpline
        )
    }

    if (state.showDisguiseDialog) {
        DisguisePickerDialog(
            context = context,
            securityManager = securityManager,
            currentDisguise = state.currentDisguise,
            experimentalCoversEnabled = state.experimentalCoversEnabled,
            onToggleExperimental = { enabled ->
                securityManager.isExperimentalCoversEnabled = enabled
                if (!enabled) {
                    securityManager.disguiseMode = DisguiseMode.SIM_SERVICE
                    DisguiseLauncherManager.applyDisguise(context, DisguiseMode.SIM_SERVICE)
                    state.onUpdateDisguiseState(DisguiseMode.SIM_SERVICE, false)
                } else {
                    state.onUpdateDisguiseState(state.currentDisguise, true)
                }
            },
            onSelectDisguise = { mode, label ->
                securityManager.disguiseMode = mode
                state.onUpdateDisguiseState(mode, state.experimentalCoversEnabled)
                state.onDismissDisguise()
                viewModel.messenger.show(context.getString(R.string.settings_modal_disguise_set_fmt, label))
            },
            onDismiss = state.onDismissDisguise
        )
    }

    if (state.showThresholdDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_threshold_title),
            options = listOf(
                1 to stringResource(R.string.settings_modal_threshold_1),
                2 to stringResource(R.string.settings_modal_threshold_2),
                3 to stringResource(R.string.settings_modal_threshold_3)
            ),
            selectedValue = state.intruderThreshold,
            onSelect = { count ->
                securityManager.intruderThreshold = count
                state.onUpdateThreshold(count)
                state.onDismissThreshold()
            },
            onDismiss = state.onDismissThreshold
        )
    }

    if (state.showRetentionDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_retention_title),
            options = listOf(
                25 to stringResource(R.string.settings_modal_retention_25),
                50 to stringResource(R.string.settings_modal_retention_50),
                100 to stringResource(R.string.settings_modal_retention_100),
                0 to stringResource(R.string.settings_modal_retention_0)
            ),
            selectedValue = state.intruderRetention,
            onSelect = { count ->
                securityManager.intruderRetentionCount = count
                state.onUpdateRetention(count)
                state.onDismissRetention()
            },
            onDismiss = state.onDismissRetention
        )
    }

    if (state.showLoopDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_loop_title),
            options = listOf(
                0 to stringResource(R.string.settings_modal_loop_0),
                1 to stringResource(R.string.settings_modal_loop_1),
                2 to stringResource(R.string.settings_modal_loop_2)
            ),
            selectedValue = state.defaultLoopMode,
            onSelect = { mode ->
                securityManager.defaultLoopMode = mode
                state.onUpdateLoopMode(mode)
                state.onDismissLoop()
            },
            onDismiss = state.onDismissLoop
        )
    }

    if (state.showAutoWipeDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_autowipe_title),
            description = stringResource(R.string.settings_modal_autowipe_desc),
            options = listOf(
                0 to stringResource(R.string.settings_modal_autowipe_0),
                30 to stringResource(R.string.settings_modal_autowipe_30),
                60 to stringResource(R.string.settings_modal_autowipe_60),
                90 to stringResource(R.string.settings_modal_autowipe_90)
            ),
            selectedValue = state.autoWipeDays,
            onSelect = { days ->
                securityManager.autoWipeDays = days
                state.onUpdateAutoWipe(days)
                state.onDismissAutoWipe()
                viewModel.messenger.show(
                    if (days > 0) context.getString(R.string.settings_modal_autowipe_set_fmt, days)
                    else context.getString(R.string.settings_modal_autowipe_off)
                )
            },
            onDismiss = state.onDismissAutoWipe
        )
    }

    if (state.showGreetingDialog) {
        var greetingDraft by remember(state.dashboardGreeting) { mutableStateOf(state.dashboardGreeting) }
        AlertDialog(
            onDismissRequest = state.onDismissGreeting,
            containerColor = VColor.Surface1,
            title = { Text(stringResource(R.string.settings_modal_greeting_title), color = VColor.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = greetingDraft,
                    onValueChange = { greetingDraft = it },
                    label = { Text(stringResource(R.string.settings_modal_greeting_label)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("greeting_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setDashboardGreeting(greetingDraft)
                        state.onDismissGreeting()
                        viewModel.messenger.show(context.getString(R.string.settings_modal_greeting_updated))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.action_save), color = onAccentSolid(), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = state.onDismissGreeting, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text(stringResource(R.string.action_cancel), color = VColor.TextSecondary)
                }
            }
        )
    }

    if (state.showTrashRetentionDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_trash_title),
            description = stringResource(R.string.settings_modal_trash_desc),
            options = listOf(
                7 to stringResource(R.string.settings_modal_trash_7),
                14 to stringResource(R.string.settings_modal_trash_14),
                30 to stringResource(R.string.settings_modal_trash_30)
            ),
            selectedValue = state.trashRetentionDays,
            onSelect = { days ->
                viewModel.setTrashRetentionDays(days)
                state.onDismissTrashRetention()
                viewModel.messenger.show(context.getString(R.string.settings_modal_trash_set_fmt, days))
            },
            onDismiss = state.onDismissTrashRetention
        )
    }

    if (state.showClipboardClearDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_clip_title),
            description = stringResource(R.string.settings_modal_clip_desc),
            options = listOf(
                5 to stringResource(R.string.settings_modal_clip_5),
                15 to stringResource(R.string.settings_modal_clip_15),
                30 to stringResource(R.string.settings_modal_clip_30),
                60 to stringResource(R.string.settings_modal_clip_60),
                120 to stringResource(R.string.settings_modal_clip_120),
                0 to stringResource(R.string.settings_modal_clip_0)
            ),
            selectedValue = state.clipboardClearSeconds,
            onSelect = { secs ->
                securityManager.clipboardClearSeconds = secs
                state.onUpdateClipboardClear(secs)
                state.onDismissClipboardClear()
                viewModel.messenger.show(
                    if (secs > 0) context.getString(R.string.settings_modal_clip_set_fmt, secs)
                    else context.getString(R.string.settings_modal_clip_off)
                )
            },
            onDismiss = state.onDismissClipboardClear
        )
    }

    if (state.showShakeSensitivityDialog) {
        RadioOptionDialog(
            title = stringResource(R.string.settings_modal_shake_title),
            description = stringResource(R.string.settings_modal_shake_desc),
            options = listOf(
                0 to stringResource(R.string.settings_modal_shake_0),
                1 to stringResource(R.string.settings_modal_shake_1),
                2 to stringResource(R.string.settings_modal_shake_2)
            ),
            selectedValue = state.shakeSensitivityLevel,
            onSelect = { level ->
                securityManager.shakeSensitivityLevel = level
                state.onUpdateShakeSensitivity(level)
                state.onDismissShakeSensitivity()
                viewModel.messenger.show(context.getString(R.string.settings_modal_shake_updated))
            },
            onDismiss = state.onDismissShakeSensitivity
        )
    }
}
