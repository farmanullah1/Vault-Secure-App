package com.example.ui.screens.filemanager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.VaultMediaItem
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

/**
 * Built-in viewer & safe encrypted editor for TXT, MD, JSON (pretty formatter + syntax validation),
 * CSV (table grid + raw view), XML (well-formedness validation), and NOTES.
 */
@Composable
fun TextFileViewerScreen(
    item: VaultMediaItem?,
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fm = viewModel.fileManager

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var originalText by remember { mutableStateOf("") }
    var draftText by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showStructuredView by remember { mutableStateOf(true) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val kind = remember(item?.id, item?.fileName, item?.mimeType) {
        item?.let { FileFormatHelper.classify(it) } ?: FileKind.TEXT
    }
    val isDirty = isEditing && draftText != originalText

    LaunchedEffect(item?.id, item?.uriString) {
        if (item == null) {
            loadError = "File record not found"
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        val res = fm.readTextContent(item)
        res.onSuccess { txt ->
            originalText = txt
            draftText = txt
            isLoading = false
        }.onFailure { err ->
            loadError = err.message ?: "Unable to read encrypted text file"
            isLoading = false
        }
    }

    BackHandler {
        when {
            isDirty -> showDiscardConfirm = true
            isEditing -> isEditing = false
            else -> onBack()
        }
    }

    val jsonValidation = remember(draftText, kind) {
        if (kind == FileKind.JSON) FileFormatHelper.formatPrettyJson(draftText) else draftText to null
    }
    val xmlValidation = remember(draftText, kind) {
        if (kind == FileKind.XML) FileFormatHelper.validateXmlWellFormed(draftText) else true to null
    }
    val csvRows = remember(draftText, kind, showStructuredView) {
        if (kind == FileKind.CSV && showStructuredView) FileFormatHelper.parseCsvRows(draftText) else emptyList()
    }

    VaultScreenScaffold(
        title = item?.fileName ?: "Text Viewer",
        subtitle = "${kind.shortLabel} • ${if (isEditing) "Editing (unsaved)" else "Encrypted View"}",
        onBack = {
            if (isDirty) showDiscardConfirm = true else onBack()
        },
        topActions = {
            if (item != null && !isLoading && loadError == null) {
                if (kind == FileKind.JSON || kind == FileKind.CSV) {
                    IconButton(onClick = { showStructuredView = !showStructuredView }, modifier = Modifier.size(Dimens.Touch).testTag("text_format_toggle")) {
                        Icon(
                            imageVector = if (kind == FileKind.CSV) Icons.Default.TableChart else Icons.Default.Code,
                            contentDescription = "Toggle Formatted View",
                            tint = if (showStructuredView) VColor.AccentSolid else VColor.TextSecondary
                        )
                    }
                }
                if (!isEditing) {
                    IconButton(onClick = { isEditing = true }, modifier = Modifier.size(Dimens.Touch).testTag("text_edit_button")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit File", tint = VColor.AccentSolid)
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (!isSaving) {
                                isSaving = true
                                scope.launch {
                                    val res = fm.saveEditedTextFile(item, draftText)
                                    isSaving = false
                                    if (res.isSuccess) {
                                        originalText = draftText
                                        isEditing = false
                                    }
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.size(Dimens.Touch).testTag("text_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save Encrypted", tint = VColor.Success)
                    }
                }
                Box {
                    IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More actions", tint = VColor.TextPrimary)
                    }
                    DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                        if (isEditing && kind == FileKind.JSON && jsonValidation.second == null) {
                            DropdownMenuItem(
                                text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_text_format_json)) },
                                leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                                onClick = {
                                    draftText = jsonValidation.first
                                    showOverflowMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_text_open_external)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                scope.launch {
                                    fm.buildOpenWithIntent(item)?.let { intent ->
                                        runCatching { context.startActivity(intent) }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) {
        val errText = loadError
        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VColor.AccentSolid)
            }
            errText != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(44.dp))
                    Text(errText, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                    OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = Dimens.Touch)) { Text("Back") }
                }
            }
            else -> Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)) {
                // Format Validation Banner for JSON & XML
                if (kind == FileKind.JSON) {
                    ValidationStatusPill(
                        isValid = jsonValidation.second == null,
                        validText = "Valid JSON",
                        errorText = jsonValidation.second ?: "Invalid JSON"
                    )
                    Spacer(Modifier.height(8.dp))
                } else if (kind == FileKind.XML) {
                    ValidationStatusPill(
                        isValid = xmlValidation.first,
                        validText = "Well-formed XML",
                        errorText = xmlValidation.second ?: "Malformed XML"
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (isEditing) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = LocalMonoFontFamily.current, color = VColor.TextPrimary),
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.weight(1f).fillMaxWidth().testTag("text_editor_field")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { draftText = originalText; isEditing = false },
                            modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (!isSaving && item != null) {
                                    isSaving = true
                                    scope.launch {
                                        val res = fm.saveEditedTextFile(item, draftText)
                                        isSaving = false
                                        if (res.isSuccess) {
                                            originalText = draftText
                                            isEditing = false
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                            modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch)
                        ) { Text(if (isSaving) "Encrypting..." else "Save Safely") }
                    }
                } else if (kind == FileKind.CSV && showStructuredView) {
                    CsvTablePreview(rows = csvRows, modifier = Modifier.weight(1f).fillMaxWidth())
                } else {
                    val displayContent = when {
                        kind == FileKind.JSON && showStructuredView && jsonValidation.second == null -> jsonValidation.first
                        else -> draftText
                    }
                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        color = VColor.Surface1,
                        border = BorderStroke(Dimens.Border, VColor.Outline),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = displayContent.ifEmpty { "(Empty file)" },
                                fontFamily = LocalMonoFontFamily.current,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = if (displayContent.isEmpty()) VColor.TextTertiary else VColor.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = VColor.Surface1,
            title = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_text_discard_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your edits haven't been saved to encrypted storage yet.",
                    color = VColor.TextSecondary,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(
                    onClick = { showDiscardConfirm = false; onBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = contrastingOnColor(VColor.Danger))
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_text_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_text_keep_editing), color = VColor.TextSecondary) }
            }
        )
    }
}

@Composable
private fun ValidationStatusPill(isValid: Boolean, validText: String, errorText: String) {
    val tint = if (isValid) VColor.Success else VColor.Warning
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isValid) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isValid) validText else errorText,
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CsvTablePreview(rows: List<List<String>>, modifier: Modifier = Modifier) {
    if (rows.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Empty CSV table", color = VColor.TextTertiary)
        }
        return
    }
    val colCount = remember(rows) { rows.maxOfOrNull { it.size } ?: 0 }
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusCard),
        color = VColor.Surface1,
        border = BorderStroke(Dimens.Border, VColor.Outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            rows.forEachIndexed { rowIndex, cells ->
                Row(
                    modifier = Modifier.background(if (rowIndex == 0) VColor.Surface2 else Color.Transparent)
                ) {
                    for (c in 0 until colCount) {
                        val value = cells.getOrNull(c).orEmpty()
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (rowIndex == 0) VColor.AccentSolid else VColor.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(140.dp).padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
                HorizontalDivider(color = VColor.Outline.copy(alpha = 0.4f), thickness = 0.5.dp)
            }
        }
    }
}
