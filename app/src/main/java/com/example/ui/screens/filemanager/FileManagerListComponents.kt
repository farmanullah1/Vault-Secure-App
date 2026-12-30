package com.example.ui.screens.filemanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.SourceEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ActiveTransferState
import com.example.data.repository.DirectoryStats
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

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
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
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
    val title = state?.title ?: archiveProgress?.let { stringResource(R.string.fm_archive_op_fmt, it.first, it.second) } ?: return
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
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel), color = VColor.Danger) }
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
                Text(stringResource(R.string.fm_ext_perm_lost_title), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                Text(stringResource(R.string.fm_ext_perm_lost_desc_fmt, lostSources.joinToString { it.label }), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
            OutlinedButton(onClick = onReauthorize, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.fm_action_grant))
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
                    if (isPinned) Icon(Icons.Default.PushPin, contentDescription = stringResource(R.string.fm_pinned_cd), tint = VColor.AccentSolid, modifier = Modifier.size(13.dp))
                    if (isFavorite) Icon(Icons.Default.Star, contentDescription = stringResource(R.string.photo_favorite_cd), tint = VColor.Warning, modifier = Modifier.size(13.dp))
                    if (directory.isHidden) Icon(Icons.Default.VisibilityOff, contentDescription = stringResource(R.string.fm_hidden_cd), tint = VColor.TextTertiary, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = stringResource(R.string.fm_dir_stats_fmt, stats?.recursiveItemCount ?: 0, formatFileSize(stats?.recursiveBytes ?: 0L)),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.fm_folder_actions_cd), tint = VColor.TextSecondary)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, modifier = Modifier.background(VColor.Surface2)) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.fm_action_properties)) }, onClick = { menuExpanded = false; onProperties() })
                    DropdownMenuItem(text = { Text(stringResource(if (isPinned) R.string.fm_action_unpin else R.string.fm_action_pin)) }, onClick = { menuExpanded = false; onTogglePin() })
                    DropdownMenuItem(text = { Text(stringResource(if (isFavorite) R.string.fm_action_unfavorite_folder else R.string.fm_action_favorite_folder)) }, onClick = { menuExpanded = false; onToggleFavorite() })
                    if (directory.fullPath != VaultDirectoryEntity.ROOT_PATH) {
                        DropdownMenuItem(text = { Text(stringResource(if (directory.isHidden) R.string.fm_action_unhide_folder else R.string.fm_action_hide_folder)) }, onClick = { menuExpanded = false; onToggleHidden() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.fm_action_copy_folder)) }, onClick = { menuExpanded = false; onCopy() })
                    if (!directory.isSystemVirtual) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.fm_action_move_folder)) }, onClick = { menuExpanded = false; onMove() })
                        DropdownMenuItem(text = { Text(stringResource(R.string.fm_action_rename_folder)) }, onClick = { menuExpanded = false; onRename() })
                        DropdownMenuItem(text = { Text(stringResource(R.string.fm_action_delete_folder), color = VColor.Danger) }, onClick = { menuExpanded = false; onDelete() })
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
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.fm_file_properties_cd), tint = VColor.TextSecondary)
            }
        }
    }
}
