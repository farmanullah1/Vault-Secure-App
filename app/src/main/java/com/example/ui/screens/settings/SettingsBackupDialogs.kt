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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid

@Composable
fun PassphraseExportDialog(
    onDismiss: () -> Unit,
    onConfirmExport: (
        passphrase: String?,
        includeWalletAndBookmarks: Boolean,
        portableMediaPack: Boolean,
        exportFilter: com.example.data.backup.BackupExportFilter
    ) -> Unit,
    allMedia: List<com.example.data.model.VaultMediaItem> = emptyList(),
    allFolders: List<String> = emptyList()
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var encryptWithPassphrase by remember { mutableStateOf(true) }
    var portableMediaPack by remember { mutableStateOf(true) }
    var includeWallet by remember { mutableStateOf(true) }
    var revealPassphrase by remember { mutableStateOf(false) }
    var exportFilter by remember { mutableStateOf(com.example.data.backup.BackupExportFilter()) }

    val filteredCount = remember(exportFilter, allMedia) {
        if (allMedia.isEmpty()) 1 else exportFilter.filterMedia(allMedia).size
    }
    val hasValidScope = !portableMediaPack ||
        exportFilter.mode == com.example.data.backup.BackupExportScopeMode.FULL_VAULT ||
        allMedia.isEmpty() ||
        filteredCount > 0

    val canSubmit = hasValidScope && if (encryptWithPassphrase) {
        passphrase.length >= 6 && passphrase == confirmPassphrase
    } else {
        true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.settings_backup_export_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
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
                        Text(stringResource(R.string.settings_backup_passphrase_lock), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                        Text(stringResource(R.string.settings_backup_passphrase_lock_sub), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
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
                            Text(stringResource(R.string.settings_backup_vbk3_label), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text(stringResource(R.string.backup_dlg_vbk3_sub), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = portableMediaPack,
                            onCheckedChange = { portableMediaPack = it },
                            colors = VaultThemeDefaults.switchColors(),
                            modifier = Modifier.testTag("portable_vaultpack_switch")
                        )
                    }

                    if (portableMediaPack && allMedia.isNotEmpty()) {
                        BackupExportScopeSelector(
                            filter = exportFilter,
                            onFilterChange = { exportFilter = it },
                            allMedia = allMedia,
                            allFolders = allFolders
                        )
                    }

                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text(stringResource(R.string.settings_backup_passphrase_hint)) },
                        singleLine = true,
                        visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { revealPassphrase = !revealPassphrase },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(
                                    imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(R.string.settings_toggle_visibility_cd),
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
                        label = { Text(stringResource(R.string.settings_backup_confirm_passphrase)) },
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
                            Text(stringResource(R.string.settings_backup_include_wallet), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text(stringResource(R.string.backup_dlg_wallet_sub), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = includeWallet,
                            onCheckedChange = { includeWallet = it },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.backup_dlg_unencrypted_warning),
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
                        encryptWithPassphrase && portableMediaPack,
                        if (portableMediaPack) exportFilter else com.example.data.backup.BackupExportFilter()
                    )
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.backup_dlg_choose_file))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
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
        title = { Text(stringResource(R.string.backup_dlg_unlock_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.backup_dlg_unlock_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(stringResource(R.string.backup_dlg_passphrase_label)) },
                    singleLine = true,
                    visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { revealPassphrase = !revealPassphrase },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(
                                imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.settings_toggle_visibility_cd),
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
                Text(stringResource(R.string.backup_dlg_decrypt_restore))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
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
        title = { Text(stringResource(R.string.backup_dlg_verify_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.backup_dlg_verify_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(stringResource(R.string.backup_dlg_passphrase_label)) },
                    singleLine = true,
                    visualTransformation = if (revealPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealPassphrase = !revealPassphrase }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(
                                imageVector = if (revealPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.settings_toggle_visibility_cd),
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
                Text(stringResource(R.string.backup_dlg_verify_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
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
                is com.example.data.backup.DryRunVerificationState.Verifying -> stringResource(R.string.backup_dryrun_verifying)
                is com.example.data.backup.DryRunVerificationState.Verified -> stringResource(R.string.backup_dryrun_verified)
                is com.example.data.backup.DryRunVerificationState.Failed -> stringResource(R.string.backup_dryrun_failed)
                else -> stringResource(R.string.backup_dryrun_report)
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
                        Text(stringResource(R.string.backup_dryrun_zero_changes), style = MaterialTheme.typography.labelMedium, color = VColor.Success)
                        Text(stringResource(R.string.backup_dryrun_format_fmt, formatName), style = MaterialTheme.typography.bodySmall, color = VColor.TextPrimary)
                        Text(stringResource(R.string.backup_dryrun_created_fmt, dateLabel), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        Text(stringResource(R.string.backup_dryrun_frames_fmt, r.chunksVerified, mbLabel), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        Text(
                            stringResource(
                                R.string.backup_dryrun_contents_fmt,
                                r.mediaCount,
                                r.noteCount,
                                r.walletCount,
                                r.bookmarkCount,
                                r.folderCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextPrimary
                        )
                        if (r.directoryCount > 0 || r.farGallerySyncCount > 0 || r.pdfAnnotationCount > 0) {
                            Text(
                                stringResource(
                                    R.string.backup_dryrun_extended_fmt,
                                    r.directoryCount,
                                    r.farGallerySyncCount,
                                    r.pdfAnnotationCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary
                            )
                        }
                        if (r.personalRecordCount > 0 || r.linkedPersonalMediaCount > 0) {
                            Text(
                                stringResource(
                                    R.string.backup_dryrun_personal_fmt,
                                    r.personalRecordCount,
                                    r.linkedPersonalMediaCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (r.missingPersonalMediaCount > 0) VColor.Warning else VColor.TextPrimary
                            )
                        }
                        if (r.missingPersonalMediaCount > 0) {
                            Text(
                                stringResource(
                                    R.string.backup_dryrun_missing_scans_fmt,
                                    r.missingPersonalMediaCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.Danger
                            )
                        }
                        if (r.archiveZipEntries > 0) {
                            Text(
                                stringResource(R.string.backup_dryrun_zip_entries_fmt, r.archiveZipEntries),
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary
                            )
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
                Text(stringResource(if (state is com.example.data.backup.DryRunVerificationState.Verifying) R.string.cancel else R.string.done))
            }
        }
    )
}
