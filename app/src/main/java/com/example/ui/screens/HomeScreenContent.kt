package com.example.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import com.example.ui.components.StorageAnalyzerCard
import com.example.ui.screens.vault.CategoryCard
import com.example.ui.screens.vault.ContinueWatchingCarousel
import com.example.ui.screens.vault.FeatureCoachCard
import com.example.ui.screens.vault.FirstRunChecklistCard
import com.example.ui.screens.vault.HomeGreetingBanner
import com.example.ui.screens.vault.QuickPrivacyToolsGrid
import com.example.ui.screens.vault.RecentlyAddedCarousel
import com.example.ui.screens.vault.VaultStorageHeroCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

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
            PinSecurityManager.AUTO_LOCK_IMMEDIATE,
            15,
            PinSecurityManager.AUTO_LOCK_1_MIN,
            PinSecurityManager.AUTO_LOCK_5_MIN,
            PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE
        )
        val idx = order.indexOf(autoLockSeconds)
        val next = order[(idx + 1) % order.size]
        viewModel.setQuickAutoLockSeconds(next)
    }

    if (allMedia.isEmpty()) {
        LazyColumn(
            modifier = modifier.fillMaxSize().testTag("home_screen_content"),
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
                StorageAnalyzerCard(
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
                    Text("Your Private Vault is Ready", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Import photos, videos, audio, or use Private Camera & Secret Wallet directly above.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(text = "Import Media", onClick = onImportClick, modifier = Modifier.testTag("empty_vault_import_btn"))
                }
            }
        }
        return
    }

    val stat = remember { runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull() }
    val totalSpace = stat?.totalBytes ?: (64L * 1024 * 1024 * 1024)
    val availableSpace = stat?.availableBytes ?: (32L * 1024 * 1024 * 1024)
    val usedSpace = (totalSpace - availableSpace).coerceAtLeast(0L)
    val usedRatio = (usedSpace.toFloat() / totalSpace.coerceAtLeast(1L)).coerceIn(0f, 1f)

    val photoCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.PHOTO.name } }
    val videoCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.VIDEO.name } }
    val audioCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.AUDIO.name } }
    val docCount = remember(allMedia) {
        allMedia.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
    }

    val continueVideos = remember(allMedia, playbackMemory) {
        allMedia.filter { item ->
            if (item.mediaType != MediaType.VIDEO.name) return@filter false
            val mem = playbackMemory[item.id]
            mem != null && !mem.finished && mem.positionMs >= 10_000L
        }.sortedByDescending { playbackMemory[it.id]?.updatedAt ?: 0L }
    }
    val recentItems = remember(allMedia) { allMedia.sortedByDescending { it.dateAdded }.take(10) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("home_screen_content"),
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
            StorageAnalyzerCard(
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
        item {
            FirstRunChecklistCard(viewModel = viewModel, allMedia = allMedia, onImportClick = onImportClick)
        }
        item {
            VaultStorageHeroCard(
                totalCount = allMedia.size,
                photoCount = photoCount,
                videoCount = videoCount,
                audioCount = audioCount,
                docCount = docCount,
                usedSpace = usedSpace,
                totalSpace = totalSpace,
                usedRatio = usedRatio,
                onOpenDuplicates = { viewModel.navigateTo(Screen.Duplicates) }
            )
        }
        if (continueVideos.isNotEmpty()) {
            item {
                ContinueWatchingCarousel(
                    continueVideos = continueVideos,
                    playbackMemory = playbackMemory,
                    thumbnailGenerator = viewModel.thumbnailGenerator,
                    onOpenMedia = onOpenMedia
                )
            }
        }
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryCard("Photos", photoCount, Icons.Default.Image, VColor.Photos, { Haptics.tick(); onNavigateTab(VaultTab.PHOTOS) }, Modifier.weight(1f))
                    CategoryCard("Videos", videoCount, Icons.Default.Movie, VColor.Videos, { Haptics.tick(); onNavigateTab(VaultTab.VIDEOS) }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryCard("Audio", audioCount, Icons.Default.Audiotrack, VColor.Audio, { Haptics.tick(); onNavigateTab(VaultTab.AUDIO) }, Modifier.weight(1f))
                    CategoryCard("Notes & Docs", docCount, Icons.Default.Description, VColor.Files, { Haptics.tick(); onNavigateTab(VaultTab.DOCS_NOTES) }, Modifier.weight(1f))
                }
            }
        }
        if (recentItems.isNotEmpty()) {
            item {
                RecentlyAddedCarousel(
                    recentItems = recentItems,
                    thumbnailGenerator = viewModel.thumbnailGenerator,
                    onOpenMedia = onOpenMedia
                )
            }
        }
        item { Spacer(modifier = Modifier.height(48.dp)) }
    }
}
