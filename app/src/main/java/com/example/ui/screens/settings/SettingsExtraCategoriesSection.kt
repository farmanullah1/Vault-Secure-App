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

    val sortLabel = when (sortOption) {
        SortOption.DATE_DESC -> "Newest First"
        SortOption.DATE_ASC -> "Oldest First"
        SortOption.NAME_ASC -> "Name (A–Z)"
        SortOption.SIZE_DESC -> "Largest First"
        SortOption.DURATION_DESC -> "Longest First"
        SortOption.DURATION_ASC -> "Shortest First"
    }

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_gallery),
        summary = "${gridColumns} cols • ${if (isMasonryGrid) "Masonry" else "Uniform"} • ${timelineGroupingMode.name}",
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
                Text("Grid Columns ($gridColumns)", style = MaterialTheme.typography.bodyLarge, color = VColor.TextPrimary)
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
                Text("Timeline Date Grouping", style = MaterialTheme.typography.bodyLarge, color = VColor.TextPrimary)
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
            title = "Masonry Asymmetric Layout",
            subtitle = "Preserve natural photo & video aspect ratios inside Gallery grids",
            checked = isMasonryGrid,
            onCheckedChange = { viewModel.toggleMasonryGrid() },
            icon = Icons.AutoMirrored.Filled.ViewQuilt
        )
        SettingsSwitchRow(
            title = "Show Filenames on Thumbnails",
            subtitle = "Display concise filename labels beneath Gallery tiles",
            checked = showGridFilenames,
            onCheckedChange = { viewModel.toggleGridFilenames() },
            icon = Icons.Default.Title
        )
        SettingsSwitchRow(
            title = "Group Videos by Duration",
            subtitle = "Organize video lists into Short, Medium, and Long sections",
            checked = isGroupByLength,
            onCheckedChange = { viewModel.toggleGroupByLength() },
            icon = Icons.Default.Timer
        )
        SettingsActionRow(
            title = "Default Gallery Sort",
            subtitle = "Tap to cycle active Gallery sort order",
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

    val sortLabel = when (sortOption) {
        SortOption.DATE_DESC -> "Newest First"
        SortOption.DATE_ASC -> "Oldest First"
        SortOption.NAME_ASC -> "Name (A–Z)"
        SortOption.SIZE_DESC -> "Largest First"
        SortOption.DURATION_DESC -> "Longest First"
        SortOption.DURATION_ASC -> "Shortest First"
    }

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_file_manager),
        summary = "${if (isGridView) "Grid" else "List"} View • ${dirs.size} folders • ${if (showHiddenDirs) "Hidden Shown" else "Hidden Masked"}",
        icon = Icons.Default.FolderCopy,
        accentColor = VColor.Files,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_file_manager",
        isHighlighted = isHighlighted
    ) {
        SettingsSwitchRow(
            title = "Default File Manager Grid View",
            subtitle = "Switch between compact visual cards and dense detail rows",
            checked = isGridView,
            onCheckedChange = { fm.toggleGridView() },
            icon = Icons.Default.GridView
        )
        SettingsSwitchRow(
            title = "Show Hidden Vault Directories",
            subtitle = "Reveal dot-prefixed and hidden virtual folders inside Files",
            checked = showHiddenDirs,
            onCheckedChange = { fm.toggleShowHiddenDirectories() },
            icon = Icons.Default.VisibilityOff
        )
        SettingsActionRow(
            title = "Default File Sort Order",
            subtitle = "Tap to cycle sorting in Private File Manager",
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

    val statusLabel = when (connection?.status) {
        FarGalleryConnectionEntity.STATUS_CONNECTED ->
            if (connection?.connectionMethod == FarGalleryConnectionEntity.METHOD_ANDROID_SHARE) "Share Import Ready" else "SAF Connected"
        FarGalleryConnectionEntity.STATUS_PAUSED -> "Paused"
        FarGalleryConnectionEntity.STATUS_PERMISSION_LOST -> "Permission Lost"
        FarGalleryConnectionEntity.STATUS_SYNCING -> "Syncing..."
        else -> "Not Configured"
    }

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_far_gallery),
        summary = "$statusLabel • ${syncItems.size} tracked import(s)",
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
                title = "Target Vault Folder & Album",
                subtitle = "${conn.targetDirectoryPath} • Album: ${conn.targetAlbumName}",
                icon = Icons.Default.FolderOpen,
                trailingText = statusLabel,
                valueColor = if (conn.status == FarGalleryConnectionEntity.STATUS_PERMISSION_LOST) VColor.Warning else VColor.Success,
                onClick = { viewModel.navigateTo(Screen.FarGallery) }
            )
            SettingsSwitchRow(
                title = "Auto-Import Photos",
                subtitle = "Copy & encrypt photos into internal AES-256 blobs",
                checked = conn.autoImportPhotos,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(autoImportPhotos = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsSwitchRow(
                title = "Auto-Import Videos",
                subtitle = "Copy & encrypt video clips with SHA-256 deduplication",
                checked = conn.autoImportVideos,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(autoImportVideos = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsSwitchRow(
                title = "Skip Exact SHA-256 Duplicates",
                subtitle = "Prevent duplicate vault blobs across SAF and Share imports",
                checked = conn.skipDuplicates,
                onCheckedChange = { viewModel.farGallery.updatePreferences(conn.copy(skipDuplicates = it, updatedAt = System.currentTimeMillis())) }
            )
            SettingsActionRow(
                title = if (isSyncing) "Syncing Far-Gallery..." else "Run Far-Gallery Sync Now",
                subtitle = "Scan linked SAF folder for new files without modifying originals",
                icon = Icons.Default.Sync,
                buttonLabel = if (isSyncing) "Syncing" else "Sync",
                onClick = { viewModel.farGallery.syncNow() }
            )
        } else {
            Text(
                text = "Link a Far-Gallery folder via Storage Access Framework (SAF) or use Android Share Import for encrypted, SHA-256 deduplicated sync.",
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
        summary = "VBK2 / .vaultpack PBKDF2 + AES-256-GCM archives & dry-run verification",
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
