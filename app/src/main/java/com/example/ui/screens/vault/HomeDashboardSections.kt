package com.example.ui.screens.vault

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

@Composable
fun VaultStorageHeroCard(
    totalCount: Int,
    photoCount: Int,
    videoCount: Int,
    audioCount: Int,
    docCount: Int,
    usedSpace: Long,
    totalSpace: Long,
    usedRatio: Float,
    onOpenDuplicates: () -> Unit
) {
    val isDarkBg = VColor.Bg.luminance() < 0.3f
    val scrimColor = VColor.Surface1
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.65f), RoundedCornerShape(Dimens.RadiusCard)),
        radius = Dimens.RadiusCard
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            com.example.ui.components.VaultArtworkImage(
                resId = R.drawable.img_vault_hero_minimal_1798279075930,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (isDarkBg) 0.52f else 0.16f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                scrimColor.copy(alpha = 0.84f),
                                scrimColor.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { usedRatio },
                    modifier = Modifier.size(56.dp),
                    color = VColor.AccentSolid,
                    trackColor = VColor.Surface3.copy(alpha = 0.7f),
                    strokeWidth = 4.5.dp
                )
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = null,
                    tint = VColor.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                val mono = LocalMonoFontFamily.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vault Storage",
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(VColor.Success.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$totalCount TOTAL",
                            fontFamily = mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.Success
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatFileSize(usedSpace)} used of ${formatFileSize(totalSpace)}",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$photoCount photos · $videoCount videos · $audioCount audio · $docCount docs",
                    color = VColor.AccentSolid,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VColor.Surface2.copy(alpha = 0.55f))
                        .clickable { onOpenDuplicates() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = VColor.AccentB,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Find & Remove Duplicates",
                        color = VColor.AccentB,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = VColor.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
fun ContinueWatchingCarousel(
    continueVideos: List<VaultMediaItem>,
    playbackMemory: Map<Long, PlaybackMemoryEntity>,
    thumbnailGenerator: ThumbnailGenerator,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Continue Watching & Reading",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${continueVideos.size} items",
                color = VColor.TextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(continueVideos, key = { it.id }) { mediaItem ->
                val mem = playbackMemory[mediaItem.id]
                val isPdf = mediaItem.fileName.endsWith(".pdf", ignoreCase = true) || mediaItem.mimeType == "application/pdf"
                val pos = mem?.positionMs ?: 0L
                val memDuration = mem?.durationMs ?: 0L
                val dur = if (memDuration > 0L) memDuration else mediaItem.durationMs
                val pageCount = mem?.pdfPageCount ?: 0
                val lastPage = mem?.lastPdfPage ?: 0
                val progressFrac = if (isPdf && pageCount > 0) {
                    ((lastPage + 1).toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
                } else if (dur > 0) {
                    (pos.toFloat() / dur).coerceIn(0f, 1f)
                } else 0f

                Box(
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
                        .pressable(onClick = {
                            Haptics.tick()
                            onOpenMedia(mediaItem)
                        })
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = mediaItem,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .height(3.dp),
                                color = VColor.AccentB,
                                trackColor = Color.Black.copy(alpha = 0.5f)
                            )
                        }

                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = mediaItem.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPdf && pageCount > 0) {
                                        "Page ${lastPage + 1}/$pageCount"
                                    } else {
                                        "Resume ${formatDuration(pos)}"
                                    },
                                    color = VColor.AccentSolid,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = LocalMonoFontFamily.current,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentlyAddedCarousel(
    recentItems: List<VaultMediaItem>,
    thumbnailGenerator: ThumbnailGenerator,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Recently Added",
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(recentItems, key = { "recent_${it.id}" }) { item ->
                Box(
                    modifier = Modifier
                        .width(114.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
                        .pressable(onClick = {
                            Haptics.tick()
                            onOpenMedia(item)
                        })
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = item,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = item.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LocalMonoFontFamily.current,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    title: String,
    count: Int,
    icon: ImageVector,
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.pressable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tintColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$count items",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = LocalMonoFontFamily.current,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
