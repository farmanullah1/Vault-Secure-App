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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            Text("No matching settings", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
            Text("Try searching for theme, font, PIN, backup, or AES.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Clear Search", color = VColor.AccentSolid)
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
                        if (prog.isExport) "Exporting Portable .vaultpack" else "Restoring Portable .vaultpack",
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
                        Text("Cancel", color = VColor.Danger, fontWeight = FontWeight.SemiBold)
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
                viewModel.messenger.show("Auto-lock updated: ${state.getAutoLockLabel(seconds)}")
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
                viewModel.messenger.show("Master PIN updated successfully")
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
                viewModel.messenger.show("Decoy PIN configured successfully")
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
                viewModel.messenger.show("App reset completed. Files intact on storage.")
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
                viewModel.messenger.show("Helplines updated")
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
                viewModel.messenger.show("Cover disguise set to $label")
            },
            onDismiss = state.onDismissDisguise
        )
    }

    if (state.showThresholdDialog) {
        RadioOptionDialog(
            title = "Capture Trigger Threshold",
            options = listOf(
                1 to "After 1 wrong attempt (Default)",
                2 to "After 2 wrong attempts",
                3 to "After 3 wrong attempts"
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
            title = "Photo Retention Limit",
            options = listOf(
                25 to "Keep latest 25 captures",
                50 to "Keep latest 50 captures (Default)",
                100 to "Keep latest 100 captures",
                0 to "Unlimited (no auto-purge)"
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
            title = "Default Repeat Mode",
            options = listOf(
                0 to "Repeat Off (Default)",
                1 to "Loop One (Single Item Repeat)",
                2 to "Loop All (Repeat Entire Queue)"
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
            title = "Inactivity Auto-Wipe Guard",
            description = "Automatically clears master PIN and media index if the vault stays locked for an extended duration.",
            options = listOf(
                0 to "Disabled (Standard)",
                30 to "30 Days of Inactivity",
                60 to "60 Days of Inactivity",
                90 to "90 Days of Inactivity"
            ),
            selectedValue = state.autoWipeDays,
            onSelect = { days ->
                securityManager.autoWipeDays = days
                state.onUpdateAutoWipe(days)
                state.onDismissAutoWipe()
                viewModel.messenger.show(if (days > 0) "Auto-wipe set to $days days" else "Auto-wipe disabled")
            },
            onDismiss = state.onDismissAutoWipe
        )
    }

    if (state.showGreetingDialog) {
        var greetingDraft by remember(state.dashboardGreeting) { mutableStateOf(state.dashboardGreeting) }
        AlertDialog(
            onDismissRequest = state.onDismissGreeting,
            containerColor = VColor.Surface1,
            title = { Text("Dashboard Greeting", color = VColor.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = greetingDraft,
                    onValueChange = { greetingDraft = it },
                    label = { Text("Header Title (e.g., My Private Safe)") },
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
                        viewModel.messenger.show("Dashboard greeting updated")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Save", color = onAccentSolid(), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = state.onDismissGreeting, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }

    if (state.showTrashRetentionDialog) {
        RadioOptionDialog(
            title = "Recycle Bin Retention Window",
            description = "Choose how long trashed items stay recoverable before automatic permanent deletion.",
            options = listOf(
                7 to "7 Days (Quick Purge)",
                14 to "14 Days",
                30 to "30 Days (Recommended)"
            ),
            selectedValue = state.trashRetentionDays,
            onSelect = { days ->
                viewModel.setTrashRetentionDays(days)
                state.onDismissTrashRetention()
                viewModel.messenger.show("Recycle bin retention set to $days days")
            },
            onDismiss = state.onDismissTrashRetention
        )
    }

    if (state.showClipboardClearDialog) {
        RadioOptionDialog(
            title = "Clipboard Auto-Clear Timer",
            description = "Automatically wipes sensitive passwords, 2FA codes, and notes copied inside the vault.",
            options = listOf(
                5 to "5 Seconds (Instant Guard)",
                15 to "15 Seconds (Strict)",
                30 to "30 Seconds (Default)",
                60 to "1 Minute",
                120 to "2 Minutes",
                0 to "Disabled (Never auto-clear)"
            ),
            selectedValue = state.clipboardClearSeconds,
            onSelect = { secs ->
                securityManager.clipboardClearSeconds = secs
                state.onUpdateClipboardClear(secs)
                state.onDismissClipboardClear()
                viewModel.messenger.show(if (secs > 0) "Clipboard clears after ${secs}s" else "Clipboard auto-clear disabled")
            },
            onDismiss = state.onDismissClipboardClear
        )
    }

    if (state.showShakeSensitivityDialog) {
        RadioOptionDialog(
            title = "Shake Panic Sensitivity",
            description = "Adjust how strong a shake locks the vault and clears active secrets.",
            options = listOf(
                0 to "Gentle (9.5 m/s² — easiest trigger)",
                1 to "Balanced (12.0 m/s² — Default)",
                2 to "Firm (16.0 m/s² — avoids false triggers)"
            ),
            selectedValue = state.shakeSensitivityLevel,
            onSelect = { level ->
                securityManager.shakeSensitivityLevel = level
                state.onUpdateShakeSensitivity(level)
                state.onDismissShakeSensitivity()
                viewModel.messenger.show("Shake sensitivity updated")
            },
            onDismiss = state.onDismissShakeSensitivity
        )
    }
}
