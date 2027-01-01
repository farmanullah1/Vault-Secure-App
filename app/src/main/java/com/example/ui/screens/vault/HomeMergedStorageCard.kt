package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.health.StorageBreakdown
import com.example.ui.components.StorageDonutSegment
import com.example.ui.components.VaultArtworkImage
import com.example.ui.components.VaultStorageDonutChart
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize

/**
 * Single merged Vault Storage & Health summary card replacing the previous
 * overlapping StorageAnalyzerCard + VaultStorageHeroCard duo on Home.
 */
@Composable
fun HomeMergedStorageCard(
    totalCount: Int,
    photoCount: Int,
    videoCount: Int,
    audioCount: Int,
    docCount: Int,
    breakdown: StorageBreakdown,
    onOpenHealthClick: () -> Unit,
    onOpenDuplicatesClick: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDarkBg = VColor.Bg.luminance() < 0.3f
    val scrimColor = VColor.Surface1
    val mono = LocalMonoFontFamily.current

    val photosColor = VColor.Photos
    val videosColor = VColor.Videos
    val audioColor = VColor.Audio
    val filesColor = VColor.Files
    val dangerColor = VColor.Danger

    if (compact) {
        GlassPanel(
            radius = Dimens.RadiusCard,
            modifier = modifier
                .fillMaxWidth()
                .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
                .testTag("home_merged_storage_card_compact")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Haptics.tick()
                        onOpenHealthClick()
                    }
                    .heightIn(min = Dimens.Touch)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.home_storage_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_storage_breakdown_fmt, photoCount, videoCount, audioCount, docCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.home_storage_total_badge_fmt, totalCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = mono,
                        fontWeight = FontWeight.Bold,
                        color = VColor.AccentSolid
                    )
                    Text(
                        text = formatFileSize(breakdown.totalVaultBytes),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = mono,
                        color = VColor.TextSecondary
                    )
                }
            }
        }
        return
    }

    val segments = remember(breakdown, photosColor, videosColor, audioColor, filesColor, dangerColor) {
        listOf(
            StorageDonutSegment("Photos", breakdown.photosBytes, photosColor),
            StorageDonutSegment("Videos", breakdown.videosBytes, videosColor),
            StorageDonutSegment("Audio", breakdown.audioBytes, audioColor),
            StorageDonutSegment("Docs", breakdown.docsNotesBytes, filesColor),
            StorageDonutSegment("Trash", breakdown.trashBytes, dangerColor)
        )
    }

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("home_merged_storage_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            VaultArtworkImage(
                resId = R.drawable.img_vault_hero_minimal_1798279075930,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (isDarkBg) 0.42f else 0.14f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                scrimColor.copy(alpha = 0.88f),
                                scrimColor.copy(alpha = 0.58f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VaultStorageDonutChart(
                        totalBytes = breakdown.totalVaultBytes,
                        segments = segments,
                        sizeDp = 76.dp,
                        strokeWidth = 8.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_storage_title),
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(VColor.Success.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_storage_total_badge_fmt, totalCount),
                                    fontFamily = mono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VColor.Success
                                )
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.home_storage_free_fmt,
                                formatFileSize(breakdown.deviceFreeBytes)
                            ),
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = mono,
                                fontFeatureSettings = "tnum"
                            )
                        )

                        if (totalCount > 0) {
                            Text(
                                text = stringResource(
                                    R.string.home_storage_breakdown_fmt,
                                    photoCount,
                                    videoCount,
                                    audioCount,
                                    docCount
                                ),
                                color = VColor.AccentSolid,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = mono,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorageActionPill(
                        label = stringResource(R.string.home_storage_health_btn),
                        icon = Icons.Default.HealthAndSafety,
                        tint = VColor.AccentSolid,
                        onClick = { Haptics.tick(); onOpenHealthClick() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("storage_health_action")
                    )
                    if (onOpenDuplicatesClick != null && totalCount > 0) {
                        StorageActionPill(
                            label = stringResource(R.string.home_storage_duplicates_btn),
                            icon = Icons.Default.ContentCopy,
                            tint = VColor.AccentB,
                            onClick = { Haptics.tick(); onOpenDuplicatesClick() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("storage_duplicates_action")
                        )
                    }
                }

                if (totalCount > 0 && breakdown.totalVaultBytes > 0L) {
                    var detailsExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    val insights = remember(breakdown, totalCount) {
                        com.example.data.health.StorageInsights.summarize(breakdown, totalCount)
                    }
                    val mixSegments = remember(insights, photosColor, videosColor, audioColor, filesColor, dangerColor) {
                        insights.shares.map { share ->
                            val color = when (share.key) {
                                "photos" -> photosColor
                                "videos" -> videosColor
                                "audio" -> audioColor
                                "docs" -> filesColor
                                else -> dangerColor
                            }
                            com.example.ui.components.MixBarSegment(share.bytes.toFloat(), color)
                        }
                    }

                    com.example.ui.components.ExpandableDetailSection(
                        label = stringResource(R.string.storage_details_toggle),
                        expanded = detailsExpanded,
                        onToggle = { detailsExpanded = !detailsExpanded },
                        summaryTrailing = stringResource(
                            R.string.storage_avg_size_fmt,
                            formatFileSize(insights.avgItemBytes)
                        ),
                        modifier = Modifier.testTag("home_storage_details_toggle")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VColor.Surface2.copy(alpha = 0.58f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.ui.components.CategoryMixBar(segments = mixSegments, height = 6.dp)
                            insights.shares.filter { it.bytes > 0L }.forEach { share ->
                                val dotColor = when (share.key) {
                                    "photos" -> photosColor
                                    "videos" -> videosColor
                                    "audio" -> audioColor
                                    "docs" -> filesColor
                                    else -> dangerColor
                                }
                                val labelRes = when (share.key) {
                                    "photos" -> R.string.home_cat_photos
                                    "videos" -> R.string.home_cat_videos
                                    "audio" -> R.string.home_cat_audio
                                    "docs" -> R.string.home_cat_docs
                                    else -> R.string.nav_trash
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(dotColor)
                                        )
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VColor.TextSecondary
                                        )
                                    }
                                    Text(
                                        text = "${formatFileSize(share.bytes)} · ${share.percent}%",
                                        fontFamily = mono,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = VColor.TextPrimary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.storage_device_share_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextTertiary
                                )
                                Text(
                                    text = "${insights.vaultShareOfDevicePercent}%",
                                    fontFamily = mono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.AccentSolid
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
private fun StorageActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(12.dp))
            .background(VColor.Surface2.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
