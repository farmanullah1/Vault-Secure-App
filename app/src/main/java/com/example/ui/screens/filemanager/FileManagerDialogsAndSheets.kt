package com.example.ui.screens.filemanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.DirectoryStats
import com.example.data.repository.FileConflictPolicy
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.PendingTransferConflict

@Composable
fun DirectoryPickerDialog(
    title: String,
    directories: List<VaultDirectoryEntity>,
    statsMap: Map<Long, DirectoryStats>,
    excludedDirectoryIds: Set<Long> = emptySet(),
    onSelectDirectory: (VaultDirectoryEntity) -> Unit,
    onCreateDirectory: (parentId: Long?, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var showNewFolderField by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val selectable = remember(directories, excludedDirectoryIds) {
        directories.filter { it.id !in excludedDirectoryIds }.sortedBy { it.fullPath }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(title, color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showNewFolderField) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("New root folder") },
                            singleLine = true,
                            colors = VaultThemeDefaults.outlinedTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newFolderName.isNotBlank()) {
                                    onCreateDirectory(VaultDirectoryEntity.ROOT_ID, newFolderName.trim())
                                    newFolderName = ""
                                    showNewFolderField = false
                                }
                            },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) { Text("Create") }
                    }
                } else {
                    TextButton(onClick = { showNewFolderField = true }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Folder in Root")
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(selectable, key = { it.id }) { dir ->
                        val stat = statsMap[dir.id]
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectDirectory(dir) }
                                .testTag("dir_pick_${dir.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dir.name, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${dir.fullPath} • ${stat?.recursiveItemCount ?: 0} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
fun TransferConflictDialog(
    conflictState: PendingTransferConflict,
    onResolve: (FileConflictPolicy) -> Unit,
    onDismiss: () -> Unit
) {
    val first = conflictState.conflicts.firstOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = VColor.Warning)
                Text("${conflictState.conflicts.size} Name Conflict(s)", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Destination '${conflictState.targetDirectory.fullPath}' already has items with matching names.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                if (first != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VColor.Surface2,
                        border = BorderStroke(1.dp, VColor.Outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(first.sourceItem.fileName, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            Text("Incoming: ${formatFileSize(first.sourceItem.fileSizeBytes)} • ${formatRelativeTime(first.sourceItem.dateAdded)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                            Text("Existing: ${formatFileSize(first.existingTarget.fileSizeBytes)} • ${formatRelativeTime(first.existingTarget.dateAdded)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onResolve(FileConflictPolicy.KEEP_BOTH) },
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("conflict_keep_both")
                    ) { Text("Keep Both (Safe Rename)") }
                    OutlinedButton(
                        onClick = { onResolve(FileConflictPolicy.REPLACE) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("conflict_replace")
                    ) { Text("Replace (Move Old to Trash)", color = VColor.Danger) }
                    OutlinedButton(
                        onClick = { onResolve(FileConflictPolicy.SKIP) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("conflict_skip")
                    ) { Text("Skip Conflicting") }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = VColor.TextSecondary) }
        }
    )
}

@Composable
fun FileCompareDialog(
    first: VaultMediaItem,
    second: VaultMediaItem,
    onComputeSha256: suspend (VaultMediaItem) -> String?,
    onDismiss: () -> Unit
) {
    var shaA by remember(first.id) { mutableStateOf(first.contentSha256) }
    var shaB by remember(second.id) { mutableStateOf(second.contentSha256) }

    LaunchedEffect(first.id, second.id) {
        if (shaA.isNullOrBlank()) shaA = onComputeSha256(first)
        if (shaB.isNullOrBlank()) shaB = onComputeSha256(second)
    }

    val identicalBytes = !shaA.isNullOrBlank() && shaA == shaB
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = VColor.AccentSolid)
                Text("Compare Files", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (identicalBytes) VColor.Success.copy(alpha = 0.14f) else VColor.Surface2,
                    border = BorderStroke(1.dp, if (identicalBytes) VColor.Success else VColor.Outline)
                ) {
                    Text(
                        text = when {
                            shaA.isNullOrBlank() || shaB.isNullOrBlank() -> "Computing SHA-256 digests..."
                            identicalBytes -> "Exact content match (identical SHA-256 checksums)"
                            else -> "Different file contents (SHA-256 digests differ)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                CompareColumnCard("File A", first, shaA)
                CompareColumnCard("File B", second, shaB)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = VColor.AccentSolid) }
        }
    )
}

@Composable
private fun CompareColumnCard(tag: String, item: VaultMediaItem, sha: String?) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, VColor.Outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("$tag: ${item.fileName}", fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.mimeType} • ${formatFileSize(item.fileSizeBytes)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
            Text("Folder: ${item.folderName} • ${formatRelativeTime(item.dateAdded)}", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
            Text(
                text = "SHA-256: ${sha?.take(24)?.plus("…") ?: "pending"}",
                fontFamily = LocalMonoFontFamily.current,
                fontSize = 10.sp,
                color = VColor.TextSecondary
            )
        }
    }
}

@Composable
fun DirectoryPropertiesDialog(
    directory: VaultDirectoryEntity,
    stats: DirectoryStats?,
    isPinned: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(directory.name, color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PropLine("Virtual Path", directory.fullPath)
                PropLine("Kind", if (directory.isSystemVirtual) "System Virtual Folder" else "User Virtual Folder")
                PropLine("Direct Items", "${stats?.directItemCount ?: 0}")
                PropLine("Recursive Items", "${stats?.recursiveItemCount ?: 0}")
                PropLine("Subfolders", "${stats?.childDirCount ?: 0}")
                PropLine("Direct Size", formatFileSize(stats?.directBytes ?: 0L))
                PropLine("Recursive Size", formatFileSize(stats?.recursiveBytes ?: 0L))
                PropLine("Hidden", if (directory.isHidden) "Yes" else "No")
                PropLine("Pinned / Favorite", "${if (isPinned) "Pinned" else "Unpinned"} • ${if (isFavorite) "Favorite" else "Standard"}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = VColor.AccentSolid) }
        }
    )
}

@Composable
fun EmptyFoldersDialog(
    emptyDirs: List<VaultDirectoryEntity>,
    onDeleteDir: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.FolderOff, contentDescription = null, tint = VColor.AccentSolid)
                Text("Empty Folders (${emptyDirs.size})", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            if (emptyDirs.isEmpty()) {
                Text("No empty custom folders were found.", color = VColor.TextSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Advisory cleanup: select a folder below to delete it manually.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(emptyDirs, key = { it.id }) { dir ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(VColor.Surface2).padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dir.name, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                                    Text(dir.fullPath, style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                                }
                                IconButton(onClick = { onDeleteDir(dir.id) }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${dir.name}", tint = VColor.Danger)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = VColor.AccentSolid) }
        }
    )
}

@Composable
fun FileTextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(title, color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("fm_dialog_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}
