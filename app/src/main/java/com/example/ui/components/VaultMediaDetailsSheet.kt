package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.health.MediaDetailFormatter
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified calm detail sheet usable across Videos, Audio, Documents, Notes, and Photos.
 * Shows compact inline metadata chips, copyable filename & SHA-256 fingerprint, provenance,
 * album membership, tags, and optional quick Rename / Edit Tags actions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VaultMediaDetailsSheet(
    item: VaultMediaItem,
    linkedAlbums: List<String> = emptyList(),
    pageCount: Int? = null,
    onRenameClick: (() -> Unit)? = null,
    onEditTagsClick: (() -> Unit)? = null,
    suggestedTags: List<String> = emptyList(),
    onQuickToggleTag: ((String) -> Unit)? = null,
    expiryRemainingLabel: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val mono = LocalMonoFontFamily.current

    val durationLabel = remember(item.durationMs) {
        MediaDetailFormatter.formatDurationMs(item.durationMs)
    }
    val bitrateLabel = remember(item.fileSizeBytes, item.durationMs) {
        MediaDetailFormatter.estimateBitrateLabel(item.fileSizeBytes, item.durationMs)
    }
    val mpLabel = remember(item.width, item.height) {
        MediaDetailFormatter.megapixelsLabel(item.width, item.height)
    }
    val ratioLabel = remember(item.width, item.height) {
        MediaDetailFormatter.aspectRatioLabel(item.width, item.height)
    }
    val orientKey = remember(item.width, item.height) {
        MediaDetailFormatter.orientationKey(item.width, item.height)
    }
    val shortHash = remember(item.contentSha256) {
        MediaDetailFormatter.shortFingerprint(item.contentSha256)
    }
    val tags = remember(item.tagsCsv) { item.parsedUserTags() }

    val copyWithToast: (String, Int) -> Unit = { value, msgRes ->
        Haptics.tick()
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_SHORT).show()
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .testTag("vault_media_details_sheet")
        ) {
            Text(
                text = stringResource(R.string.media_details_title),
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                InlineMetaChip(
                    label = if (item.isEncryptedInternal) "AES-256" else item.sourceId.ifBlank { "SAF" },
                    tint = if (item.isEncryptedInternal) VColor.Success else VColor.TextSecondary
                )
                durationLabel?.let { InlineMetaChip(label = it, tint = VColor.AccentSolid) }
                bitrateLabel?.let { InlineMetaChip(label = it, tint = VColor.AccentB) }
                mpLabel?.let { InlineMetaChip(label = it, tint = VColor.AccentSolid) }
                ratioLabel?.let { InlineMetaChip(label = it, tint = VColor.AccentB) }
                pageCount?.takeIf { it > 0 }?.let {
                    InlineMetaChip(
                        label = stringResource(R.string.media_pages_chip_fmt, it),
                        tint = VColor.AccentSolid
                    )
                }
                InlineMetaChip(label = formatFileSize(item.fileSizeBytes), tint = VColor.TextSecondary)
                expiryRemainingLabel?.let { exp ->
                    InlineMetaChip(
                        label = stringResource(R.string.expiry_badge_fmt, exp),
                        tint = VColor.Warning
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            CopyableDetailRow(
                label = stringResource(R.string.media_detail_filename),
                value = item.fileName,
                onCopy = { copyWithToast(item.fileName, R.string.media_name_copied) }
            )
            StaticDetailRow(
                label = stringResource(R.string.media_detail_format),
                value = item.mimeType.ifBlank { item.mediaType }
            )
            if (item.width > 0 && item.height > 0) {
                val orientLabel = when (orientKey) {
                    "landscape" -> stringResource(R.string.media_orient_landscape)
                    "portrait" -> stringResource(R.string.media_orient_portrait)
                    else -> stringResource(R.string.media_orient_square)
                }
                StaticDetailRow(
                    label = stringResource(R.string.media_detail_dimensions),
                    value = "${item.width} × ${item.height} px · $orientLabel"
                )
            }
            durationLabel?.let {
                StaticDetailRow(label = stringResource(R.string.media_detail_duration), value = it)
            }
            val dateFormatted = remember(item.dateAdded) {
                SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(item.dateAdded))
            }
            StaticDetailRow(
                label = stringResource(R.string.media_detail_added),
                value = "$dateFormatted (${formatRelativeTime(item.dateAdded)})"
            )
            if (item.originalDirectory.isNotBlank()) {
                StaticDetailRow(label = stringResource(R.string.media_detail_origin), value = item.originalDirectory)
            }
            val allAlbums = (listOf(item.folderName) + linkedAlbums).filter { it.isNotBlank() }.distinct()
            if (allAlbums.isNotEmpty()) {
                StaticDetailRow(label = stringResource(R.string.media_detail_albums), value = allAlbums.joinToString(", "))
            }
            if (tags.isNotEmpty()) {
                StaticDetailRow(label = stringResource(R.string.media_detail_tags), value = tags.joinToString(" · "))
            }
            StaticDetailRow(
                label = stringResource(R.string.media_detail_storage),
                value = if (item.isEncryptedInternal) stringResource(R.string.media_storage_sealed) else item.sourceId
            )
            if (shortHash != null && item.contentSha256 != null) {
                CopyableDetailRow(
                    label = stringResource(R.string.media_detail_sha256),
                    value = shortHash,
                    isMono = true,
                    onCopy = { copyWithToast(item.contentSha256, R.string.media_hash_copied) }
                )
            }

            if (onQuickToggleTag != null) {
                Spacer(modifier = Modifier.height(8.dp))
                QuickTagStrip(
                    itemTags = tags,
                    suggestedTags = suggestedTags,
                    onToggleTag = onQuickToggleTag,
                    onAddCustomTagClick = {
                        onDismiss()
                        onEditTagsClick?.invoke()
                    }
                )
            }
            if (onRenameClick != null || onEditTagsClick != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onRenameClick != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onRenameClick()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("media_detail_rename_btn")
                        ) {
                            Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.media_action_rename), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onEditTagsClick != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onEditTagsClick()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("media_detail_tags_btn")
                        ) {
                            Icon(Icons.Default.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.media_action_tags), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StaticDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    isMono: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onCopy)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = value,
                color = VColor.AccentSolid,
                style = if (isMono) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = LocalMonoFontFamily.current)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy_value),
                tint = VColor.AccentSolid,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
