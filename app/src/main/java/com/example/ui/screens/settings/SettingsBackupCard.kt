package com.example.ui.screens.settings

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.backup.DryRunVerificationState
import com.example.security.BackupReminderPolicy
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsBackupSection(
    viewModel: VaultViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onShowExportDialog: () -> Unit,
    onLaunchImportBackup: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val dryRunState by viewModel.dryRunVerificationState.collectAsState()
    val reminderIntervalDays by viewModel.backupReminderIntervalDays.collectAsState()
    val lastBackupTs by viewModel.lastBackupTimestampMs.collectAsState()
    val reminderNotifications by viewModel.backupReminderNotifications.collectAsState()

    var pendingDryRunUri by remember { mutableStateOf<Uri?>(null) }
    var showReminderDialog by remember { mutableStateOf(false) }

    val dryRunPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                if (viewModel.inspectBackupNeedsPassphrase(uri)) {
                    pendingDryRunUri = uri
                } else {
                    viewModel.verifyBackupArchiveDryRun(uri, null)
                }
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Encrypted Vault Backup (v2 & v3 .vaultpack)",
                style = MaterialTheme.typography.titleMedium,
                color = VColor.TextPrimary
            )
            Text(
                "Export PBKDF2 + AES-256-GCM passphrase-locked metadata (VBK2) or full Portable .vaultpack (VBK3) bundling your encrypted photos, videos, audio, docs & notes.",
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        Haptics.tick()
                        onShowExportDialog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_backup_button")
                ) {
                    Text("Export", color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        Haptics.tick()
                        onLaunchImportBackup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("restore_backup_button")
                ) {
                    Text("Restore", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }

            OutlinedButton(
                onClick = {
                    Haptics.tick()
                    dryRunPickerLauncher.launch(arrayOf("*/*"))
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("verify_backup_dry_run_button")
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = VColor.AccentSolid)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify Archive (Dry Run)", color = VColor.AccentSolid, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    val isOverdue = remember(lastBackupTs, reminderIntervalDays) {
        BackupReminderPolicy.isBackupOverdue(lastBackupTs, reminderIntervalDays)
    }
    val reminderSub = remember(lastBackupTs, reminderIntervalDays) {
        BackupReminderPolicy.reminderSummary(lastBackupTs, reminderIntervalDays)
    }

    SettingsActionRow(
        title = "Backup Reminder Schedule",
        subtitle = reminderSub,
        icon = Icons.Default.NotificationsActive,
        iconTint = if (isOverdue) VColor.Warning else VColor.AccentSolid,
        trailingText = BackupReminderPolicy.intervalLabel(reminderIntervalDays),
        valueColor = if (isOverdue) VColor.Warning else VColor.TextSecondary,
        onClick = { showReminderDialog = true }
    )

    pendingDryRunUri?.let { uri ->
        DryRunPassphraseDialog(
            pendingUri = uri,
            onDismiss = { pendingDryRunUri = null },
            onConfirmVerify = { src, pass ->
                pendingDryRunUri = null
                viewModel.verifyBackupArchiveDryRun(src, pass)
            }
        )
    }

    if (dryRunState !is DryRunVerificationState.Idle) {
        BackupDryRunResultDialog(
            state = dryRunState,
            onDismiss = { viewModel.dismissDryRunVerification() }
        )
    }

    if (showReminderDialog) {
        BackupReminderScheduleDialog(
            selectedIntervalDays = reminderIntervalDays,
            notificationsEnabled = reminderNotifications,
            hasNotificationPermission = hasNotificationPermission,
            onSelectInterval = { days ->
                viewModel.setBackupReminderIntervalDays(days)
                viewModel.messenger.show(
                    if (days > 0) "Backup reminder set: ${BackupReminderPolicy.intervalLabel(days)}"
                    else "Backup reminders disabled"
                )
            },
            onToggleNotifications = { enabled ->
                if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    onRequestNotificationPermission()
                }
                viewModel.setBackupReminderNotifications(enabled)
            },
            onDismiss = { showReminderDialog = false }
        )
    }
}
