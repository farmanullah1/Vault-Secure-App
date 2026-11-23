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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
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
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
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
    val greeting by viewModel.dashboardGreeting.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val dismissedTips by viewModel.dismissedCoachTips.collectAsState()
    val walletEntries by viewModel.walletEntries.collectAsState()
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val storageBreakdown by viewModel.storageBreakdown.collectAsState()
    val autoLockSeconds by viewModel.autoLockSecondsFlow.collectAsState()

    val cycleAutoLock = {
        val order = listOf(
            com.example.security.PinSecurityManager.AUTO_LOCK_IMMEDIATE,
            15,
            com.example.security.PinSecurityManager.AUTO_LOCK_1_MIN,
            com.example.security.PinSecurityManager.AUTO_LOCK_5_MIN,
            com.example.security.PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE
        )
        val idx = order.indexOf(autoLockSeconds)
        val next = order[(idx + 1) % order.size]
        viewModel.setQuickAutoLockSeconds(next)
    }

    if (allMedia.isEmpty()) {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen_content"),
            contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HomeGreetingBanner(
                    greeting = greeting,
                    statusLabel = "Encrypted • ${themeMode.label} • 0 items",
                    autoLockSeconds = autoLockSeconds,
                    onCycleAutoLock = cycleAutoLock,
                    onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) }
                )
            }
            item {
                com.example.ui.components.StorageAnalyzerCard(
                    breakdown = storageBreakdown,
                    onOpenHealthClick = { viewModel.navigateTo(Screen.Diagnostics) }
                )
            }
            item {
                QuickPrivacyToolsGrid(
                    walletCount = walletEntries.size,
                    isDecoy = isDecoy,
                    onOpenWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                    onOpenCamera = { viewModel.navigateTo(Screen.PrivateCamera()) },
                    onOpenBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) }
                )
            }
            item {
                FirstRunChecklistCard(
                    viewModel = viewModel,
                    allMedia = allMedia,
                    onImportClick = onImportClick
                )
            }
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                        .padding(24.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_vault),
                        contentDescription = "Empty Private Vault",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Your Private Vault is Ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Import photos, videos, audio, or use Private Camera & Secret Wallet directly above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = "Import Media",
                        onClick = onImportClick,
                        modifier = Modifier.testTag("empty_vault_import_btn")
                    )
                }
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
        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HomeGreetingBanner(
                greeting = greeting,
                statusLabel = "Encrypted • ${themeMode.label} • ${allMedia.size} item(s)",
                autoLockSeconds = autoLockSeconds,
                onCycleAutoLock = cycleAutoLock,
                onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) }
            )
        }

        item {
            com.example.ui.components.StorageAnalyzerCard(
                breakdown = storageBreakdown,
                onOpenHealthClick = { viewModel.navigateTo(Screen.Diagnostics) }
            )
        }

        if ("tip_home_tools" !in dismissedTips) {
            item {
                FeatureCoachCard(
                    title = "Tip: Tucked-Away Privacy Drawer",
                    description = "Tap the Tools grid icon in the header anytime for Quick Lock Timer, Health Check, Audio, Docs, Camera & Wallet.",
                    onDismiss = { viewModel.dismissCoachTip("tip_home_tools") }
                )
            }
        }

        item {
            QuickPrivacyToolsGrid(
                walletCount = walletEntries.size,
                isDecoy = isDecoy,
                onOpenWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                onOpenCamera = { viewModel.navigateTo(Screen.PrivateCamera()) },
                onOpenBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) }
            )
        }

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
                                    text = "${allMedia.size} TOTAL",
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
                                .clip(RoundedCornerShape(8.dp))
                                .background(VColor.Surface2)
                                .clickable { viewModel.navigateTo(Screen.Duplicates) }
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
                                    .pressable(onClick = {
                                        Haptics.tick()
                                        onOpenMedia(videoItem)
                                    })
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
                        tintColor = VColor.Photos,
                        onClick = {
                            Haptics.tick()
                            onNavigateTab(VaultTab.PHOTOS)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Videos Card
                    CategoryCard(
                        title = "Videos",
                        count = videoCount,
                        icon = Icons.Default.Movie,
                        tintColor = VColor.Videos,
                        onClick = {
                            Haptics.tick()
                            onNavigateTab(VaultTab.VIDEOS)
                        },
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
                        tintColor = VColor.Audio,
                        onClick = {
                            Haptics.tick()
                            onNavigateTab(VaultTab.AUDIO)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Documents Card
                    CategoryCard(
                        title = "Notes & Docs",
                        count = docCount,
                        icon = Icons.Default.Description,
                        tintColor = VColor.Files,
                        onClick = {
                            Haptics.tick()
                            onNavigateTab(VaultTab.DOCS_NOTES)
                        },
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
                                    .width(114.dp)
                                    .clip(RoundedCornerShape(Dimens.RadiusCard))
                                    .background(VColor.Surface1)
                                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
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
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = LocalMonoFontFamily.current,
                        fontFeatureSettings = "tnum"
                    )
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
            description = "Protect your safe with a master unlock code",
            isCompleted = isPinSet,
            onClick = { viewModel.navigateTo(Screen.PinEntry) }
        ),
        ChecklistStep(
            id = 2,
            title = "Enable Fingerprint Unlock",
            description = "Unlock quickly with fingerprint or face scan",
            isCompleted = isBiometricEnabled,
            onClick = { viewModel.selectTab(VaultTab.SETTINGS) }
        ),
        ChecklistStep(
            id = 3,
            title = "Pick Vault Folder",
            description = "Choose where your private media stays hidden",
            isCompleted = isFolderPicked,
            onClick = onImportClick
        ),
        ChecklistStep(
            id = 4,
            title = "Import Your First Files",
            description = "Securely store photos, videos, audio, or notes",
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
            title = "Headphone & Resume Guard",
            description = "Auto-pause when unplugged and resume neatly",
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

@Composable
private fun HomeGreetingBanner(
    greeting: String,
    statusLabel: String,
    autoLockSeconds: Int,
    onCycleAutoLock: () -> Unit,
    onGlobalSearchClick: () -> Unit
) {
    val timerLabel = when (autoLockSeconds) {
        com.example.security.PinSecurityManager.AUTO_LOCK_IMMEDIATE -> "Lock: Now"
        com.example.security.PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> "Lock: Exit"
        in 1..59 -> "Lock: ${autoLockSeconds}s"
        else -> "Lock: ${autoLockSeconds / 60}m"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting.ifBlank { "Private Safe" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_greeting_title")
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.AccentB
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Surface2)
                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(999.dp))
                    .pressable(onClick = { Haptics.tick(); onCycleAutoLock() })
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_lock_timer_pill")
            ) {
                Text(
                    text = timerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.AccentSolid
                )
            }
        }

        // Global Search Bar Trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(VColor.Surface1)
                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(14.dp))
                .pressable(onClick = {
                    Haptics.tick()
                    onGlobalSearchClick()
                })
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("home_global_search_trigger"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Search files, notes, tags & Secret Wallet...",
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickPrivacyToolsGrid(
    walletCount: Int,
    isDecoy: Boolean,
    onOpenWallet: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Privacy Suite Tools",
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrivacyToolMiniCard(
                title = "Secret Wallet",
                subtitle = if (isDecoy) "0 items" else "$walletCount sealed",
                icon = Icons.Default.Key,
                tint = VColor.AccentB,
                onClick = { Haptics.tick(); onOpenWallet() },
                modifier = Modifier.weight(1f).testTag("tool_secret_wallet")
            )
            PrivacyToolMiniCard(
                title = "Camera & Scan",
                subtitle = "Photo / PDF",
                icon = Icons.Default.CameraAlt,
                tint = VColor.Photos,
                onClick = { Haptics.tick(); onOpenCamera() },
                modifier = Modifier.weight(1f).testTag("tool_private_camera")
            )
            PrivacyToolMiniCard(
                title = "Private Web",
                subtitle = "Incognito",
                icon = Icons.Default.Public,
                tint = VColor.Audio,
                onClick = { Haptics.tick(); onOpenBrowser() },
                modifier = Modifier.weight(1f).testTag("tool_private_browser")
            )
        }
    }
}

@Composable
private fun PrivacyToolMiniCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.pressable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeatureCoachCard(
    title: String,
    description: String,
    onDismiss: () -> Unit
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.AccentB.copy(alpha = 0.45f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("feature_coach_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TipsAndUpdates,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("coach_tip_dismiss")) {
                Text("Got it", color = VColor.AccentB)
            }
        }
    }
}


