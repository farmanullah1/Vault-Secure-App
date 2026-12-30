package com.example.ui.screens.settings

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
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.EncryptedMigrationProgress
import com.example.security.BiometricHardwareMode
import com.example.security.BiometricHelper
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsStorageSectionContent(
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
    onLaunchFolderPicker: () -> Unit,
    onShowTrashRetentionDialog: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSourceCleanupSheet by remember { mutableStateOf(false) }
    var lastMaintenanceAt by remember { mutableStateOf(viewModel.securityManager.lastMaintenanceTimestamp) }
    var isRunningMaintenance by remember { mutableStateOf(false) }

    val syncedToast = stringResource(R.string.settings_stor_rescan_toast)
    val cacheTrimmedToast = stringResource(R.string.settings_stor_maint_trimmed)

    if (matchFolder) {
        if (!isDecoyActive) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_stor_aes_title),
                subtitle = stringResource(R.string.settings_stor_aes_sub),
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
                            text = stringResource(R.string.settings_stor_encrypting_fmt, migrationProgress.current, migrationProgress.total),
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
                    title = stringResource(R.string.settings_stor_legacy_title),
                    subtitle = stringResource(R.string.settings_stor_legacy_sub_fmt, unencryptedCount),
                    icon = Icons.Default.EnhancedEncryption,
                    buttonLabel = stringResource(R.string.settings_stor_legacy_cta),
                    onClick = { viewModel.migrateUnencryptedToEncryptedVault() }
                )
            }
        }

        val folderUri = viewModel.repository.getVaultFolderUri()
        SettingsActionRow(
            title = stringResource(R.string.settings_stor_folder_title),
            subtitle = folderUri?.lastPathSegment ?: stringResource(R.string.settings_stor_folder_internal),
            icon = Icons.Default.Folder,
            buttonLabel = stringResource(if (folderUri != null) R.string.settings_stor_folder_change else R.string.settings_stor_folder_choose),
            onClick = onLaunchFolderPicker
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_stor_trash_title),
            subtitle = stringResource(R.string.settings_stor_trash_sub_fmt, trashRetentionDays),
            icon = Icons.Default.DeleteSweep,
            trailingText = stringResource(R.string.settings_stor_trash_days_fmt, trashRetentionDays),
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
                    text = stringResource(if (hasNoMedia) R.string.settings_stor_nomedia_ok else R.string.settings_stor_nomedia_missing),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (hasNoMedia) VColor.Success else VColor.Danger
                )
            }
            if (!hasNoMedia) {
                TextButton(
                    onClick = { viewModel.ensureNoMedia() },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.settings_stor_nomedia_fix), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (matchTools) {
        SettingsNavigationButton(
            label = stringResource(R.string.settings_stor_analyzer_label),
            icon = Icons.Default.Analytics,
            onClick = { viewModel.navigateTo(Screen.StorageAnalyzer) },
            modifier = Modifier.testTag("open_storage_analyzer_button")
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_stor_checklist_label),
            icon = Icons.AutoMirrored.Filled.FactCheck,
            onClick = { viewModel.navigateTo(Screen.GalleryChecklist) },
            modifier = Modifier.testTag("open_checklist_button")
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_stor_duplicates_label),
            icon = Icons.Default.ContentCopy,
            onClick = { viewModel.navigateTo(Screen.Duplicates) },
            modifier = Modifier.testTag("open_duplicates_button")
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_stor_rescan_label),
            icon = Icons.Default.Sync,
            onClick = {
                viewModel.syncFolder()
                viewModel.messenger.show(syncedToast)
            },
            modifier = Modifier.testTag("sync_folder_button")
        )

        val maintSummary = if (lastMaintenanceAt <= 0L) {
            stringResource(R.string.settings_stor_maint_default)
        } else {
            val fmt = remember(lastMaintenanceAt) {
                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastMaintenanceAt))
            }
            stringResource(R.string.settings_stor_maint_last_fmt, fmt)
        }
        SettingsActionRow(
            title = stringResource(R.string.settings_stor_maint_title),
            subtitle = maintSummary,
            icon = Icons.Default.CleaningServices,
            buttonLabel = stringResource(if (isRunningMaintenance) R.string.settings_stor_maint_running else R.string.settings_stor_maint_clean),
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
                            if (purged > 0) context.getString(R.string.settings_stor_maint_purged_fmt, purged)
                            else cacheTrimmedToast
                        )
                    }
                }
            }
        )

        if (!isDecoyActive) {
            SettingsActionRow(
                title = stringResource(R.string.settings_stor_cleanup_title),
                subtitle = stringResource(R.string.settings_stor_cleanup_sub),
                icon = Icons.Default.CleaningServices,
                buttonLabel = stringResource(R.string.settings_stor_cleanup_cta),
                onClick = { showSourceCleanupSheet = true }
            )
        }
    }

    if (matchPermissions) {
        SettingsActionRow(
            title = stringResource(R.string.settings_stor_notif_title),
            subtitle = stringResource(if (hasNotificationPermission) R.string.settings_stor_notif_on else R.string.settings_stor_notif_off),
            icon = Icons.Default.Info,
            buttonLabel = stringResource(if (hasNotificationPermission) R.string.settings_stor_notif_wizard else R.string.settings_stor_notif_grant),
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
                Triple(
                    stringResource(R.string.settings_stor_bio_strong_sub),
                    stringResource(R.string.settings_stor_bio_strong_badge),
                    VColor.Success
                )
            BiometricHardwareMode.STANDARD_PROMPT_READY ->
                Triple(
                    stringResource(R.string.settings_stor_bio_std_sub),
                    stringResource(R.string.settings_stor_bio_std_badge),
                    VColor.AccentB
                )
            BiometricHardwareMode.INVALIDATED_NEEDS_PIN ->
                Triple(
                    stringResource(R.string.settings_stor_bio_rebind_sub),
                    stringResource(R.string.settings_stor_bio_rebind_badge),
                    VColor.Warning
                )
            BiometricHardwareMode.UNAVAILABLE ->
                Triple(
                    stringResource(R.string.settings_stor_bio_off_sub),
                    stringResource(R.string.settings_stor_bio_off_badge),
                    VColor.TextTertiary
                )
        }
        SettingsActionRow(
            title = stringResource(R.string.settings_stor_bio_title),
            subtitle = hwSubtitle,
            icon = Icons.Default.Fingerprint,
            trailingText = hwBadge,
            valueColor = hwColor,
            onClick = { viewModel.navigateTo(Screen.FirstTimePermissions) }
        )
    }

    if (showSourceCleanupSheet) {
        VerifiedSourceCleanupSheet(
            viewModel = viewModel,
            onDismiss = { showSourceCleanupSheet = false }
        )
    }
}
