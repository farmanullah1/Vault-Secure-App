package com.example.ui.screens.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@Composable
internal fun LinkedAttachmentRow(
    linkedMedia: VaultMediaItem?,
    label: String? = null,
    tagSuffix: String = "",
    onPickAttachment: () -> Unit,
    onClearAttachment: () -> Unit
) {
    val rowTag = if (tagSuffix.isBlank()) "personal_attachment_row" else "personal_attachment_row_$tagSuffix"
    val clearTag = if (tagSuffix.isBlank()) "personal_attachment_clear" else "personal_attachment_clear_$tagSuffix"
    val displayText = when {
        linkedMedia != null && !label.isNullOrBlank() -> "$label: ${linkedMedia.fileName}"
        linkedMedia != null -> linkedMedia.fileName
        !label.isNullOrBlank() -> label
        else -> stringResource(R.string.personal_hub_attach_vault_media)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(10.dp))
            .background(VColor.Surface2)
            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(10.dp))
            .clickable { Haptics.tick(); onPickAttachment() }
            .padding(start = 12.dp, end = 4.dp)
            .testTag(rowTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.AttachFile,
            contentDescription = null,
            tint = if (linkedMedia != null) VColor.AccentSolid else VColor.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodySmall,
            color = if (linkedMedia != null) VColor.TextPrimary else VColor.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (linkedMedia != null) {
            IconButton(
                onClick = { Haptics.tick(); onClearAttachment() },
                modifier = Modifier.testTag(clearTag)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.personal_hub_remove_attachment),
                    tint = VColor.TextTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun VaultAttachmentPickerDialog(
    mediaItems: List<VaultMediaItem>,
    onSelect: (VaultMediaItem) -> Unit,
    onCapturePhoto: () -> Unit,
    onScanPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(stringResource(R.string.personal_hub_pick_attachment_title), color = VColor.TextPrimary)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { Haptics.tick(); onCapturePhoto() },
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("personal_capture_photo")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.personal_hub_quick_camera), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { Haptics.tick(); onScanPdf() },
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("personal_scan_pdf")
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.personal_hub_quick_scan), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (mediaItems.isEmpty()) {
                    Text(
                        text = stringResource(R.string.personal_hub_no_attachments_available),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(mediaItems.take(80), key = { it.id }) { item ->
                            val icon = when {
                                item.fileName.endsWith(".pdf", ignoreCase = true) -> Icons.Default.PictureAsPdf
                                item.mediaType == MediaType.PHOTO.name -> Icons.Default.Image
                                item.mediaType == MediaType.AUDIO.name -> Icons.Default.Audiotrack
                                else -> Icons.Default.Description
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimens.Touch)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VColor.Surface2)
                                    .clickable { Haptics.tick(); onSelect(item) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = VColor.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.folderName.ifBlank { item.mediaType },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextTertiary,
                                        maxLines = 1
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
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
            }
        }
    )
}
