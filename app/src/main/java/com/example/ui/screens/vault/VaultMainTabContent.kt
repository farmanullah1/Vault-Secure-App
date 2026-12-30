package com.example.ui.screens.vault

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import com.example.data.model.DurationBucket
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.ui.screens.HomeScreenContent
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.filemanager.FileManagerScreen
import com.example.viewmodel.Screen
import com.example.viewmodel.TimelineGroupingMode
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
internal fun VaultMainTabContent(
    selectedTab: VaultTab,
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef>,
    filteredMedia: List<VaultMediaItem>,
    displayedTabMedia: List<VaultMediaItem>,
    hasMoreInTab: Boolean,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    selectedDurationBucket: DurationBucket,
    isGroupByLength: Boolean,
    isTimelineView: Boolean,
    timelineGroupingMode: TimelineGroupingMode,
    isMasonryGrid: Boolean,
    gridColumns: Int,
    showGridFilenames: Boolean,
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
    onRequestEmptyTrash: () -> Unit,
    onRestoreAllTrash: () -> Unit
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
                mediaAlbumRefs = mediaAlbumRefs,
                selectedItemIds = selectedItemIds,
                isSelectionMode = isSelectionMode,
                showFavoritesOnly = showFavoritesOnly,
                isTimelineView = isTimelineView,
                timelineGroupingMode = timelineGroupingMode,
                isMasonryGrid = isMasonryGrid,
                gridColumns = gridColumns,
                showGridFilenames = showGridFilenames,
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
                onLoadMore = { viewModel.loadNextMediaPage() },
                onRenameItem = { item, name -> viewModel.fileManager.renameFile(item, name) },
                onUpdateTags = viewModel::updateItemTags
            )

            VaultTab.FILES -> FileManagerScreen(
                viewModel = viewModel,
                onBack = { viewModel.selectTab(VaultTab.ALL) },
                embeddedInTab = true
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
                onLoadMore = { viewModel.loadNextMediaPage() },
                onRenameItem = { item, name -> viewModel.fileManager.renameFile(item, name) },
                onUpdateTags = viewModel::updateItemTags,
                onToggleFavorite = viewModel::toggleFavorite,
                onMoveToTrash = viewModel::deleteItem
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
                onLoadMore = { viewModel.loadNextMediaPage() },
                onRenameItem = { item, name -> viewModel.fileManager.renameFile(item, name) },
                onUpdateTags = viewModel::updateItemTags
            )

            VaultTab.ALBUMS -> VaultAlbumsPane(
                allMedia = allMedia,
                mediaAlbumRefs = mediaAlbumRefs,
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
                onEmptyTrashClick = onRequestEmptyTrash,
                onRestoreAllClick = onRestoreAllTrash
            )

            VaultTab.SETTINGS -> SettingsScreen(viewModel = viewModel)
        }
    }
}
