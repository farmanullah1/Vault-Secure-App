package com.example.ui.screens.vault

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.albumIconVector
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage

@Composable
fun AlbumGridCard(
    folderName: String,
    displayTitle: String = folderName.substringAfterLast('/'),
    count: Int,
    subfolderCount: Int = 0,
    previewItems: List<VaultMediaItem> = emptyList(),
    thumbnailGenerator: ThumbnailGenerator? = null,
    albumMeta: VaultAlbumEntity? = null,
    isLockedGateActive: Boolean = false,
    isSelected: Boolean,
    onCustomize: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val customTint = albumMeta?.let { Color(it.accentHex) } ?: VColor.AccentSolid
    val customIcon = albumIconVector(albumMeta?.iconKey ?: "folder")
    val isPinned = albumMeta?.isPinned == true
    val hasPinConfigured = albumMeta?.isLocked == true
    val isHiddenInMainGallery = albumMeta?.isHiddenInMainGallery == true
    val customCoverUri = albumMeta?.coverMediaUri?.takeIf { it.isNotBlank() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .pressable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) customTint else VColor.Outline,
                shape = RoundedCornerShape(Dimens.RadiusCard)
            )
            .testTag("album_card_$folderName"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .background(VColor.Surface2)
            ) {
                when {
                    isLockedGateActive -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(VColor.Surface2),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(customTint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = "Album PIN Locked", tint = customTint, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("PIN Protected", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    customCoverUri != null -> {
                        val coverItem = previewItems.firstOrNull { it.uriString == customCoverUri }
                        if (coverItem != null) {
                            ThumbnailImage(item = coverItem, thumbnailGenerator = thumbnailGenerator, modifier = Modifier.fillMaxSize())
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current).data(Uri.parse(customCoverUri)).crossfade(true).build(),
                                contentDescription = "$displayTitle cover photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (rowIdx in 0..1) {
                                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (colIdx in 0..1) {
                                        val slotItem = previewItems.getOrNull(rowIdx * 2 + colIdx)
                                        Box(
                                            modifier = Modifier.weight(1f).fillMaxSize().background(VColor.Surface2),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (slotItem != null) {
                                                if (slotItem.mediaType == MediaType.PHOTO.name || slotItem.mediaType == MediaType.VIDEO.name) {
                                                    ThumbnailImage(item = slotItem, thumbnailGenerator = thumbnailGenerator, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(
                                                        imageVector = if (slotItem.mediaType == MediaType.AUDIO.name) Icons.Default.Audiotrack else Icons.Default.Description,
                                                        contentDescription = null,
                                                        tint = customTint.copy(alpha = 0.78f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Default.FolderOpen else customIcon,
                                                    contentDescription = null,
                                                    tint = customTint.copy(alpha = 0.34f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(42.dp).align(Alignment.BottomCenter).background(VColor.ScrimBottom))

                Row(modifier = Modifier.align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isPinned) {
                        Box(modifier = Modifier.clip(CircleShape).background(customTint).padding(5.dp)) {
                            Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (hasPinConfigured) {
                        Box(modifier = Modifier.clip(CircleShape).background(if (isLockedGateActive) VColor.Danger else customTint).padding(5.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = "PIN Locked", tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (isHiddenInMainGallery) {
                        Box(modifier = Modifier.clip(CircleShape).background(VColor.Warning).padding(5.dp)) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = "Hidden in Main Gallery", tint = Color.Black, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(text = "$count", fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = customIcon, contentDescription = null, tint = customTint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = displayTitle, style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val metaLine = buildString {
                        append("$count file(s)")
                        if (subfolderCount > 0) append(" • $subfolderCount sub")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = mono, fontFeatureSettings = "tnum"),
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!albumMeta?.description.isNullOrBlank()) {
                        Text(
                            text = albumMeta?.description.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onCustomize != null) {
                    IconButton(onClick = onCustomize, modifier = Modifier.size(Dimens.Touch).testTag("customize_album_$folderName")) {
                        Icon(Icons.Default.Edit, contentDescription = "Customize $displayTitle", tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
