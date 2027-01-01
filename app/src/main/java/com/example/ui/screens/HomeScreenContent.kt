package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.PersonalRecordType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.security.BackupReminderPolicy
import com.example.security.LocalVaultCustomization
import com.example.security.PinSecurityManager
import com.example.ui.screens.personal.PersonalHubHomeCard
import com.example.ui.screens.vault.BackupOverduePill
import com.example.ui.screens.vault.CategoryCard
import com.example.ui.screens.vault.ContinueWatchingCarousel
import com.example.ui.screens.vault.DashboardSectionKeys
import com.example.ui.screens.vault.FarGalleryHomeCard
import com.example.ui.screens.vault.FavoritesQuickStrip
import com.example.ui.screens.vault.FeatureCoachCard
import com.example.ui.screens.vault.FirstRunChecklistCard
import com.example.ui.screens.vault.HomeDashboardCustomizeSheet
import com.example.ui.screens.vault.HomeEmptyVaultContent
import com.example.ui.screens.vault.HomeGreetingBanner
import com.example.ui.screens.vault.HomeMergedStorageCard
import com.example.ui.screens.vault.HomeQuickActionsRow
import com.example.ui.screens.vault.HomeRecentActivityCard
import com.example.ui.screens.vault.HomeSecurityStatusBar
import com.example.ui.screens.vault.PinnedAlbumsStrip
import com.example.ui.screens.vault.RecentlyAddedCarousel
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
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
    val personalRecordsList by viewModel.personalRecords.allRecords.collectAsState()
    val personalExpirySummary by viewModel.personalRecords.expirySummary.collectAsState()
    val customState = LocalVaultCustomization.current
    val isSimpleMode = customState.isSimpleMode
    val homeWave2 = customState.wave2.screens
    val effectiveGreeting = if (!isDecoy && homeWave2.homeGreetingTemplate.isNotBlank()) homeWave2.homeGreetingTemplate else greeting

    val journalCount = remember(personalRecordsList) {
        personalRecordsList.count { it.recordType == PersonalRecordType.JOURNAL.id }
    }
    val idCardCount = remember(personalRecordsList) {
        personalRecordsList.count { it.recordType == PersonalRecordType.ID_CARD.id }
    }
    val contactCount = remember(personalRecordsList) {
        personalRecordsList.count { it.recordType == PersonalRecordType.CONTACT.id }
    }

    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showMoreSections by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showPrivacyAuditSheet by remember { mutableStateOf(false) }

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
        viewModel.setQuickAutoLockSeconds(order[(idx + 1) % order.size])
    }

    val isSectionVisible: (String) -> Boolean = { key -> key !in hiddenSections }

    if (allMedia.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            HomeEmptyVaultContent(
                viewModel = viewModel,
                greeting = greeting,
                themeMode = themeMode,
                autoLockSeconds = autoLockSeconds,
                isDecoy = isDecoy,
                unseenIntruders = unseenIntruders,
                isBackupOverdue = isBackupOverdue,
                storageBreakdown = storageBreakdown,
                farGalleryConnection = farGalleryConnection,
                farGallerySyncing = farGallerySyncing,
                journalCount = journalCount,
                idCardCount = idCardCount,
                contactCount = contactCount,
                personalExpirySummary = personalExpirySummary,
                isSectionVisible = isSectionVisible,
                onCycleAutoLock = cycleAutoLock,
                onCustomizeClick = { showCustomizeSheet = true },
                onNavigateTab = onNavigateTab,
                onImportClick = onImportClick
            )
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
    val itemCountByFolder = remember(allMedia, showMoreSections) {
        if (showMoreSections) allMedia.groupingBy { it.folderName }.eachCount() else emptyMap()
    }
    val recentItems = remember(recentMediaWindow, allMedia, showMoreSections) {
        if (showMoreSections) {
            recentMediaWindow.ifEmpty { allMedia.sortedByDescending { it.dateAdded }.take(10) }
        } else {
            emptyList()
        }
    }

    val needsStatusAttention = isDecoy || unseenIntruders > 0 || isBackupOverdue
    val hasFarGallery = !isDecoy && !isSimpleMode && isSectionVisible(DashboardSectionKeys.FAR_GALLERY)
    val hasPinned = isSectionVisible(DashboardSectionKeys.PINNED_ALBUMS) && pinnedAlbums.isNotEmpty()
    val hasRecentActivity = !isSimpleMode && isSectionVisible(DashboardSectionKeys.RECENT_ACTIVITY) &&
        (transferHistory.isNotEmpty() || auditEvents.isNotEmpty())
    val hasRecentMedia = isSectionVisible(DashboardSectionKeys.RECENT_MEDIA) && recentItems.isNotEmpty()
    val hasCoachTip = !isSimpleMode && "tip_home_tools" !in dismissedTips
    val hasChecklist = !viewModel.securityManager.isChecklistDismissed
    val focusMode = homeWave2.homeFocusMode
    val hasMoreContent = hasFarGallery || hasPinned || hasRecentActivity || hasRecentMedia || hasCoachTip || hasChecklist ||
        (focusMode && (!isDecoy || continueResumeItems.isNotEmpty() || favoriteMediaWindow.isNotEmpty()))

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().testTag("home_screen_content"),
            contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 10.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HomeGreetingBanner(
                    greeting = effectiveGreeting,
                    statusLabel = stringResource(R.string.home_status_summary_fmt, themeMode.label, totalMediaCount),
                    autoLockSeconds = autoLockSeconds,
                    onCycleAutoLock = cycleAutoLock,
                    onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) },
                    onCustomizeClick = { showCustomizeSheet = true },
                    isFocusMode = focusMode,
                    onToggleFocusMode = {
                        com.example.security.VaultCustomizationStore.updateWave2 { w ->
                            w.copy(screens = w.screens.copy(homeFocusMode = !w.screens.homeFocusMode))
                        }
                    }
                )
            }
            if (isSectionVisible(DashboardSectionKeys.SECURITY_STATUS) && needsStatusAttention) {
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
            val orderedCoreKeys = customState.extras.homeSectionOrder.filter { it !in customState.extras.hiddenHomeSections }
            orderedCoreKeys.forEach { secKey ->
                when (secKey) {
                    com.example.security.HomeSectionKeys.QUICK_ACTIONS -> {
                        if (isSectionVisible(DashboardSectionKeys.QUICK_ACTIONS)) {
                            item(key = "home_sec_quick_actions") {
                                HomeQuickActionsRow(
                                    isDecoy = isDecoy,
                                    onImport = onImportClick,
                                    onCamera = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.PHOTO)) },
                                    onScanner = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.SCAN_PDF)) },
                                    onGallery = { viewModel.openGalleryTab() },
                                    onFiles = { onNavigateTab(VaultTab.FILES) },
                                    onWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                                    onBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
                                    onPdfStudio = { viewModel.navigateTo(Screen.PdfStudio()) },
                                    onCalendar = { showCalendarSheet = true },
                                    onPrivacyAudit = { showPrivacyAuditSheet = true }
                                )
                            }
                        }
                    }
                    com.example.security.HomeSectionKeys.PRIVACY_SUITE -> {
                        if (!isDecoy && !focusMode) {
                            item(key = "home_sec_privacy_suite") {
                                PersonalHubHomeCard(
                                    journalCount = journalCount, idCardCount = idCardCount, contactCount = contactCount,
                                    expirySummary = personalExpirySummary,
                                    onClick = { viewModel.navigateTo(Screen.PersonalHub()) },
                                    onQuickOpenSection = { section -> viewModel.navigateTo(Screen.PersonalHub(initialSection = section)) }
                                )
                            }
                        }
                    }
                    com.example.security.HomeSectionKeys.SUMMARY -> {
                        if (isSectionVisible(DashboardSectionKeys.STORAGE_HERO) && homeWave2.homeHeroStyle != com.example.security.HomeHeroStyle.MINIMAL_GREETING) {
                            item(key = "home_sec_summary") {
                                HomeMergedStorageCard(
                                    totalCount = totalMediaCount,
                                    photoCount = photoCount,
                                    videoCount = videoCount,
                                    audioCount = audioCount,
                                    docCount = docCount,
                                    breakdown = storageBreakdown,
                                    onOpenHealthClick = { viewModel.navigateTo(Screen.StorageAnalyzer) },
                                    onOpenDuplicatesClick = { viewModel.navigateTo(Screen.Duplicates) },
                                    compact = homeWave2.homeHeroStyle == com.example.security.HomeHeroStyle.COMPACT_STRIP || customState.extras.compactHomeHero
                                )
                            }
                        }
                    }
                }
            }
            if (!focusMode && isSectionVisible(DashboardSectionKeys.CONTINUE_WATCHING) && continueResumeItems.isNotEmpty()) {
                item { ContinueWatchingCarousel(continueResumeItems, playbackMemory, viewModel.thumbnailGenerator, onOpenMedia) }
            }
            if (!focusMode && isSectionVisible(DashboardSectionKeys.FAVORITES) && favoriteMediaWindow.isNotEmpty()) {
                item {
                    FavoritesQuickStrip(
                        favoriteItems = favoriteMediaWindow, thumbnailGenerator = viewModel.thumbnailGenerator,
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
                        text = stringResource(R.string.home_categories_title),
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryCard(stringResource(R.string.home_cat_photos), photoCount, Icons.Default.Image, VColor.Photos, { Haptics.tick(); onNavigateTab(VaultTab.PHOTOS) }, Modifier.weight(1f))
                            CategoryCard(stringResource(R.string.home_cat_videos), videoCount, Icons.Default.Movie, VColor.Videos, { Haptics.tick(); onNavigateTab(VaultTab.VIDEOS) }, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryCard(stringResource(R.string.home_cat_audio), audioCount, Icons.Default.Audiotrack, VColor.Audio, { Haptics.tick(); onNavigateTab(VaultTab.AUDIO) }, Modifier.weight(1f))
                            CategoryCard(stringResource(R.string.home_cat_docs), docCount, Icons.Default.Description, VColor.Files, { Haptics.tick(); onNavigateTab(VaultTab.DOCS_NOTES) }, Modifier.weight(1f))
                        }
                    }
                }
            }
            if (hasMoreContent) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassPanel(
                            radius = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    Haptics.tick()
                                    showMoreSections = !showMoreSections
                                }
                                .testTag("home_more_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimens.Touch)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(
                                        if (showMoreSections) R.string.home_more_hide
                                        else R.string.home_more_show
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextSecondary
                                )
                                Icon(
                                    imageVector = if (showMoreSections) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = VColor.TextSecondary
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showMoreSections,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (focusMode && !isDecoy) {
                                    PersonalHubHomeCard(
                                        journalCount = journalCount, idCardCount = idCardCount, contactCount = contactCount,
                                        expirySummary = personalExpirySummary,
                                        onClick = { viewModel.navigateTo(Screen.PersonalHub()) },
                                        onQuickOpenSection = { s -> viewModel.navigateTo(Screen.PersonalHub(initialSection = s)) }
                                    )
                                }
                                if (focusMode && continueResumeItems.isNotEmpty()) {
                                    ContinueWatchingCarousel(continueResumeItems, playbackMemory, viewModel.thumbnailGenerator, onOpenMedia)
                                }
                                if (focusMode && favoriteMediaWindow.isNotEmpty()) {
                                    FavoritesQuickStrip(favoriteMediaWindow, viewModel.thumbnailGenerator, onOpenMedia, onSeeAllFavorites = {
                                        viewModel.resetAllFilters(); if (!showFavoritesOnly) viewModel.toggleFavoritesOnly(); onNavigateTab(VaultTab.PHOTOS)
                                    })
                                }
                                if (hasChecklist) { FirstRunChecklistCard(viewModel = viewModel, allMedia = allMedia, onImportClick = onImportClick) }
                                if (hasPinned) {
                                    PinnedAlbumsStrip(
                                        pinnedAlbums = pinnedAlbums,
                                        unlockedAlbumFolders = unlockedAlbumFolders,
                                        itemCountByFolder = itemCountByFolder,
                                        onOpenAlbum = { album ->
                                            val isLocked = (album.isLocked || album.pinHashHex.isNotBlank()) && album.folderName !in unlockedAlbumFolders
                                            if (isLocked) onNavigateTab(VaultTab.ALBUMS)
                                            else {
                                                viewModel.selectFolder(album.folderName)
                                                onNavigateTab(VaultTab.PHOTOS)
                                            }
                                        }
                                    )
                                }
                                if (hasRecentMedia) { RecentlyAddedCarousel(recentItems, viewModel.thumbnailGenerator, onOpenMedia) }
                                if (hasRecentActivity) {
                                    HomeRecentActivityCard(transferHistory, auditEvents, { onNavigateTab(VaultTab.FILES) }, { viewModel.navigateTo(Screen.Diagnostics) })
                                }
                                if (hasFarGallery) {
                                    FarGalleryHomeCard(farGalleryConnection, farGallerySyncing, { viewModel.navigateTo(Screen.FarGallery) }, { viewModel.farGallery.syncNow() })
                                }
                                if (hasCoachTip) {
                                    FeatureCoachCard(stringResource(R.string.home_tip_drawer_title), stringResource(R.string.home_tip_drawer_desc)) {
                                        viewModel.dismissCoachTip("tip_home_tools")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(36.dp)) }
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

    com.example.ui.screens.vault.HomeFeatureSheetsHost(
        viewModel = viewModel,
        allMedia = allMedia,
        isDecoy = isDecoy,
        showCalendar = showCalendarSheet,
        onDismissCalendar = { showCalendarSheet = false },
        showPrivacyAudit = showPrivacyAuditSheet,
        onDismissPrivacyAudit = { showPrivacyAuditSheet = false },
        onOpenMedia = onOpenMedia
    )
}
