package com.example.ui.screens.filemanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.ApkPackageMetadata
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.files.PdfQuickProperties
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.DirectoryStats
import com.example.data.repository.FileConflictPolicy
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.PendingTransferConflict
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilePropertiesSheet(
    item: VaultMediaItem,
    directoryPath: String,
    linkedAlbums: List<String>,
    onComputeSha256: suspend (VaultMediaItem) -> String?,
    onInspectApk: suspend (VaultMediaItem) -> ApkPackageMetadata?,
    onInspectPdf: suspend (VaultMediaItem) -> PdfQuickProperties?,
    onCopyText: (label: String, value: String) -> Unit,
    onOpenWithExternal: (VaultMediaItem) -> Unit,
    onExportCopy: (VaultMediaItem) -> Unit,
    onRename: (VaultMediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val kind = remember(item.id, item.fileName, item.mimeType) { FileFormatHelper.classify(item) }
    var sha256 by remember(item.id, item.contentSha256) { mutableStateOf(item.contentSha256) }
    var isHashing by remember { mutableStateOf(false) }
    var apkMeta by remember(item.id) { mutableStateOf<ApkPackageMetadata?>(null) }
    var pdfProps by remember(item.id) { mutableStateOf<PdfQuickProperties?>(null) }
    var showOpenWithWarning by remember { mutableStateOf(false) }

    LaunchedEffect(item.id, kind) {
        if (kind == FileKind.APK) apkMeta = onInspectApk(item)
        if (kind == FileKind.PDF) pdfProps = onInspectPdf(item)
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 28.dp)
                .testTag("file_properties_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${kind.shortLabel} • ${formatFileSize(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Properties", tint = VColor.TextSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PropLine("Virtual Path", directoryPath)
                    PropLine("Extension", FileFormatHelper.extensionOf(item.fileName).ifBlank { "None" }.uppercase())
                    PropLine("MIME Type", item.mimeType.ifBlank { "application/octet-stream" })
                    PropLine("Size", "${formatFileSize(item.fileSizeBytes)} (${item.fileSizeBytes} bytes)")
                    PropLine("Storage", if (item.isEncryptedInternal) "AES-256-GCM Encrypted Blob" else "Linked Source URI")
                    PropLine("Added", DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.dateAdded)))
                    if (item.lastViewedAt > 0L) PropLine("Last Viewed", formatRelativeTime(item.lastViewedAt))
                    if (item.lastPlayedAt > 0L) PropLine("Last Played", formatRelativeTime(item.lastPlayedAt))
                    if (item.width > 0 && item.height > 0) PropLine("Dimensions", "${item.width} × ${item.height}")
                    if (item.originalDirectory.isNotBlank()) PropLine("Origin", item.originalDirectory)
                }
            }

            if (apkMeta != null) {
                val meta = apkMeta!!
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.AccentSolid.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Android, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                            Text("APK Package Metadata", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                        }
                        PropLine("App Name", meta.appLabel)
                        PropLine("Package", meta.packageName)
                        PropLine("Version", "${meta.versionName} (${meta.versionCode})")
                        meta.minSdk?.let { PropLine("Min SDK", "API $it") }
                        meta.targetSdk?.let { PropLine("Target SDK", "API $it") }
                        PropLine("Permissions", "${meta.permissionsCount} declared")
                        Text(
                            text = "APK installation uses Android's system handler via Open With after confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }

            if (pdfProps != null) {
                val props = pdfProps!!
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.Outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(18.dp))
                            Text("PDF Properties", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                        }
                        PropLine("Pages", "${props.pageCount}")
                        if (props.firstPageWidthPt > 0 && props.firstPageHeightPt > 0) {
                            PropLine("Page Size", "${props.firstPageWidthPt} × ${props.firstPageHeightPt} pt")
                        }
                    }
                }
            }

            if (kind == FileKind.ARCHIVE_OTHER || kind == FileKind.OFFICE_DOC || kind == FileKind.OTHER) {
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusButton),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.Outline)
                ) {
                    Text(
                        text = "Built-in preview is limited to file properties and SHA-256 verification for this format. Use Open With to view or edit in an installed app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // SHA-256 Checksum Tool
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Text("SHA-256 Checksum", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                    }
                    if (!sha256.isNullOrBlank()) {
                        Text(
                            text = sha256!!,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = VColor.TextSecondary
                        )
                        OutlinedButton(
                            onClick = { onCopyText("SHA-256", sha256!!) },
                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("copy_sha256_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy SHA-256")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (!isHashing) {
                                    isHashing = true
                                    scope.launch {
                                        sha256 = onComputeSha256(item)
                                        isHashing = false
                                    }
                                }
                            },
                            enabled = !isHashing,
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("compute_sha256_button")
                        ) {
                            if (isHashing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Hashing...")
                            } else {
                                Text("Compute SHA-256")
                            }
                        }
                    }
                }
            }

            if (linkedAlbums.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Album Collections", style = MaterialTheme.typography.labelMedium, color = VColor.TextTertiary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        linkedAlbums.distinct().forEach { albumName ->
                            AssistChip(onClick = {}, label = { Text(albumName, fontSize = 11.sp) })
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onDismiss(); onRename(item) },
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("prop_rename_button")
                ) {
                    Text("Rename")
                }
                OutlinedButton(
                    onClick = { onDismiss(); onExportCopy(item) },
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("prop_export_button")
                ) {
                    Text("Export Copy")
                }
            }

            Button(
                onClick = { showOpenWithWarning = true },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("prop_open_with_button")
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open With External App")
            }
        }
    }

    if (showOpenWithWarning) {
        AlertDialog(
            onDismissRequest = { showOpenWithWarning = false },
            containerColor = VColor.Surface1,
            title = { Text("Open Outside Vault?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Decrypts a short-lived FileProvider copy of '${item.fileName}' so another app can open it. Cached copies are wiped when the vault locks.",
                    color = VColor.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOpenWithWarning = false
                        onDismiss()
                        onOpenWithExternal(item)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showOpenWithWarning = false }, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PropLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VColor.TextTertiary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = VColor.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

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
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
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
                Icon(Icons.Default.CompareArrows, contentDescription = null, tint = VColor.AccentSolid)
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
                fontFamily = FontFamily.Monospace,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferHistorySheet(
    history: List<TransferHistoryEntity>,
    onClearFinished: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.History, contentDescription = null, tint = VColor.AccentSolid)
                    Text("Transfer History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearFinished) { Text("Clear Finished", color = VColor.AccentSolid) }
                }
            }
            if (history.isEmpty()) {
                Text("No file transfers recorded yet.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history, key = { it.operationId }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.title, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(
                                        text = entry.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (entry.status) {
                                            TransferHistoryEntity.STATUS_COMPLETED -> VColor.Success
                                            TransferHistoryEntity.STATUS_FAILED -> VColor.Danger
                                            else -> VColor.Warning
                                        }
                                    )
                                }
                                Text(
                                    text = "${entry.processedItems}/${entry.totalItems} items • ${formatFileSize(entry.processedBytes)} • ${formatRelativeTime(entry.startedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextSecondary
                                )
                                if (entry.errorMessage.isNotBlank()) {
                                    Text(entry.errorMessage, style = MaterialTheme.typography.labelSmall, color = VColor.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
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
