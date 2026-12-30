package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewQuilt
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FarGalleryConnectionEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.SortOption
import com.example.viewmodel.TimelineGroupingMode
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
internal fun SettingsGalleryHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val gridColumns by viewModel.gridColumns.collectAsState()
    val isMasonryGrid by viewModel.isMasonryGrid.collectAsState()
    val showGridFilenames by viewModel.showGridFilenames.collectAsState()
    val timelineGroupingMode by viewModel.timelineGroupingMode.collectAsState()
    val isGroupByLength by viewModel.isGroupByLength.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val sortLabel = stringResource(
        when (sortOption) {
            SortOption.DATE_DESC -> R.string.sort_newest
            SortOption.DATE_ASC -> R.string.sort_oldest
            SortOption.NAME_ASC -> R.string.sort_name_az
            SortOption.SIZE_DESC -> R.string.sort_largest
            SortOption.DURATION_DESC -> R.string.sort_longest
            SortOption.DURATION_ASC -> R.string.sort_shortest
        }
    )

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_gallery),
        summary = stringResource(
            R.string.settings_extra_gallery_sum_fmt,
            gridColumns,
            stringResource(if (isMasonryGrid) R.string.settings_extra_masonry else R.string.settings_extra_uniform),
            timelineGroupingMode.name
        ),
        icon = Icons.Default.PhotoLibrary,
        accentColor = VColor.Photos,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_gallery",
        isHighlighted = isHighlighted
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.GridView, contentDescription = null, tint = VColor.AccentSolid)
                Text(stringResource(R.string.settings_extra_grid_cols_fmt, gridColumns), style = MaterialTheme.typography.bodyLarge, color = VColor.TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4, 5).forEach { cols ->
                    FilterChip(
                        selected = gridColumns == cols,
                        onClick = { Haptics.tick(); viewModel.setGridColumns(cols) },
                        label = { Text("${cols}x") },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CalendarViewMonth, contentDescription = null, tint = VColor.AccentSolid)
                Text(stringResource(R.string.settings_extra_timeline_group), style = MaterialTheme.typography.bodyLarge, color = VColor.TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimelineGroupingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = timelineGroupingMode == mode,
                        onClick = { Haptics.tick(); viewModel.setTimelineGroupingMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }
        }

        SettingsSwitchRow(
            title = stringResource(R.string.settings_extra_masonry_title),
            subtitle = stringResource(R.string.settings_extra_masonry_sub),
            checked = isMasonryGrid,
            onCheckedChange = { viewModel.toggleMasonryGrid() },
            icon = Icons.AutoMirrored.Filled.ViewQuilt
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_extra_filenames_title),
            subtitle = stringResource(R.string.settings_extra_filenames_sub),
            checked = showGridFilenames,
            onCheckedChange = { viewModel.toggleGridFilenames() },
            icon = Icons.Default.Title
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_extra_group_videos_title),
            subtitle = stringResource(R.string.settings_extra_group_videos_sub),
            checked = isGroupByLength,
            onCheckedChange = { viewModel.toggleGroupByLength() },
            icon = Icons.Default.Timer
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_extra_default_sort_title),
            subtitle = stringResource(R.string.settings_extra_default_sort_sub),
            icon = Icons.AutoMirrored.Filled.Sort,
            trailingText = sortLabel,
            onClick = {
                val entries = SortOption.entries
                val next = entries[(entries.indexOf(sortOption) + 1) % entries.size]
                viewModel.setSortOption(next)
            }
        )
        val allFolders by viewModel.allFolders.collectAsState()
        FolderPrivacyAndGridCard(folders = allFolders)
        SettingsNavigationButton(
            label = stringResource(R.string.settings_open_gallery),
            icon = Icons.Default.PhotoLibrary,
            onClick = { viewModel.openGalleryTab() },
            modifier = Modifier.testTag("settings_open_gallery_button")
        )
    }
}

@Composable
internal fun SettingsFileManagerHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val fm = viewModel.fileManager
    val isGridView by fm.isGridView.collectAsState()
    val showHiddenDirs by fm.showHiddenDirectories.collectAsState()
    val sortOption by fm.sortOption.collectAsState()
    val dirs by viewModel.vaultDirectories.collectAsState()

    val sortLabel = stringResource(
        when (sortOption) {
            SortOption.DATE_DESC -> R.string.sort_newest
            SortOption.DATE_ASC -> R.string.sort_oldest
            SortOption.NAME_ASC -> R.string.sort_name_az
            SortOption.SIZE_DESC -> R.string.sort_largest
            SortOption.DURATION_DESC -> R.string.sort_longest
            SortOption.DURATION_ASC -> R.string.sort_shortest
        }
    )

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_file_manager),
        summary = stringResource(
            R.string.settings_extra_fm_sum_fmt,
            stringResource(if (isGridView) R.string.settings_extra_grid else R.string.settings_extra_list),
            dirs.size,
            stringResource(if (showHiddenDirs) R.string.settings_extra_hidden_shown else R.string.settings_extra_hidden_masked)
        ),
        icon = Icons.Default.FolderCopy,
        accentColor = VColor.Files,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_file_manager",
        isHighlighted = isHighlighted
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_extra_fm_grid_title),
            subtitle = stringResource(R.string.settings_extra_fm_grid_sub),
            checked = isGridView,
            onCheckedChange = { fm.toggleGridView() },
            icon = Icons.Default.GridView
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_extra_fm_hidden_title),
            subtitle = stringResource(R.string.settings_extra_fm_hidden_sub),
            checked = showHiddenDirs,
            onCheckedChange = { fm.toggleShowHiddenDirectories() },
            icon = Icons.Default.VisibilityOff
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_extra_fm_sort_title),
            subtitle = stringResource(R.string.settings_extra_fm_sort_sub),
            icon = Icons.AutoMirrored.Filled.Sort,
            trailingText = sortLabel,
            onClick = {
                val fmSorts = listOf(SortOption.DATE_DESC, SortOption.DATE_ASC, SortOption.NAME_ASC, SortOption.SIZE_DESC)
                val idx = fmSorts.indexOf(sortOption).coerceAtLeast(0)
                fm.setSortOption(fmSorts[(idx + 1) % fmSorts.size])
            }
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_open_file_manager),
            icon = Icons.Default.FolderOpen,
            onClick = { viewModel.selectTab(VaultTab.FILES) },
            modifier = Modifier.testTag("settings_open_file_manager_button")
        )
    }
}

