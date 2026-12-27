package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.VaultBlobUri
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaInspectorSidePane(
    item: VaultMediaItem,
    linkedAlbums: List<String> = emptyList(),
    thumbnailGenerator: ThumbnailGenerator?,
    onOpenFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onScrubExif: (() -> Unit)?,
    onClose: () -> Unit
) {
    val isEncrypted = item.isEncryptedInternal || VaultBlobUri.isVaultBlob(item.uriString)
    val isPhoto = item.mediaType == MediaType.PHOTO.name

    Box(
        modifier = Modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(VColor.Surface1.copy(alpha = 0.85f))
            .border(1.dp, VColor.Outline)
            .testTag("media_inspector_side_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.vault_inspector_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
            }
            IconButton(onClick = onClose, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.vault_inspector_close_cd), tint = VColor.TextSecondary)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .clip(RoundedCornerShape(14.dp))
                .background(VColor.Surface2)
                .border(1.dp, VColor.Outline, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenFullscreen),
            contentAlignment = Alignment.Center
        ) {
            if (item.mediaType == MediaType.PHOTO.name || item.mediaType == MediaType.VIDEO.name) {
                ThumbnailImage(
                    item = item,
                    thumbnailGenerator = thumbnailGenerator,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = if (item.mediaType == MediaType.AUDIO.name) Icons.Default.Audiotrack else Icons.Default.Description,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Text(
            text = item.fileName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Surface(
            color = if (isEncrypted) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isEncrypted) VColor.AccentSolid.copy(alpha = 0.5f) else VColor.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isEncrypted) Icons.Default.EnhancedEncryption else Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = if (isEncrypted) VColor.AccentSolid else VColor.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = if (isEncrypted) "AES-256-GCM Internal Blob" else "SAF / Legacy Storage",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
            val albumsLabel = (listOf(item.folderName) + linkedAlbums).filter { it.isNotBlank() }.distinct().joinToString(", ")
            Text("Albums: $albumsLabel", color = VColor.TextSecondary, fontSize = 12.sp)
        }
        if (item.width > 0 && item.height > 0) {
            Text(
                text = "Resolution: ${item.width} × ${item.height} px • ${item.mimeType}",
                color = VColor.TextTertiary,
                fontSize = 11.sp
            )
        }

        val tags = remember(item) { item.parsedUserTags() }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    AssistChip(
                        onClick = {},
                        label = { Text("#$tag", fontSize = 11.sp) }
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenFullscreen,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch)
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vault_action_open), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Toggle Favorite",
                    tint = if (item.isFavorite) VColor.Danger else VColor.TextPrimary
                )
            }
        }

        if (isPhoto && onScrubExif != null) {
            OutlinedButton(
                onClick = onScrubExif,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch)
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Strip EXIF Metadata", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        }
    }
}
