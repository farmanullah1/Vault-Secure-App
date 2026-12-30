package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize

@Composable
internal fun AlbumPreviewSidePane(
    previewPath: String,
    currentAlbumPath: String?,
    allMedia: List<VaultMediaItem>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef> = emptyList(),
    allKnownPaths: List<String>,
    previewMeta: VaultAlbumEntity?,
    previewLocked: Boolean,
    onHandleFolderAccess: (String, () -> Unit) -> Unit,
    onRequestUnlockAlbum: (VaultAlbumEntity, () -> Unit) -> Unit,
    onRequestPinConfig: (String) -> Unit,
    onLockAlbumNow: (String) -> Unit,
    onNavigateAlbumPath: (String?) -> Unit,
    onOpenFolderInPhotos: (String) -> Unit,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    val previewItems = remember(allMedia, mediaAlbumRefs, previewPath) {
        val linkedIds = mediaAlbumRefs
            .asSequence()
            .filter {
                it.albumFolderName.equals(previewPath, ignoreCase = true) ||
                    it.albumFolderName.startsWith("$previewPath/", ignoreCase = true)
            }
            .map { it.mediaId }
            .toSet()
        allMedia.filter {
            it.folderName.equals(previewPath, ignoreCase = true) ||
                it.folderName.startsWith("$previewPath/", ignoreCase = true) ||
                linkedIds.contains(it.id)
        }
    }
    val hasSubfolders = remember(allKnownPaths, previewPath) {
        allKnownPaths.any { it.startsWith("$previewPath/", ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .width(340.dp)
            .fillMaxSize()
            .background(VColor.Surface1.copy(alpha = 0.78f))
            .border(1.dp, VColor.Outline)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = previewPath.substringAfterLast('/'),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (previewLocked) {
                        androidx.compose.ui.res.stringResource(R.string.album_preview_locked_label)
                    } else {
                        androidx.compose.ui.res.stringResource(R.string.album_preview_files_fmt, previewItems.size)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (previewLocked) VColor.Danger else VColor.TextSecondary
                )
                if (!previewLocked && !previewMeta?.description.isNullOrBlank()) {
                    Text(
                        text = previewMeta?.description.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Row {
                IconButton(
                    onClick = {
                        onHandleFolderAccess(previewPath) {
                            onRequestPinConfig(previewPath)
                        }
                    },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = "Configure Album PIN",
                        tint = if (previewMeta?.isLocked == true) VColor.AccentSolid else VColor.TextSecondary
                    )
                }
                if (previewMeta?.isLocked == true && !previewLocked) {
                    IconButton(
                        onClick = { onLockAlbumNow(previewPath) },
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock Album Now",
                            tint = VColor.Danger
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasSubfolders && currentAlbumPath != previewPath) {
                OutlinedButton(
                    onClick = {
                        onHandleFolderAccess(previewPath) {
                            onNavigateAlbumPath(previewPath)
                        }
                    },
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.album_preview_subfolders), fontSize = 12.sp)
                }
            }
            TextButton(
                onClick = {
                    onHandleFolderAccess(previewPath) {
                        onOpenFolderInPhotos(previewPath)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(androidx.compose.ui.res.stringResource(R.string.album_preview_open_grid), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (previewLocked && previewMeta != null) {
            Surface(
                color = VColor.Surface2,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(32.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.album_preview_locked_title),
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.album_preview_locked_desc),
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedButton(onClick = { onRequestUnlockAlbum(previewMeta) {} }) {
                        Text(androidx.compose.ui.res.stringResource(R.string.album_preview_unlock_btn))
                    }
                }
            }
        } else if (previewItems.isEmpty()) {
            EmptyArtworkVaultState(
                title = androidx.compose.ui.res.stringResource(R.string.album_empty_title),
                subtitle = androidx.compose.ui.res.stringResource(R.string.album_empty_subtitle),
                artworkResId = R.drawable.img_empty_albums_minimal_1798368355363
            )
        } else {
            val linkedIds = remember(mediaAlbumRefs, previewPath) {
                mediaAlbumRefs
                    .asSequence()
                    .filter {
                        it.albumFolderName.equals(previewPath, ignoreCase = true) ||
                            it.albumFolderName.startsWith("$previewPath/", ignoreCase = true)
                    }
                    .map { it.mediaId }
                    .toSet()
            }
            val insights = remember(previewItems, linkedIds) {
                com.example.data.health.AlbumInsights.summarize(previewItems, linkedIds)
            }
            var showAlbumInsights by remember(previewPath) { androidx.compose.runtime.mutableStateOf(false) }
            val dateFmt = remember { java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.getDefault()) }

            val photosColor = VColor.Photos
            val videosColor = VColor.Videos
            val audioColor = VColor.Audio
            val filesColor = VColor.Files
            val mixSegments = remember(insights, photosColor, videosColor, audioColor, filesColor) {
                listOf(
                    com.example.ui.components.MixBarSegment(insights.photoCount.toFloat(), photosColor),
                    com.example.ui.components.MixBarSegment(insights.videoCount.toFloat(), videosColor),
                    com.example.ui.components.MixBarSegment(insights.audioCount.toFloat(), audioColor),
                    com.example.ui.components.MixBarSegment(insights.docNoteCount.toFloat(), filesColor)
                )
            }

            com.example.ui.components.ExpandableDetailSection(
                label = androidx.compose.ui.res.stringResource(R.string.album_insights_toggle),
                expanded = showAlbumInsights,
                onToggle = { showAlbumInsights = !showAlbumInsights },
                summaryTrailing = formatFileSize(insights.totalBytes),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VColor.Surface2.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.ui.components.CategoryMixBar(segments = mixSegments, height = 5.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.album_insights_encrypted_fmt, insights.encryptedPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.Success,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (insights.linkedCount > 0) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(R.string.album_insights_linked_fmt, insights.linkedCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.AccentSolid
                            )
                        }
                    }
                    Text(
                        text = androidx.compose.ui.res.stringResource(
                            R.string.home_storage_breakdown_fmt,
                            insights.photoCount,
                            insights.videoCount,
                            insights.audioCount,
                            insights.docNoteCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                    if (insights.oldestTimestampMs != null && insights.newestTimestampMs != null) {
                        val span = "${dateFmt.format(java.util.Date(insights.oldestTimestampMs))} – ${dateFmt.format(java.util.Date(insights.newestTimestampMs))}"
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.album_insights_span_fmt, span),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(previewItems.take(20), key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMedia(item) },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.isEncryptedInternal) {
                                Icon(
                                    imageVector = Icons.Default.EnhancedEncryption,
                                    contentDescription = "AES-256 Encrypted",
                                    tint = VColor.AccentSolid,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = item.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatFileSize(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}
