package com.example.ui.components

import java.util.Locale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultEmerald
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize

/**
 * VideoListRow conforming strictly to Code Pack E5 and Spec Section 6.1 (R-18).
 * Features:
 * - 112x63 thumbnail with ThumbnailImage
 * - Duration pill on thumbnail
 * - Resume progress bar under thumbnail (when 2% - 95%)
 * - Title (up to 2 lines)
 * - Meta info (Resolution/Size)
 * - "✓ Watched" when finished, or "Resume MM:SS" with History icon
 * - Highlight pulse border for restored scroll navigation
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun VideoListRow(
    item: VaultMediaItem,
    playbackMemory: PlaybackMemoryEntity?,
    highlighted: Boolean,
    thumbnailGenerator: ThumbnailGenerator,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val durationMs = item.durationMs
    val resumePos = playbackMemory?.positionMs ?: 0L
    val isFinished = playbackMemory?.finished == true
    val frac = if (durationMs > 0 && resumePos > 0) {
        (resumePos.toFloat() / durationMs).coerceIn(0f, 1f)
    } else 0f

    val highlightColor by animateColorAsState(
        targetValue = if (highlighted) VColor.AccentB else Color.Transparent,
        animationSpec = tween(durationMillis = 600),
        label = "highlight_pulse"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .border(
                width = if (isSelected) Dimens.BorderStrong else if (highlighted) Dimens.BorderStrong else Dimens.Border,
                color = if (isSelected) VaultEmerald else if (highlighted) highlightColor else VColor.Outline,
                shape = RoundedCornerShape(Dimens.RadiusCard)
            )
            .background(VColor.Surface1)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp)
            .testTag("video_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Selection Checkbox
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) VColor.AccentSolid else Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        val mono = LocalMonoFontFamily.current

        // 112 x 63 Thumbnail box with duration pill and resume progress bar
        Box(
            modifier = Modifier
                .size(Dimens.VideoThumbW, Dimens.VideoThumbH)
                .clip(RoundedCornerShape(Dimens.RadiusThumb))
                .background(VColor.Surface2)
        ) {
            ThumbnailImage(
                item = item,
                thumbnailGenerator = thumbnailGenerator,
                modifier = Modifier.fillMaxSize()
            )

            // Duration Pill
            if (durationMs > 0) {
                Text(
                    text = formatVideoDuration(durationMs),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontFamily = mono,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            // Resume Progress Bar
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

        Spacer(modifier = Modifier.width(12.dp))

        // Video Info Column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.fileName,
                color = VColor.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyLarge
            )

            val resolution = if (item.width > 0 && item.height > 0) "${item.height}p" else "Video"
            val rowBadges = androidx.compose.runtime.remember(item.fileSizeBytes, item.durationMs, item.tagsCsv) {
                com.example.data.health.MediaRowBadgeFormatter.formatBadges(
                    fileSizeBytes = item.fileSizeBytes,
                    durationMs = item.durationMs,
                    tags = item.parsedUserTags(),
                    includeDuration = false,
                    maxTags = 2
                )
            }
            val meta = (listOf(resolution, formatFileSize(item.fileSizeBytes)) + rowBadges).joinToString(" · ")
            Text(
                text = meta,
                color = VColor.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall
            )

            // Status chip: Watched or Resume position
            if (isFinished) {
                Text(
                    text = "✓ Watched",
                    color = VColor.Success,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelSmall
                )
            } else if (frac in 0.02f..0.95f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = VColor.AccentB,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Resume ${formatVideoDuration(resumePos)}",
                        color = VColor.AccentB,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = mono,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
        if (onOpenDetails != null && !isSelectionMode) {
            androidx.compose.material3.IconButton(
                onClick = onOpenDetails,
                modifier = Modifier.testTag("video_details_${item.id}")
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Info,
                    contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.media_details_title),
                    tint = VColor.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatVideoDuration(ms: Long): String {
    if (ms <= 0L) return ""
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
