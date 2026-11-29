package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics

@Composable
fun BackupOverduePill(
    summaryText: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.Warning.copy(alpha = 0.6f), RoundedCornerShape(Dimens.RadiusCard))
            .pressable(onClick = { Haptics.tick(); onOpenSettings() })
            .testTag("home_backup_overdue_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(VColor.Warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = VColor.Warning,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Offline Backup Due",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$summaryText · Tap to export",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open backup settings",
                tint = VColor.Warning,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PinnedAlbumsStrip(
    pinnedAlbums: List<VaultAlbumEntity>,
    unlockedAlbumFolders: Set<String>,
    itemCountByFolder: Map<String, Int>,
    onOpenAlbum: (VaultAlbumEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().testTag("home_pinned_albums_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Pinned Albums",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.testTag("home_pinned_albums_row")
        ) {
            items(pinnedAlbums, key = { "pinned_album_${it.folderName}" }) { album ->
                val isLocked = (album.isLocked || album.pinHashHex.isNotBlank()) && album.folderName !in unlockedAlbumFolders
                val tint = if (album.accentHex != 0L) Color(album.accentHex) else VColor.AccentSolid
                val count = itemCountByFolder[album.folderName] ?: 0
                GlassPanel(
                    radius = Dimens.RadiusCard,
                    modifier = Modifier
                        .width(154.dp)
                        .pressable(onClick = { Haptics.tick(); onOpenAlbum(album) })
                        .testTag("home_pinned_album_${album.folderName}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.Folder,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.folderName.substringAfterLast('/'),
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isLocked) "PIN locked" else "$count item(s)",
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesQuickStrip(
    favoriteItems: List<VaultMediaItem>,
    thumbnailGenerator: ThumbnailGenerator,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onSeeAllFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().testTag("home_favorites_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = VColor.Photos,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Favorites",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = { Haptics.tick(); onSeeAllFavorites() },
                modifier = Modifier.testTag("home_favorites_see_all")
            ) {
                Text("See All", color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.testTag("home_favorites_row")
        ) {
            items(favoriteItems, key = { "fav_strip_${it.id}" }) { item ->
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                        .pressable(onClick = { Haptics.tick(); onOpenMedia(item) })
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(78.dp)
                                .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = item,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = VColor.Photos,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(14.dp)
                            )
                        }
                        Text(
                            text = item.fileName,
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LocalMonoFontFamily.current
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}
