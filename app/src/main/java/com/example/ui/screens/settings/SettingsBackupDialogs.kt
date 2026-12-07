package com.example.ui.screens.settings

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid

@Composable
fun PassphraseExportDialog(
    onDismiss: () -> Unit,
    onConfirmExport: (passphrase: String?, includeWalletAndBookmarks: Boolean, portableMediaPack: Boolean) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var encryptWithPassphrase by remember { mutableStateOf(true) }
    var portableMediaPack by remember { mutableStateOf(true) }
    var includeWallet by remember { mutableStateOf(true) }
    var revealPassphrase by remember { mutableStateOf(false) }

    val canSubmit = if (encryptWithPassphrase) {
        passphrase.length >= 6 && passphrase == confirmPassphrase
    } else {
        true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Export Vault Backup", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Passphrase-Lock (PBKDF2 + AES-256)", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                        Text("Protects archive with user passphrase", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    }
                    Switch(
                        checked = encryptWithPassphrase,
                        onCheckedChange = {
                            encryptWithPassphrase = it
                            if (!it) portableMediaPack = false
                        },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }

                if (encryptWithPassphrase) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Portable .vaultpack (VBK3)", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text("Bundles encrypted photos, videos, audio, docs & notes for transfer", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = portableMediaPack,
                            onCheckedChange = { portableMediaPack = it },
                            colors = VaultThemeDefaults.switchColors(),
                            modifier = Modifier.testTag("portable_vaultpack_switch")
                        )
                    }

                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Backup Passphrase (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { revealPassphrase = !revealPassphrase },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(
                                    imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle visibility",
                                    tint = VColor.TextSecondary
                                )
                            }
                        },
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_input")
                    )
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it },
                        label = { Text("Confirm Passphrase") },
                        singleLine = true,
                        visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = confirmPassphrase.isNotEmpty() && confirmPassphrase != passphrase,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_confirm_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Wallet & Bookmarks", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text("Safely re-seals TOTP, logins & notes under this passphrase", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = includeWallet,
                            onCheckedChange = { includeWallet = it },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                } else {
                    Text(
                        "Unencrypted backup excludes Secret Wallet credentials for safety.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.Warning
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmExport(
                        if (encryptWithPassphrase) passphrase else null,
                        encryptWithPassphrase && includeWallet,
                        encryptWithPassphrase && portableMediaPack
                    )
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Choose File")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
fun PassphraseImportDialog(
    pendingUri: Uri,
    onDismiss: () -> Unit,
    onConfirmRestore: (uri: Uri, passphrase: String) -> Unit
) {
    var passphrase by remember(pendingUri) { mutableStateOf("") }
    var revealPassphrase by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Unlock Encrypted Backup", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "This backup is locked with a PBKDF2 + AES-256-GCM passphrase. Enter it below to decrypt and restore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    singleLine = true,
                    visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { revealPassphrase = !revealPassphrase },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(
                                imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = VColor.TextSecondary
                            )
                        }
                    },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("restore_passphrase_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRestore(pendingUri, passphrase) },
                enabled = passphrase.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Decrypt & Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
fun DryRunPassphraseDialog(
    pendingUri: Uri,
    onDismiss: () -> Unit,
    onConfirmVerify: (uri: Uri, passphrase: String) -> Unit
) {
    var passphrase by remember(pendingUri) { mutableStateOf("") }
    var revealPassphrase by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Verify Encrypted Archive", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Enter the backup passphrase to authenticate headers, chunks, and manifest entries without altering live vault data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    singleLine = true,
                    visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealPassphrase = !revealPassphrase }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(
                                imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = VColor.TextSecondary
                            )
                        }
                    },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dry_run_passphrase_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmVerify(pendingUri, passphrase) },
                enabled = passphrase.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Verify Integrity")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
