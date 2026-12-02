package com.example.ui.screens.filemanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.health.StorageBreakdown
import com.example.data.model.MediaType
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ActiveTransferState
import com.example.data.repository.DirectoryStats
import com.example.ui.components.StorageAnalyzerCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.FileManagerCategory

data class FileCategoryTileSpec(
    val category: FileManagerCategory,
    val title: String,
    val count: Int,
    val bytes: Long,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun FileManagerHomePane(
    allMedia: List<VaultMediaItem>,
    trashMedia: List<VaultMediaItem>,
    directories: List<VaultDirectoryEntity>,
    directoryStats: Map<Long, DirectoryStats>,
    pinnedDirectoryIds: Set<Long>,
    favoriteDirectoryIds: Set<Long>,
    sources: List<SourceEntity>,
    storageBreakdown: StorageBreakdown,
    transferHistory: List<TransferHistoryEntity>,
    onOpenDirectory: (Long) -> Unit,
    onOpenCategory: (FileManagerCategory) -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenTransferHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filesColor = VColor.Files
    val photosColor = VColor.Photos
    val videosColor = VColor.Videos
    val audioColor = VColor.Audio
    val warningColor = VColor.Warning
    val successColor = VColor.Success
    val accentSolidColor = VColor.AccentSolid
    val textSecondaryColor = VColor.TextSecondary
    val dangerColor = VColor.Danger
    val accentBColor = VColor.AccentB
    val accentAColor = VColor.AccentA

    val categoryTiles = remember(
        allMedia, trashMedia, directories, sources,
        filesColor, photosColor, videosColor, audioColor,
        warningColor, successColor, accentSolidColor, textSecondaryColor,
        dangerColor, accentBColor, accentAColor
    ) {
        val docs = allMedia.filter { FileFormatHelper.isDocumentCategory(it) }
        val images = allMedia.filter { it.mediaType == MediaType.PHOTO.name }
        val videos = allMedia.filter { it.mediaType == MediaType.VIDEO.name }
        val audio = allMedia.filter { it.mediaType == MediaType.AUDIO.name }
        val archives = allMedia.filter { FileFormatHelper.isArchiveCategory(it) }
        val apks = allMedia.filter { FileFormatHelper.isApkCategory(it) }
        val large = FileFormatHelper.computeLargeFiles(allMedia)
        val hiddenDirIds = directories.filter { it.isHidden }.map { it.id }.toSet()
        val hiddenFiles = allMedia.filter {
            it.directoryId in hiddenDirIds || it.fileName.startsWith(".")
        }
        val farGallery = allMedia.filter {
            it.sourceId.equals("far_gallery", true) ||
                it.folderName.equals("Far Gallery", true) ||
                it.folderName.startsWith("Far Gallery/", true)
        }
        val externalItems = allMedia.filter { !it.isEncryptedInternal || it.sourceId != "new" }

        listOf(
            FileCategoryTileSpec(FileManagerCategory.DOCS, "Documents", docs.size, docs.sumOf { it.fileSizeBytes }, Icons.Default.Description, filesColor),
            FileCategoryTileSpec(FileManagerCategory.IMAGES, "Images", images.size, images.sumOf { it.fileSizeBytes }, Icons.Default.Image, photosColor),
            FileCategoryTileSpec(FileManagerCategory.VIDEOS, "Videos", videos.size, videos.sumOf { it.fileSizeBytes }, Icons.Default.Movie, videosColor),
            FileCategoryTileSpec(FileManagerCategory.AUDIO, "Audio", audio.size, audio.sumOf { it.fileSizeBytes }, Icons.Default.Audiotrack, audioColor),
            FileCategoryTileSpec(FileManagerCategory.ARCHIVES, "Archives", archives.size, archives.sumOf { it.fileSizeBytes }, Icons.Default.Archive, warningColor),
            FileCategoryTileSpec(FileManagerCategory.APKS, "APK Files", apks.size, apks.sumOf { it.fileSizeBytes }, Icons.Default.Android, successColor),
            FileCategoryTileSpec(FileManagerCategory.LARGE_FILES, "Large (>10 MB)", large.size, large.sumOf { it.fileSizeBytes }, Icons.Default.Storage, accentSolidColor),
            FileCategoryTileSpec(FileManagerCategory.HIDDEN_FILES, "Hidden Files", hiddenFiles.size, hiddenFiles.sumOf { it.fileSizeBytes }, Icons.Default.VisibilityOff, textSecondaryColor),
            FileCategoryTileSpec(FileManagerCategory.RECENTLY_DELETED, "Trash", trashMedia.size, trashMedia.sumOf { it.fileSizeBytes }, Icons.Default.DeleteOutline, dangerColor),
            FileCategoryTileSpec(FileManagerCategory.EXTERNAL_SOURCES, "SAF Sources (${sources.size})", externalItems.size, externalItems.sumOf { it.fileSizeBytes }, Icons.Default.SdStorage, accentBColor),
            FileCategoryTileSpec(FileManagerCategory.FAR_GALLERY, "Far Gallery", farGallery.size, farGallery.sumOf { it.fileSizeBytes }, Icons.Default.FolderSpecial, accentAColor)
        )
    }

    val pinnedAndFavDirs = remember(directories, pinnedDirectoryIds, favoriteDirectoryIds) {
        directories.filter { it.id in pinnedDirectoryIds || it.id in favoriteDirectoryIds }
    }
    val topLevelDirs = remember(directories) {
        directories.filter { it.parentId == VaultDirectoryEntity.ROOT_ID && !it.isHidden }
            .sortedWith(compareByDescending<VaultDirectoryEntity> { it.isSystemVirtual }.thenBy { it.name })
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("file_manager_home"),
        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StorageAnalyzerCard(
                breakdown = storageBreakdown,
                onOpenHealthClick = onOpenStorageAnalyzer
            )
        }

        item {
            com.example.ui.theme.GlassPanel(
                radius = Dimens.RadiusCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDirectory(VaultDirectoryEntity.ROOT_ID) }
                    .testTag("fm_browse_root_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(VColor.AccentSolid.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Internal Encrypted Storage", fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                        val rootStat = directoryStats[VaultDirectoryEntity.ROOT_ID]
                        Text(
                            text = "${rootStat?.recursiveItemCount ?: allMedia.size} items • ${formatFileSize(rootStat?.recursiveBytes ?: storageBreakdown.totalVaultBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = "Open root directory", tint = VColor.TextSecondary)
                }
            }
        }

        if (pinnedAndFavDirs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pinned & Favorite Locations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pinnedAndFavDirs, key = { it.id }) { dir ->
                            val isPin = dir.id in pinnedDirectoryIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VColor.Surface2,
                                border = BorderStroke(1.dp, VColor.Outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenDirectory(dir.id) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPin) Icons.Default.PushPin else Icons.Default.Star,
                                        contentDescription = null,
                                        tint = VColor.AccentSolid,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(dir.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Categories", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
        }

        items(categoryTiles.chunked(2)) { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { spec ->
                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        color = VColor.Surface1,
                        border = BorderStroke(Dimens.Border, VColor.Outline),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(Dimens.RadiusButton))
                            .clickable { onOpenCategory(spec.category) }
                            .testTag("fm_cat_${spec.category.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(spec.tint.copy(alpha = 0.16f))
                            ) {
                                Icon(spec.icon, contentDescription = null, tint = spec.tint, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${spec.count} • ${formatFileSize(spec.bytes)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (topLevelDirs.isNotEmpty()) {
            item {
                Text("Virtual Folders", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
            }
            items(topLevelDirs, key = { "top_${it.id}" }) { dir ->
                val stat = directoryStats[dir.id]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.Surface1,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenDirectory(dir.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dir.name, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                            Text("${stat?.recursiveItemCount ?: 0} items • ${formatFileSize(stat?.recursiveBytes ?: 0L)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = VColor.TextTertiary)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Activity", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                TextButton(onClick = onOpenTransferHistory) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("History (${transferHistory.size})")
                }
            }
            if (transferHistory.isNotEmpty()) {
                val latest = transferHistory.first()
                Surface(shape = RoundedCornerShape(12.dp), color = VColor.Surface2, border = BorderStroke(1.dp, VColor.Outline)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(latest.title, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${latest.status} • ${latest.processedItems}/${latest.totalItems} • ${formatRelativeTime(latest.startedAt)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun FileManagerBreadcrumbBar(
    trail: List<VaultDirectoryEntity>,
    onSelectDirectory: (Long) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
            .testTag("fm_breadcrumb_bar")
    ) {
        trail.forEachIndexed { idx, dir ->
            if (idx > 0) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
            }
            val isLast = idx == trail.lastIndex
            Text(
                text = dir.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                color = if (isLast) VColor.AccentSolid else VColor.TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectDirectory(dir.id) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun ActiveTransferBanner(
    state: ActiveTransferState?,
    archiveProgress: Triple<Int, Int, String>?,
    onCancel: () -> Unit
) {
    val title = state?.title ?: archiveProgress?.let { "Archive operation (${it.first}/${it.second})" } ?: return
    val currentFile = state?.currentFileName ?: archiveProgress?.third.orEmpty()
    val frac = when {
        state != null && state.totalItems > 0 -> (state.processedItems.toFloat() / state.totalItems).coerceIn(0f, 1f)
        archiveProgress != null && archiveProgress.second > 0 -> (archiveProgress.first.toFloat() / archiveProgress.second).coerceIn(0f, 1f)
        else -> 0f
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                    if (currentFile.isNotBlank()) {
                        Text(currentFile, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (state != null) {
                    TextButton(onClick = onCancel) { Text("Cancel", color = VColor.Danger) }
                }
            }
            LinearProgressIndicator(progress = { frac }, color = VColor.AccentSolid, trackColor = VColor.Surface3, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
fun ExternalSourcePermissionBanner(
    lostSources: List<SourceEntity>,
    onReauthorize: () -> Unit
) {
    if (lostSources.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VColor.Warning.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, VColor.Warning.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = VColor.Warning)
            Column(modifier = Modifier.weight(1f)) {
                Text("External Folder Permission Lost", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                Text("${lostSources.joinToString { it.label }} needs reauthorization.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
            OutlinedButton(onClick = onReauthorize, modifier = Modifier.heightIn(min = 40.dp)) {
                Text("Grant")
            }
        }
    }
}

@Composable
fun FileManagerDirectoryRow(
    directory: VaultDirectoryEntity,
    stats: DirectoryStats?,
    isPinned: Boolean,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onProperties: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface1,
        border = BorderStroke(1.dp, VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .testTag("fm_dir_row_${directory.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(directory.name, fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (isPinned) Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = VColor.AccentSolid, modifier = Modifier.size(13.dp))
                    if (isFavorite) Icon(Icons.Default.Star, contentDescription = "Favorite", tint = VColor.Warning, modifier = Modifier.size(13.dp))
                    if (directory.isHidden) Icon(Icons.Default.VisibilityOff, contentDescription = "Hidden", tint = VColor.TextTertiary, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = "${stats?.recursiveItemCount ?: 0} items • ${formatFileSize(stats?.recursiveBytes ?: 0L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Folder Actions", tint = VColor.TextSecondary)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, modifier = Modifier.background(VColor.Surface2)) {
                    DropdownMenuItem(text = { Text("Properties") }, onClick = { menuExpanded = false; onProperties() })
                    DropdownMenuItem(text = { Text(if (isPinned) "Unpin Location" else "Pin Location") }, onClick = { menuExpanded = false; onTogglePin() })
                    DropdownMenuItem(text = { Text(if (isFavorite) "Remove Favorite" else "Favorite Folder") }, onClick = { menuExpanded = false; onToggleFavorite() })
                    if (directory.fullPath != VaultDirectoryEntity.ROOT_PATH) {
                        DropdownMenuItem(text = { Text(if (directory.isHidden) "Unhide Folder" else "Mark Hidden") }, onClick = { menuExpanded = false; onToggleHidden() })
                    }
                    DropdownMenuItem(text = { Text("Copy Folder") }, onClick = { menuExpanded = false; onCopy() })
                    if (!directory.isSystemVirtual) {
                        DropdownMenuItem(text = { Text("Move Folder") }, onClick = { menuExpanded = false; onMove() })
                        DropdownMenuItem(text = { Text("Rename Folder") }, onClick = { menuExpanded = false; onRename() })
                        DropdownMenuItem(text = { Text("Delete Folder", color = VColor.Danger) }, onClick = { menuExpanded = false; onDelete() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileManagerMediaRow(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onProperties: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kind = remember(item.id, item.fileName, item.mimeType) { FileFormatHelper.classify(item) }
    val badgeColor = when (kind) {
        FileKind.IMAGE -> VColor.Photos
        FileKind.VIDEO -> VColor.Videos
        FileKind.AUDIO -> VColor.Audio
        FileKind.PDF -> VColor.Danger
        FileKind.ZIP, FileKind.ARCHIVE_OTHER -> VColor.Warning
        FileKind.APK -> VColor.Success
        else -> VColor.AccentSolid
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface1,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("fm_file_row_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSelectionMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3)
                ) {
                    if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                ) {
                    Text(kind.shortLabel, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(item.fileName, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}" +
                        if (!item.contentSha256.isNullOrBlank()) " • SHA" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onProperties, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.MoreVert, contentDescription = "File Properties", tint = VColor.TextSecondary)
            }
        }
    }
}
