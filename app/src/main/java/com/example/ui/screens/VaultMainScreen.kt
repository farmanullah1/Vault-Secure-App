package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.SafeMode
import com.example.core.SafeModeBanner
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.storage.StorageState
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.vault.CompactFilterBar
import com.example.ui.screens.vault.GalleryModeToggleBar
import com.example.ui.screens.vault.GallerySubViewStrip
import com.example.ui.screens.vault.StorageOfflineBanner
import com.example.ui.screens.vault.VaultFloatingBottomBar
import com.example.ui.screens.vault.VaultMainModalHost
import com.example.ui.screens.vault.VaultMainModalState
import com.example.ui.screens.vault.VaultMainTabContent
import com.example.ui.screens.vault.VaultMainTopBar
import com.example.ui.screens.vault.VaultNavigationRail
import com.example.ui.screens.vault.VaultSelectionBottomBar
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
fun VaultMainScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val filteredMedia by viewModel.filteredMedia.collectAsState()
    val pagedMediaWindow by viewModel.pagedMediaWindow.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedItemIds by viewModel.selectedItemIds.collectAsState()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsState()
    val audioMiniState by viewModel.audioMiniState.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val selectedDurationBucket by viewModel.selectedDurationBucket.collectAsState()
    val isGroupByLength by viewModel.isGroupByLength.collectAsState()
    val playbackMemory by viewModel.playbackMemory.collectAsState()
    val storageState by viewModel.storageWatcher.state.collectAsState()
    val isIncognito by viewModel.isIncognito.collectAsState()
    val trashRetentionDays by viewModel.trashRetentionDays.collectAsState()
    val albumMetadata by viewModel.albumMetadata.collectAsState()
    val unlockedAlbumFolders by viewModel.unlockedAlbumFolders.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val savedFilterViews by viewModel.savedFilterViews.collectAsState()
    val activeFilterCount by viewModel.activeFilterCount.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val selectedFolder by viewModel.selectedFolder.collectAsState()
    val isMasonryGrid by viewModel.isMasonryGrid.collectAsState()
    val mediaAlbumRefs by viewModel.mediaAlbumRefs.collectAsState()
    val trashMedia by viewModel.trashMedia.collectAsState()
    val gallerySubView by viewModel.gallerySubView.collectAsState()
    val timelineGroupingMode by viewModel.timelineGroupingMode.collectAsState()
    val showGridFilenames by viewModel.showGridFilenames.collectAsState()

    var showSearch by remember { mutableStateOf(false) }
    var showToolsDrawer by remember { mutableStateOf(false) }
    var showUnifiedFilterSheet by remember { mutableStateOf(false) }
    var showQuickThemeSheet by remember { mutableStateOf(false) }
    var showBatchTagsDialog by remember { mutableStateOf(false) }
    var albumToCustomize by remember { mutableStateOf<String?>(null) }
    var albumToPinConfig by remember { mutableStateOf<String?>(null) }
    var pendingUnlockRequest by remember { mutableStateOf<Pair<VaultAlbumEntity, () -> Unit>?>(null) }
    var currentAlbumPath by remember { mutableStateOf<String?>(null) }
    var selectedAlbumPreview by remember { mutableStateOf<String?>(null) }
    var showImportChoiceDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showPurgeConfirm by remember { mutableStateOf(false) }
    var itemToPurge by remember { mutableStateOf<VaultMediaItem?>(null) }
    var showSecureShredOption by remember { mutableStateOf(false) }
    var showPurgeBatchConfirm by remember { mutableStateOf(false) }
    var isMoveSelected by remember { mutableStateOf(false) }
    var showFirstTimeSetup by remember { mutableStateOf(!viewModel.securityManager.isFirstTimeSetupDone) }
    var isTimelineView by remember { mutableStateOf(false) }
    val collapsedMonths = remember { mutableStateListOf<String>() }
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }
    var showLinkToFolderDialog by remember { mutableStateOf(false) }
    var showFabActionMenu by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }
    var exifScrubTargets by remember { mutableStateOf<List<VaultMediaItem>?>(null) }

    val isSelectionMode = selectedItemIds.isNotEmpty()
    val selectedPhotos = remember(allMedia, selectedItemIds) {
        allMedia.filter { selectedItemIds.contains(it.id) && it.mediaType == MediaType.PHOTO.name }
    }
    val selectedBytes = remember(allMedia, trashMedia, selectedItemIds) {
        if (selectedItemIds.isEmpty()) 0L
        else (allMedia + trashMedia).asSequence().filter { selectedItemIds.contains(it.id) }.sumOf { it.fileSizeBytes }
    }

    // Windowed grid/list slice keeps Compose layout bounded when viewing thousands of items
    val windowLimit = pagedMediaWindow.size.coerceAtLeast(120)
    val isWindowActive = searchQuery.isBlank() && activeFilterCount == 0
    val displayedTabMedia = remember(filteredMedia, windowLimit, isWindowActive) {
        if (isWindowActive && filteredMedia.size > windowLimit) {
            filteredMedia.take(windowLimit)
        } else {
            filteredMedia
        }
    }
    val hasMoreInTab = displayedTabMedia.size < filteredMedia.size

    fun openMediaItem(item: VaultMediaItem) {
        when (com.example.data.files.FileFormatHelper.classify(item)) {
            com.example.data.files.FileKind.IMAGE -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
            com.example.data.files.FileKind.VIDEO -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
            com.example.data.files.FileKind.AUDIO -> {
                viewModel.setActiveAudio(item)
                viewModel.navigateTo(Screen.AudioPlayer(item.id))
            }
            com.example.data.files.FileKind.NOTE -> viewModel.navigateTo(Screen.NoteViewer(item.id))
            com.example.data.files.FileKind.PDF -> viewModel.navigateTo(Screen.PdfViewer(item.id))
            com.example.data.files.FileKind.ZIP -> viewModel.navigateTo(Screen.ZipArchiveViewer(item.id))
            com.example.data.files.FileKind.TEXT,
            com.example.data.files.FileKind.MARKDOWN,
            com.example.data.files.FileKind.JSON,
            com.example.data.files.FileKind.CSV,
            com.example.data.files.FileKind.XML -> viewModel.navigateTo(Screen.TextFileEditor(item.id))
            else -> viewModel.navigateTo(Screen.FileManager)
        }
    }

    BackHandler {
        when {
            isSelectionMode -> viewModel.clearSelection()
            showSearch -> {
                showSearch = false
                viewModel.setSearchQuery("")
            }
            selectedTab == VaultTab.ALBUMS && currentAlbumPath != null -> {
                currentAlbumPath = currentAlbumPath?.substringBeforeLast('/', "")?.ifBlank { null }
            }
            selectedTab != VaultTab.ALL -> viewModel.selectTab(VaultTab.ALL)
            else -> viewModel.lockVault()
        }
    }

    val docsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importMedia(uris, isMoveSelected)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.importMedia(uris, isMoveSelected)
    }

    val batchExportFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) viewModel.batchExportSelected(treeUri)
    }

    val photoCount = allMedia.count { it.mediaType == MediaType.PHOTO.name }
    val videoCount = allMedia.count { it.mediaType == MediaType.VIDEO.name }
    val audioCount = allMedia.count { it.mediaType == MediaType.AUDIO.name }
    val docsNotesCount = allMedia.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }

    val windowClass = rememberWindowClass()
    val useNavRail = windowClass != WindowWidthSizeClass.Compact

    Row(modifier = modifier.fillMaxSize().background(VColor.Bg).testTag("vault_main_screen")) {
        if (useNavRail) {
            VaultNavigationRail(
                selectedTab = selectedTab,
                photoCount = photoCount,
                videoCount = videoCount,
                audioCount = audioCount,
                docsNotesCount = docsNotesCount,
                isDecoyActive = isDecoyActive,
                onSelectTab = viewModel::selectTab,
                onOpenGallery = viewModel::openGalleryTab,
                onOpenWallet = { viewModel.navigateTo(Screen.SecretWallet) }
            )
        }

        Scaffold(
            topBar = {
                VaultMainTopBar(
                    selectedTab = selectedTab,
                    isSelectionMode = isSelectionMode,
                    selectedCount = selectedItemIds.size,
                    selectedBytes = selectedBytes,
                    hasSelectedPhotos = selectedPhotos.isNotEmpty(),
                    showSearch = showSearch,
                    searchQuery = searchQuery,
                    isIncognito = isIncognito,
                    trashCount = trashCount,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onCloseSearch = { viewModel.setSearchQuery(""); showSearch = false },
                    onSelectTab = viewModel::selectTab,
                    onSelectAll = viewModel::selectAll,
                    onClearSelection = viewModel::clearSelection,
                    onRestoreSelected = viewModel::restoreSelectedFromTrash,
                    onOpenPurgeBatch = { showPurgeBatchConfirm = true },
                    onEmptyTrash = { showEmptyTrashConfirm = true },
                    onScrubSelectedExif = { exifScrubTargets = selectedPhotos },
                    onOpenBatchTags = { showBatchTagsDialog = true },
                    onOpenBatchDelete = { showBatchDeleteConfirm = true },
                    onOpenBatchRename = { showBatchRenameDialog = true },
                    onOpenMoveToFolder = { showMoveToFolderDialog = true },
                    onBatchFavorite = { viewModel.batchFavoriteSelected(true) },
                    onOpenGlobalSearch = { viewModel.setShowGlobalSearch(true) },
                    onOpenToolsDrawer = { showToolsDrawer = true },
                    onOpenQuickTheme = { showQuickThemeSheet = true },
                    onLockVault = viewModel::lockVault
                )
            },
            bottomBar = {
                Column {
                    if (!isSelectionMode && audioMiniState.activeItem != null) {
                        AudioMiniPlayerBar(
                            state = audioMiniState,
                            onOpenFullPlayer = {
                                audioMiniState.activeItem?.let { viewModel.navigateTo(Screen.AudioPlayer(it.id)) }
                            },
                            onTogglePlayPause = { viewModel.toggleAudioPlayback() },
                            onNext = { viewModel.audioController.playNext() },
                            onClose = { viewModel.stopAudioPlayback() }
                        )
                    }
                    if (isSelectionMode && selectedTab != VaultTab.TRASH) {
                        VaultSelectionBottomBar(
                            hasSelectedPhotos = selectedPhotos.isNotEmpty(),
                            onTag = { showBatchTagsDialog = true },
                            onMoveAlbum = { showMoveToFolderDialog = true },
                            onLinkAlbum = { showLinkToFolderDialog = true },
                            onFavorite = { viewModel.batchFavoriteSelected(true) },
                            onScrubExif = { exifScrubTargets = selectedPhotos },
                            onExport = { batchExportFolderPicker.launch(null) },
                            onTrash = { showBatchDeleteConfirm = true }
                        )
                    } else if (!useNavRail) {
                        VaultFloatingBottomBar(
                            selectedTab = selectedTab,
                            photoCount = photoCount,
                            videoCount = videoCount,
                            onSelectTab = viewModel::selectTab,
                            onOpenGallery = viewModel::openGalleryTab
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab != VaultTab.SETTINGS && selectedTab != VaultTab.FILES && !isSelectionMode) {
                    FloatingActionButton(
                        onClick = { Haptics.tick(); showFabActionMenu = true },
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("import_media_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add to Vault")
                    }
                }
            },
            containerColor = VColor.Bg,
            modifier = Modifier.weight(1f).imePadding()
        ) { innerPadding ->
            val ambientTintColor = when (selectedTab) {
                VaultTab.PHOTOS -> VColor.Photos
                VaultTab.VIDEOS -> VColor.Videos
                VaultTab.FILES -> VColor.Files
                VaultTab.AUDIO -> VColor.Audio
                VaultTab.DOCS_NOTES -> VColor.Files
                VaultTab.TRASH -> VColor.Danger
                else -> VColor.AccentSolid
            }
            VaultAmbientBackground(
                tintColor = ambientTintColor,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    VaultErrorBanner(
                        error = errorBanner,
                        onRetry = viewModel::retryLastError,
                        onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
                        onDismiss = viewModel::dismissError
                    )

                    if (SafeMode.active) {
                        SafeModeBanner(
                            onDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) },
                            onExit = viewModel::exitSafeMode,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                        )
                    }

                    if (storageState == StorageState.OFFLINE) {
                        StorageOfflineBanner(onRetry = { viewModel.storageWatcher.refresh() })
                    }

                    if (selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS ||
                        selectedTab == VaultTab.AUDIO || selectedTab == VaultTab.DOCS_NOTES
                    ) {
                        CompactFilterBar(
                            selectedTab = selectedTab,
                            activeFilterCount = activeFilterCount,
                            showSearch = showSearch,
                            showFavoritesOnly = showFavoritesOnly,
                            selectedDurationBucket = selectedDurationBucket,
                            selectedFolder = selectedFolder,
                            savedFilterViews = savedFilterViews,
                            hasPhotos = filteredMedia.any { it.mediaType == MediaType.PHOTO.name },
                            onOpenFilterSheet = { showUnifiedFilterSheet = true },
                            onResetFilters = viewModel::resetAllFilters,
                            onToggleSearch = {
                                showSearch = !showSearch
                                if (!showSearch) viewModel.setSearchQuery("")
                            },
                            onToggleFavorites = viewModel::toggleFavoritesOnly,
                            onClearDurationBucket = { viewModel.selectDurationBucket(DurationBucket.ALL) },
                            onStartSlideshow = {
                                val firstPhoto = filteredMedia.firstOrNull { it.mediaType == MediaType.PHOTO.name }
                                if (firstPhoto != null) {
                                    viewModel.navigateTo(Screen.PhotoSlideshow(firstPhoto.id))
                                } else {
                                    viewModel.messenger.show("No photos to play slideshow")
                                }
                            },
                            onClearFolder = { viewModel.selectFolder(null) },
                            onApplySavedView = viewModel::applySavedFilterView,
                            onDeleteSavedView = viewModel::deleteSavedFilterView
                        )
                    }

                    if (selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS) {
                        GalleryModeToggleBar(
                            selectedTab = selectedTab,
                            photoCount = photoCount,
                            videoCount = videoCount,
                            onSelectMode = viewModel::selectTab
                        )
                        GallerySubViewStrip(
                            activeSubView = gallerySubView,
                            isIncognito = isIncognito,
                            onSelectSubView = viewModel::selectGallerySubView
                        )
                    }

                    VaultMainTabContent(
                        selectedTab = selectedTab,
                        viewModel = viewModel,
                        allMedia = allMedia,
                        mediaAlbumRefs = mediaAlbumRefs,
                        filteredMedia = filteredMedia,
                        displayedTabMedia = displayedTabMedia,
                        hasMoreInTab = hasMoreInTab,
                        selectedItemIds = selectedItemIds,
                        isSelectionMode = isSelectionMode,
                        showFavoritesOnly = showFavoritesOnly,
                        selectedDurationBucket = selectedDurationBucket,
                        isGroupByLength = isGroupByLength,
                        isTimelineView = isTimelineView,
                        timelineGroupingMode = timelineGroupingMode,
                        isMasonryGrid = isMasonryGrid,
                        gridColumns = gridColumns,
                        showGridFilenames = showGridFilenames,
                        collapsedMonths = collapsedMonths,
                        playbackMemory = playbackMemory,
                        trashRetentionDays = trashRetentionDays,
                        allFolders = allFolders,
                        selectedFolder = selectedFolder,
                        currentAlbumPath = currentAlbumPath,
                        selectedAlbumPreview = selectedAlbumPreview,
                        albumMetadata = albumMetadata,
                        unlockedAlbumFolders = unlockedAlbumFolders,
                        onOpenMedia = ::openMediaItem,
                        onRequestImportChoice = { showImportChoiceDialog = true },
                        onLaunchMediaPicker = { mime -> isMoveSelected = false; filePicker.launch(arrayOf(mime)) },
                        onScrubExifItem = { item -> exifScrubTargets = listOf(item) },
                        onOpenVoiceRecorder = { showVoiceRecorderDialog = true },
                        onOpenCreateNote = { showCreateNoteDialog = true },
                        onNavigateAlbumPath = { path -> currentAlbumPath = path; selectedAlbumPreview = path },
                        onSelectAlbumPreview = { selectedAlbumPreview = it },
                        onRequestUnlockAlbum = { album, afterUnlock -> pendingUnlockRequest = album to afterUnlock },
                        onRequestCustomizeAlbum = { albumToCustomize = it },
                        onRequestPinConfig = { albumToPinConfig = it },
                        onCreateSubfolderClick = { showCreateFolderDialog = true },
                        onRequestPurgeItem = { item -> itemToPurge = item; showPurgeConfirm = true },
                        onRequestEmptyTrash = { showEmptyTrashConfirm = true },
                        onRestoreAllTrash = viewModel::restoreAllFromTrash
                    )
                }
            }
        }
    }

    VaultMainModalHost(
        viewModel = viewModel,
        state = VaultMainModalState(
            showToolsDrawer = showToolsDrawer,
            onDismissToolsDrawer = { showToolsDrawer = false },
            showUnifiedFilterSheet = showUnifiedFilterSheet,
            onDismissUnifiedFilterSheet = { showUnifiedFilterSheet = false },
            showQuickThemeSheet = showQuickThemeSheet,
            onDismissQuickThemeSheet = { showQuickThemeSheet = false },
            showImportChoiceDialog = showImportChoiceDialog,
            onSelectImportMode = { isMove ->
                isMoveSelected = isMove
                showImportChoiceDialog = false
                filePicker.launch(arrayOf("*/*"))
            },
            onDismissImportChoice = { showImportChoiceDialog = false },
            showBatchDeleteConfirm = showBatchDeleteConfirm,
            onDismissBatchDelete = { showBatchDeleteConfirm = false },
            showEmptyTrashConfirm = showEmptyTrashConfirm,
            onDismissEmptyTrash = { showEmptyTrashConfirm = false },
            showPurgeConfirm = showPurgeConfirm,
            itemToPurge = itemToPurge,
            onClearPurgeItem = { showPurgeConfirm = false; itemToPurge = null },
            showPurgeBatchConfirm = showPurgeBatchConfirm,
            onDismissPurgeBatch = { showPurgeBatchConfirm = false },
            showSecureShredOption = showSecureShredOption,
            onSecureShredChange = { showSecureShredOption = it },
            showFirstTimeSetup = showFirstTimeSetup,
            onCompleteFirstTimeSetup = { showFirstTimeSetup = false },
            showFabActionMenu = showFabActionMenu,
            onDismissFabActionMenu = { showFabActionMenu = false },
            onOpenDocsPicker = { docsPicker.launch(arrayOf("*/*")) },
            onOpenImportChoice = { showImportChoiceDialog = true },
            showCreateNoteDialog = showCreateNoteDialog,
            onOpenCreateNote = { showCreateNoteDialog = true },
            onDismissCreateNote = { showCreateNoteDialog = false },
            showCreateFolderDialog = showCreateFolderDialog,
            onOpenCreateFolder = { showCreateFolderDialog = true },
            onDismissCreateFolder = { showCreateFolderDialog = false },
            showMoveToFolderDialog = showMoveToFolderDialog,
            onDismissMoveToFolder = { showMoveToFolderDialog = false },
            showLinkToFolderDialog = showLinkToFolderDialog,
            onDismissLinkToFolder = { showLinkToFolderDialog = false },
            showBatchRenameDialog = showBatchRenameDialog,
            onDismissBatchRename = { showBatchRenameDialog = false },
            showVoiceRecorderDialog = showVoiceRecorderDialog,
            onOpenVoiceRecorder = { showVoiceRecorderDialog = true },
            onDismissVoiceRecorder = { showVoiceRecorderDialog = false },
            showBatchTagsDialog = showBatchTagsDialog,
            onDismissBatchTags = { showBatchTagsDialog = false },
            albumToCustomize = albumToCustomize,
            onDismissAlbumCustomize = { albumToCustomize = null },
            onManageAlbumPin = { editingAlbum ->
                albumToCustomize = null
                albumToPinConfig = editingAlbum
            },
            albumToPinConfig = albumToPinConfig,
            onDismissAlbumPinConfig = { albumToPinConfig = null },
            pendingUnlockRequest = pendingUnlockRequest,
            onSetPendingUnlock = { pendingUnlockRequest = it },
            exifScrubTargets = exifScrubTargets,
            onDismissExifScrub = { exifScrubTargets = null },
            isTimelineView = isTimelineView,
            onToggleTimelineView = { isTimelineView = !isTimelineView },
            currentAlbumPath = currentAlbumPath
        ),
        onOpenMediaItem = ::openMediaItem
    )
}