fun BackupDryRunResultDialog(
    state: com.example.data.backup.DryRunVerificationState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            val titleText = when (state) {
                is com.example.data.backup.DryRunVerificationState.Verifying -> "Verifying Archive..."
                is com.example.data.backup.DryRunVerificationState.Verified -> "Archive Integrity Verified"
                is com.example.data.backup.DryRunVerificationState.Failed -> "Verification Failed"
                else -> "Dry-Run Report"
            }
            Text(titleText, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            when (state) {
                is com.example.data.backup.DryRunVerificationState.Verifying -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(state.stage, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = VColor.AccentSolid
                        )
                    }
                }
                is com.example.data.backup.DryRunVerificationState.Verified -> {
                    val r = state.report
                    val formatName = when (r.format) {
                        com.example.data.backup.BackupFormat.V3_PORTABLE_VAULTPACK -> "VBK3 Portable .vaultpack"
                        com.example.data.backup.BackupFormat.V2_ENCRYPTED_METADATA -> "VBK2 Encrypted Metadata"
                        com.example.data.backup.BackupFormat.V1_LEGACY_GZIP -> "Legacy GZIP v1"
                    }
                    val dateLabel = java.text.SimpleDateFormat("MMM d, yyyy HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(r.manifestCreatedAt))
                    val mbLabel = String.format(java.util.Locale.US, "%.2f MB", r.verifiedPlaintextBytes / (1024.0 * 1024.0))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Zero changes were written to your live vault.", style = MaterialTheme.typography.labelMedium, color = VColor.Success)
                        Text("Format: $formatName", style = MaterialTheme.typography.bodySmall, color = VColor.TextPrimary)
                        Text("Created: $dateLabel", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        Text("Verified Frames: ${r.chunksVerified} • Plaintext: $mbLabel", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        Text(
                            "Contents: ${r.mediaCount} media, ${r.noteCount} notes, ${r.walletCount} wallet, ${r.bookmarkCount} bookmarks, ${r.folderCount} folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextPrimary
                        )
                        if (r.directoryCount > 0 || r.farGallerySyncCount > 0 || r.pdfAnnotationCount > 0) {
                            Text(
                                "Extended: ${r.directoryCount} dirs, ${r.farGallerySyncCount} Far-Gallery records, ${r.pdfAnnotationCount} PDF marks",
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary
                            )
                        }
                        if (r.archiveZipEntries > 0) {
                            Text("ZIP Entries Audited: ${r.archiveZipEntries}", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        }
                        r.warnings.forEach { warn ->
                            Text("• $warn", style = MaterialTheme.typography.labelSmall, color = VColor.Warning)
                        }
                    }
                }
                is com.example.data.backup.DryRunVerificationState.Failed -> {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = VColor.Danger)
                }
                else -> {}
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(if (state is com.example.data.backup.DryRunVerificationState.Verifying) "Cancel" else "Done")
            }
        }
    )
}

@Composable
fun BackupReminderScheduleDialog(
    selectedIntervalDays: Int,
    notificationsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onSelectInterval: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        com.example.security.BackupReminderPolicy.INTERVAL_OFF to "Off (Manual reminders only)",
        com.example.security.BackupReminderPolicy.INTERVAL_WEEKLY to "Every 7 days (Weekly)",
        com.example.security.BackupReminderPolicy.INTERVAL_BIWEEKLY to "Every 14 days (Biweekly)",
        com.example.security.BackupReminderPolicy.INTERVAL_MONTHLY to "Every 30 days (Monthly)"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Backup Reminder Schedule", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Overdue reminders show discreetly in your Home Cockpit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                options.forEach { (days, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary, modifier = Modifier.weight(1f))
                        androidx.compose.material3.RadioButton(
                            selected = selectedIntervalDays == days,
                            onClick = { onSelectInterval(days) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("System Alert Notification", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                        Text(
                            if (hasNotificationPermission) "Discreet local maintenance alert when overdue" else "Requests POST_NOTIFICATIONS permission",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary
                        )
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Done")
            }
        }
    )
}
