package com.example.ui.screens

import android.os.Environment
import android.os.StatFs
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

/**
 * Home tab redesigned per Spec v6 §5.4 and Section 3.
 * Features:
 * - Storage health hero card (<=28% screen height) with storage ring and real counts
 * - "Continue watching" horizontal carousel from PlaybackMemory
 * - "Recently added" carousel
 * - Direct section navigation cards (Photos, Videos, Audio, Docs)
 * - Empty state with single-tap primary import
 */
@Composable
fun HomeScreenContent(
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    playbackMemory: Map<Long, PlaybackMemoryEntity>,
    onNavigateTab: (VaultTab) -> Unit,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (allMedia.isEmpty()) {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen_content"),
            contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                FirstRunChecklistCard(
                    viewModel = viewModel,
                    allMedia = allMedia,
                    onImportClick = onImportClick
                )
            }
            item {
                EmptyVaultState(
                    title = "Vault is Empty",
                    subtitle = "Your private safe is ready. Import photos, videos, audio, or encrypted notes.",
                    icon = Icons.Default.FolderOpen,
                    actionText = "Import Media",
                    onAction = onImportClick
                )
            }
        }
        return
    }

    // Storage measurements
    val stat = remember { runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull() }
    val totalSpace = stat?.totalBytes ?: (64L * 1024 * 1024 * 1024)
    val availableSpace = stat?.availableBytes ?: (32L * 1024 * 1024 * 1024)
    val usedSpace = (totalSpace - availableSpace).coerceAtLeast(0L)
    val usedRatio = (usedSpace.toFloat() / totalSpace.coerceAtLeast(1L)).coerceIn(0f, 1f)

    // Real counts
    val photoCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.PHOTO.name } }
    val videoCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.VIDEO.name } }
    val audioCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.AUDIO.name } }
    val docCount = remember(allMedia) {
        allMedia.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
    }

    // Continue watching items (videos with saved position > 10s and not finished)
    val continueVideos = remember(allMedia, playbackMemory) {
        allMedia.filter { item ->
            if (item.mediaType != MediaType.VIDEO.name) return@filter false
            val mem = playbackMemory[item.id]
            mem != null && !mem.finished && mem.positionMs >= 10_000L
        }.sortedByDescending { playbackMemory[it.id]?.updatedAt ?: 0L }
    }

    // Recently added items
    val recentItems = remember(allMedia) {
        allMedia.sortedByDescending { it.dateAdded }.take(10)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_content"),
        contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Spec 04 §X-20 / FR-01: First-run setup checklist card
        item {
            FirstRunChecklistCard(
                viewModel = viewModel,
                allMedia = allMedia,
                onImportClick = onImportClick
            )
        }

        // 1. Hero Card (Storage Ring + Real Media Counts per Spec §5.4)
        item {
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(Dimens.Border, VColor.Accent, RoundedCornerShape(Dimens.RadiusCard)),
                radius = Dimens.RadiusCard
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Storage Ring
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { usedRatio },
                            modifier = Modifier.size(64.dp),
                            color = VColor.AccentSolid,
                            trackColor = VColor.Surface3,
                            strokeWidth = 6.dp
                        )
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = VColor.AccentB,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vault Storage",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatFileSize(usedSpace)} used of ${formatFileSize(totalSpace)}",
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$photoCount photos · $videoCount videos · $audioCount audio · $docCount docs",
                            color = VColor.AccentB,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(VColor.Surface2)
                                .clickable { viewModel.navigateTo(Screen.Duplicates) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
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

        // 2. Continue Watching Carousel (Spec §5.4 & Code Pack F)
        if (continueVideos.isNotEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Continue Watching",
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
                        items(continueVideos, key = { it.id }) { videoItem ->
                            val mem = playbackMemory[videoItem.id]
                            val pos = mem?.positionMs ?: 0L
                            val dur = if ((mem?.durationMs ?: 0L) > 0) mem!!.durationMs else videoItem.durationMs
                            val progressFrac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f

                            Box(
                                modifier = Modifier
                                    .width(160.dp)
                                    .clip(RoundedCornerShape(Dimens.RadiusCard))
                                    .background(VColor.Surface1)
                                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                                    .clickable { onOpenMedia(videoItem) }
                            ) {
                                Column {
                                    // 16:9 Thumbnail
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                            .background(VColor.Surface2)
                                    ) {
                                        ThumbnailImage(
                                            item = videoItem,
                                            thumbnailGenerator = viewModel.thumbnailGenerator,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        // Play indicator
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        // Progress bar at bottom of thumbnail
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

                                    // Title & Resume Time
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = videoItem.fileName,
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
                                                text = "Resume ${formatDuration(pos)}",
                                                color = VColor.AccentB,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Section Shortcut Cards (Spec §5.4)
        item {
            Text(
                text = "Media Categories",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Photos Card
                    CategoryCard(
                        title = "Photos",
                        count = photoCount,
                        icon = Icons.Default.Image,
                        tintColor = Color(0xFFF59E0B),
                        onClick = { onNavigateTab(VaultTab.PHOTOS) },
                        modifier = Modifier.weight(1f)
                    )

                    // Videos Card
                    CategoryCard(
                        title = "Videos",
                        count = videoCount,
                        icon = Icons.Default.Movie,
                        tintColor = Color(0xFF8B7BFF),
                        onClick = { onNavigateTab(VaultTab.VIDEOS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Audio Card
                    CategoryCard(
                        title = "Audio",
                        count = audioCount,
                        icon = Icons.Default.Audiotrack,
                        tintColor = Color(0xFF2DD4F0),
                        onClick = { onNavigateTab(VaultTab.AUDIO) },
                        modifier = Modifier.weight(1f)
                    )

                    // Documents Card
                    CategoryCard(
                        title = "Notes & Docs",
                        count = docCount,
                        icon = Icons.Default.Description,
                        tintColor = Color(0xFF34D399),
                        onClick = { onNavigateTab(VaultTab.DOCS_NOTES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Recently Added Carousel (Spec §5.4)
        if (recentItems.isNotEmpty()) {
            item {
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
                                    .width(110.dp)
                                    .clip(RoundedCornerShape(Dimens.RadiusCard))
                                    .background(VColor.Surface1)
                                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                                    .clickable { onOpenMedia(item) }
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
                                            thumbnailGenerator = viewModel.thumbnailGenerator,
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
                                            text = formatFileSize(item.fileSizeBytes),
                                            color = VColor.TextSecondary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private data class ChecklistStep(
    val id: Int,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val onClick: () -> Unit
)

/**
 * Spec 04 §X-20 / FR-01: First-run setup checklist card on Home.
 * Tracks 5 real states:
 * 1. PIN set (securityManager.isPinSetup)
 * 2. Fingerprint enabled (securityManager.isBiometricEnabled)
 * 3. Folder chosen (securityManager.vaultFolderUri != null)
 * 4. First scan run (allMedia.isNotEmpty())
 * 5. Resume mode configured (isShowResumeBannerEnabled || isAutoResumeAfterUnlockEnabled)
 * Disappears when all steps are completed or when dismissed.
 */
@Composable
private fun FirstRunChecklistCard(
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sec = viewModel.securityManager
    var isDismissed by remember { mutableStateOf(sec.isChecklistDismissed) }

    val isPinSet = sec.isPinSetup
    val isBiometricEnabled = sec.isBiometricEnabled
    val isFolderPicked = !sec.vaultFolderUri.isNullOrBlank()
    val isFirstScanDone = allMedia.isNotEmpty()
    val isResumeConfigured = sec.isShowResumeBannerEnabled || sec.isAutoResumeAfterUnlockEnabled

    val steps = listOf(
        ChecklistStep(
            id = 1,
            title = "Set Access PIN",
            description = "Create master vault PIN",
            isCompleted = isPinSet,
            onClick = { viewModel.navigateTo(Screen.PinEntry) }
        ),
        ChecklistStep(
            id = 2,
            title = "Enable Fingerprint Unlock",
            description = "Instant biometric authentication",
            isCompleted = isBiometricEnabled,
            onClick = { viewModel.selectTab(VaultTab.SETTINGS) }
        ),
        ChecklistStep(
            id = 3,
            title = "Pick Vault Folder",
            description = "Designate root directory for storage",
            isCompleted = isFolderPicked,
            onClick = onImportClick
        ),
        ChecklistStep(
            id = 4,
            title = "Run Initial Media Scan",
            description = "Index files, photos, and videos",
            isCompleted = isFirstScanDone,
            onClick = {
                if (isFolderPicked) {
                    viewModel.syncFolder()
                } else {
                    onImportClick()
                }
            }
        ),
        ChecklistStep(
            id = 5,
            title = "Configure Playback Resume",
            description = "Set auto-resume and disconnect behavior",
            isCompleted = isResumeConfigured,
            onClick = { viewModel.selectTab(VaultTab.SETTINGS) }
        )
    )

    val completedCount = steps.count { it.isCompleted }
    val allCompleted = completedCount == steps.size

    if (isDismissed || allCompleted) return

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.AccentA.copy(alpha = 0.4f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("first_run_checklist_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setup Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "$completedCount of 5 steps completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                TextButton(
                    onClick = {
                        sec.isChecklistDismissed = true
                        isDismissed = true
                    },
                    modifier = Modifier.testTag("dismiss_checklist_button")
                ) {
                    Text("Dismiss", color = VColor.TextTertiary, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { completedCount / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = VColor.AccentA,
                trackColor = VColor.Surface2
            )

            Spacer(modifier = Modifier.height(14.dp))

            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Dimens.RadiusButton))
                        .clickable(enabled = !step.isCompleted, onClick = step.onClick)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("checklist_step_${step.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = VColor.AccentA,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(2.dp, VColor.TextTertiary, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (step.isCompleted) VColor.TextSecondary else VColor.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!step.isCompleted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = VColor.TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

