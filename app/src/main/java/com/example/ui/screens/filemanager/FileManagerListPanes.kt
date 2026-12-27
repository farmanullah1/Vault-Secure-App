package com.example.ui.screens.filemanager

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.DirectoryStats
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.FileManagerCategory

@Composable
internal fun FileManagerSelectionBar(
    selectedIds: Set<Long>,
    selectedItems: List<VaultMediaItem>,
    activeCategory: FileManagerCategory?,
    visibleItems: List<VaultMediaItem>,
    onRestoreItem: (VaultMediaItem) -> Unit,
    onDeleteItem: (VaultMediaItem) -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onZip: () -> Unit,
    onCompare: (VaultMediaItem, VaultMediaItem) -> Unit,
    onOpenPdfStudio: ((mode: String, ids: List<Long>) -> Unit)? = null,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit
) {
    if (selectedIds.isEmpty()) return
    GlassPanel(
        radius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeCategory == FileManagerCategory.RECENTLY_DELETED) {
                TextButton(onClick = {
                    selectedItems.forEach(onRestoreItem)
                    onClearSelection()
                }) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_restore))
                }
            } else {
                IconButton(onClick = onCopy, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_copy")) {
                    Icon(Icons.Default.ContentCopy, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_copy), tint = VColor.AccentSolid)
                }
                IconButton(onClick = onMove, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_move")) {
                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_move), tint = VColor.AccentSolid)
                }
                IconButton(onClick = onZip, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_zip")) {
                    Icon(Icons.Default.Archive, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_zip), tint = VColor.Warning)
                }
                if (onOpenPdfStudio != null) {
                    val selectedPdfs = selectedItems.filter { FileFormatHelper.classify(it) == FileKind.PDF }
                    val selectedPhotos = selectedItems.filter { it.mediaType == MediaType.PHOTO.name }
                    when {
                        selectedPdfs.size >= 2 -> {
                            IconButton(
                                onClick = {
                                    onOpenPdfStudio("MERGE", selectedPdfs.map { it.id })
                                    onClearSelection()
                                },
                                modifier = Modifier.size(Dimens.Touch).testTag("fm_action_merge_pdfs")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_merge_pdfs), tint = VColor.AccentSolid)
                            }
                        }
                        selectedPdfs.isEmpty() && selectedPhotos.isNotEmpty() -> {
                            IconButton(
                                onClick = {
                                    onOpenPdfStudio("PHOTOS_TO_PDF", selectedPhotos.map { it.id })
                                    onClearSelection()
                                },
                                modifier = Modifier.size(Dimens.Touch).testTag("fm_action_photos_to_pdf")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_photos_to_pdf), tint = VColor.AccentSolid)
                            }
                        }
                    }
                }
                if (selectedItems.size == 2) {
                    IconButton(onClick = { onCompare(selectedItems[0], selectedItems[1]) }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_compare")) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_compare), tint = VColor.AccentB)
                    }
                }
                IconButton(onClick = {
                    selectedItems.forEach(onDeleteItem)
                    onClearSelection()
                }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_delete")) {
                    Icon(Icons.Default.Delete, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_trash), tint = VColor.Danger)
                }
            }
            IconButton(onClick = onSelectAll, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.SelectAll, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_select_all), tint = VColor.TextPrimary)
            }
            IconButton(onClick = onClearSelection, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.Close, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.fm_action_clear_selection), tint = VColor.TextSecondary)
            }
        }
    }
}

@Composable
internal fun FileManagerDirectoryContents(
    childDirs: List<VaultDirectoryEntity>,
    visibleItems: List<VaultMediaItem>,
    isGridView: Boolean,
    dirStats: Map<Long, DirectoryStats>,
    pinnedDirIds: Set<Long>,
    favDirIds: Set<Long>,
    selectedIds: Set<Long>,
    onNewFolder: () -> Unit,
    onImportFiles: () -> Unit,
    onOpenDirectory: (Long) -> Unit,
    onRenameDir: (Long) -> Unit,
    onMoveDir: (Long) -> Unit,
    onCopyDir: (Long) -> Unit,
    onTogglePinDir: (Long) -> Unit,
    onToggleFavDir: (Long) -> Unit,
    onToggleHiddenDir: (VaultDirectoryEntity) -> Unit,
    onDirProperties: (VaultDirectoryEntity) -> Unit,
    onDeleteDir: (Long) -> Unit,
    onOpenItem: (VaultMediaItem) -> Unit,
    onToggleItemSelected: (Long) -> Unit,
    onItemProperties: (VaultMediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (childDirs.isEmpty() && visibleItems.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    com.example.ui.theme.VaultAuroraHalo(
                        pulse = false,
                        modifier = Modifier.size(156.dp)
                    )
                    com.example.ui.components.VaultArtworkImage(
                        resId = com.example.R.drawable.img_storage_radar_minimal_1798368356675,
                        contentDescription = "Empty folder",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .width(176.dp)
                            .height(124.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.fm_empty_folder_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.fm_empty_folder_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onNewFolder, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.file_manager_new_folder))
                    }
                    Button(
                        onClick = onImportFiles,
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.file_manager_import))
                    }
                }
            }
        }
    } else if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 6.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            items(childDirs, key = { "gdir_${it.id}" }, span = { GridItemSpan(2) }) { dir ->
                FileManagerDirectoryRow(
                    directory = dir,
                    stats = dirStats[dir.id],
                    isPinned = dir.id in pinnedDirIds,
                    isFavorite = dir.id in favDirIds,
                    onOpen = { onOpenDirectory(dir.id) },
                    onRename = { onRenameDir(dir.id) },
                    onMove = { onMoveDir(dir.id) },
                    onCopy = { onCopyDir(dir.id) },
                    onTogglePin = { onTogglePinDir(dir.id) },
                    onToggleFavorite = { onToggleFavDir(dir.id) },
                    onToggleHidden = { onToggleHiddenDir(dir) },
                    onProperties = { onDirProperties(dir) },
                    onDelete = { onDeleteDir(dir.id) }
                )
            }
            items(visibleItems, key = { "gfile_${it.id}" }) { item ->
                FileManagerMediaRow(
                    item = item,
                    isSelected = item.id in selectedIds,
                    isSelectionMode = selectedIds.isNotEmpty(),
                    onClick = { onOpenItem(item) },
                    onLongClick = { onToggleItemSelected(item.id) },
                    onProperties = { onItemProperties(item) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            items(childDirs, key = { "dir_${it.id}" }) { dir ->
                FileManagerDirectoryRow(
                    directory = dir,
                    stats = dirStats[dir.id],
                    isPinned = dir.id in pinnedDirIds,
                    isFavorite = dir.id in favDirIds,
                    onOpen = { onOpenDirectory(dir.id) },
                    onRename = { onRenameDir(dir.id) },
                    onMove = { onMoveDir(dir.id) },
                    onCopy = { onCopyDir(dir.id) },
                    onTogglePin = { onTogglePinDir(dir.id) },
                    onToggleFavorite = { onToggleFavDir(dir.id) },
                    onToggleHidden = { onToggleHiddenDir(dir) },
                    onProperties = { onDirProperties(dir) },
                    onDelete = { onDeleteDir(dir.id) }
                )
            }
            items(visibleItems, key = { "file_${it.id}" }) { item ->
                FileManagerMediaRow(
                    item = item,
                    isSelected = item.id in selectedIds,
                    isSelectionMode = selectedIds.isNotEmpty(),
                    onClick = { onOpenItem(item) },
                    onLongClick = { onToggleItemSelected(item.id) },
                    onProperties = { onItemProperties(item) }
                )
            }
        }
    }
}
