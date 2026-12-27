package com.example.ui.screens.vault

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics

/**
 * Calm, thumb-friendly bottom sheet opened by the universal Quick Add (+) button.
 * Surfaces the 5 core daily actions up front and keeps secondary tools compact below.
 * Strictly hides Personal Records inside Decoy mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaultQuickAddSheet(
    isDecoyActive: Boolean,
    onImportPhotosFiles: () -> Unit,
    onOpenCamera: () -> Unit,
    onScanPdf: () -> Unit,
    onWriteQuickNote: () -> Unit,
    onAddPersonalRecord: () -> Unit,
    onRecordVoiceNote: () -> Unit,
    onCreateAlbum: () -> Unit,
    onOpenBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("vault_quick_add_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.quick_add_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary
            )
            Text(
                text = stringResource(R.string.quick_add_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            QuickAddPrimaryRow(
                icon = Icons.Default.AddPhotoAlternate,
                tint = VColor.AccentSolid,
                title = stringResource(R.string.quick_add_import_title),
                subtitle = stringResource(R.string.quick_add_import_desc),
                tag = "qa_sheet_import",
                onClick = onImportPhotosFiles
            )
            QuickAddPrimaryRow(
                icon = Icons.Default.CameraAlt,
                tint = VColor.Photos,
                title = stringResource(R.string.quick_add_camera_title),
                subtitle = stringResource(R.string.quick_add_camera_desc),
                tag = "qa_sheet_camera",
                onClick = onOpenCamera
            )
            QuickAddPrimaryRow(
                icon = Icons.Default.DocumentScanner,
                tint = VColor.Files,
                title = stringResource(R.string.quick_add_scan_title),
                subtitle = stringResource(R.string.quick_add_scan_desc),
                tag = "qa_sheet_scan_pdf",
                onClick = onScanPdf
            )
            QuickAddPrimaryRow(
                icon = Icons.AutoMirrored.Filled.NoteAdd,
                tint = VColor.AccentB,
                title = stringResource(R.string.quick_add_note_title),
                subtitle = stringResource(R.string.quick_add_note_desc),
                tag = "qa_sheet_quick_note",
                onClick = onWriteQuickNote
            )
            if (!isDecoyActive) {
                QuickAddPrimaryRow(
                    icon = Icons.Default.Badge,
                    tint = VColor.Warning,
                    title = stringResource(R.string.quick_add_personal_title),
                    subtitle = stringResource(R.string.quick_add_personal_desc),
                    tag = "qa_sheet_personal_record",
                    onClick = onAddPersonalRecord
                )
            }

            HorizontalDivider(
                color = VColor.Outline.copy(alpha = 0.5f),
                thickness = 0.75.dp,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAddSecondaryChip(
                    icon = Icons.Default.Mic,
                    label = stringResource(R.string.quick_add_voice),
                    tag = "qa_sheet_voice",
                    onClick = onRecordVoiceNote,
                    modifier = Modifier.weight(1f)
                )
                QuickAddSecondaryChip(
                    icon = Icons.Default.CreateNewFolder,
                    label = stringResource(R.string.quick_add_album),
                    tag = "qa_sheet_album",
                    onClick = onCreateAlbum,
                    modifier = Modifier.weight(1f)
                )
                if (!isDecoyActive) {
                    QuickAddSecondaryChip(
                        icon = Icons.Default.Public,
                        label = stringResource(R.string.quick_add_browser),
                        tag = "qa_sheet_browser",
                        onClick = onOpenBrowser,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAddPrimaryRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VColor.Surface2)
            .clickable { Haptics.tick(); onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f))
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = VColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickAddSecondaryChip(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VColor.Surface1)
            .clickable { Haptics.tick(); onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
