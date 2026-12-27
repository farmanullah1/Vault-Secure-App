package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize

@Composable
internal fun PdfStudioMediaPickerDialog(
    title: String,
    items: List<VaultMediaItem>,
    multiSelect: Boolean,
    initiallySelectedIds: Set<Long>,
    showPhotoThumbnails: Boolean,
    thumbnailGenerator: ThumbnailGenerator?,
    onConfirm: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedIds by remember(initiallySelectedIds) { mutableStateOf(initiallySelectedIds) }

    val filtered = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items
        else items.filter {
            it.fileName.contains(q, ignoreCase = true) ||
                it.folderName.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(title, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.pdf_studio_search_files)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.pdf_studio_clear_search_cd))
                            }
                        }
                    },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = if (items.isEmpty()) {
                            if (showPhotoThumbnails) "No photos available in this vault session."
                            else "No encrypted PDFs found yet. Scan one with Private Camera or import a PDF."
                        } else {
                            "No files match \"$query\"."
                        },
                        color = VColor.TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { "pick_${it.id}" }) { item ->
                            val isSelected = item.id in selectedIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) VColor.AccentContainer else VColor.Surface2,
                                border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (multiSelect) {
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            onConfirm(listOf(item.id))
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Dimens.Touch)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (showPhotoThumbnails) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        ) {
                                            ThumbnailImage(item = item, thumbnailGenerator = thumbnailGenerator)
                                        }
                                    } else {
                                        Icon(
                                            Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = if (isSelected) VColor.AccentSolid else VColor.TextSecondary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.fileName,
                                            color = VColor.TextPrimary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatFileSize(item.fileSizeBytes)} • ${item.folderName}",
                                            color = VColor.TextSecondary,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (multiSelect) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) VColor.AccentSolid else VColor.TextTertiary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (multiSelect) {
                Button(
                    onClick = { onConfirm(selectedIds.toList()) },
                    enabled = selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_studio_picker_confirm")
                ) {
                    Text("Use (${selectedIds.size})")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PdfStudioExportDialog(
    mode: PdfStudioMode,
    suggestedFileName: String,
    availableFolders: List<String>,
    initialFolder: String,
    allowReplaceOriginal: Boolean,
    splitOutputMode: PdfSplitOutputMode,
    defaultWatermarkText: String = "CONFIDENTIAL",
    onConfirm: (fileName: String, folder: String, replaceOriginal: Boolean, watermark: String) -> Unit,
    onDismiss: () -> Unit
) {
    var fileName by remember(suggestedFileName) { mutableStateOf(suggestedFileName) }
    var selectedFolder by remember(initialFolder) { mutableStateOf(initialFolder.ifBlank { "Default" }) }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    var replaceOriginal by remember { mutableStateOf(false) }
    var watermarkEnabled by remember { mutableStateOf(false) }
    var watermarkText by remember(defaultWatermarkText) {
        mutableStateOf(defaultWatermarkText.ifBlank { "CONFIDENTIAL" }.take(40))
    }

    val folders = remember(availableFolders, initialFolder) {
        (listOf("Default", "Documents") + availableFolders + initialFolder)
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            val heading = when (mode) {
                PdfStudioMode.MERGE -> "Export Merged PDF"
                PdfStudioMode.SPLIT -> if (splitOutputMode == PdfSplitOutputMode.PER_PAGE) "Export Split PDFs" else "Export Extracted PDF"
                PdfStudioMode.ORGANIZE -> "Save Organized PDF"
                PdfStudioMode.PHOTOS_TO_PDF -> "Build Encrypted PDF"
            }
            Text(heading, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = {
                        Text(
                            if (mode == PdfStudioMode.SPLIT && splitOutputMode == PdfSplitOutputMode.PER_PAGE)
                                "Filename prefix"
                            else
                                "Output filename"
                        )
                    },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_studio_export_name_input")
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { folderMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                    ) {
                        Text("Folder: $selectedFolder", color = VColor.TextPrimary)
                    }
                    DropdownMenu(
                        expanded = folderMenuExpanded,
                        onDismissRequest = { folderMenuExpanded = false },
                        modifier = Modifier.background(VColor.Surface2)
                    ) {
                        folders.forEach { folder ->
                            DropdownMenuItem(
                                text = { Text(folder) },
                                onClick = {
                                    selectedFolder = folder
                                    folderMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (allowReplaceOriginal) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !replaceOriginal,
                            onClick = { replaceOriginal = false },
                            label = { Text(stringResource(R.string.pdf_studio_save_new_copy)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                        FilterChip(
                            selected = replaceOriginal,
                            onClick = { replaceOriginal = true },
                            label = { Text(stringResource(R.string.pdf_studio_replace_original)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.Danger.copy(alpha = 0.16f),
                                selectedLabelColor = VColor.Danger
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                    if (replaceOriginal) {
                        Text(
                            text = "The original encrypted blob will be shredded and overwritten after verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.Danger
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Diagonal text watermark",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = VColor.TextPrimary
                        )
                        Text(
                            "Subtle stamp centered on each output page",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary
                        )
                    }
                    Switch(checked = watermarkEnabled, onCheckedChange = { watermarkEnabled = it })
                }
                if (watermarkEnabled) {
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it.take(40) },
                        label = { Text(stringResource(R.string.pdf_studio_watermark_label)) },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = PdfStudioHelpers.sanitizePdfOutputName(fileName, suggestedFileName)
                    onConfirm(
                        safeName,
                        selectedFolder,
                        allowReplaceOriginal && replaceOriginal,
                        if (watermarkEnabled) watermarkText else ""
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_studio_export_confirm")
            ) {
                Text(stringResource(R.string.pdf_studio_encrypt_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PdfStudioProgressDialog(
    progress: PdfComposeProgress,
    onCancel: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    AlertDialog(
        onDismissRequest = {},
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_studio_building), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(progress.label, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    color = VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "${(progress.fraction * 100).toInt()}%",
                    fontFamily = mono,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.AccentB
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_studio_cancel_export")
            ) {
                Text(stringResource(R.string.cancel), color = VColor.Danger)
            }
        }
    )
}
