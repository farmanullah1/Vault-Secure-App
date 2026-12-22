package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.backup.BackupDateRangePreset
import com.example.data.backup.BackupExportFilter
import com.example.data.backup.BackupExportScopeMode
import com.example.data.model.VaultMediaItem
import com.example.security.DisguiseMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackupExportScopeSelector(
    filter: BackupExportFilter,
    onFilterChange: (BackupExportFilter) -> Unit,
    allMedia: List<VaultMediaItem>,
    allFolders: List<String>,
    modifier: Modifier = Modifier
) {
    val availableAlbums = remember(allFolders, allMedia) {
        (allFolders + allMedia.map { it.folderName })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val previewItems = remember(filter, allMedia) {
        filter.filterMedia(allMedia)
    }
    val previewBytes = remember(previewItems) {
        previewItems.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
    }
    val mbText = remember(previewBytes) {
        String.format(Locale.US, "%.1f MB", previewBytes / (1024.0 * 1024.0))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.backup_scope_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = VColor.TextPrimary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                BackupExportScopeMode.FULL_VAULT to stringResource(R.string.backup_scope_full),
                BackupExportScopeMode.SELECTED_ALBUMS to stringResource(R.string.backup_scope_albums),
                BackupExportScopeMode.DATE_RANGE to stringResource(R.string.backup_scope_dates)
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = filter.mode == mode,
                    onClick = {
                        Haptics.tick()
                        val initialAlbums = if (mode == BackupExportScopeMode.SELECTED_ALBUMS && filter.selectedAlbums.isEmpty()) {
                            availableAlbums.take(1).toSet()
                        } else filter.selectedAlbums
                        onFilterChange(filter.copy(mode = mode, selectedAlbums = initialAlbums))
                    },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VColor.AccentSolid.copy(alpha = 0.22f),
                        selectedLabelColor = VColor.AccentSolid
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("backup_scope_${mode.name.lowercase(Locale.US)}")
                )
            }
        }

        when (filter.mode) {
            BackupExportScopeMode.SELECTED_ALBUMS -> {
                if (availableAlbums.isEmpty()) {
                    Text(
                        text = stringResource(R.string.backup_scope_no_albums),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableAlbums.forEach { album ->
                            val selected = album in filter.selectedAlbums
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    Haptics.tick()
                                    val next = if (selected) filter.selectedAlbums - album else filter.selectedAlbums + album
                                    onFilterChange(filter.copy(selectedAlbums = next))
                                },
                                label = { Text(album) },
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            )
                        }
                    }
                }
            }
            BackupExportScopeMode.DATE_RANGE -> {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BackupDateRangePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = filter.datePreset == preset,
                            onClick = {
                                Haptics.tick()
                                onFilterChange(filter.copy(datePreset = preset))
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
            }
            BackupExportScopeMode.FULL_VAULT -> Unit
        }

        Text(
            text = stringResource(R.string.backup_scope_estimate, previewItems.size, mbText),
            style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current),
            color = if (previewItems.isEmpty() && filter.mode != BackupExportScopeMode.FULL_VAULT) VColor.Warning else VColor.AccentB
        )
    }
}

@Composable
internal fun RecoveryReadinessCard(
    hasBackup: Boolean,
    isRecoveryVerified: Boolean,
    disguiseMode: DisguiseMode,
    onMarkVerified: () -> Unit,
    onExportNow: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val coverGestureHint = when (disguiseMode) {
        DisguiseMode.CALCULATOR -> stringResource(R.string.recovery_hint_calculator)
        DisguiseMode.NOTES -> stringResource(R.string.recovery_hint_notes)
        DisguiseMode.WEATHER -> stringResource(R.string.recovery_hint_weather)
        DisguiseMode.CLOCK -> stringResource(R.string.recovery_hint_clock)
        DisguiseMode.SIM_SERVICE -> stringResource(R.string.recovery_hint_sim)
    }

    var showPracticeDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recovery_readiness_card"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
        border = BorderStroke(
            Dimens.Border,
            if (isRecoveryVerified && hasBackup) VColor.Success.copy(alpha = 0.45f) else VColor.Warning.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isRecoveryVerified) Icons.Default.CheckCircle else Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (isRecoveryVerified) VColor.Success else VColor.Warning,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.recovery_readiness_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
            }
            Text(
                text = coverGestureHint,
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            Text(
                text = if (hasBackup) stringResource(R.string.recovery_backup_present) else stringResource(R.string.recovery_backup_missing),
                style = MaterialTheme.typography.labelSmall,
                color = if (hasBackup) VColor.Success else VColor.Warning
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        showPracticeDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .testTag("recovery_practice_gesture_button")
                ) {
                    Text(stringResource(R.string.recovery_practice_trigger))
                }
                if (!hasBackup && onExportNow != null) {
                    Spacer(modifier = Modifier.width(2.dp))
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            onExportNow()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("recovery_create_backup_button")
                    ) {
                        Text(stringResource(R.string.recovery_create_backup))
                    }
                }
            }
        }
    }

    if (showPracticeDialog) {
        DisguiseTriggerPracticeDialog(
            disguiseMode = disguiseMode,
            onCompleted = {
                showPracticeDialog = false
                onMarkVerified()
            },
            onDismiss = { showPracticeDialog = false }
        )
    }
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
