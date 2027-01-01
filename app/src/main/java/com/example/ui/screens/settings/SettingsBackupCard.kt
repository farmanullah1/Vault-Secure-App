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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.backup.DryRunVerificationState
import com.example.data.health.OrphanAndCacheAuditResult
import com.example.data.health.OrphanAndCacheAuditor
import com.example.security.BackupReminderPolicy
import com.example.security.VaultBlobUri
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val lastVerifiedTs by viewModel.lastBackupVerifiedTimestampMs.collectAsState()
    val lastVerifiedFormat by viewModel.lastBackupVerifiedFormat.collectAsState()
    val reminderNotifications by viewModel.backupReminderNotifications.collectAsState()

    val context = LocalContext.current
    val allMedia by viewModel.allMedia.collectAsState()
    var pendingDryRunUri by remember { mutableStateOf<Uri?>(null) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var auditReport by remember { mutableStateOf<OrphanAndCacheAuditResult?>(null) }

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

    BackupHealthCard(
        context = context,
        allMedia = allMedia,
        lastBackupTs = lastBackupTs,
        lastVerifiedTs = lastVerifiedTs,
        reminderIntervalDays = reminderIntervalDays,
        onVerifyRestoreFile = { dryRunPickerLauncher.launch(arrayOf("*/*")) },
        onExportNow = onShowExportDialog
    )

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
                stringResource(R.string.backup_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = VColor.TextPrimary
            )
            Text(
                stringResource(R.string.backup_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            if (lastVerifiedTs > 0L) {
                val formattedDate = remember(lastVerifiedTs) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                        .format(Date(lastVerifiedTs))
                }
                val badgeText = if (lastVerifiedFormat.isNotBlank()) {
                    stringResource(R.string.backup_last_verified_badge, formattedDate, lastVerifiedFormat)
                } else {
                    stringResource(R.string.backup_last_verified_badge_no_fmt, formattedDate)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = VColor.Success.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("backup_last_verified_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = VColor.Success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = VColor.Success
                        )
                    }
                }
            }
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
                    Text(
                        stringResource(R.string.backup_action_export),
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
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
                    Text(
                        stringResource(R.string.backup_action_restore),
                        color = onAccentSolid(),
                        style = MaterialTheme.typography.labelLarge
                    )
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
                Text(
                    stringResource(R.string.backup_action_verify_dry_run),
                    color = VColor.AccentSolid,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    Haptics.tick()
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            val refs = allMedia.mapNotNull { item ->
                                if (VaultBlobUri.isVaultBlob(item.uriString)) {
                                    VaultBlobUri.resolveFile(context, item.uriString)?.name
                                } else null
                            }.toSet()
                            OrphanAndCacheAuditor.inspect(
                                cacheDir = context.cacheDir,
                                vaultDir = VaultBlobUri.getVaultDir(context),
                                referencedBlobNames = refs
                            )
                        }
                        auditReport = result
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("orphan_cache_audit_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, tint = VColor.TextSecondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.audit_orphan_cache_action),
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    val isOverdue = remember(lastBackupTs, reminderIntervalDays) {
        BackupReminderPolicy.isBackupOverdue(lastBackupTs, reminderIntervalDays)
    }
    val reminderSub = remember(lastBackupTs, reminderIntervalDays) {
        BackupReminderPolicy.reminderSummary(lastBackupTs, reminderIntervalDays)
    }

    var recoveryVerified by remember { mutableStateOf(viewModel.securityManager.isRecoveryVerified) }
    if (!recoveryVerified || lastBackupTs <= 0L) {
        RecoveryReadinessCard(
            hasBackup = lastBackupTs > 0L,
            isRecoveryVerified = recoveryVerified,
            disguiseMode = viewModel.securityManager.disguiseMode,
            onMarkVerified = {
                viewModel.securityManager.isRecoveryVerified = true
                recoveryVerified = true
                viewModel.messenger.show(context.getString(R.string.w4_recovery_confirmed))
            },
            onExportNow = onShowExportDialog
        )
    }

    SettingsActionRow(
        title = stringResource(R.string.backup_reminder_schedule_title),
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

    auditReport?.let { rep ->
        SettingsOrphanAuditDialog(
            report = rep,
            onOpenDiagnostics = {
                auditReport = null
                viewModel.navigateTo(com.example.viewmodel.Screen.Diagnostics)
            },
            onDismiss = { auditReport = null }
        )
    }
}
