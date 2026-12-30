package com.example.ui.screens.filemanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.files.ApkPackageMetadata
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.files.PdfQuickProperties
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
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
    val context = LocalContext.current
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
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.fm_close_properties_cd),
                        tint = VColor.TextSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PropLine(stringResource(R.string.fm_prop_virtual_path), directoryPath)
                    PropLine(
                        stringResource(R.string.fm_prop_extension),
                        FileFormatHelper.extensionOf(item.fileName).ifBlank { stringResource(R.string.fm_value_none) }.uppercase()
                    )
                    PropLine(stringResource(R.string.fm_prop_mime_type), item.mimeType.ifBlank { "application/octet-stream" })
                    PropLine(
                        stringResource(R.string.fm_prop_size),
                        stringResource(R.string.fm_prop_size_bytes_fmt, formatFileSize(item.fileSizeBytes), item.fileSizeBytes)
                    )
                    PropLine(
                        stringResource(R.string.fm_prop_storage),
                        stringResource(
                            if (item.isEncryptedInternal) R.string.fm_storage_encrypted_blob
                            else R.string.fm_storage_linked_uri
                        )
                    )
                    PropLine(
                        stringResource(R.string.fm_prop_added),
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.dateAdded))
                    )
                    if (item.lastViewedAt > 0L) PropLine(stringResource(R.string.fm_prop_last_viewed), formatRelativeTime(item.lastViewedAt))
                    if (item.lastPlayedAt > 0L) PropLine(stringResource(R.string.fm_prop_last_played), formatRelativeTime(item.lastPlayedAt))
                    if (item.width > 0 && item.height > 0) PropLine(stringResource(R.string.fm_prop_dimensions), "${item.width} × ${item.height}")
                    if (item.originalDirectory.isNotBlank()) PropLine(stringResource(R.string.fm_prop_origin), item.originalDirectory)
                }
            }

            apkMeta?.let { meta ->
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.AccentSolid.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Android, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                            Text(
                                stringResource(R.string.fm_apk_metadata_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary
                            )
                        }
                        PropLine(stringResource(R.string.fm_apk_app_name), meta.appLabel)
                        PropLine(stringResource(R.string.fm_apk_package), meta.packageName)
                        PropLine(stringResource(R.string.fm_apk_version), "${meta.versionName} (${meta.versionCode})")
                        meta.minSdk?.let { PropLine(stringResource(R.string.fm_apk_min_sdk), "API $it") }
                        meta.targetSdk?.let { PropLine(stringResource(R.string.fm_apk_target_sdk), "API $it") }
                        PropLine(
                            stringResource(R.string.fm_apk_permissions),
                            stringResource(R.string.fm_apk_permissions_count_fmt, meta.permissionsCount)
                        )
                        Text(
                            text = stringResource(R.string.fm_apk_install_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }

            pdfProps?.let { props ->
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.Outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(18.dp))
                            Text(
                                stringResource(R.string.fm_pdf_properties_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary
                            )
                        }
                        PropLine(stringResource(R.string.fm_pdf_pages), "${props.pageCount}")
                        if (props.firstPageWidthPt > 0 && props.firstPageHeightPt > 0) {
                            PropLine(
                                stringResource(R.string.fm_pdf_page_size),
                                "${props.firstPageWidthPt} × ${props.firstPageHeightPt} pt"
                            )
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
                        text = stringResource(R.string.fm_limited_preview_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(R.string.fm_sha256_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                    }
                    val currentSha256 = sha256
                    if (!currentSha256.isNullOrBlank()) {
                        Text(
                            text = currentSha256,
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 11.sp,
                            color = VColor.TextSecondary
                        )
                        OutlinedButton(
                            onClick = { onCopyText(context.getString(R.string.media_detail_sha256), currentSha256) },
                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("copy_sha256_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.fm_copy_sha256))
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
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("compute_sha256_button")
                        ) {
                            if (isHashing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onAccentSolid())
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.fm_hashing))
                            } else {
                                Text(stringResource(R.string.fm_compute_sha256))
                            }
                        }
                    }
                }
            }

            if (linkedAlbums.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.fm_album_collections), style = MaterialTheme.typography.labelMedium, color = VColor.TextTertiary)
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
                    Text(stringResource(R.string.media_action_rename))
                }
                OutlinedButton(
                    onClick = { onDismiss(); onExportCopy(item) },
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("prop_export_button")
                ) {
                    Text(stringResource(R.string.fm_export_copy))
                }
            }

            Button(
                onClick = { showOpenWithWarning = true },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("prop_open_with_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.fm_open_with_external))
            }
        }
    }

    if (showOpenWithWarning) {
        AlertDialog(
            onDismissRequest = { showOpenWithWarning = false },
            containerColor = VColor.Surface1,
            title = { Text(stringResource(R.string.fm_open_outside_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    stringResource(R.string.fm_open_outside_body_fmt, item.fileName),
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
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) { Text(stringResource(R.string.fm_action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showOpenWithWarning = false }, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
                }
            }
        )
    }
}

@Composable
internal fun PropLine(label: String, value: String) {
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
                    Text(stringResource(R.string.fm_transfer_history_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearFinished, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                        Text(stringResource(R.string.fm_transfer_clear_finished), color = VColor.AccentSolid)
                    }
                }
            }
            if (history.isEmpty()) {
                Text(
                    stringResource(R.string.fm_transfer_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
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
                                    text = stringResource(
                                        R.string.fm_transfer_row_meta_fmt,
                                        entry.processedItems,
                                        entry.totalItems,
                                        formatFileSize(entry.processedBytes),
                                        formatRelativeTime(entry.startedAt)
                                    ),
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
