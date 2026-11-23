package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.SafeMode
import com.example.core.SafeModeBanner
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.storage.StorageState
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.vault.AudioTabPane
import com.example.ui.screens.vault.CompactFilterBar
import com.example.ui.screens.vault.DocsNotesTabPane
import com.example.ui.screens.vault.MiniAudioBar
import com.example.ui.screens.vault.PhotosTabPane
import com.example.ui.screens.vault.StorageOfflineBanner
import com.example.ui.screens.vault.TrashScreenContent
import com.example.ui.screens.vault.VaultAlbumsPane
import com.example.ui.screens.vault.VaultFloatingBottomBar
import com.example.ui.screens.vault.VaultMainModalHost
import com.example.ui.screens.vault.VaultMainModalState
import com.example.ui.screens.vault.VaultNavigationRail
import com.example.ui.screens.vault.VideosTabPane
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
    val activeAudioItem by viewModel.activeAudioItem.collectAsState()
    val isAudioPlaying by viewModel.isAudioPlaying.collectAsState()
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

    var showSearch by remember { mutableStateOf(false) }
    var showSelectionMoreMenu by remember { mutableStateOf(false) }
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
    var showFabActionMenu by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }
    var exifScrubTargets by remember { mutableStateOf<List<VaultMediaItem>?>(null) }

    val isSelectionMode = selectedItemIds.isNotEmpty()
    val selectedPhotos = remember(allMedia, selectedItemIds) {
        allMedia.filter { selectedItemIds.contains(it.id) && it.mediaType == MediaType.PHOTO.name }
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
        when (item.mediaType) {
            MediaType.PHOTO.name -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
            MediaType.VIDEO.name -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
            MediaType.AUDIO.name -> {
                viewModel.setActiveAudio(item)
                viewModel.navigateTo(Screen.AudioPlayer(item.id))
            }
            MediaType.NOTE.name -> viewModel.navigateTo(Screen.NoteViewer(item.id))
            else -> {
                if (item.fileName.endsWith(".pdf", ignoreCase = true) || item.mimeType == "application/pdf") {
                    viewModel.navigateTo(Screen.PdfViewer(item.id))
                }
            }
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
                currentAlbumPath = currentAlbumPath!!.substringBeforeLast('/', "").ifBlank { null }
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
                onOpenWallet = { viewModel.navigateTo(Screen.SecretWallet) }
            )
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (!isSelectionMode && (selectedTab == VaultTab.AUDIO || selectedTab == VaultTab.DOCS_NOTES || selectedTab == VaultTab.TRASH)) {
                            IconButton(
                                onClick = { viewModel.selectTab(VaultTab.ALL) },
                                modifier = Modifier.size(Dimens.Touch).testTag("secondary_tab_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = VColor.TextPrimary)
                            }
                        }
                    },
                    title = {
                        when {
                            selectedTab == VaultTab.TRASH -> Text(
                                text = if (isSelectionMode) "${selectedItemIds.size} Selected" else "Recycle Bin",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = VColor.Danger,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            isSelectionMode -> Text(
                                text = "${selectedItemIds.size} Selected",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            showSearch -> OutlinedTextField(
                                value = searchQuery,
                                onValueChange = viewModel::setSearchQuery,
                                placeholder = { Text("Filter this tab...") },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            viewModel.setSearchQuery("")
                                            showSearch = false
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Close tab filter", tint = VColor.TextSecondary)
                                    }
                                },
                                colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                                modifier = Modifier.fillMaxWidth().testTag("search_input")
                            )
                            else -> {
                                val headerTitle = when (selectedTab) {
                                    VaultTab.AUDIO -> "Audio & Voice"
                                    VaultTab.DOCS_NOTES -> "Docs & Notes"
                                    else -> stringResource(R.string.vault_title)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (selectedTab) {
                                            VaultTab.AUDIO -> Icons.Default.Audiotrack
                                            VaultTab.DOCS_NOTES -> Icons.Default.Description
                                            else -> Icons.Default.Lock
                                        },
                                        contentDescription = null,
                                        tint = VColor.AccentSolid,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = headerTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = VColor.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isIncognito) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(Dimens.RadiusChip))
                                                .background(VColor.GlassFill)
                                                .border(1.dp, VColor.GlassBorder, RoundedCornerShape(Dimens.RadiusChip))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                                .testTag("incognito_chip")
                                        ) {
                                            Text("Incognito", color = VColor.AccentA, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        when {
                            selectedTab == VaultTab.TRASH && isSelectionMode -> {
                                IconButton(onClick = viewModel::selectAll, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.SelectAll, contentDescription = "Select All", tint = VColor.TextPrimary)
                                }
                                IconButton(onClick = viewModel::restoreSelectedFromTrash, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Restore, contentDescription = "Restore Selected", tint = VColor.AccentSolid)
                                }
                                IconButton(onClick = { showPurgeBatchConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete Forever", tint = VColor.Danger)
                                }
                                IconButton(onClick = viewModel::clearSelection, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                                }
                            }
                            selectedTab == VaultTab.TRASH -> {
                                IconButton(onClick = { showEmptyTrashConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Empty Trash", tint = VColor.Danger)
                                }
                                IconButton(onClick = { viewModel.selectTab(VaultTab.PHOTOS) }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = "Exit Trash", tint = VColor.TextPrimary)
                                }
                            }
                            isSelectionMode -> {
                                if (selectedPhotos.isNotEmpty()) {
                                    IconButton(
                                        onClick = { exifScrubTargets = selectedPhotos },
                                        modifier = Modifier.size(Dimens.Touch).testTag("batch_exif_scrub_button")
                                    ) {
                                        Icon(Icons.Default.LocationOff, contentDescription = "Strip EXIF Metadata", tint = VColor.AccentSolid)
                                    }
                                }
                                IconButton(
                                    onClick = { showBatchTagsDialog = true },
                                    modifier = Modifier.size(Dimens.Touch).testTag("batch_tags_button")
                                ) {
                                    Icon(Icons.Default.Label, contentDescription = "Edit Tags", tint = VColor.AccentSolid)
                                }
                                IconButton(onClick = { showBatchDeleteConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = VColor.Danger)
                                }
                                Box {
                                    IconButton(onClick = { showSelectionMoreMenu = true }, modifier = Modifier.size(Dimens.Touch)) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "More Selection Actions", tint = VColor.TextPrimary)
                                    }
                                    DropdownMenu(
                                        expanded = showSelectionMoreMenu,
                                        onDismissRequest = { showSelectionMoreMenu = false },
                                        modifier = Modifier.background(VColor.Surface1)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Select All", color = VColor.TextPrimary) },
                                            leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null, tint = VColor.TextPrimary) },
                                            onClick = { showSelectionMoreMenu = false; viewModel.selectAll() }
                                        )
                                        if (selectedPhotos.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Strip EXIF Location", color = VColor.TextPrimary) },
                                                leadingIcon = { Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentSolid) },
                                                onClick = { showSelectionMoreMenu = false; exifScrubTargets = selectedPhotos }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Batch Rename", color = VColor.TextPrimary) },
                                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = VColor.AccentSolid) },
                                            onClick = { showSelectionMoreMenu = false; showBatchRenameDialog = true }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Move to Album", color = VColor.TextPrimary) },
                                            leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = VColor.AccentSolid) },
                                            onClick = { showSelectionMoreMenu = false; showMoveToFolderDialog = true }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Add to Favorites", color = VColor.TextPrimary) },
                                            leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = VColor.Danger) },
                                            onClick = { showSelectionMoreMenu = false; viewModel.batchFavoriteSelected(true) }
                                        )
                                    }
                                }
                                IconButton(onClick = viewModel::clearSelection, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                                }
                            }
                            else -> {
                                IconButton(
                                    onClick = { Haptics.tick(); viewModel.setShowGlobalSearch(true) },
                                    modifier = Modifier.size(Dimens.Touch).testTag("global_search_button")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Global Search", tint = VColor.TextPrimary)
                                }
                                IconButton(
                                    onClick = { Haptics.tick(); showToolsDrawer = true },
                                    modifier = Modifier.size(Dimens.Touch).testTag("tools_drawer_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (trashCount > 0) {
                                                Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$trashCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Apps, contentDescription = "Privacy Tools", tint = VColor.TextPrimary)
                                    }
                                }
                                IconButton(
                                    onClick = { Haptics.tick(); showQuickThemeSheet = true },
                                    modifier = Modifier.size(Dimens.Touch).testTag("quick_theme_toggle_button")
                                ) {
                                    Icon(Icons.Default.Palette, contentDescription = "Quick Appearance", tint = VColor.AccentSolid)
                                }
                                IconButton(
                                    onClick = viewModel::lockVault,
                                    modifier = Modifier.size(Dimens.Touch).testTag("lock_vault_button")
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = "Lock Vault", tint = VColor.Danger)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VColor.Surface1,
                        titleContentColor = VColor.TextPrimary,
                        actionIconContentColor = VColor.TextPrimary,
                        navigationIconContentColor = VColor.TextPrimary
                    )
                )
            },
            bottomBar = {
                Column {
                    activeAudioItem?.let { currentAudio ->
                        MiniAudioBar(
                            fileName = currentAudio.fileName,
                            isPlaying = isAudioPlaying,
                            onOpen = { viewModel.navigateTo(Screen.AudioPlayer(currentAudio.id)) },
                            onTogglePlay = { Haptics.tick(); viewModel.toggleAudioPlayback() },
                            onClose = { Haptics.tick(); viewModel.setActiveAudio(null) }
                        )
                    }
                    if (!useNavRail) {
                        VaultFloatingBottomBar(
                            selectedTab = selectedTab,
                            photoCount = photoCount,
                            videoCount = videoCount,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab != VaultTab.SETTINGS && !isSelectionMode) {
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

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn(androidx.compose.animation.core.tween(180)) togetherWith fadeOut(androidx.compose.animation.core.tween(140)) },
                        label = "vault_tab_content",
                        modifier = Modifier.fillMaxSize()
                    ) { currentTab ->
                        when (currentTab) {
                            VaultTab.ALL -> HomeScreenContent(
                                viewModel = viewModel,
                                allMedia = allMedia,
                                playbackMemory = playbackMemory,
                                onNavigateTab = viewModel::selectTab,
                                onOpenMedia = ::openMediaItem,
                                onImportClick = { showImportChoiceDialog = true }
                            )

                            VaultTab.PHOTOS -> PhotosTabPane(
                                filteredMedia = displayedTabMedia,
                                selectedItemIds = selectedItemIds,
                                isSelectionMode = isSelectionMode,
                                showFavoritesOnly = showFavoritesOnly,
                                isTimelineView = isTimelineView,
                                isMasonryGrid = isMasonryGrid,
                                gridColumns = gridColumns,
                                collapsedMonths = collapsedMonths,
                                scrollStore = viewModel.scrollStore,
                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                onImportPhotos = { isMoveSelected = false; filePicker.launch(arrayOf("image/*")) },
                                onToggleSelection = viewModel::toggleItemSelection,
                                onOpenPhoto = { viewModel.navigateTo(Screen.PhotoViewer(it.id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onScrubExif = { item -> exifScrubTargets = listOf(item) },
                                hasMore = hasMoreInTab,
                                totalCount = filteredMedia.size,
                                onLoadMore = { viewModel.loadNextMediaPage() }
                            )

                            VaultTab.VIDEOS -> VideosTabPane(
                                filteredMedia = displayedTabMedia,
                                selectedItemIds = selectedItemIds,
                                isSelectionMode = isSelectionMode,
                                showFavoritesOnly = showFavoritesOnly,
                                selectedDurationBucket = selectedDurationBucket,
                                isGroupByLength = isGroupByLength,
                                gridColumns = gridColumns,
                                playbackMemory = playbackMemory,
                                scrollStore = viewModel.scrollStore,
                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                onClearDurationBucket = { viewModel.selectDurationBucket(DurationBucket.ALL) },
                                onImportVideos = { isMoveSelected = false; filePicker.launch(arrayOf("video/*")) },
                                onToggleSelection = viewModel::toggleItemSelection,
                                onOpenVideo = { viewModel.navigateTo(Screen.VideoPlayer(it.id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                hasMore = hasMoreInTab,
                                totalCount = filteredMedia.size,
                                onLoadMore = { viewModel.loadNextMediaPage() }
                            )

                            VaultTab.AUDIO -> AudioTabPane(
                                filteredMedia = displayedTabMedia,
                                selectedItemIds = selectedItemIds,
                                isSelectionMode = isSelectionMode,
                                showFavoritesOnly = showFavoritesOnly,
                                scrollStore = viewModel.scrollStore,
                                onOpenVoiceRecorder = { showVoiceRecorderDialog = true },
                                onToggleSelection = viewModel::toggleItemSelection,
                                onOpenAudio = { item ->
                                    viewModel.setActiveAudio(item)
                                    viewModel.navigateTo(Screen.AudioPlayer(item.id))
                                },
                                hasMore = hasMoreInTab,
                                totalCount = filteredMedia.size,
                                onLoadMore = { viewModel.loadNextMediaPage() }
                            )

                            VaultTab.DOCS_NOTES -> DocsNotesTabPane(
                                filteredMedia = displayedTabMedia,
                                selectedItemIds = selectedItemIds,
                                isSelectionMode = isSelectionMode,
                                showFavoritesOnly = showFavoritesOnly,
                                scrollStore = viewModel.scrollStore,
                                onCreateNote = { showCreateNoteDialog = true },
                                onToggleSelection = viewModel::toggleItemSelection,
                                onOpenDocOrNote = ::openMediaItem,
                                hasMore = hasMoreInTab,
                                totalCount = filteredMedia.size,
                                onLoadMore = { viewModel.loadNextMediaPage() }
                            )

                            VaultTab.ALBUMS -> VaultAlbumsPane(
                                allMedia = allMedia,
                                allFolders = allFolders,
                                selectedFolder = selectedFolder,
                                currentAlbumPath = currentAlbumPath,
                                selectedAlbumPreview = selectedAlbumPreview,
                                albumMetadata = albumMetadata,
                                unlockedAlbumFolders = unlockedAlbumFolders,
                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                scrollStore = viewModel.scrollStore,
                                onNavigateAlbumPath = { path -> currentAlbumPath = path; selectedAlbumPreview = path },
                                onSelectAlbumPreview = { selectedAlbumPreview = it },
                                onRequestUnlockAlbum = { album, afterUnlock -> pendingUnlockRequest = album to afterUnlock },
                                onRequestCustomizeAlbum = { albumToCustomize = it },
                                onRequestPinConfig = { albumToPinConfig = it },
                                onLockAlbumNow = viewModel::lockAlbumNow,
                                onCreateSubfolderClick = { showCreateFolderDialog = true },
                                onOpenFolderInPhotos = { folder ->
                                    viewModel.selectFolder(folder)
                                    viewModel.selectTab(VaultTab.PHOTOS)
                                },
                                onOpenMedia = ::openMediaItem,
                                onNavigateTab = viewModel::selectTab,
                                onToggleFavorites = viewModel::toggleFavoritesOnly,
                                onSearchRedacted = { viewModel.setSearchQuery("redacted") },
                                onSelectLongVideos = { viewModel.selectDurationBucket(DurationBucket.M20_60) }
                            )

                            VaultTab.TRASH -> TrashScreenContent(
                                trashList = filteredMedia,
                                retentionDays = trashRetentionDays,
                                selectedItemIds = selectedItemIds,
                                isSelectionMode = isSelectionMode,
                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                onToggleSelection = viewModel::toggleItemSelection,
                                onRestoreItem = viewModel::restoreItemFromTrash,
                                onDeleteItem = { itemToPurge = it; showPurgeConfirm = true },
                                onEmptyTrashClick = { showEmptyTrashConfirm = true }
                            )

                            VaultTab.SETTINGS -> SettingsScreen(viewModel = viewModel)
                        }
                    }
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