@Composable
internal fun SettingsFarGalleryHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val connection by viewModel.farGallery.primaryConnection.collectAsState()
    val syncItems by viewModel.farGallery.syncItems.collectAsState()
    val isSyncing by viewModel.farGallery.isSyncing.collectAsState()

    val statusLabel = stringResource(
        when (connection?.status) {
            FarGalleryConnectionEntity.STATUS_CONNECTED ->
                if (connection?.connectionMethod == FarGalleryConnectionEntity.METHOD_ANDROID_SHARE) R.string.settings_extra_fg_share_ready else R.string.settings_extra_fg_saf_conn
            FarGalleryConnectionEntity.STATUS_PAUSED -> R.string.settings_extra_fg_paused
            FarGalleryConnectionEntity.STATUS_PERMISSION_LOST -> R.string.settings_extra_fg_perm_lost
            FarGalleryConnectionEntity.STATUS_SYNCING -> R.string.settings_extra_fg_syncing
            else -> R.string.settings_extra_fg_unconfigured
        }
    )

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_far_gallery),
        summary = stringResource(R.string.settings_extra_fg_sum_fmt, statusLabel, syncItems.size),
        icon = Icons.Default.CloudSync,
        accentColor = VColor.AccentB,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_far_gallery",
        isHighlighted = isHighlighted
    ) {
        val conn = connection
        if (conn != null) {
            SettingsActionRow(
                title = stringResource(R.string.settings_extra_fg_target_title),
                subtitle = "${conn.targetDirectoryPath} • ${conn.targetAlbumName}",
                icon = Icons.Default.FolderOpen,
                trailingText = statusLabel,
                valueColor = if (conn.status == FarGalleryConnectionEntity.STATUS_PERMISSION_LOST) VColor.Warning else VColor.Success,
                onClick = { viewModel.navigateTo(Screen.FarGallery) }
            )
            SettingsSwitchRow(
                title = stringResource(R.string.fg_toggle_photos_title),
                subtitle = stringResource(R.string.settings_extra_fg_photos_sub),
                checked = conn.autoImportPhotos,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(autoImportPhotos = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsSwitchRow(
                title = stringResource(R.string.fg_toggle_videos_title),
                subtitle = stringResource(R.string.settings_extra_fg_videos_sub),
                checked = conn.autoImportVideos,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(autoImportVideos = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsSwitchRow(
                title = stringResource(R.string.fg_toggle_dupes_title),
                subtitle = stringResource(R.string.settings_extra_fg_dupes_sub),
                checked = conn.skipDuplicates,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(skipDuplicates = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsActionRow(
                title = stringResource(if (isSyncing) R.string.settings_extra_fg_syncing_title else R.string.settings_extra_fg_sync_now_title),
                subtitle = stringResource(R.string.settings_extra_fg_sync_now_sub),
                icon = Icons.Default.Sync,
                buttonLabel = stringResource(if (isSyncing) R.string.settings_extra_fg_syncing else R.string.settings_extra_fg_sync_btn),
                onClick = { viewModel.farGallery.syncNow() }
            )
        } else {
            Text(
                text = stringResource(R.string.settings_extra_fg_setup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
        }
        SettingsNavigationButton(
            label = stringResource(R.string.settings_open_far_gallery),
            icon = Icons.Default.CloudSync,
            onClick = { viewModel.navigateTo(Screen.FarGallery) },
            modifier = Modifier.testTag("settings_open_far_gallery_button")
        )
    }
}

@Composable
internal fun SettingsBackupHubSection(
    viewModel: VaultViewModel,
    hasNotificationPermission: Boolean,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onStartEncryptedExport: (
        passphrase: String?,
        includeWalletAndBookmarks: Boolean,
        portableMediaPack: Boolean,
        exportFilter: com.example.data.backup.BackupExportFilter
    ) -> Unit,
    onLaunchImportBackup: () -> Unit,
    isHighlighted: Boolean = false
) {
    var showExportDialog by remember { mutableStateOf(false) }
    val allMedia by viewModel.allMedia.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_backup),
        summary = stringResource(R.string.settings_extra_backup_sum),
        icon = Icons.Default.Restore,
        accentColor = VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_backup",
        isHighlighted = isHighlighted
    ) {
        SettingsBackupSection(
            viewModel = viewModel,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onShowExportDialog = { showExportDialog = true },
            onLaunchImportBackup = onLaunchImportBackup
        )
    }

    if (showExportDialog) {
        PassphraseExportDialog(
            allMedia = allMedia,
            allFolders = allFolders,
            onDismiss = { showExportDialog = false },
            onConfirmExport = { passphrase, includeWallet, portablePack, filter ->
                showExportDialog = false
                onStartEncryptedExport(passphrase, includeWallet, portablePack, filter)
            }
        )
    }
}
