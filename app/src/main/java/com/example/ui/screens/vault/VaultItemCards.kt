package com.example.ui.screens.vault

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.security.VaultBlobUri
import com.example.ui.components.albumIconVector
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.countWords
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGridItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    aspectRatio: Float = 1f,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("photo_item_${item.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ThumbnailImage(
                item = item,
                thumbnailGenerator = thumbnailGenerator,
                modifier = Modifier.fillMaxSize()
            )

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f))
                        .align(Alignment.TopStart),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            } else if (item.isEncryptedInternal || VaultBlobUri.isVaultBlob(item.uriString)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EnhancedEncryption,
                        contentDescription = "AES-256 Encrypted",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            if (item.isFavorite && !isSelectionMode) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = VColor.Danger,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoGridItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    playbackMemory: PlaybackMemoryEntity? = null,
    highlighted: Boolean = false,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val highlightColor by animateColorAsState(
        targetValue = if (highlighted) VColor.AccentB else Color.Transparent,
        animationSpec = tween(600),
        label = "grid_pulse"
    )

    val durationMs = item.durationMs
    val resumePos = playbackMemory?.positionMs ?: 0L
    val isFinished = playbackMemory?.finished == true
    val frac = if (durationMs > 0 && resumePos > 0) {
        (resumePos.toFloat() / durationMs).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected || highlighted) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else if (highlighted) highlightColor else VColor.Outline,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("video_item_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                ThumbnailImage(
                    item = item,
                    thumbnailGenerator = thumbnailGenerator,
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Video",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (durationMs > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatDuration(durationMs),
                            color = Color.White,
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!isFinished && frac in 0.02f..0.95f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .background(VColor.AccentB)
                    )
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeMb = item.fileSizeBytes / (1024 * 1024f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", sizeMb)} MB",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (isFinished) {
                        Text(
                            text = "✓ Watched",
                            fontSize = 10.sp,
                            color = VColor.Success,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (frac in 0.02f..0.95f) {
                        Text(
                            text = "Resume ${formatDuration(resumePos)}",
                            fontSize = 10.sp,
                            color = VColor.AccentB,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (item.originalDirectory.isNotEmpty()) {
                        Text(
                            text = item.originalDirectory,
                            fontSize = 10.sp,
                            color = VColor.AccentSolid,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LengthGroupHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = VColor.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "$count videos",
            color = VColor.TextTertiary,
            fontSize = 11.sp,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

internal fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val s = totalSec % 60
    val m = (totalSec / 60) % 60
    val h = totalSec / 3600
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AudioListItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("audio_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.AccentSolid.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }

            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = VColor.AccentSolid,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun EmptyVaultState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentSolid.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = TextAlign.Center
            )

            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(22.dp))
                PrimaryButton(
                    text = actionText,
                    onClick = {
                        Haptics.tick()
                        onAction()
                    },
                    modifier = Modifier.widthIn(min = 180.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocNoteListItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isNote = item.mediaType == MediaType.NOTE.name
    val isMarkdown = item.fileName.endsWith(".md", ignoreCase = true)
    val isPdf = item.fileName.endsWith(".pdf", ignoreCase = true)
    val isText = item.fileName.endsWith(".txt", ignoreCase = true)

    val badgeColor = when {
        isNote -> Color(0xFFD97706)
        isMarkdown -> Color(0xFF0284C7)
        isPdf -> Color(0xFFDC2626)
        else -> VColor.AccentSolid
    }

    val typeLabel = when {
        isNote -> "NOTE"
        isMarkdown -> "MD"
        isPdf -> "PDF"
        isText -> "TXT"
        else -> "DOC"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("doc_note_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isNote) Icons.Default.Edit else Icons.Default.Description,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = typeLabel,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(item.dateAdded),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextTertiary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val notePreviewText = remember(item.id, item.noteContent) { item.unsealedNoteText() }
                if (isNote && notePreviewText.isNotBlank()) {
                    Text(
                        text = notePreviewText.trim().replace(Regex("\\s+"), " "),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val words = countWords(notePreviewText)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (words == 1) "1 word" else "$words words",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VColor.Surface2)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatFileSize(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }

            if (item.isFavorite) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = VColor.Danger,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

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
                if (isLockedGateActive) {
                    // Hide private collage thumbnails behind a PIN lock shield until unlocked
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(VColor.Surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(customTint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Album PIN Locked",
                                    tint = customTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "PIN Protected",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (rowIdx in 0..1) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (colIdx in 0..1) {
                                    val slotItem = previewItems.getOrNull(rowIdx * 2 + colIdx)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(VColor.Surface2),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (slotItem != null) {
                                            if (slotItem.mediaType == MediaType.PHOTO.name || slotItem.mediaType == MediaType.VIDEO.name) {
                                                ThumbnailImage(
                                                    item = slotItem,
                                                    thumbnailGenerator = thumbnailGenerator,
                                                    modifier = Modifier.fillMaxSize()
                                                )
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.BottomCenter)
                        .background(VColor.ScrimBottom)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isPinned) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(customTint)
                                .padding(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    if (hasPinConfigured) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isLockedGateActive) VColor.Danger else customTint)
                                .padding(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "PIN Locked",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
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
                    Text(
                        text = "$count",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = customIcon,
                    contentDescription = null,
                    tint = customTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaLine = buildString {
                        append("$count file(s)")
                        if (subfolderCount > 0) append(" • $subfolderCount sub")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = mono,
                            fontFeatureSettings = "tnum"
                        ),
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onCustomize != null) {
                    IconButton(
                        onClick = onCustomize,
                        modifier = Modifier.size(Dimens.Touch).testTag("customize_album_$folderName")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Customize $displayTitle",
                            tint = VColor.TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartAlbumGridCard(
    title: String,
    subtitle: String,
    count: Int,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pressable(onClick = onClick)
            .border(
                width = 1.dp,
                color = VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("smart_album_${title.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = VColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$count item(s)",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = LocalMonoFontFamily.current,
                    fontFeatureSettings = "tnum"
                ),
                color = VColor.AccentSolid,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun TrashScreenContent(
    trashList: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onToggleSelection: (Long) -> Unit,
    onRestoreItem: (VaultMediaItem) -> Unit,
    onDeleteItem: (VaultMediaItem) -> Unit,
    onEmptyTrashClick: () -> Unit,
    retentionDays: Int = 30,
    modifier: Modifier = Modifier
) {
    if (trashList.isEmpty()) {
        EmptyVaultState(
            title = "Recycle Bin is Empty",
            subtitle = "Items moved to the Recycle Bin will be stored here for up to $retentionDays days before being automatically purged.",
            icon = Icons.Default.DeleteSweep
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                color = VColor.Surface1,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = VColor.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${trashList.size} item(s) in Recycle Bin",
                                color = VColor.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Auto-purged after $retentionDays days of deletion",
                            color = VColor.TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    if (!isSelectionMode) {
                        TextButton(
                            onClick = onEmptyTrashClick,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = VColor.Danger
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Empty Bin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(trashList, key = { it.id }) { item ->
                    val isSelected = selectedItemIds.contains(item.id)
                    TrashListItem(
                        item = item,
                        retentionDays = retentionDays,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        thumbnailGenerator = thumbnailGenerator,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelection(item.id)
                            }
                        },
                        onLongClick = {
                            onToggleSelection(item.id)
                        },
                        onRestore = { onRestoreItem(item) },
                        onDeleteForever = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashListItem(
    item: VaultMediaItem,
    retentionDays: Int = 30,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val context = LocalContext.current
    val safeRetention = retentionDays.coerceAtLeast(1)
    val elapsedDays = if (item.trashTimestamp > 0L) {
        (System.currentTimeMillis() - item.trashTimestamp) / (1000L * 60 * 60 * 24)
    } else {
        0L
    }
    val daysRemaining = maxOf(0L, safeRetention.toLong() - elapsedDays)
    val countdownFraction = (daysRemaining.toFloat() / safeRetention.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) VColor.AccentSolid else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("trash_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                when (item.mediaType) {
                    MediaType.PHOTO.name, MediaType.VIDEO.name -> {
                        if (thumbnailGenerator != null) {
                            ThumbnailImage(
                                item = item,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(Uri.parse(item.uriString))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (item.mediaType == MediaType.VIDEO.name) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    MediaType.AUDIO.name -> {
                        Icon(
                            imageVector = Icons.Default.Audiotrack,
                            contentDescription = null,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = VColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatFileSize(item.fileSizeBytes),
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = " • ",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = if (daysRemaining <= 1) "Expires today" else "Expires in $daysRemaining d",
                        fontSize = 11.sp,
                        color = if (daysRemaining <= 3) VColor.Danger else VColor.TextSecondary,
                        fontWeight = if (daysRemaining <= 3) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { countdownFraction },
                    color = if (daysRemaining <= 3) VColor.Danger else VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (!isSelectionMode) {
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = "Restore Item",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteForever,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Permanently Delete",
                        tint = VColor.Danger,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
