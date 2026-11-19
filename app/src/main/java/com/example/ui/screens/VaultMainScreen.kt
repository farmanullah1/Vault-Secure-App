package com.example.ui.screens

import android.net.Uri
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.AlbumCustomizeDialog
import com.example.ui.components.BatchTagsDialog
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.GalleryEdgeScrubBar
import com.example.ui.components.GlobalSearchModalSheet
import com.example.ui.components.ImportProgressDialog
import com.example.ui.components.VideoListRow
import com.example.ui.components.BatchRenameDialog
import com.example.ui.components.VoiceRecorderDialog
import com.example.ui.components.albumIconVector
import com.example.ui.components.rememberStoredGridState
import com.example.ui.components.rememberStoredLazyListState
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.pressable
import com.example.ui.theme.rememberWindowClass
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.RestartAlt
import com.example.ui.components.PrivacyToolsDrawerSheet
import com.example.ui.components.UnifiedFilterSheet
import com.example.ui.components.VaultErrorBanner
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.countWords
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.Screen
import com.example.viewmodel.SortOption
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultMainScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val selectedTab by viewModel.selectedTab.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val filteredMedia by viewModel.filteredMedia.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val importProgress by viewModel.importProgress.collectAsState()
    val selectedItemIds by viewModel.selectedItemIds.collectAsState()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsState()
    val activeAudioItem by viewModel.activeAudioItem.collectAsState()
    val isAudioPlaying by viewModel.isAudioPlaying.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val allSources by viewModel.allSources.collectAsState()
    val selectedSourceId by viewModel.selectedSourceId.collectAsState()
    val selectedDurationBucket by viewModel.selectedDurationBucket.collectAsState()
    val durationBucketCounts by viewModel.durationBucketCounts.collectAsState()
    val isGroupByLength by viewModel.isGroupByLength.collectAsState()
    val playbackMemory by viewModel.playbackMemory.collectAsState()
    val storageState by viewModel.storageWatcher.state.collectAsState()
    val isIncognito by viewModel.isIncognito.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val oledExtraDimPercent by viewModel.oledExtraDimPercent.collectAsState()
    val trashRetentionDays by viewModel.trashRetentionDays.collectAsState()
    val albumMetadata by viewModel.albumMetadata.collectAsState()
    val allUserTags by viewModel.allUserTags.collectAsState()
    val showGlobalSearch by viewModel.showGlobalSearch.collectAsState()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsState()
    val walletEntries by viewModel.walletEntries.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()
    val activeFilterChip by viewModel.activeFilterChip.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val autoLockSeconds by viewModel.autoLockSecondsFlow.collectAsState()
    val savedFilterViews by viewModel.savedFilterViews.collectAsState()
    val activeFilterCount by viewModel.activeFilterCount.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    var showSearch by remember { mutableStateOf(false) }
    var showSelectionMoreMenu by remember { mutableStateOf(false) }
    var showToolsDrawer by remember { mutableStateOf(false) }
    var showUnifiedFilterSheet by remember { mutableStateOf(false) }
    var showQuickThemeSheet by remember { mutableStateOf(false) }
    var showBatchTagsDialog by remember { mutableStateOf(false) }
    var albumToCustomize by remember { mutableStateOf<String?>(null) }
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

    val isSelectionMode = selectedItemIds.isNotEmpty()

    BackHandler {
        when {
            isSelectionMode -> viewModel.clearSelection()
            showSearch -> {
                showSearch = false
                viewModel.setSearchQuery("")
            }
            selectedTab != VaultTab.ALL -> viewModel.selectTab(VaultTab.ALL)
            else -> viewModel.lockVault()
        }
    }

    val docsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importMedia(uris, isMoveSelected)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importMedia(uris, isMoveSelected)
        }
    }

    val photoCount = allMedia.count { it.mediaType == MediaType.PHOTO.name }
    val videoCount = allMedia.count { it.mediaType == MediaType.VIDEO.name }
    val audioCount = allMedia.count { it.mediaType == MediaType.AUDIO.name }
    val docsNotesCount = allMedia.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
    val allFolders by viewModel.allFolders.collectAsState()
    val selectedFolder by viewModel.selectedFolder.collectAsState()

    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }
    var showFabActionMenu by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }
    val isMasonryGrid by viewModel.isMasonryGrid.collectAsState()
    val windowClass = rememberWindowClass()
    val useNavRail = windowClass != WindowWidthSizeClass.Compact

    Row(modifier = modifier.fillMaxSize().background(VColor.Bg).testTag("vault_main_screen")) {
        if (useNavRail) {
            NavigationRail(
                containerColor = VColor.Surface1,
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .border(Dimens.Border, VColor.Outline)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                val railColors = NavigationRailItemDefaults.colors(
                    selectedIconColor = VColor.AccentSolid,
                    selectedTextColor = VColor.AccentSolid,
                    indicatorColor = VColor.AccentSolid.copy(alpha = 0.16f),
                    unselectedIconColor = VColor.TextSecondary,
                    unselectedTextColor = VColor.TextSecondary
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.ALL,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.ALL) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_home")
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.PHOTOS,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.PHOTOS) },
                    icon = {
                        BadgedBox(badge = {
                            if (photoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$photoCount") }
                        }) {
                            Icon(Icons.Default.Image, contentDescription = "Photos")
                        }
                    },
                    label = { Text("Photos", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_photos")
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.VIDEOS,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.VIDEOS) },
                    icon = {
                        BadgedBox(badge = {
                            if (videoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$videoCount") }
                        }) {
                            Icon(Icons.Default.Movie, contentDescription = "Videos")
                        }
                    },
                    label = { Text("Videos", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_videos")
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.AUDIO,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.AUDIO) },
                    icon = {
                        BadgedBox(badge = {
                            if (audioCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$audioCount") }
                        }) {
                            Icon(Icons.Default.Audiotrack, contentDescription = "Audio")
                        }
                    },
                    label = { Text("Audio", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_audio")
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.DOCS_NOTES,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.DOCS_NOTES) },
                    icon = {
                        BadgedBox(badge = {
                            if (docsNotesCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$docsNotesCount") }
                        }) {
                            Icon(Icons.Default.Description, contentDescription = "Docs & Notes")
                        }
                    },
                    label = { Text("Docs", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_docs_notes")
                )
                NavigationRailItem(
                    selected = selectedTab == VaultTab.ALBUMS,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.ALBUMS) },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Albums") },
                    label = { Text("Albums", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_albums")
                )
                if (!isDecoyActive) {
                    NavigationRailItem(
                        selected = false,
                        onClick = { Haptics.tick(); viewModel.navigateTo(Screen.SecretWallet) },
                        icon = { Icon(Icons.Default.Key, contentDescription = "Secret Wallet") },
                        label = { Text("Wallet", fontSize = 11.sp) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_rail_wallet")
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                NavigationRailItem(
                    selected = selectedTab == VaultTab.SETTINGS,
                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.SETTINGS) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", fontSize = 11.sp) },
                    colors = railColors,
                    modifier = Modifier.testTag("tab_settings")
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = VColor.TextPrimary
                            )
                        }
                    }
                },
                title = {
                    if (selectedTab == VaultTab.TRASH) {
                        Text(
                            text = if (isSelectionMode) "${selectedItemIds.size} Selected" else "Recycle Bin",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = VColor.Danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (isSelectionMode) {
                        Text(
                            text = "${selectedItemIds.size} Selected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input")
                        )
                    } else {
                        val headerTitle = when (selectedTab) {
                            VaultTab.AUDIO -> "Audio & Voice"
                            VaultTab.DOCS_NOTES -> "Docs & Notes"
                            else -> androidx.compose.ui.res.stringResource(com.example.R.string.vault_title)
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
                                    Text(
                                        text = "Incognito",
                                        color = VColor.AccentA,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    if (selectedTab == VaultTab.TRASH) {
                        if (isSelectionMode) {
                            IconButton(onClick = { viewModel.selectAll() }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.SelectAll, contentDescription = "Select All", tint = VColor.TextPrimary)
                            }
                            IconButton(onClick = { viewModel.restoreSelectedFromTrash() }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.Restore, contentDescription = "Restore Selected", tint = VColor.AccentSolid)
                            }
                            IconButton(onClick = { showPurgeBatchConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = "Delete Forever", tint = VColor.Danger)
                            }
                            IconButton(onClick = { viewModel.clearSelection() }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                            }
                        } else {
                            IconButton(onClick = { showEmptyTrashConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = "Empty Trash", tint = VColor.Danger)
                            }
                            IconButton(onClick = { viewModel.selectTab(VaultTab.PHOTOS) }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Exit Trash", tint = VColor.TextPrimary)
                            }
                        }
                    } else if (isSelectionMode) {
                        IconButton(
                            onClick = { showBatchTagsDialog = true },
                            modifier = Modifier.size(Dimens.Touch).testTag("batch_tags_button")
                        ) {
                            Icon(imageVector = Icons.Default.Label, contentDescription = "Edit Tags", tint = VColor.AccentSolid)
                        }
                        IconButton(onClick = { showBatchDeleteConfirm = true }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Selected", tint = VColor.Danger)
                        }
                        Box {
                            IconButton(onClick = { showSelectionMoreMenu = true }, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More Selection Actions", tint = VColor.TextPrimary)
                            }
                            DropdownMenu(
                                expanded = showSelectionMoreMenu,
                                onDismissRequest = { showSelectionMoreMenu = false },
                                modifier = Modifier.background(VColor.Surface1)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Select All", color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null, tint = VColor.TextPrimary) },
                                    onClick = {
                                        showSelectionMoreMenu = false
                                        viewModel.selectAll()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Batch Rename", color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = VColor.AccentSolid) },
                                    onClick = {
                                        showSelectionMoreMenu = false
                                        showBatchRenameDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move to Album", color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = VColor.AccentSolid) },
                                    onClick = {
                                        showSelectionMoreMenu = false
                                        showMoveToFolderDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add to Favorites", color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = VColor.Danger) },
                                    onClick = {
                                        showSelectionMoreMenu = false
                                        viewModel.batchFavoriteSelected(true)
                                    }
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.clearSelection() }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                        }
                    } else {
                        // 1. Global Vault Search Sheet
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                viewModel.setShowGlobalSearch(true)
                            },
                            modifier = Modifier.size(Dimens.Touch).testTag("global_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Global Search",
                                tint = VColor.TextPrimary
                            )
                        }

                        // 2. Tucked-Away Privacy Tools Drawer
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                showToolsDrawer = true
                            },
                            modifier = Modifier.size(Dimens.Touch).testTag("tools_drawer_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (trashCount > 0) {
                                        Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) {
                                            Text("$trashCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = "Privacy Tools",
                                    tint = VColor.TextPrimary
                                )
                            }
                        }

                        // 3. Quick Appearance / Comfort Theme Toggle
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                showQuickThemeSheet = true
                            },
                            modifier = Modifier.size(Dimens.Touch).testTag("quick_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Quick Appearance",
                                tint = VColor.AccentSolid
                            )
                        }

                        // 4. Instant Lock
                        IconButton(
                            onClick = { viewModel.lockVault() },
                            modifier = Modifier.size(Dimens.Touch).testTag("lock_vault_button")
                        ) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock Vault", tint = VColor.Danger)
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
                // Floating Mini Audio Player Bar if audio is active
                val currentAudio = activeAudioItem
                if (currentAudio != null) {
                    GlassPanel(
                        radius = Dimens.radiusMiniPlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                            .pressable(onClick = { viewModel.navigateTo(Screen.AudioPlayer(currentAudio.id)) })
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(VColor.AccentSolid.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Audiotrack,
                                    contentDescription = null,
                                    tint = VColor.AccentSolid,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentAudio.fileName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Now Playing • Tap for full player",
                                    fontSize = 11.sp,
                                    color = VColor.TextSecondary
                                )
                            }
                            IconButton(onClick = { Haptics.tick(); viewModel.toggleAudioPlayback() }) {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Toggle Play",
                                    tint = VColor.AccentSolid
                                )
                            }
                            IconButton(onClick = { Haptics.tick(); viewModel.setActiveAudio(null) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Audio",
                                    tint = VColor.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Floating Glass Bottom Navigation Bar on Compact screens (5 balanced tabs)
                if (!useNavRail) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VColor.AccentSolid,
                        selectedTextColor = VColor.AccentSolid,
                        indicatorColor = VColor.AccentSolid.copy(alpha = 0.16f),
                        unselectedIconColor = VColor.TextSecondary,
                        unselectedTextColor = VColor.TextSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                    ) {
                        GlassPanel(
                            radius = 28.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                modifier = Modifier.heightIn(min = 64.dp)
                            ) {
                                NavigationBarItem(
                                    selected = selectedTab == VaultTab.ALL,
                                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.ALL) },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                    label = { Text("Home", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("tab_home")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == VaultTab.PHOTOS,
                                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.PHOTOS) },
                                    icon = {
                                        BadgedBox(badge = {
                                            if (photoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$photoCount") }
                                        }) {
                                            Icon(imageVector = Icons.Default.Image, contentDescription = "Photos")
                                        }
                                    },
                                    label = { Text("Photos", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("tab_photos")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == VaultTab.VIDEOS,
                                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.VIDEOS) },
                                    icon = {
                                        BadgedBox(badge = {
                                            if (videoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$videoCount") }
                                        }) {
                                            Icon(imageVector = Icons.Default.Movie, contentDescription = "Videos")
                                        }
                                    },
                                    label = { Text("Videos", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("tab_videos")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == VaultTab.ALBUMS,
                                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.ALBUMS) },
                                    icon = { Icon(imageVector = Icons.Default.Folder, contentDescription = "Albums") },
                                    label = { Text("Albums", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("tab_albums")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == VaultTab.SETTINGS,
                                    onClick = { Haptics.tick(); viewModel.selectTab(VaultTab.SETTINGS) },
                                    icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings") },
                                    label = { Text("Settings", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    colors = navColors,
                                    modifier = Modifier.testTag("tab_settings")
                                )
                            }
                        }
                    }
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
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add to Vault")
                }
            }
        },
        containerColor = VColor.Bg,
        modifier = Modifier
            .weight(1f)
            .imePadding()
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            VaultErrorBanner(
                error = errorBanner,
                onRetry = { viewModel.retryLastError() },
                onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
                onDismiss = { viewModel.dismissError() }
            )

            // Safe Mode Banner per Spec 04 §X-B
            if (com.example.core.SafeMode.active) {
                com.example.core.SafeModeBanner(
                    onDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) },
                    onExit = { viewModel.exitSafeMode() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                )
            }

            // Storage Watcher (SD Card Offline) Banner per Spec 04 §X-C
            if (storageState == com.example.data.storage.StorageState.OFFLINE) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.15f)),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(VColor.Danger.copy(alpha = 0.5f))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Danger)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SD card not available", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Insert the card and try again.", color = VColor.TextSecondary, fontSize = 12.sp)
                        }
                        TextButton(onClick = { viewModel.storageWatcher.refresh() }) {
                            Text("Retry", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Compact Unified Filter + Saved Views Strip on Media / Docs Tabs
            if (selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS ||
                selectedTab == VaultTab.AUDIO || selectedTab == VaultTab.DOCS_NOTES
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("compact_filter_bar"),
                    contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = activeFilterCount > 0,
                            onClick = {
                                Haptics.tick()
                                showUnifiedFilterSheet = true
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (activeFilterCount > 0) "Filters • $activeFilterCount" else "Filters",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                labelColor = VColor.TextPrimary,
                                iconColor = VColor.AccentSolid,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White,
                                selectedIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = activeFilterCount > 0,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.testTag("unified_filter_button")
                        )
                    }

                    if (activeFilterCount > 0) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    Haptics.tick()
                                    viewModel.resetAllFilters()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = VColor.Danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Reset", fontSize = 12.sp, color = VColor.Danger, fontWeight = FontWeight.SemiBold) },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    labelColor = VColor.Danger,
                                    iconColor = VColor.Danger
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = VColor.Danger.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("reset_filters_button")
                            )
                        }
                    }

                    item {
                        FilterChip(
                            selected = showSearch,
                            onClick = {
                                Haptics.tick()
                                showSearch = !showSearch
                                if (!showSearch) viewModel.setSearchQuery("")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("Find", fontSize = 12.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White,
                                selectedIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = showSearch,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.testTag("quick_tab_find_chip")
                        )
                    }

                    item {
                        FilterChip(
                            selected = showFavoritesOnly,
                            onClick = {
                                Haptics.tick()
                                viewModel.toggleFavoritesOnly()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showFavoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("Favorites", fontSize = 12.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White,
                                selectedIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = showFavoritesOnly,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.testTag("quick_favorites_chip")
                        )
                    }

                    if (selectedTab == VaultTab.VIDEOS && selectedDurationBucket != DurationBucket.ALL) {
                        item {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    Haptics.tick()
                                    viewModel.selectDurationBucket(DurationBucket.ALL)
                                },
                                label = { Text(selectedDurationBucket.label, fontSize = 12.sp) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Clear length filter", modifier = Modifier.size(14.dp))
                                },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = Color.White,
                                    selectedIconColor = Color.White
                                )
                            )
                        }
                    }

                    if (selectedTab == VaultTab.PHOTOS) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    Haptics.tick()
                                    val firstPhoto = filteredMedia.firstOrNull { it.mediaType == MediaType.PHOTO.name }
                                    if (firstPhoto != null) {
                                        viewModel.navigateTo(Screen.PhotoSlideshow(firstPhoto.id))
                                    } else {
                                        viewModel.messenger.show("No photos to play slideshow")
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Slideshow", fontSize = 12.sp) },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    labelColor = VColor.TextSecondary,
                                    iconColor = VColor.AccentSolid
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = VColor.Outline
                                )
                            )
                        }
                    }

                    val activeFolder = selectedFolder
                    if (activeFolder != null) {
                        item {
                            FilterChip(
                                selected = true,
                                onClick = { viewModel.selectFolder(null) },
                                leadingIcon = {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Clear album", modifier = Modifier.size(14.dp))
                                },
                                label = { Text(activeFolder, fontSize = 12.sp) },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = Color.White,
                                    selectedIconColor = Color.White
                                )
                            )
                        }
                    }

                    items(savedFilterViews, key = { "saved_view_${it.id}" }) { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                Haptics.tick()
                                viewModel.applySavedFilterView(preset)
                            },
                            trailingIcon = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable { viewModel.deleteSavedFilterView(preset.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete preset ${preset.name}",
                                        tint = VColor.TextTertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            },
                            label = { Text(preset.name, fontSize = 12.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface2,
                                labelColor = VColor.TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = VColor.Outline
                            ),
                            modifier = Modifier.testTag("saved_filter_chip_${preset.id}")
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "vault_tab_content",
                modifier = Modifier.fillMaxSize()
            ) { currentTab ->
                when (currentTab) {
                    VaultTab.ALL -> {
                        HomeScreenContent(
                            viewModel = viewModel,
                            allMedia = allMedia,
                            playbackMemory = playbackMemory,
                            onNavigateTab = { tab -> viewModel.selectTab(tab) },
                            onOpenMedia = { item ->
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
                            },
                            onImportClick = { showImportChoiceDialog = true }
                        )
                    }

                    VaultTab.PHOTOS -> {
                        if (filteredMedia.isEmpty()) {
                            EmptyArtworkVaultState(
                                title = if (showFavoritesOnly) "No Favorite Photos" else "No Secured Photos",
                                subtitle = if (showFavoritesOnly) "Star photos to keep them in quick favorites." else "Import sensitive photos or shoot straight into private storage.",
                                artworkResId = R.drawable.img_empty_vault,
                                actionText = if (showFavoritesOnly) null else "Import Photos",
                                onAction = if (showFavoritesOnly) null else { { isMoveSelected = false; filePicker.launch(arrayOf("image/*")) } }
                            )
                        } else if (isTimelineView) {
                            val monthFormat = remember { java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
                            val groupedByMonth = remember(filteredMedia) {
                                filteredMedia.groupBy { item ->
                                    monthFormat.format(java.util.Date(item.dateAdded))
                                }
                            }
                            val timelineGridState = rememberStoredGridState(key = "grid_photos_timeline", store = viewModel.scrollStore)
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(gridColumns),
                                    state = timelineGridState,
                                    contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize().testTag("photos_timeline_grid")
                                ) {
                                    groupedByMonth.forEach { (month, itemsInMonth) ->
                                        val isCollapsed = collapsedMonths.contains(month)
                                        item(key = "month_header_$month", span = { GridItemSpan(gridColumns) }) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        if (isCollapsed) collapsedMonths.remove(month) else collapsedMonths.add(month)
                                                    }
                                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                                color = Color.Transparent
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = if (isCollapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                                                            contentDescription = if (isCollapsed) "Expand $month" else "Collapse $month",
                                                            tint = VColor.AccentSolid,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = month,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = VColor.TextPrimary
                                                        )
                                                    }
                                                    Text(
                                                        text = "${itemsInMonth.size} photos",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = VColor.TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                        if (!isCollapsed) {
                                            items(itemsInMonth, key = { it.id }) { item ->
                                                val isSelected = selectedItemIds.contains(item.id)
                                                PhotoGridItem(
                                                    item = item,
                                                    isSelected = isSelected,
                                                    isSelectionMode = isSelectionMode,
                                                    thumbnailGenerator = viewModel.thumbnailGenerator,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            viewModel.toggleItemSelection(item.id)
                                                        } else {
                                                            viewModel.navigateTo(Screen.PhotoViewer(item.id))
                                                        }
                                                    },
                                                    onLongClick = {
                                                        viewModel.toggleItemSelection(item.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                GalleryEdgeScrubBar(
                                    items = filteredMedia,
                                    gridState = timelineGridState,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        } else if (isMasonryGrid) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(gridColumns),
                                contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalItemSpacing = 6.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredMedia, key = { it.id }) { item ->
                                    val isSelected = selectedItemIds.contains(item.id)
                                    val ratio = when (Math.abs(item.id.hashCode()) % 4) {
                                        0 -> 0.72f
                                        1 -> 1.0f
                                        2 -> 1.35f
                                        else -> 0.82f
                                    }
                                    PhotoGridItem(
                                        item = item,
                                        isSelected = isSelected,
                                        isSelectionMode = isSelectionMode,
                                        thumbnailGenerator = viewModel.thumbnailGenerator,
                                        aspectRatio = ratio,
                                        onClick = {
                                            if (isSelectionMode) {
                                                viewModel.toggleItemSelection(item.id)
                                            } else {
                                                viewModel.navigateTo(Screen.PhotoViewer(item.id))
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.toggleItemSelection(item.id)
                                        }
                                    )
                                }
                            }
                        } else {
                            val photosGridState = rememberStoredGridState(key = "grid_photos", store = viewModel.scrollStore)
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(gridColumns),
                                    state = photosGridState,
                                    contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredMedia, key = { it.id }) { item ->
                                        val isSelected = selectedItemIds.contains(item.id)
                                        PhotoGridItem(
                                            item = item,
                                            isSelected = isSelected,
                                            isSelectionMode = isSelectionMode,
                                            thumbnailGenerator = viewModel.thumbnailGenerator,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    viewModel.toggleItemSelection(item.id)
                                                } else {
                                                    viewModel.navigateTo(Screen.PhotoViewer(item.id))
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.toggleItemSelection(item.id)
                                            }
                                        )
                                    }
                                }
                                GalleryEdgeScrubBar(
                                    items = filteredMedia,
                                    gridState = photosGridState,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }

                    VaultTab.VIDEOS -> {
                        val lastOpenedVideoId = remember { viewModel.scrollStore.get("videos").lastOpenedId }

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (filteredMedia.isEmpty()) {
                                if (selectedDurationBucket != DurationBucket.ALL) {
                                    EmptyVaultState(
                                        title = "No Videos in This Range",
                                        subtitle = "There are no videos matching the \"${selectedDurationBucket.label}\" length filter.",
                                        icon = Icons.Default.VideoLibrary,
                                        actionText = "Clear Length Filter",
                                        onAction = { viewModel.selectDurationBucket(DurationBucket.ALL) }
                                    )
                                } else {
                                    EmptyVaultState(
                                        title = if (showFavoritesOnly) "No Favorite Videos" else "No Secured Videos",
                                        subtitle = if (showFavoritesOnly) "Star videos to access them instantly." else "Import and hide private video files behind .nomedia protection.",
                                        icon = Icons.Default.VideoLibrary,
                                        actionText = if (showFavoritesOnly) null else "Import Videos",
                                        onAction = if (showFavoritesOnly) null else { { isMoveSelected = false; filePicker.launch(arrayOf("video/*")) } }
                                    )
                                }
                            } else if (isGroupByLength) {
                                // Grouped by length: Short (< 5 min), Medium (5-20 min), Long (> 20 min)
                                val shortVideos = filteredMedia.filter { it.durationMs in 1 until 300_000 }
                                val mediumVideos = filteredMedia.filter { it.durationMs in 300_000 until 1_200_000 }
                                val longVideos = filteredMedia.filter { it.durationMs >= 1_200_000 }
                                val unknownVideos = filteredMedia.filter { it.durationMs <= 0 }

                                LazyColumn(
                                    state = rememberStoredLazyListState(key = "list_videos_grouped", store = viewModel.scrollStore),
                                    contentPadding = PaddingValues(bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (shortVideos.isNotEmpty()) {
                                        item {
                                            LengthGroupHeader(title = "Short (< 5 min)", count = shortVideos.size)
                                        }
                                        items(shortVideos, key = { it.id }) { item ->
                                            VideoListRow(
                                                item = item,
                                                playbackMemory = playbackMemory[item.id],
                                                highlighted = (lastOpenedVideoId == item.id),
                                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                                isSelected = selectedItemIds.contains(item.id),
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        viewModel.toggleItemSelection(item.id)
                                                    } else {
                                                        viewModel.scrollStore.markOpened("videos", item.id)
                                                        viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                    }
                                                },
                                                onLongClick = { viewModel.toggleItemSelection(item.id) }
                                            )
                                        }
                                    }

                                    if (mediumVideos.isNotEmpty()) {
                                        item {
                                            LengthGroupHeader(title = "Medium (5–20 min)", count = mediumVideos.size)
                                        }
                                        items(mediumVideos, key = { it.id }) { item ->
                                            VideoListRow(
                                                item = item,
                                                playbackMemory = playbackMemory[item.id],
                                                highlighted = (lastOpenedVideoId == item.id),
                                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                                isSelected = selectedItemIds.contains(item.id),
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        viewModel.toggleItemSelection(item.id)
                                                    } else {
                                                        viewModel.scrollStore.markOpened("videos", item.id)
                                                        viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                    }
                                                },
                                                onLongClick = { viewModel.toggleItemSelection(item.id) }
                                            )
                                        }
                                    }

                                    if (longVideos.isNotEmpty()) {
                                        item {
                                            LengthGroupHeader(title = "Long (> 20 min)", count = longVideos.size)
                                        }
                                        items(longVideos, key = { it.id }) { item ->
                                            VideoListRow(
                                                item = item,
                                                playbackMemory = playbackMemory[item.id],
                                                highlighted = (lastOpenedVideoId == item.id),
                                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                                isSelected = selectedItemIds.contains(item.id),
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        viewModel.toggleItemSelection(item.id)
                                                    } else {
                                                        viewModel.scrollStore.markOpened("videos", item.id)
                                                        viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                    }
                                                },
                                                onLongClick = { viewModel.toggleItemSelection(item.id) }
                                            )
                                        }
                                    }

                                    if (unknownVideos.isNotEmpty()) {
                                        item {
                                            LengthGroupHeader(title = "Unknown Duration", count = unknownVideos.size)
                                        }
                                        items(unknownVideos, key = { it.id }) { item ->
                                            VideoListRow(
                                                item = item,
                                                playbackMemory = playbackMemory[item.id],
                                                highlighted = (lastOpenedVideoId == item.id),
                                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                                isSelected = selectedItemIds.contains(item.id),
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        viewModel.toggleItemSelection(item.id)
                                                    } else {
                                                        viewModel.scrollStore.markOpened("videos", item.id)
                                                        viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                    }
                                                },
                                                onLongClick = { viewModel.toggleItemSelection(item.id) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Standard Grid / List view with scroll retention and edge scrub bar
                                val videosGridState = rememberStoredGridState(key = "grid_videos", store = viewModel.scrollStore)
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(if (gridColumns == 2) 1 else if (gridColumns == 3) 2 else 3),
                                        state = videosGridState,
                                        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(filteredMedia, key = { it.id }) { item ->
                                            val isSelected = selectedItemIds.contains(item.id)
                                            VideoGridItem(
                                                item = item,
                                                isSelected = isSelected,
                                                isSelectionMode = isSelectionMode,
                                                playbackMemory = playbackMemory[item.id],
                                                highlighted = (lastOpenedVideoId == item.id),
                                                thumbnailGenerator = viewModel.thumbnailGenerator,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        viewModel.toggleItemSelection(item.id)
                                                    } else {
                                                        viewModel.scrollStore.markOpened("videos", item.id)
                                                        viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.toggleItemSelection(item.id)
                                                }
                                            )
                                        }
                                    }
                                    GalleryEdgeScrubBar(
                                        items = filteredMedia,
                                        gridState = videosGridState,
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                        }
                    }

                    VaultTab.AUDIO -> {
                        if (filteredMedia.isEmpty()) {
                            EmptyVaultState(
                                title = if (showFavoritesOnly) "No Favorite Audio" else "No Secured Audio",
                                subtitle = "Record confidential voice notes or import audio files into your private safe.",
                                icon = Icons.Default.Audiotrack,
                                actionText = if (showFavoritesOnly) null else "Record Voice Note",
                                onAction = if (showFavoritesOnly) null else { { showVoiceRecorderDialog = true } }
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .clickable { showVoiceRecorderDialog = true },
                                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(VColor.AccentSolid.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = "Record Voice Note",
                                                tint = VColor.AccentSolid,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Record Confidential Voice Note",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = VColor.TextPrimary
                                            )
                                            Text(
                                                text = "Waveform visualizer • Direct vault storage",
                                                fontSize = 11.sp,
                                                color = VColor.TextSecondary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = VColor.AccentSolid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                LazyColumn(
                                    state = rememberStoredLazyListState(key = "list_audio", store = viewModel.scrollStore),
                                    contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredMedia, key = { it.id }) { item ->
                                        val isSelected = selectedItemIds.contains(item.id)
                                        AudioListItem(
                                            item = item,
                                            isSelected = isSelected,
                                            isSelectionMode = isSelectionMode,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    viewModel.toggleItemSelection(item.id)
                                                } else {
                                                    viewModel.setActiveAudio(item)
                                                    viewModel.navigateTo(Screen.AudioPlayer(item.id))
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.toggleItemSelection(item.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VaultTab.DOCS_NOTES -> {
                        if (filteredMedia.isEmpty()) {
                            EmptyArtworkVaultState(
                                title = if (showFavoritesOnly) "No Favorite Notes" else "No Documents or Notes",
                                subtitle = "Write a Markdown note or scan confidential documents into PDF.",
                                artworkResId = R.drawable.img_empty_scanner,
                                actionText = "New Private Note",
                                onAction = { showCreateNoteDialog = true }
                            )
                        } else {
                            LazyColumn(
                                state = rememberStoredLazyListState(key = "list_docs", store = viewModel.scrollStore),
                                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredMedia, key = { it.id }) { item ->
                                    val isSelected = selectedItemIds.contains(item.id)
                                    DocNoteListItem(
                                        item = item,
                                        isSelected = isSelected,
                                        isSelectionMode = isSelectionMode,
                                        onClick = {
                                            if (isSelectionMode) {
                                                viewModel.toggleItemSelection(item.id)
                                            } else {
                                                if (item.fileName.endsWith(".pdf", ignoreCase = true) || item.mimeType == "application/pdf") {
                                                    viewModel.navigateTo(Screen.PdfViewer(item.id))
                                                } else if (item.mediaType == MediaType.NOTE.name) {
                                                    viewModel.navigateTo(Screen.NoteViewer(item.id))
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.toggleItemSelection(item.id)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    VaultTab.ALBUMS -> {
                        val rawFolders = allFolders.ifEmpty { listOf("Default") }
                        val folders = remember(rawFolders, albumMetadata) {
                            rawFolders.sortedWith(
                                compareByDescending<String> { albumMetadata[it]?.isPinned == true }
                                    .thenBy { it.lowercase() }
                            )
                        }
                        val favoritesCount = allMedia.count { it.isFavorite }
                        val redactedCount = allMedia.count { it.fileName.contains("redacted", ignoreCase = true) }
                        val longMediaCount = allMedia.count { it.durationMs >= 20 * 60 * 1000L }
                        val docsCount = allMedia.count { it.mediaType == MediaType.NOTE.name || it.fileName.endsWith(".pdf", ignoreCase = true) }

                        val albumsGridModifier = if (windowClass == WindowWidthSizeClass.Expanded) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.fillMaxSize()
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                state = rememberStoredGridState(key = "grid_albums", store = viewModel.scrollStore),
                                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = albumsGridModifier
                            ) {
                                // Smart Albums Section
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                                        Text(
                                            "SMART CRITERIA ALBUMS",
                                            color = VColor.TextTertiary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }

                                item {
                                    SmartAlbumGridCard(
                                        title = "Favorites",
                                        subtitle = "Starred items",
                                        count = favoritesCount,
                                        icon = Icons.Default.Favorite,
                                        iconTint = Color(0xFFFF5252),
                                        onClick = {
                                            viewModel.toggleFavoritesOnly()
                                            viewModel.selectTab(VaultTab.PHOTOS)
                                        }
                                    )
                                }

                                item {
                                    SmartAlbumGridCard(
                                        title = "Redacted",
                                        subtitle = "Privacy masked",
                                        count = redactedCount,
                                        icon = Icons.Default.VisibilityOff,
                                        iconTint = VColor.AccentB,
                                        onClick = {
                                            viewModel.setSearchQuery("redacted")
                                            viewModel.selectTab(VaultTab.PHOTOS)
                                        }
                                    )
                                }

                                item {
                                    SmartAlbumGridCard(
                                        title = "Long Media",
                                        subtitle = "> 20 minutes",
                                        count = longMediaCount,
                                        icon = Icons.Default.Movie,
                                        iconTint = Color(0xFFF59E0B),
                                        onClick = {
                                            viewModel.selectDurationBucket(DurationBucket.M20_60)
                                            viewModel.selectTab(VaultTab.VIDEOS)
                                        }
                                    )
                                }

                                item {
                                    SmartAlbumGridCard(
                                        title = "Docs & PDFs",
                                        subtitle = "Notes & documents",
                                        count = docsCount,
                                        icon = Icons.Default.Description,
                                        iconTint = Color(0xFF38BDF8),
                                        onClick = {
                                            viewModel.selectTab(VaultTab.DOCS_NOTES)
                                        }
                                    )
                                }

                                // User Folders Section
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "VAULT FOLDERS",
                                            color = VColor.TextTertiary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        IconButton(
                                            onClick = { showCreateFolderDialog = true },
                                            modifier = Modifier.size(Dimens.Touch)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add Folder", tint = VColor.AccentSolid)
                                        }
                                    }
                                }

                                items(folders) { folderName ->
                                    val folderItems = remember(allMedia, folderName) {
                                        allMedia.filter { it.folderName.equals(folderName, ignoreCase = true) }
                                    }
                                    AlbumGridCard(
                                        folderName = folderName,
                                        count = folderItems.size,
                                        previewItems = folderItems.take(4),
                                        thumbnailGenerator = viewModel.thumbnailGenerator,
                                        albumMeta = albumMetadata[folderName],
                                        isSelected = if (windowClass == WindowWidthSizeClass.Expanded) {
                                            (selectedAlbumPreview ?: selectedFolder)?.equals(folderName, ignoreCase = true) == true
                                        } else {
                                            selectedFolder?.equals(folderName, ignoreCase = true) == true
                                        },
                                        onCustomize = { albumToCustomize = folderName },
                                        onClick = {
                                            Haptics.tick()
                                            if (windowClass == WindowWidthSizeClass.Expanded) {
                                                selectedAlbumPreview = folderName
                                            } else {
                                                viewModel.selectFolder(folderName)
                                                viewModel.selectTab(VaultTab.PHOTOS)
                                            }
                                        }
                                    )
                                }
                            }

                            if (windowClass == WindowWidthSizeClass.Expanded) {
                                val previewName = selectedAlbumPreview ?: folders.firstOrNull() ?: "Default"
                                val previewItems = remember(allMedia, previewName) {
                                    allMedia.filter { it.folderName.equals(previewName, ignoreCase = true) }
                                }
                                Column(
                                    modifier = Modifier
                                        .width(340.dp)
                                        .fillMaxSize()
                                        .background(VColor.Surface1.copy(alpha = 0.72f))
                                        .border(1.dp, VColor.Outline)
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = previewName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = VColor.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${previewItems.size} file(s) inside",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VColor.TextSecondary
                                            )
                                        }
                                        TextButton(onClick = {
                                            viewModel.selectFolder(previewName)
                                            viewModel.selectTab(VaultTab.PHOTOS)
                                        }) {
                                            Text("Open Grid", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (previewItems.isEmpty()) {
                                        EmptyArtworkVaultState(
                                            title = "Album Empty",
                                            subtitle = "Move files here or customize this album's tint.",
                                            artworkResId = R.drawable.img_empty_albums
                                        )
                                    } else {
                                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(previewItems.take(20), key = { it.id }) { item ->
                                                Card(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            when (item.mediaType) {
                                                                MediaType.PHOTO.name -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
                                                                MediaType.VIDEO.name -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                                                MediaType.AUDIO.name -> {
                                                                    viewModel.setActiveAudio(item)
                                                                    viewModel.navigateTo(Screen.AudioPlayer(item.id))
                                                                }
                                                                MediaType.NOTE.name -> viewModel.navigateTo(Screen.NoteViewer(item.id))
                                                                else -> viewModel.navigateTo(Screen.PdfViewer(item.id))
                                                            }
                                                        },
                                                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = item.fileName,
                                                            color = VColor.TextPrimary,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = formatFileSize(item.fileSizeBytes),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = VColor.TextTertiary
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

                    VaultTab.TRASH -> {
                        TrashScreenContent(
                            trashList = filteredMedia,
                            retentionDays = trashRetentionDays,
                            selectedItemIds = selectedItemIds,
                            isSelectionMode = isSelectionMode,
                            onToggleSelection = { viewModel.toggleItemSelection(it) },
                            onRestoreItem = { viewModel.restoreItemFromTrash(it) },
                            onDeleteItem = {
                                itemToPurge = it
                                showPurgeConfirm = true
                            },
                            onEmptyTrashClick = { showEmptyTrashConfirm = true }
                        )
                    }

                    VaultTab.SETTINGS -> {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
        }
    }
    } // End responsive Row wrapper

    if (showToolsDrawer) {
        PrivacyToolsDrawerSheet(
            isDecoyActive = isDecoyActive,
            isIncognito = isIncognito,
            onToggleIncognito = viewModel::toggleIncognito,
            trashCount = trashCount,
            autoLockSeconds = autoLockSeconds,
            onSelectAutoLockSeconds = viewModel::setQuickAutoLockSeconds,
            onOpenWallet = { viewModel.navigateTo(Screen.SecretWallet) },
            onOpenAudio = { viewModel.selectTab(VaultTab.AUDIO) },
            onOpenDocs = { viewModel.selectTab(VaultTab.DOCS_NOTES) },
            onOpenCamera = { viewModel.navigateTo(Screen.PrivateCamera) },
            onOpenBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
            onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
            onOpenIntruderLogs = { viewModel.navigateTo(Screen.IntruderLogs) },
            onOpenDuplicates = { viewModel.navigateTo(Screen.Duplicates) },
            onOpenTrash = { viewModel.selectTab(VaultTab.TRASH) },
            onDismiss = { showToolsDrawer = false }
        )
    }

    if (showUnifiedFilterSheet) {
        UnifiedFilterSheet(
            sortOption = sortOption,
            onSelectSort = viewModel::setSortOption,
            favoritesOnly = showFavoritesOnly,
            onToggleFavorites = viewModel::toggleFavoritesOnly,
            sources = allSources,
            selectedSourceId = selectedSourceId,
            onSelectSource = viewModel::selectSource,
            folders = allFolders,
            selectedFolder = selectedFolder,
            onSelectFolder = viewModel::selectFolder,
            activeFilterChip = activeFilterChip,
            userTags = allUserTags,
            onSelectFilterChip = viewModel::setActiveFilterChip,
            showVideoLengthControls = selectedTab == VaultTab.VIDEOS,
            selectedDurationBucket = selectedDurationBucket,
            onSelectDurationBucket = viewModel::selectDurationBucket,
            isGroupByLength = isGroupByLength,
            onToggleGroupByLength = viewModel::toggleGroupByLength,
            showLayoutControls = selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS,
            gridColumns = gridColumns,
            onSetGridColumns = viewModel::setGridColumns,
            isMasonryGrid = isMasonryGrid,
            onToggleMasonryGrid = viewModel::toggleMasonryGrid,
            showTimelineHeaders = isTimelineView,
            onToggleTimelineHeaders = { isTimelineView = !isTimelineView },
            onResetAll = { viewModel.resetAllFilters() },
            onSaveFilterView = viewModel::saveCurrentFilterView,
            onDismiss = { showUnifiedFilterSheet = false }
        )
    }

    if (showQuickThemeSheet) {
        val activePalette by viewModel.activePalette.collectAsState()
        val themeMode by viewModel.themeMode.collectAsState()
        val darkSurfaceStyle by viewModel.darkSurfaceStyle.collectAsState()
        val lightSurfaceStyle by viewModel.lightSurfaceStyle.collectAsState()
        val textScalePreset by viewModel.textScalePreset.collectAsState()
        val scheduleStartMinutes by viewModel.scheduleStartMinutes.collectAsState()
        val scheduleEndMinutes by viewModel.scheduleEndMinutes.collectAsState()
        val ambientTintEnabled by viewModel.ambientTintEnabled.collectAsState()

        com.example.ui.components.QuickAppearanceSheet(
            themeMode = themeMode,
            onSelectThemeMode = viewModel::selectThemeMode,
            darkSurfaceStyle = darkSurfaceStyle,
            onSelectDarkSurfaceStyle = viewModel::selectDarkSurfaceStyle,
            lightSurfaceStyle = lightSurfaceStyle,
            onSelectLightSurfaceStyle = viewModel::selectLightSurfaceStyle,
            textScalePreset = textScalePreset,
            onSelectTextScalePreset = viewModel::selectTextScalePreset,
            activePalette = activePalette,
            onSelectPalette = viewModel::selectPalette,
            scheduleStartMinutes = scheduleStartMinutes,
            scheduleEndMinutes = scheduleEndMinutes,
            onSelectScheduleWindow = viewModel::setDarkScheduleWindow,
            ambientTintEnabled = ambientTintEnabled,
            onToggleAmbientTint = viewModel::setAmbientTintEnabled,
            oledExtraDimPercent = oledExtraDimPercent,
            onOledExtraDimChange = viewModel::setOledExtraDimPercent,
            onOpenFullSettings = { viewModel.selectTab(VaultTab.SETTINGS) },
            onDismiss = { showQuickThemeSheet = false }
        )
    }

    // Import Choice Dialog: Copy vs Move
    if (showImportChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showImportChoiceDialog = false },
            title = { Text("Import to Private Safe", color = VColor.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose how you would like to secure the selected media files:",
                        color = VColor.TextSecondary,
                        fontSize = 13.sp
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isMoveSelected = false
                                showImportChoiceDialog = false
                                filePicker.launch(arrayOf("*/*"))
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Copy to Safe", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                            Text("Duplicates file into the vault folder. Original remains in gallery.", color = VColor.TextSecondary, fontSize = 12.sp)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isMoveSelected = true
                                showImportChoiceDialog = false
                                filePicker.launch(arrayOf("*/*"))
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Move to Safe (Recommended)", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                            Text("Moves file to safe and deletes original, removing it from gallery index.", color = VColor.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImportChoiceDialog = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface2
        )
    }

    // Batch Delete Confirmation Dialog
    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Move ${selectedItemIds.size} Items to Trash?", color = VColor.TextPrimary) },
            text = { Text("Selected items will be moved to the Recycle Bin and can be restored within $trashRetentionDays days.", color = VColor.TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchDeleteConfirm = false
                        viewModel.deleteSelectedItems()
                    }
                ) {
                    Text("Move to Trash", color = VColor.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    // Empty Trash Confirmation Dialog
    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text("Empty Recycle Bin?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("All files in the Recycle Bin will be permanently removed. This action cannot be undone.", color = VColor.TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSecureShredOption = !showSecureShredOption }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = showSecureShredOption,
                            onCheckedChange = { showSecureShredOption = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = VColor.Danger,
                                uncheckedColor = VColor.OutlineStrong,
                                checkmarkColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Secure Shred", color = VColor.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Overwrite file contents with random bytes before deletion", color = VColor.TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashConfirm = false
                        viewModel.emptyTrash(showSecureShredOption)
                    }
                ) {
                    Text("Permanently Delete All", color = VColor.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    // Single Item Purge Confirmation
    if (showPurgeConfirm && itemToPurge != null) {
        val target = itemToPurge!!
        AlertDialog(
            onDismissRequest = {
                showPurgeConfirm = false
                itemToPurge = null
            },
            title = { Text("Permanently Delete?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Permanently delete \"${target.fileName}\"? This cannot be recovered.", color = VColor.TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSecureShredOption = !showSecureShredOption }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = showSecureShredOption,
                            onCheckedChange = { showSecureShredOption = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = VColor.Danger,
                                uncheckedColor = VColor.OutlineStrong,
                                checkmarkColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Secure Shred (Zero-fill overwrite)", color = VColor.TextPrimary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPurgeConfirm = false
                        viewModel.permanentDeleteItem(target, showSecureShredOption)
                        itemToPurge = null
                    }
                ) {
                    Text("Delete Forever", color = VColor.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPurgeConfirm = false
                    itemToPurge = null
                }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    // Batch Purge Confirmation in Trash
    if (showPurgeBatchConfirm) {
        AlertDialog(
            onDismissRequest = { showPurgeBatchConfirm = false },
            title = { Text("Delete ${selectedItemIds.size} Items Forever?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("These files will be permanently deleted and cannot be recovered.", color = VColor.TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSecureShredOption = !showSecureShredOption }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = showSecureShredOption,
                            onCheckedChange = { showSecureShredOption = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = VColor.Danger,
                                uncheckedColor = VColor.OutlineStrong,
                                checkmarkColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Secure Shred (Zero-fill overwrite)", color = VColor.TextPrimary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPurgeBatchConfirm = false
                        viewModel.permanentlyDeleteSelected(showSecureShredOption)
                    }
                ) {
                    Text("Delete Forever", color = VColor.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPurgeBatchConfirm = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    // Import Progress Dialog
    importProgress?.let { progress ->
        ImportProgressDialog(
            progress = progress,
            onDismiss = { viewModel.dismissImportDialog() }
        )
    }

    if (showFirstTimeSetup) {
        com.example.ui.components.FirstTimeSetupDialog(
            viewModel = viewModel,
            onComplete = {
                showFirstTimeSetup = false
            }
        )
    }

    // FAB Speed-Dial / Action Menu
    if (showFabActionMenu) {
        AlertDialog(
            onDismissRequest = { showFabActionMenu = false },
            title = { Text("Add to Private Safe", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Option 1: Import Photos & Videos
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                showImportChoiceDialog = true
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Image, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Import Photos & Videos", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Select from device gallery or internal storage", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 2: Import Files & Documents
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                docsPicker.launch(arrayOf("*/*"))
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Import Files & Documents", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("PDFs, archives, confidential office docs", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 3: Write Secret Note
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                showCreateNoteDialog = true
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.NoteAdd, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Write Secret Note", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Private passwords, text records, thoughts", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 4: Create Album
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                showCreateFolderDialog = true
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CreateNewFolder, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Create New Album", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Organize media into custom folders", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 5: Record Confidential Voice Note
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                showVoiceRecorderDialog = true
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Mic, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Record Voice Note", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Confidential voice memo with live waveform", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 6: Private Camera & PDF Document Scanner
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                viewModel.navigateTo(Screen.PrivateCamera)
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DocumentScanner, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Private Camera & Scan PDF", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Shoot photos & scan documents straight to vault", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    // Option 7: Private Browser
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showFabActionMenu = false
                                viewModel.navigateTo(Screen.PrivateBrowser)
                            },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = VColor.AccentSolid)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Private Browser", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Incognito web browsing & direct downloads", color = VColor.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    if (!isDecoyActive) {
                        // Option 8: Secret Wallet
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showFabActionMenu = false
                                    viewModel.navigateTo(Screen.SecretWallet)
                                },
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = VColor.AccentSolid)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Secret Wallet", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Encrypted logins, cards & password generator", color = VColor.TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFabActionMenu = false }) {
                    Text("Close", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface2
        )
    }

    // Create Secret Note Dialog
    if (showCreateNoteDialog) {
        var noteTitle by remember { mutableStateOf("") }
        var noteBody by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateNoteDialog = false },
            title = { Text("New Secret Note", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Note Content") },
                        minLines = 4,
                        maxLines = 8,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val title = noteTitle.ifBlank { "Untitled Note" }
                        viewModel.createNote(title, noteBody, selectedFolder ?: "Default")
                        showCreateNoteDialog = false
                    }
                ) {
                    Text("Save to Vault", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateNoteDialog = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface2
        )
    }

    // Create Album Dialog
    if (showCreateFolderDialog) {
        var albumName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create New Album", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { albumName = it },
                    label = { Text("Album Name") },
                    placeholder = { Text("e.g. Travel, Personal, Documents") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (albumName.isNotBlank()) {
                            viewModel.selectFolder(albumName.trim())
                            showCreateFolderDialog = false
                        }
                    }
                ) {
                    Text("Create", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface2
        )
    }

    // Move to Album Dialog
    if (showMoveToFolderDialog) {
        var customFolder by remember { mutableStateOf("") }
        val availableFolders = (allFolders + listOf("Default", "Personal", "Work", "Archive")).distinct()

        AlertDialog(
            onDismissRequest = { showMoveToFolderDialog = false },
            title = { Text("Move ${selectedItemIds.size} Item(s) to Album", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select destination album:", color = VColor.TextSecondary, fontSize = 13.sp)

                    availableFolders.forEach { folderName ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.batchMoveSelected(folderName)
                                    showMoveToFolderDialog = false
                                },
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(folderName, color = VColor.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = customFolder,
                        onValueChange = { customFolder = it },
                        placeholder = { Text("Or type new album name...") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                if (customFolder.isNotBlank()) {
                    TextButton(
                        onClick = {
                            viewModel.batchMoveSelected(customFolder.trim())
                            showMoveToFolderDialog = false
                        }
                    ) {
                        Text("Move to New Album", color = VColor.AccentSolid)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMoveToFolderDialog = false }) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface2
        )
    }

    // Batch Renamer Dialog
    if (showBatchRenameDialog) {
        val selectedItems = allMedia.filter { selectedItemIds.contains(it.id) }
        BatchRenameDialog(
            selectedItems = selectedItems,
            onDismiss = { showBatchRenameDialog = false },
            onApplyRename = { renamedPairs ->
                viewModel.batchRenameSelected(renamedPairs)
                showBatchRenameDialog = false
            }
        )
    }

    // Confidential Voice Recorder Dialog
    if (showVoiceRecorderDialog) {
        VoiceRecorderDialog(
            onDismiss = { showVoiceRecorderDialog = false },
            onSaveRecording = { file, title ->
                viewModel.saveVoiceNote(file, title)
                showVoiceRecorderDialog = false
            }
        )
    }

    // Batch Tags Dialog
    if (showBatchTagsDialog) {
        val selectedItems = allMedia.filter { selectedItemIds.contains(it.id) }
        val existingTags = selectedItems.flatMap { it.parsedUserTags() }.distinct()
        BatchTagsDialog(
            itemCount = selectedItems.size,
            initialTags = existingTags,
            suggestedTags = allUserTags,
            onApply = { tags ->
                viewModel.updateTagsForSelected(tags)
                showBatchTagsDialog = false
            },
            onDismiss = { showBatchTagsDialog = false }
        )
    }

    // Album Customization Dialog
    val editingAlbum = albumToCustomize
    if (editingAlbum != null) {
        AlbumCustomizeDialog(
            folderName = editingAlbum,
            existing = albumMetadata[editingAlbum],
            onSave = { iconKey, accentHex, isPinned ->
                viewModel.upsertAlbumMetadata(editingAlbum, iconKey, accentHex, isPinned)
                albumToCustomize = null
            },
            onDismiss = { albumToCustomize = null }
        )
    }

    // Global Search Modal Sheet
    if (showGlobalSearch) {
        GlobalSearchModalSheet(
            query = globalSearchQuery,
            onQueryChange = viewModel::setGlobalSearchQuery,
            allMedia = allMedia,
            allFolders = allFolders,
            albumMetadata = albumMetadata,
            allUserTags = allUserTags,
            walletEntries = walletEntries,
            isDecoyActive = isDecoyActive,
            onOpenMedia = { item ->
                viewModel.setShowGlobalSearch(false)
                when (item.mediaType) {
                    MediaType.PHOTO.name -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
                    MediaType.VIDEO.name -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
                    MediaType.AUDIO.name -> {
                        viewModel.setActiveAudio(item)
                        viewModel.navigateTo(Screen.AudioPlayer(item.id))
                    }
                    MediaType.NOTE.name -> viewModel.navigateTo(Screen.NoteViewer(item.id))
                    else -> viewModel.navigateTo(Screen.PdfViewer(item.id))
                }
            },
            onOpenAlbum = { folderName ->
                viewModel.setShowGlobalSearch(false)
                viewModel.selectFolder(folderName)
                viewModel.selectTab(VaultTab.PHOTOS)
            },
            onFilterByTag = { tag ->
                viewModel.setShowGlobalSearch(false)
                viewModel.setActiveFilterChip("TAG:$tag")
                viewModel.selectTab(VaultTab.PHOTOS)
            },
            onOpenWallet = {
                viewModel.setShowGlobalSearch(false)
                viewModel.navigateTo(Screen.SecretWallet)
            },
            onDismiss = { viewModel.setShowGlobalSearch(false) }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PhotoGridItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    aspectRatio: Float = 1f,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("photo_item_${item.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ThumbnailImage(
                item = item,
                thumbnailGenerator = thumbnailGenerator,
                modifier = Modifier.fillMaxSize()
            )

            // Selection Checkbox
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f))
                        .align(Alignment.TopStart),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }

            if (item.isFavorite && !isSelectionMode) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = VColor.Danger,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun VideoGridItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    playbackMemory: PlaybackMemoryEntity? = null,
    highlighted: Boolean = false,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val highlightColor by animateColorAsState(
        targetValue = if (highlighted) VColor.AccentB else Color.Transparent,
        animationSpec = tween(600),
        label = "grid_pulse"
    )

    val durationMs = item.durationMs
    val resumePos = playbackMemory?.positionMs ?: 0L
    val isFinished = playbackMemory?.finished == true
    val frac = if (durationMs > 0 && resumePos > 0) {
        (resumePos.toFloat() / durationMs).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 2.dp else if (highlighted) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else if (highlighted) highlightColor else VColor.Outline,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("video_item_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                ThumbnailImage(
                    item = item,
                    thumbnailGenerator = thumbnailGenerator,
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Video",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (durationMs > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatDuration(durationMs),
                            color = Color.White,
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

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

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeMb = item.fileSizeBytes / (1024 * 1024f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", sizeMb)} MB",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (isFinished) {
                        Text(
                            text = "✓ Watched",
                            fontSize = 10.sp,
                            color = VColor.Success,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (frac in 0.02f..0.95f) {
                        Text(
                            text = "Resume ${formatDuration(resumePos)}",
                            fontSize = 10.sp,
                            color = VColor.AccentB,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (item.originalDirectory.isNotEmpty()) {
                        Text(
                            text = item.originalDirectory,
                            fontSize = 10.sp,
                            color = VColor.AccentSolid,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LengthGroupHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = VColor.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "$count videos",
            color = VColor.TextTertiary,
            fontSize = 11.sp,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private fun formatDuration(ms: Long): String {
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AudioListItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("audio_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.AccentSolid.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }

            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = VColor.AccentSolid,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun EmptyVaultState(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentSolid.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(22.dp))
                PrimaryButton(
                    text = actionText,
                    onClick = {
                        Haptics.tick()
                        onAction()
                    },
                    modifier = Modifier.widthIn(min = 180.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DocNoteListItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isNote = item.mediaType == MediaType.NOTE.name
    val isMarkdown = item.fileName.endsWith(".md", ignoreCase = true)
    val isPdf = item.fileName.endsWith(".pdf", ignoreCase = true)
    val isText = item.fileName.endsWith(".txt", ignoreCase = true)

    val badgeColor = when {
        isNote -> Color(0xFFD97706)
        isMarkdown -> Color(0xFF0284C7)
        isPdf -> Color(0xFFDC2626)
        else -> VColor.AccentSolid
    }

    val typeLabel = when {
        isNote -> "NOTE"
        isMarkdown -> "MD"
        isPdf -> "PDF"
        isText -> "TXT"
        else -> "DOC"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("doc_note_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isNote) Icons.Default.Edit else Icons.Default.Description,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = typeLabel,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(item.dateAdded),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextTertiary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isNote && item.noteContent.isNotBlank()) {
                    Text(
                        text = item.noteContent.trim().replace(Regex("\\s+"), " "),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val words = countWords(item.noteContent)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (words == 1) "1 word" else "$words words",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VColor.Surface2)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatFileSize(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }

            if (item.isFavorite) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = VColor.Danger,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun AlbumGridCard(
    folderName: String,
    count: Int,
    previewItems: List<VaultMediaItem> = emptyList(),
    thumbnailGenerator: ThumbnailGenerator? = null,
    albumMeta: com.example.data.model.VaultAlbumEntity? = null,
    isSelected: Boolean,
    onCustomize: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val customTint = albumMeta?.let { Color(it.accentHex) } ?: VColor.AccentSolid
    val customIcon = albumIconVector(albumMeta?.iconKey ?: "folder")
    val isPinned = albumMeta?.isPinned == true

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .pressable(onClick = onClick)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) customTint else VColor.Outline,
                shape = RoundedCornerShape(Dimens.RadiusCard)
            )
            .testTag("album_card_$folderName"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 2x2 Mosaic Collage Preview Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .background(VColor.Surface2)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (colIdx in 0..1) {
                                val slotItem = previewItems.getOrNull(rowIdx * 2 + colIdx)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(VColor.Surface2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (slotItem != null) {
                                        if (slotItem.mediaType == MediaType.PHOTO.name || slotItem.mediaType == MediaType.VIDEO.name) {
                                            ThumbnailImage(
                                                item = slotItem,
                                                thumbnailGenerator = thumbnailGenerator,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (slotItem.mediaType == MediaType.AUDIO.name) Icons.Default.Audiotrack else Icons.Default.Description,
                                                contentDescription = null,
                                                tint = customTint.copy(alpha = 0.78f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.FolderOpen else customIcon,
                                            contentDescription = null,
                                            tint = customTint.copy(alpha = 0.34f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom scrim + count badge + optional pin badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.BottomCenter)
                        .background(VColor.ScrimBottom)
                )
                if (isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(customTint)
                            .padding(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$count",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = customIcon,
                    contentDescription = null,
                    tint = customTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$count file(s)",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = mono,
                            fontFeatureSettings = "tnum"
                        ),
                        color = VColor.TextSecondary
                    )
                }
                if (onCustomize != null) {
                    IconButton(
                        onClick = onCustomize,
                        modifier = Modifier.size(Dimens.Touch).testTag("customize_album_$folderName")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Customize $folderName",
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
fun SmartAlbumGridCard(
    title: String,
    subtitle: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("smart_album_${title.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = VColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$count item(s)",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = LocalMonoFontFamily.current,
                    fontFeatureSettings = "tnum"
                ),
                color = VColor.AccentSolid,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}


@Composable
fun TrashScreenContent(
    trashList: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    onToggleSelection: (Long) -> Unit,
    onRestoreItem: (VaultMediaItem) -> Unit,
    onDeleteItem: (VaultMediaItem) -> Unit,
    onEmptyTrashClick: () -> Unit,
    retentionDays: Int = 30,
    modifier: Modifier = Modifier
) {
    if (trashList.isEmpty()) {
        EmptyVaultState(
            title = "Recycle Bin is Empty",
            subtitle = "Items moved to the Recycle Bin will be stored here for up to $retentionDays days before being automatically purged.",
            icon = Icons.Default.DeleteSweep
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                color = VColor.Surface1,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = VColor.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${trashList.size} item(s) in Recycle Bin",
                                color = VColor.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Auto-purged after $retentionDays days of deletion",
                            color = VColor.TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    if (!isSelectionMode) {
                        TextButton(
                            onClick = onEmptyTrashClick,
                            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                contentColor = VColor.Danger
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Empty Bin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(trashList, key = { it.id }) { item ->
                    val isSelected = selectedItemIds.contains(item.id)
                    TrashListItem(
                        item = item,
                        retentionDays = retentionDays,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelection(item.id)
                            }
                        },
                        onLongClick = {
                            onToggleSelection(item.id)
                        },
                        onRestore = { onRestoreItem(item) },
                        onDeleteForever = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TrashListItem(
    item: VaultMediaItem,
    retentionDays: Int = 30,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val context = LocalContext.current
    val safeRetention = retentionDays.coerceAtLeast(1)
    val elapsedDays = if (item.trashTimestamp > 0L) {
        (System.currentTimeMillis() - item.trashTimestamp) / (1000L * 60 * 60 * 24)
    } else {
        0L
    }
    val daysRemaining = maxOf(0L, safeRetention.toLong() - elapsedDays)
    val countdownFraction = (daysRemaining.toFloat() / safeRetention.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) VColor.AccentSolid else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("trash_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                when (item.mediaType) {
                    MediaType.PHOTO.name, MediaType.VIDEO.name -> {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(Uri.parse(item.uriString))
                                .crossfade(true)
                                .build(),
                            contentDescription = item.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (item.mediaType == MediaType.VIDEO.name) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = null,
                                    tint = VColor.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    MediaType.AUDIO.name -> {
                        Icon(
                            imageVector = Icons.Default.Audiotrack,
                            contentDescription = null,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = VColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatFileSize(item.fileSizeBytes),
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = " • ",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = if (daysRemaining <= 1) "Expires today" else "Expires in $daysRemaining d",
                        fontSize = 11.sp,
                        color = if (daysRemaining <= 3) VColor.Danger else VColor.TextSecondary,
                        fontWeight = if (daysRemaining <= 3) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { countdownFraction },
                    color = if (daysRemaining <= 3) VColor.Danger else VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (!isSelectionMode) {
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = "Restore Item",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteForever,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Permanently Delete",
                        tint = VColor.Danger,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
