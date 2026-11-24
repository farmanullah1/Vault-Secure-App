package com.example.ui.screens.settings

import android.Manifest
import android.net.Uri
import android.os.Build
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.repository.EncryptedMigrationProgress
import com.example.security.BiometricHardwareMode
import com.example.security.BiometricHelper
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsStorageAndBackupContent(
    viewModel: VaultViewModel,
    hasNoMedia: Boolean,
    trashRetentionDays: Int,
    preferEncryptedInternalVault: Boolean,
    unencryptedCount: Int,
    migrationProgress: EncryptedMigrationProgress?,
    isDecoyActive: Boolean,
    hasNotificationPermission: Boolean,
    matchFolder: Boolean,
    matchTools: Boolean,
    matchPermissions: Boolean,
    matchBackup: Boolean,
    matchPrivacyReset: Boolean,
    onLaunchFolderPicker: () -> Unit,
    onShowTrashRetentionDialog: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onStartEncryptedExport: (passphrase: String?, includeWalletAndBookmarks: Boolean, portableMediaPack: Boolean) -> Unit,
    onLaunchImportBackup: () -> Unit,
    onShowPrivacyDisclosure: () -> Unit,
    onShowSafeReset: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExportDialog by remember { mutableStateOf(false) }
    var showSecurityTimelineSheet by remember { mutableStateOf(false) }
    var showSourceCleanupSheet by remember { mutableStateOf(false) }
    var lastMaintenanceAt by remember { mutableStateOf(viewModel.securityManager.lastMaintenanceTimestamp) }
    var isRunningMaintenance by remember { mutableStateOf(false) }
    val securityAuditEvents by viewModel.securityAuditEvents.collectAsState()

    if (matchFolder) {
        if (!isDecoyActive) {
            SettingsSwitchRow(
                title = "AES-256-GCM Internal Vault",
                subtitle = "Encrypt imported files into unreadable 64 KB blocks inside private storage",
                checked = preferEncryptedInternalVault,
                onCheckedChange = { viewModel.setPreferEncryptedInternalVault(it) },
                icon = Icons.Default.EnhancedEncryption,
                testTag = "prefer_encrypted_vault_switch"
            )

            if (migrationProgress != null && !migrationProgress.finished) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.AccentSolid.copy(alpha = 0.45f)))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Encrypting Vault (${migrationProgress.current}/${migrationProgress.total})",
                            style = MaterialTheme.typography.titleSmall,
                            color = VColor.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = migrationProgress.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (migrationProgress.total > 0) {
                                    (migrationProgress.current.toFloat() / migrationProgress.total.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = VColor.AccentSolid
                        )
                    }
                }
            } else if (unencryptedCount > 0) {
                SettingsActionRow(
                    title = "Encrypt Legacy Vault Items",
                    subtitle = "$unencryptedCount item(s) still stored outside AES-256-GCM internal blobs",
                    icon = Icons.Default.EnhancedEncryption,
                    buttonLabel = "Encrypt Now",
                    onClick = { viewModel.migrateUnencryptedToEncryptedVault() }
                )
            }
        }

        val folderUri = viewModel.repository.getVaultFolderUri()
        SettingsActionRow(
            title = "Vault Storage Folder",
            subtitle = folderUri?.lastPathSegment ?: "Using internal app private storage",
            icon = Icons.Default.Folder,
            buttonLabel = if (folderUri != null) "Change" else "Choose",
            onClick = onLaunchFolderPicker
        )
        SettingsActionRow(
            title = "Recycle Bin Retention Window",
            subtitle = "Deleted items auto-purge permanently after $trashRetentionDays days",
            icon = Icons.Default.DeleteSweep,
            trailingText = "$trashRetentionDays days",
            onClick = onShowTrashRetentionDialog
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (hasNoMedia) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (hasNoMedia) VColor.Success else VColor.Danger,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasNoMedia) ".nomedia Marker Active (Hidden from Gallery)" else ".nomedia Marker Missing",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (hasNoMedia) VColor.Success else VColor.Danger
                )
            }
            if (!hasNoMedia) {
                TextButton(
                    onClick = { viewModel.ensureNoMedia() },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Fix Now", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (matchTools) {
        SettingsNavigationButton(
            label = "Gallery Visibility Checklist",
            icon = Icons.Default.FactCheck,
            onClick = { viewModel.navigateTo(Screen.GalleryChecklist) },
            modifier = Modifier.testTag("open_checklist_button")
        )
        SettingsNavigationButton(
            label = "Find & Remove Duplicates",
            icon = Icons.Default.ContentCopy,
            onClick = { viewModel.navigateTo(Screen.Duplicates) },
            modifier = Modifier.testTag("open_duplicates_button")
        )
        SettingsNavigationButton(
            label = "Rescan & Sync Vault Files",
            icon = Icons.Default.Sync,
            onClick = {
                viewModel.syncFolder()
                viewModel.messenger.show("Vault synced with storage")
            },
            modifier = Modifier.testTag("sync_folder_button")
        )

        val maintSummary = remember(lastMaintenanceAt) {
            if (lastMaintenanceAt <= 0L) "Automatic 24h cache & trash cleanup scheduled"
            else {
                val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastMaintenanceAt))
                "Last run: $fmt (100 MB thumbnail cap)"
            }
        }
        SettingsActionRow(
            title = "Storage & Cache Maintenance",
            subtitle = maintSummary,
            icon = Icons.Default.CleaningServices,
            buttonLabel = if (isRunningMaintenance) "Running..." else "Clean Now",
            onClick = {
                if (!isRunningMaintenance) {
                    isRunningMaintenance = true
                    scope.launch {
                        val purged: Int = withContext(Dispatchers.IO) {
                            val days = viewModel.trashRetentionDays.value
                            val count = viewModel.repository.purgeOldTrash(days)
                            viewModel.thumbnailGenerator.enforceDiskCacheCap()
                            val now = System.currentTimeMillis()
                            viewModel.securityManager.lastMaintenanceTimestamp = now
                            lastMaintenanceAt = now
                            count
                        }
                        isRunningMaintenance = false
                        viewModel.messenger.show(
                            if (purged > 0) "Purged $purged expired trash item(s) & trimmed cache"
                            else "Thumbnail cache verified & trimmed"
                        )
                    }
                }
            }
        )

        if (!isDecoyActive) {
            SettingsActionRow(
                title = "Verified Original Source Cleanup",
                subtitle = "Safely remove leftover unencrypted originals after verifying AES-256 vault copies",
                icon = Icons.Default.CleaningServices,
                buttonLabel = "Scan",
                onClick = { showSourceCleanupSheet = true }
            )
            SettingsActionRow(
                title = "Offline Security Timeline",
                subtitle = "${securityAuditEvents.size} recorded unlock, backup & hygiene event(s)",
                icon = Icons.Default.History,
                buttonLabel = "View",
                onClick = { showSecurityTimelineSheet = true }
            )
            SettingsNavigationButton(
                label = "System Diagnostics & Logs",
                icon = Icons.Default.BugReport,
                onClick = { viewModel.navigateTo(Screen.Diagnostics) },
                modifier = Modifier.testTag("open_diagnostics_button")
            )
        }
    }

    if (matchPermissions) {
        SettingsActionRow(
            title = "Notifications & Permissions",
            subtitle = if (hasNotificationPermission) "Background audio & scan status enabled" else "Notification permission not granted",
            icon = Icons.Default.Info,
            buttonLabel = if (hasNotificationPermission) "Wizard" else "Grant",
            onClick = {
                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    onRequestNotificationPermission()
                } else {
                    viewModel.navigateTo(Screen.FirstTimePermissions)
                }
            }
        )
        val hwMode = remember(context) { BiometricHelper.getHardwareMode(context) }
        val (hwSubtitle, hwBadge, hwColor) = when (hwMode) {
            BiometricHardwareMode.STRONG_CRYPTO_READY ->
                Triple("Class-3 Hardware Keystore CryptoObject active", "Strong Key", VColor.Success)
            BiometricHardwareMode.STANDARD_PROMPT_READY ->
                Triple("Standard biometric sensor enrolled and ready", "Ready", VColor.AccentB)
            BiometricHardwareMode.INVALIDATED_NEEDS_PIN ->
                Triple("New biometric added — unlock once with Master PIN to re-bind", "Re-bind", VColor.Warning)
            BiometricHardwareMode.UNAVAILABLE ->
                Triple("Not enrolled in device security settings", "Off", VColor.TextTertiary)
        }
        SettingsActionRow(
            title = "Biometric Hardware Status",
            subtitle = hwSubtitle,
            icon = Icons.Default.Fingerprint,
            trailingText = hwBadge,
            valueColor = hwColor,
            onClick = { viewModel.navigateTo(Screen.FirstTimePermissions) }
        )
    }

    if (matchBackup) {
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
                Text("Encrypted Vault Backup (v2 & v3 .vaultpack)", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
                Text(
                    "Export PBKDF2 + AES-256-GCM passphrase-locked metadata (VBK2) or full Portable .vaultpack (VBK3) bundling your encrypted photos, videos, notes, wallet & bookmarks.",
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
                            showExportDialog = true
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
            }
        }
    }

    if (matchPrivacyReset) {
        SettingsActionRow(
            title = "Privacy & Storage Disclosure",
            subtitle = "How AES-256 internal blobs, .nomedia hiding, and zero-network isolation work",
            icon = Icons.Default.Info,
            buttonLabel = "Read",
            onClick = onShowPrivacyDisclosure
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.08f)),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Danger.copy(alpha = 0.35f)))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Safe Reset App", style = MaterialTheme.typography.titleMedium, color = VColor.Danger)
                Text(
                    "Clears master PIN and database index. Media files in your external folder remain untouched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                Button(
                    onClick = {
                        Haptics.heavy()
                        onShowSafeReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("safe_reset_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Master PIN & App Data", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showExportDialog) {
        PassphraseExportDialog(
            onDismiss = { showExportDialog = false },
            onConfirmExport = { passphrase, includeWallet, portablePack ->
                showExportDialog = false
                onStartEncryptedExport(passphrase, includeWallet, portablePack)
            }
        )
    }

    if (showSecurityTimelineSheet) {
        SecurityTimelineSheet(
            events = securityAuditEvents,
            onClearTimeline = { viewModel.clearSecurityAuditTimeline() },
            onDismiss = { showSecurityTimelineSheet = false }
        )
    }

    if (showSourceCleanupSheet) {
        VerifiedSourceCleanupSheet(
            viewModel = viewModel,
            onDismiss = { showSourceCleanupSheet = false }
        )
    }
}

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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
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
