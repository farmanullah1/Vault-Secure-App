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
import androidx.compose.runtime.remember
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
                    text = if (previewLocked) "PIN locked album" else "${previewItems.size} file(s) inside",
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
                    Text("Subfolders", fontSize = 12.sp)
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
                Text("Open Grid", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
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
                        text = "Album Contents Locked",
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Unlock with album PIN to inspect files and subfolders.",
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedButton(onClick = { onRequestUnlockAlbum(previewMeta) {} }) {
                        Text("Unlock Album")
                    }
                }
            }
        } else if (previewItems.isEmpty()) {
            EmptyArtworkVaultState(
                title = "Album Empty",
                subtitle = "Move files here, add subfolders, or customize this album's tint.",
                artworkResId = R.drawable.img_empty_albums
            )
        } else {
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
