package com.example.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.security.BackupReminderPolicy
import com.example.security.PinSecurityManager
import com.example.ui.components.StorageAnalyzerCard
import com.example.ui.screens.vault.BackupOverduePill
import com.example.ui.screens.vault.CategoryCard
import com.example.ui.screens.vault.ContinueWatchingCarousel
import com.example.ui.screens.vault.DashboardSectionKeys
import com.example.ui.screens.vault.FarGalleryHomeCard
import com.example.ui.screens.vault.FavoritesQuickStrip
import com.example.ui.screens.vault.FeatureCoachCard
import com.example.ui.screens.vault.FirstRunChecklistCard
import com.example.ui.screens.vault.HomeDashboardCustomizeSheet
import com.example.ui.screens.vault.HomeGreetingBanner
import com.example.ui.screens.vault.HomeQuickActionsRow
import com.example.ui.screens.vault.HomeRecentActivityCard
import com.example.ui.screens.vault.HomeSecurityStatusBar
import com.example.ui.screens.vault.PinnedAlbumsStrip
import com.example.ui.screens.vault.RecentlyAddedCarousel
import com.example.ui.screens.vault.VaultStorageHeroCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.CameraCaptureMode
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
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val storageBreakdown by viewModel.storageBreakdown.collectAsState()
    val autoLockSeconds by viewModel.autoLockSecondsFlow.collectAsState()
    val typeCountsAndBytes by viewModel.typeCountsAndBytes.collectAsState()
    val favoriteMediaWindow by viewModel.favoriteMediaWindow.collectAsState()
    val recentMediaWindow by viewModel.recentMediaWindow.collectAsState()
    val albumMetadata by viewModel.albumMetadata.collectAsState()
    val unlockedAlbumFolders by viewModel.unlockedAlbumFolders.collectAsState()
    val lastBackupTs by viewModel.lastBackupTimestampMs.collectAsState()
    val backupIntervalDays by viewModel.backupReminderIntervalDays.collectAsState()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsState()
    val unseenIntruders by viewModel.unseenIntruderCount.collectAsState()
    val farGalleryConnection by viewModel.farGallery.primaryConnection.collectAsState()
    val farGallerySyncing by viewModel.farGallery.isSyncing.collectAsState()
    val transferHistory by viewModel.transferHistory.collectAsState()
    val auditEvents by viewModel.securityAuditEvents.collectAsState()
    val hiddenSections by viewModel.dashboardHiddenSections.collectAsState()

    var showCustomizeSheet by remember { mutableStateOf(false) }

    val isBackupOverdue = remember(lastBackupTs, backupIntervalDays, isDecoy) {
        !isDecoy && BackupReminderPolicy.isBackupOverdue(lastBackupTs, backupIntervalDays)
    }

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

    val isSectionVisible: (String) -> Boolean = { key -> key !in hiddenSections }

    if (allMedia.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().testTag("home_screen_content"),
            contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HomeGreetingBanner(
                    greeting = greeting,
                    statusLabel = "Encrypted • ${themeMode.label} • 0 items",
                    autoLockSeconds = autoLockSeconds,
                    onCycleAutoLock = cycleAutoLock,
                    onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) },
                    onCustomizeClick = { showCustomizeSheet = true }
                )
            }
            if (isSectionVisible(DashboardSectionKeys.SECURITY_STATUS)) {
                item {
                    HomeSecurityStatusBar(
                        isDecoy = isDecoy,
                        unseenIntruders = unseenIntruders,
                        isBackupOverdue = isBackupOverdue,
                        onOpenIntruders = { viewModel.navigateTo(Screen.IntruderLogs) },
                        onOpenSettings = { onNavigateTab(VaultTab.SETTINGS) },
                        onOpenDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) }
                    )
                }
            }
            if (isSectionVisible(DashboardSectionKeys.QUICK_ACTIONS)) {
                item {
                    HomeQuickActionsRow(
                        isDecoy = isDecoy,
                        onImport = onImportClick,
                        onCamera = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.PHOTO)) },
                        onScanner = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.SCAN_PDF)) },
                        onGallery = { viewModel.openGalleryTab() },
                        onFiles = { onNavigateTab(VaultTab.FILES) },
                        onWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                        onBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
                        onPdfStudio = { viewModel.navigateTo(Screen.PdfStudio()) }
                    )
                }
            }
            if (!isDecoy && isSectionVisible(DashboardSectionKeys.FAR_GALLERY)) {
                item {
                    FarGalleryHomeCard(
                        connection = farGalleryConnection,
                        isSyncing = farGallerySyncing,
                        onOpenFarGallery = { viewModel.navigateTo(Screen.FarGallery) },
                        onSyncNow = { viewModel.farGallery.syncNow() }
                    )
                }
            }
            item {
                StorageAnalyzerCard(
                    breakdown = storageBreakdown,
                    onOpenHealthClick = { viewModel.navigateTo(Screen.Diagnostics) }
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
                GlassPanel(
                    radius = Dimens.RadiusCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_vault),
                            contentDescription = "Empty Private Vault",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(152.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(22.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Your Private Vault is Ready", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Import photos, scan documents, or connect Far-Gallery from the actions above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton(text = "Import Media", onClick = onImportClick, modifier = Modifier.testTag("empty_vault_import_btn"))
                    }
                }
            }
        }
        }
        if (showCustomizeSheet) {
            HomeDashboardCustomizeSheet(
                hiddenSections = hiddenSections,
                onToggleSection = viewModel::toggleDashboardSection,
                onResetAll = viewModel::resetDashboardSections,
                onDismiss = { showCustomizeSheet = false }
            )
        }
        return
    }

    val stat = remember { runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull() }
    val totalSpace = stat?.totalBytes ?: (64L * 1024 * 1024 * 1024)
    val availableSpace = stat?.availableBytes ?: (32L * 1024 * 1024 * 1024)
    val usedSpace = (totalSpace - availableSpace).coerceAtLeast(0L)
    val usedRatio = (usedSpace.toFloat() / totalSpace.coerceAtLeast(1L)).coerceIn(0f, 1f)

    val statsByType = remember(typeCountsAndBytes) { typeCountsAndBytes.associateBy { it.mediaType } }
    val photoCount = statsByType[MediaType.PHOTO.name]?.itemCount ?: remember(allMedia) { allMedia.count { it.mediaType == MediaType.PHOTO.name } }
    val videoCount = statsByType[MediaType.VIDEO.name]?.itemCount ?: remember(allMedia) { allMedia.count { it.mediaType == MediaType.VIDEO.name } }
    val audioCount = statsByType[MediaType.AUDIO.name]?.itemCount ?: remember(allMedia) { allMedia.count { it.mediaType == MediaType.AUDIO.name } }
    val docCount = if (statsByType.isNotEmpty()) {
        (statsByType[MediaType.DOCUMENT.name]?.itemCount ?: 0) + (statsByType[MediaType.NOTE.name]?.itemCount ?: 0)
    } else {
        remember(allMedia) { allMedia.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name } }
    }
    val totalMediaCount = if (statsByType.isNotEmpty()) statsByType.values.sumOf { it.itemCount } else allMedia.size

    val continueResumeItems = remember(allMedia, playbackMemory) {
        allMedia.filter { item ->
            val mem = playbackMemory[item.id] ?: return@filter false
            val isVideoResume = item.mediaType == MediaType.VIDEO.name && !mem.finished && mem.positionMs >= 10_000L
            val isPdfResume = (item.fileName.endsWith(".pdf", ignoreCase = true) || item.mimeType == "application/pdf") &&
                mem.lastPdfPage > 0 && mem.pdfPageCount > 1 && mem.lastPdfPage < mem.pdfPageCount - 1
            isVideoResume || isPdfResume
        }.sortedByDescending { playbackMemory[it.id]?.updatedAt ?: 0L }
    }
    val pinnedAlbums = remember(albumMetadata) {
        albumMetadata.values.filter { it.isPinned }.sortedBy { it.folderName }
    }
    val itemCountByFolder = remember(allMedia) { allMedia.groupingBy { it.folderName }.eachCount() }
    val recentItems = remember(recentMediaWindow, allMedia) {
        recentMediaWindow.ifEmpty { allMedia.sortedByDescending { it.dateAdded }.take(10) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().testTag("home_screen_content"),
        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HomeGreetingBanner(
                greeting = greeting,
                statusLabel = "Encrypted • ${themeMode.label} • $totalMediaCount item(s)",
                autoLockSeconds = autoLockSeconds,
                onCycleAutoLock = cycleAutoLock,
                onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) },
                onCustomizeClick = { showCustomizeSheet = true }
            )
        }
        if (isSectionVisible(DashboardSectionKeys.SECURITY_STATUS)) {
            item {
                HomeSecurityStatusBar(
                    isDecoy = isDecoy,
                    unseenIntruders = unseenIntruders,
                    isBackupOverdue = isBackupOverdue,
                    onOpenIntruders = { viewModel.navigateTo(Screen.IntruderLogs) },
                    onOpenSettings = { onNavigateTab(VaultTab.SETTINGS) },
                    onOpenDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) }
                )
            }
        }
        if (isBackupOverdue) {
            item {
                BackupOverduePill(
                    summaryText = BackupReminderPolicy.reminderSummary(lastBackupTs, backupIntervalDays),
                    onOpenSettings = { onNavigateTab(VaultTab.SETTINGS) }
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.QUICK_ACTIONS)) {
            item {
                HomeQuickActionsRow(
                    isDecoy = isDecoy,
                    onImport = onImportClick,
                    onCamera = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.PHOTO)) },
                    onScanner = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.SCAN_PDF)) },
                    onGallery = { viewModel.openGalleryTab() },
                    onFiles = { onNavigateTab(VaultTab.FILES) },
                    onWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                    onBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
                    onPdfStudio = { viewModel.navigateTo(Screen.PdfStudio()) }
                )
            }
        }
        if (!isDecoy && isSectionVisible(DashboardSectionKeys.FAR_GALLERY)) {
            item {
                FarGalleryHomeCard(
                    connection = farGalleryConnection,
                    isSyncing = farGallerySyncing,
                    onOpenFarGallery = { viewModel.navigateTo(Screen.FarGallery) },
                    onSyncNow = { viewModel.farGallery.syncNow() }
                )
            }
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
            StorageAnalyzerCard(
                breakdown = storageBreakdown,
                onOpenHealthClick = { viewModel.navigateTo(Screen.StorageAnalyzer) }
            )
        }
        if (isSectionVisible(DashboardSectionKeys.PINNED_ALBUMS) && pinnedAlbums.isNotEmpty()) {
            item {
                PinnedAlbumsStrip(
                    pinnedAlbums = pinnedAlbums,
                    unlockedAlbumFolders = unlockedAlbumFolders,
                    itemCountByFolder = itemCountByFolder,
                    onOpenAlbum = { album ->
                        val isLocked = (album.isLocked || album.pinHashHex.isNotBlank()) && album.folderName !in unlockedAlbumFolders
                        if (isLocked) {
                            onNavigateTab(VaultTab.ALBUMS)
                        } else {
                            viewModel.selectFolder(album.folderName)
                            onNavigateTab(VaultTab.PHOTOS)
                        }
                    }
                )
            }
        }
        item {
            FirstRunChecklistCard(viewModel = viewModel, allMedia = allMedia, onImportClick = onImportClick)
        }
        if (isSectionVisible(DashboardSectionKeys.STORAGE_HERO)) {
            item {
                VaultStorageHeroCard(
                    totalCount = totalMediaCount,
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
        }
        if (isSectionVisible(DashboardSectionKeys.CONTINUE_WATCHING) && continueResumeItems.isNotEmpty()) {
            item {
                ContinueWatchingCarousel(
                    continueVideos = continueResumeItems,
                    playbackMemory = playbackMemory,
                    thumbnailGenerator = viewModel.thumbnailGenerator,
                    onOpenMedia = onOpenMedia
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.RECENT_ACTIVITY) && (transferHistory.isNotEmpty() || auditEvents.isNotEmpty())) {
            item {
                HomeRecentActivityCard(
                    transfers = transferHistory,
                    audits = auditEvents,
                    onOpenFiles = { onNavigateTab(VaultTab.FILES) },
                    onOpenDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) }
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.FAVORITES) && favoriteMediaWindow.isNotEmpty()) {
            item {
                FavoritesQuickStrip(
                    favoriteItems = favoriteMediaWindow,
                    thumbnailGenerator = viewModel.thumbnailGenerator,
                    onOpenMedia = onOpenMedia,
                    onSeeAllFavorites = {
                        viewModel.resetAllFilters()
                        if (!showFavoritesOnly) viewModel.toggleFavoritesOnly()
                        onNavigateTab(VaultTab.PHOTOS)
                    }
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.CATEGORIES)) {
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
        }
        if (isSectionVisible(DashboardSectionKeys.RECENT_MEDIA) && recentItems.isNotEmpty()) {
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

    if (showCustomizeSheet) {
        HomeDashboardCustomizeSheet(
            hiddenSections = hiddenSections,
            onToggleSection = viewModel::toggleDashboardSection,
            onResetAll = viewModel::resetDashboardSections,
            onDismiss = { showCustomizeSheet = false }
        )
    }
}
