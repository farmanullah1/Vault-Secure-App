package com.example.ui.screens.filemanager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.VaultMediaItem
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
fun StorageAnalyzerScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val allMedia by viewModel.allMedia.collectAsState()
    val trashMedia by viewModel.trashMedia.collectAsState()
    val directories by viewModel.vaultDirectories.collectAsState()
    val storageBreakdown by viewModel.storageBreakdown.collectAsState()
    val healthReport by viewModel.healthReport.collectAsState()
    val isAuditingHealth by viewModel.isAuditingHealth.collectAsState()
    val duplicateGroups by viewModel.duplicateGroups.collectAsState()

    var showEmptyFoldersDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (healthReport == null) {
            viewModel.runVaultHealthCheck()
        }
    }

    val analysis = remember(allMedia, trashMedia, directories, storageBreakdown) {
        FileFormatHelper.computeDetailedStorageAnalysis(allMedia, trashMedia, directories, storageBreakdown)
    }
    val emptyDirs = remember(directories, allMedia) {
        FileFormatHelper.computeEmptyDirectories(directories, allMedia)
    }

    val deviceUsed = (storageBreakdown.deviceTotalBytes - storageBreakdown.deviceFreeBytes).coerceAtLeast(0L)
    val deviceUsageRatio = if (storageBreakdown.deviceTotalBytes > 0L) {
        (deviceUsed.toFloat() / storageBreakdown.deviceTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    VaultScreenScaffold(
        title = stringResource(R.string.analyzer_title),
        subtitle = stringResource(R.string.analyzer_subtitle),
        onBack = onBack,
        topActions = {
            IconButton(
                onClick = { viewModel.runVaultHealthCheck() },
                enabled = !isAuditingHealth,
                modifier = Modifier.size(Dimens.Touch).testTag("analyzer_refresh_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_storage_refresh_cd), tint = VColor.AccentSolid)
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("storage_analyzer_screen"),
            contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 1: Distinct Device Storage vs Encrypted Vault Storage
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                                Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_storage_device), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            }
                            Text(
                                text = stringResource(R.string.analyzer_free_fmt, formatFileSize(storageBreakdown.deviceFreeBytes)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VColor.AccentA
                            )
                            Text(
                                text = stringResource(R.string.analyzer_total_fmt, formatFileSize(storageBreakdown.deviceTotalBytes)),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                            LinearProgressIndicator(
                                progress = { deviceUsageRatio },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CleaningServices, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                                Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_storage_vault), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            }
                            Text(
                                text = formatFileSize(storageBreakdown.totalVaultBytes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VColor.Success
                            )
                            Text(
                                text = stringResource(R.string.analyzer_active_trash_fmt, allMedia.size, trashMedia.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                            val vaultShare = if (storageBreakdown.deviceTotalBytes > 0L) {
                                (storageBreakdown.totalVaultBytes.toFloat() / storageBreakdown.deviceTotalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LinearProgressIndicator(
                                progress = { vaultShare },
                                color = VColor.Success,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Section 2: Category Usage Breakdown
            item {
                Text(
                    text = stringResource(R.string.analyzer_usage_by_type),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextTertiary
                )
            }

            item {
                val categoryRows = listOf(
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_photos), storageBreakdown.photosBytes, Icons.Default.Photo, VColor.Photos),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_videos), storageBreakdown.videosBytes, Icons.Default.Videocam, VColor.Videos),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_audio), storageBreakdown.audioBytes, Icons.Default.Audiotrack, VColor.Audio),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_docs), analysis.documentsBytes, Icons.Default.Description, VColor.Files),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_archives), analysis.archivesBytes, Icons.Default.Archive, VColor.Warning),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_apks), analysis.apkBytes, Icons.Default.Android, VColor.Success),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_fg_fmt, analysis.farGalleryItemCount), analysis.farGalleryBytes, Icons.Default.Collections, VColor.AccentB),
                    AnalyzerStatRow(stringResource(R.string.analyzer_cat_trash_fmt, trashMedia.size), storageBreakdown.trashBytes, Icons.Default.DeleteOutline, VColor.Danger)
                )
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface1,
                    border = BorderStroke(1.dp, VColor.Outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val maxCategoryBytes = categoryRows.maxOfOrNull { it.bytes }?.coerceAtLeast(1L) ?: 1L
                        categoryRows.forEach { row ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(row.icon, contentDescription = null, tint = row.color, modifier = Modifier.size(16.dp))
                                        Text(row.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = VColor.TextPrimary)
                                    }
                                    Text(formatFileSize(row.bytes), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                                }
                                LinearProgressIndicator(
                                    progress = { (row.bytes.toFloat() / maxCategoryBytes.toFloat()).coerceIn(0f, 1f) },
                                    color = row.color,
                                    trackColor = VColor.Surface2,
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Section 3: Advisory Cleanup & Integrity Suggestions (Never auto-deletes)
            item {
                Text(
                    text = stringResource(R.string.analyzer_advisory_header),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextTertiary
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdvisoryActionCard(
                        icon = Icons.Default.FindInPage,
                        tint = VColor.AccentB,
                        title = stringResource(R.string.analyzer_dupes_title),
                        subtitle = duplicateGroups?.let { groups ->
                            val extra = groups.sumOf { (it.items.size - 1).coerceAtLeast(0) }
                            stringResource(R.string.analyzer_dupes_found_fmt, extra, groups.size)
                        } ?: stringResource(R.string.analyzer_dupes_idle),
                        testTag = "analyzer_duplicates_card",
                        onClick = { viewModel.navigateTo(Screen.Duplicates) }
                    )

                    AdvisoryActionCard(
                        icon = Icons.Default.FolderOff,
                        tint = VColor.Warning,
                        title = stringResource(R.string.analyzer_empty_dirs_fmt, emptyDirs.size),
                        subtitle = stringResource(if (emptyDirs.isEmpty()) R.string.analyzer_empty_dirs_none else R.string.analyzer_empty_dirs_review),
                        testTag = "analyzer_empty_folders_card",
                        onClick = { showEmptyFoldersDialog = true }
                    )

                    AdvisoryActionCard(
                        icon = Icons.Default.HealthAndSafety,
                        tint = VColor.Success,
                        title = stringResource(R.string.analyzer_health_title),
                        subtitle = healthReport?.let { rep ->
                            stringResource(
                                R.string.analyzer_health_summary_fmt,
                                rep.unreferencedBlobNames.size,
                                formatFileSize(rep.unreferencedBlobBytes),
                                rep.brokenUriIds.size
                            )
                        } ?: stringResource(R.string.analyzer_health_scanning),
                        testTag = "analyzer_health_card",
                        onClick = { viewModel.navigateTo(Screen.Diagnostics) }
                    )

                    if (trashMedia.isNotEmpty()) {
                        AdvisoryActionCard(
                            icon = Icons.Default.DeleteOutline,
                            tint = VColor.Danger,
                            title = stringResource(R.string.analyzer_bin_title_fmt, trashMedia.size),
                            subtitle = stringResource(R.string.analyzer_bin_sub_fmt, formatFileSize(storageBreakdown.trashBytes)),
                            testTag = "analyzer_trash_card",
                            onClick = {
                                viewModel.selectTab(VaultTab.TRASH)
                                viewModel.navigateBackOrDefault(Screen.VaultMain)
                            }
                        )
                    }
                }
            }

            // Section 4: Largest Virtual Folders
            if (analysis.largestDirectories.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.analyzer_largest_folders),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextTertiary
                    )
                }
                items(analysis.largestDirectories, key = { "dir_${it.first.id}" }) { (dir, stats) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.fileManager.openDirectory(dir.id)
                                viewModel.navigateTo(Screen.FileManager)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dir.name, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.analyzer_folder_items_fmt, dir.fullPath, stats.recursiveItemCount), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                            }
                            Text(formatFileSize(stats.recursiveBytes), fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VColor.TextTertiary)
                        }
                    }
                }
            }

            // Section 5: Largest Individual Files
            if (analysis.largestFiles.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.analyzer_largest_files_fmt, analysis.largeFileCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextTertiary
                    )
                }
                items(analysis.largestFiles, key = { "file_${it.id}" }) { fileItem ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openAnalyzerFile(fileItem, viewModel) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = null, tint = VColor.Files, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fileItem.fileName, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(fileItem.folderName, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(formatFileSize(fileItem.fileSizeBytes), fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showEmptyFoldersDialog) {
        EmptyFoldersDialog(
            emptyDirs = emptyDirs,
            onDeleteDir = { dirId -> viewModel.fileManager.deleteDirectory(dirId) },
            onDismiss = { showEmptyFoldersDialog = false }
        )
    }
}

private data class AnalyzerStatRow(
    val label: String,
    val bytes: Long,
    val icon: ImageVector,
    val color: Color
)

@Composable
private fun AdvisoryActionCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface1,
        border = BorderStroke(1.dp, VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VColor.TextTertiary)
        }
    }
}

private fun openAnalyzerFile(item: VaultMediaItem, viewModel: VaultViewModel) {
    val kind = FileFormatHelper.classify(item)
    when {
        kind == FileKind.IMAGE -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
        kind == FileKind.VIDEO -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
        kind == FileKind.AUDIO -> {
            viewModel.setActiveAudio(item)
            viewModel.navigateTo(Screen.AudioPlayer(item.id))
        }
        kind == FileKind.NOTE -> viewModel.navigateTo(Screen.NoteViewer(item.id))
        kind == FileKind.PDF -> viewModel.navigateTo(Screen.PdfViewer(item.id))
        kind == FileKind.ZIP -> viewModel.navigateTo(Screen.ZipArchiveViewer(item.id))
        FileFormatHelper.isTextEditable(kind) -> viewModel.navigateTo(Screen.TextFileEditor(item.id))
        else -> viewModel.navigateTo(Screen.FileManager)
    }
}
