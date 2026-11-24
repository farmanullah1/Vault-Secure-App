package com.example.ui.screens.vault

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.screens.HomeScreenContent
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaultMainTopBar(
    selectedTab: VaultTab,
    isSelectionMode: Boolean,
    selectedCount: Int,
    hasSelectedPhotos: Boolean,
    showSearch: Boolean,
    searchQuery: String,
    isIncognito: Boolean,
    trashCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSelectTab: (VaultTab) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRestoreSelected: () -> Unit,
    onOpenPurgeBatch: () -> Unit,
    onEmptyTrash: () -> Unit,
    onScrubSelectedExif: () -> Unit,
    onOpenBatchTags: () -> Unit,
    onOpenBatchDelete: () -> Unit,
    onOpenBatchRename: () -> Unit,
    onOpenMoveToFolder: () -> Unit,
    onBatchFavorite: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenToolsDrawer: () -> Unit,
    onOpenQuickTheme: () -> Unit,
    onLockVault: () -> Unit
) {
    var showSelectionMoreMenu by remember { mutableStateOf(false) }

    TopAppBar(
        navigationIcon = {
            if (!isSelectionMode && (selectedTab == VaultTab.AUDIO || selectedTab == VaultTab.DOCS_NOTES || selectedTab == VaultTab.TRASH)) {
                IconButton(
                    onClick = { onSelectTab(VaultTab.ALL) },
                    modifier = Modifier.size(Dimens.Touch).testTag("secondary_tab_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = VColor.TextPrimary)
                }
            }
        },
        title = {
            when {
                selectedTab == VaultTab.TRASH -> Text(
                    text = if (isSelectionMode) "$selectedCount Selected" else "Recycle Bin",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = VColor.Danger,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                isSelectionMode -> Text(
                    text = "$selectedCount Selected",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                showSearch -> OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter this tab...") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = onCloseSearch, modifier = Modifier.size(Dimens.Touch)) {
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
                    IconButton(onClick = onSelectAll, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.SelectAll, contentDescription = "Select All", tint = VColor.TextPrimary)
                    }
                    IconButton(onClick = onRestoreSelected, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore Selected", tint = VColor.AccentSolid)
                    }
                    IconButton(onClick = onOpenPurgeBatch, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.DeleteForever, contentDescription = "Delete Forever", tint = VColor.Danger)
                    }
                    IconButton(onClick = onClearSelection, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                    }
                }
                selectedTab == VaultTab.TRASH -> {
                    IconButton(onClick = onEmptyTrash, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.DeleteForever, contentDescription = "Empty Trash", tint = VColor.Danger)
                    }
                    IconButton(onClick = { onSelectTab(VaultTab.PHOTOS) }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Trash", tint = VColor.TextPrimary)
                    }
                }
                isSelectionMode -> {
                    if (hasSelectedPhotos) {
                        IconButton(
                            onClick = onScrubSelectedExif,
                            modifier = Modifier.size(Dimens.Touch).testTag("batch_exif_scrub_button")
                        ) {
                            Icon(Icons.Default.LocationOff, contentDescription = "Strip EXIF Metadata", tint = VColor.AccentSolid)
                        }
                    }
                    IconButton(
                        onClick = onOpenBatchTags,
                        modifier = Modifier.size(Dimens.Touch).testTag("batch_tags_button")
                    ) {
                        Icon(Icons.Default.Label, contentDescription = "Edit Tags", tint = VColor.AccentSolid)
                    }
                    IconButton(onClick = onOpenBatchDelete, modifier = Modifier.size(Dimens.Touch)) {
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
                                onClick = { showSelectionMoreMenu = false; onSelectAll() }
                            )
                            if (hasSelectedPhotos) {
                                DropdownMenuItem(
                                    text = { Text("Strip EXIF Location", color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentSolid) },
                                    onClick = { showSelectionMoreMenu = false; onScrubSelectedExif() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Batch Rename", color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = VColor.AccentSolid) },
                                onClick = { showSelectionMoreMenu = false; onOpenBatchRename() }
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Album", color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = VColor.AccentSolid) },
                                onClick = { showSelectionMoreMenu = false; onOpenMoveToFolder() }
                            )
                            DropdownMenuItem(
                                text = { Text("Add to Favorites", color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = VColor.Danger) },
                                onClick = { showSelectionMoreMenu = false; onBatchFavorite() }
                            )
                        }
                    }
                    IconButton(onClick = onClearSelection, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Selection", tint = VColor.TextPrimary)
                    }
                }
                else -> {
                    IconButton(
                        onClick = { Haptics.tick(); onOpenGlobalSearch() },
                        modifier = Modifier.size(Dimens.Touch).testTag("global_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Global Search", tint = VColor.TextPrimary)
                    }
                    IconButton(
                        onClick = { Haptics.tick(); onOpenToolsDrawer() },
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
                        onClick = { Haptics.tick(); onOpenQuickTheme() },
                        modifier = Modifier.size(Dimens.Touch).testTag("quick_theme_toggle_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Quick Appearance", tint = VColor.AccentSolid)
                    }
                    IconButton(
                        onClick = onLockVault,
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
}

@Composable
internal fun VaultMainTabContent(
    selectedTab: VaultTab,
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    filteredMedia: List<VaultMediaItem>,
    displayedTabMedia: List<VaultMediaItem>,
    hasMoreInTab: Boolean,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    selectedDurationBucket: DurationBucket,
    isGroupByLength: Boolean,
    isTimelineView: Boolean,
    isMasonryGrid: Boolean,
    gridColumns: Int,
    collapsedMonths: SnapshotStateList<String>,
    playbackMemory: Map<Long, PlaybackMemoryEntity>,
    trashRetentionDays: Int,
    allFolders: List<String>,
    selectedFolder: String?,
    currentAlbumPath: String?,
    selectedAlbumPreview: String?,
    albumMetadata: Map<String, VaultAlbumEntity>,
    unlockedAlbumFolders: Set<String>,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onRequestImportChoice: () -> Unit,
    onLaunchMediaPicker: (String) -> Unit,
    onScrubExifItem: (VaultMediaItem) -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenCreateNote: () -> Unit,
    onNavigateAlbumPath: (String?) -> Unit,
    onSelectAlbumPreview: (String?) -> Unit,
    onRequestUnlockAlbum: (VaultAlbumEntity, () -> Unit) -> Unit,
    onRequestCustomizeAlbum: (String) -> Unit,
    onRequestPinConfig: (String) -> Unit,
    onCreateSubfolderClick: () -> Unit,
    onRequestPurgeItem: (VaultMediaItem) -> Unit,
    onRequestEmptyTrash: () -> Unit
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "vault_tab_content",
        modifier = Modifier.fillMaxSize()
    ) { currentTab ->
        when (currentTab) {
            VaultTab.ALL -> HomeScreenContent(
                viewModel = viewModel,
                allMedia = allMedia,
                playbackMemory = playbackMemory,
                onNavigateTab = viewModel::selectTab,
                onOpenMedia = onOpenMedia,
                onImportClick = onRequestImportChoice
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
                onImportPhotos = { onLaunchMediaPicker("image/*") },
                onToggleSelection = viewModel::toggleItemSelection,
                onOpenPhoto = { viewModel.navigateTo(Screen.PhotoViewer(it.id)) },
                onToggleFavorite = viewModel::toggleFavorite,
                onScrubExif = onScrubExifItem,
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
                onImportVideos = { onLaunchMediaPicker("video/*") },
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
                onOpenVoiceRecorder = onOpenVoiceRecorder,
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
                onCreateNote = onOpenCreateNote,
                onToggleSelection = viewModel::toggleItemSelection,
                onOpenDocOrNote = onOpenMedia,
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
                onNavigateAlbumPath = onNavigateAlbumPath,
                onSelectAlbumPreview = onSelectAlbumPreview,
                onRequestUnlockAlbum = onRequestUnlockAlbum,
                onRequestCustomizeAlbum = onRequestCustomizeAlbum,
                onRequestPinConfig = onRequestPinConfig,
                onLockAlbumNow = viewModel::lockAlbumNow,
                onCreateSubfolderClick = onCreateSubfolderClick,
                onOpenFolderInPhotos = { folder ->
                    viewModel.selectFolder(folder)
                    viewModel.selectTab(VaultTab.PHOTOS)
                },
                onOpenMedia = onOpenMedia,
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
                onDeleteItem = onRequestPurgeItem,
                onEmptyTrashClick = onRequestEmptyTrash
            )

            VaultTab.SETTINGS -> SettingsScreen(viewModel = viewModel)
        }
    }
}
