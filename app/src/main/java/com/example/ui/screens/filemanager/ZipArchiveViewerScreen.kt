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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.files.ZipEntryInfo
import com.example.data.files.ZipExtractionResult
import com.example.data.files.ZipInspectResult
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileConflictPolicy
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

@Composable
fun ZipArchiveViewerScreen(
    item: VaultMediaItem?,
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val directories by viewModel.vaultDirectories.collectAsState()
    val statsMap by viewModel.directoryStats.collectAsState()
    val archiveProgress by viewModel.fileManager.archiveProgress.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()

    var inspectResult by remember(item?.id) { mutableStateOf<ZipInspectResult?>(null) }
    var isLoading by remember(item?.id) { mutableStateOf(true) }
    var selectedEntryNames by remember(item?.id) { mutableStateOf(setOf<String>()) }
    var showExtractPicker by remember { mutableStateOf(false) }
    var extractAllMode by remember { mutableStateOf(true) }
    var lastExtractionResult by remember { mutableStateOf<ZipExtractionResult?>(null) }

    LaunchedEffect(item?.id, item?.uriString) {
        if (item == null) {
            inspectResult = ZipInspectResult.Error("Archive not found.")
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        inspectResult = viewModel.fileManager.listZipEntries(item)
        isLoading = false
    }

    val successState = inspectResult as? ZipInspectResult.Success
    val fileEntries = remember(successState) {
        successState?.entries?.filter { !it.isDirectory }.orEmpty()
    }
    val totalUncompressed = remember(fileEntries) {
        fileEntries.sumOf { it.uncompressedSize.coerceAtLeast(0L) }
    }

    VaultScreenScaffold(
        title = item?.fileName ?: "ZIP Archive",
        subtitle = when (val res = inspectResult) {
            is ZipInspectResult.Success ->
                "${res.entries.size} entries • ${formatFileSize(totalUncompressed)} uncompressed"
            is ZipInspectResult.Error -> "Cannot inspect archive"
            null -> "Scanning archive..."
        },
        onBack = onBack,
        topActions = {
            if (item != null) {
                IconButton(
                    onClick = {
                        scope.launch {
                            val intent = viewModel.fileManager.buildOpenWithIntent(item)
                            if (intent != null) {
                                runCatching { context.startActivity(intent) }
                                    .onFailure { viewModel.messenger.show("No external app available to open archive") }
                            } else {
                                viewModel.messenger.show("Unable to prepare archive for Open With")
                            }
                        }
                    },
                    modifier = Modifier.size(Dimens.Touch).testTag("zip_open_with_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open With External App", tint = VColor.TextPrimary)
                }
            }
            if (fileEntries.isNotEmpty()) {
                IconButton(
                    onClick = {
                        selectedEntryNames = if (selectedEntryNames.size == fileEntries.size) {
                            emptySet()
                        } else {
                            fileEntries.map { it.name }.toSet()
                        }
                    },
                    modifier = Modifier.size(Dimens.Touch).testTag("zip_select_all_button")
                ) {
                    Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.fm_zip_select_all_cd), tint = VColor.AccentSolid)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("zip_archive_viewer_screen")
        ) {
            archiveProgress?.let { (done, total, label) ->
                Surface(
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Extracting $label ($done/$total)...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary
                        )
                        LinearProgressIndicator(
                            progress = { if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = VColor.AccentSolid)
                        Text(stringResource(R.string.fm_zip_inspecting), color = VColor.TextSecondary)
                    }
                }
            } else {
                when (val res = inspectResult) {
                    is ZipInspectResult.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(Dimens.RadiusCard),
                                color = VColor.Surface1,
                                border = BorderStroke(1.dp, VColor.OutlineStrong)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (res.isPasswordProtected) Icons.Default.Lock else Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = VColor.Warning,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = if (res.isPasswordProtected) "Encrypted / Password-Protected ZIP" else "Archive Error",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = VColor.TextPrimary
                                    )
                                    Text(
                                        text = res.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary
                                    )
                                    if (item != null) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val intent = viewModel.fileManager.buildOpenWithIntent(item)
                                                    if (intent != null) {
                                                        runCatching { context.startActivity(intent) }
                                                            .onFailure { viewModel.messenger.show("No compatible app found") }
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("zip_error_open_with")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Open With External App")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is ZipInspectResult.Success -> {
                        if (res.skippedSuspiciousCount > 0) {
                            Surface(
                                color = VColor.Warning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, VColor.Warning),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = VColor.Warning)
                                    Text(
                                        text = "${res.skippedSuspiciousCount} unsafe traversal path(s) blocked for zip-slip protection.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextPrimary
                                    )
                                }
                            }
                        }

                        lastExtractionResult?.let { extracted ->
                            Surface(
                                color = VColor.Success.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, VColor.Success.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Extracted ${extracted.extractedCount} encrypted file(s) safely into vault storage.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { lastExtractionResult = null }) {
                                        Text(stringResource(R.string.fm_dismiss), color = VColor.Success)
                                    }
                                }
                            }
                        }

                        if (!isDecoyActive && res.entries.isNotEmpty() && item != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        extractAllMode = true
                                        showExtractPicker = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("zip_extract_all_button")
                                ) {
                                    Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.fm_zip_extract_all))
                                }
                                OutlinedButton(
                                    onClick = {
                                        extractAllMode = false
                                        showExtractPicker = true
                                    },
                                    enabled = selectedEntryNames.isNotEmpty(),
                                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("zip_extract_selected_button")
                                ) {
                                    Text(
                                        text = if (selectedEntryNames.isEmpty()) "Select Entries" else "Extract (${selectedEntryNames.size})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (res.entries.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Archive, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(44.dp))
                                    Text(stringResource(R.string.fm_zip_empty), color = VColor.TextSecondary)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    res.entries,
                                    key = { idx, entry -> "${idx}_${entry.name}_${entry.isDirectory}" }
                                ) { _, entry ->
                                    ZipEntryRow(
                                        entry = entry,
                                        isSelected = entry.name in selectedEntryNames,
                                        onToggleSelect = {
                                            if (!entry.isDirectory) {
                                                selectedEntryNames = if (entry.name in selectedEntryNames) {
                                                    selectedEntryNames - entry.name
                                                } else {
                                                    selectedEntryNames + entry.name
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    null -> Unit
                }
            }
        }
    }

    if (showExtractPicker && item != null) {
        DirectoryPickerDialog(
            title = if (extractAllMode) "Extract All Into Folder" else "Extract ${selectedEntryNames.size} Item(s) Into",
            directories = directories,
            statsMap = statsMap,
            onSelectDirectory = { destDir ->
                showExtractPicker = false
                val targetNames = if (extractAllMode) null else selectedEntryNames
                viewModel.fileManager.extractZipArchive(
                    zipItem = item,
                    selectedEntryNames = targetNames,
                    targetDirectory = destDir,
                    conflictPolicy = FileConflictPolicy.KEEP_BOTH
                ) { result ->
                    lastExtractionResult = result
                }
            },
            onCreateDirectory = { parentId, name -> viewModel.fileManager.createDirectory(parentId, name) },
            onDismiss = { showExtractPicker = false }
        )
    }
}

@Composable
private fun ZipEntryRow(
    entry: ZipEntryInfo,
    isSelected: Boolean,
    onToggleSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) VColor.AccentContainer else VColor.Surface1,
        border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !entry.isDirectory, onClick = onToggleSelect)
            .testTag("zip_entry_${entry.name}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!entry.isDirectory) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() }
                )
            } else {
                Spacer(Modifier.width(10.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (entry.isDirectory) VColor.AccentSolid else VColor.Files).copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                    contentDescription = null,
                    tint = if (entry.isDirectory) VColor.AccentSolid else VColor.Files,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeInfo = if (entry.isDirectory) {
                    "Directory"
                } else {
                    val uncomp = if (entry.uncompressedSize >= 0L) formatFileSize(entry.uncompressedSize) else "Unknown size"
                    val comp = if (entry.compressedSize >= 0L) " (${formatFileSize(entry.compressedSize)} packed)" else ""
                    "$uncomp$comp"
                }
                Text(
                    text = sizeInfo,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
            }
        }
    }
}
