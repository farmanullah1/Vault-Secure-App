package com.example.ui.screens.vault

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.model.DurationBucket
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.AlbumCustomizeDialog
import com.example.ui.components.BatchRenameDialog
import com.example.ui.components.BatchTagsDialog
import com.example.ui.components.FirstTimeSetupDialog
import com.example.ui.components.ImportProgressDialog
import com.example.ui.components.PrivacyToolsDrawerSheet
import com.example.ui.components.QuickAppearanceSheet
import com.example.ui.components.UnifiedFilterSheet
import com.example.ui.components.VoiceRecorderDialog
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

internal class VaultMainModalState(
    val showToolsDrawer: Boolean,
    val onDismissToolsDrawer: () -> Unit,
    val showUnifiedFilterSheet: Boolean,
    val onDismissUnifiedFilterSheet: () -> Unit,
    val showQuickThemeSheet: Boolean,
    val onDismissQuickThemeSheet: () -> Unit,
    val showImportChoiceDialog: Boolean,
    val onSelectImportMode: (Boolean) -> Unit,
    val onDismissImportChoice: () -> Unit,
    val showBatchDeleteConfirm: Boolean,
    val onDismissBatchDelete: () -> Unit,
    val showEmptyTrashConfirm: Boolean,
    val onDismissEmptyTrash: () -> Unit,
    val showPurgeConfirm: Boolean,
    val itemToPurge: VaultMediaItem?,
    val onClearPurgeItem: () -> Unit,
    val showPurgeBatchConfirm: Boolean,
    val onDismissPurgeBatch: () -> Unit,
    val showSecureShredOption: Boolean,
    val onSecureShredChange: (Boolean) -> Unit,
    val showFirstTimeSetup: Boolean,
    val onCompleteFirstTimeSetup: () -> Unit,
    val showFabActionMenu: Boolean,
    val onDismissFabActionMenu: () -> Unit,
    val onOpenDocsPicker: () -> Unit,
    val onOpenImportChoice: () -> Unit,
    val showCreateNoteDialog: Boolean,
    val onOpenCreateNote: () -> Unit,
    val onDismissCreateNote: () -> Unit,
    val showCreateFolderDialog: Boolean,
    val onOpenCreateFolder: () -> Unit,
    val onDismissCreateFolder: () -> Unit,
    val showMoveToFolderDialog: Boolean,
    val onDismissMoveToFolder: () -> Unit,
    val showLinkToFolderDialog: Boolean,
    val onDismissLinkToFolder: () -> Unit,
    val showBatchRenameDialog: Boolean,
    val onDismissBatchRename: () -> Unit,
    val showVoiceRecorderDialog: Boolean,
    val onOpenVoiceRecorder: () -> Unit,
    val onDismissVoiceRecorder: () -> Unit,
    val showBatchTagsDialog: Boolean,
    val onDismissBatchTags: () -> Unit,
    val albumToCustomize: String?,
    val onDismissAlbumCustomize: () -> Unit,
    val onManageAlbumPin: (String) -> Unit,
    val albumToPinConfig: String?,
    val onDismissAlbumPinConfig: () -> Unit,
    val pendingUnlockRequest: Pair<VaultAlbumEntity, () -> Unit>?,
    val onSetPendingUnlock: (Pair<VaultAlbumEntity, () -> Unit>?) -> Unit,
    val exifScrubTargets: List<VaultMediaItem>?,
    val onDismissExifScrub: () -> Unit,
    val isTimelineView: Boolean,
    val onToggleTimelineView: () -> Unit,
    val currentAlbumPath: String?
)

@Composable
internal fun VaultMainModalHost(
    viewModel: VaultViewModel,
    state: VaultMainModalState,
    onOpenMediaItem: (VaultMediaItem) -> Unit
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val selectedItemIds by viewModel.selectedItemIds.collectAsState()
    val showFavoritesOnly by viewModel.showFavoritesOnly.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val allSources by viewModel.allSources.collectAsState()
    val selectedSourceId by viewModel.selectedSourceId.collectAsState()
    val selectedDurationBucket by viewModel.selectedDurationBucket.collectAsState()
    val isGroupByLength by viewModel.isGroupByLength.collectAsState()
    val isIncognito by viewModel.isIncognito.collectAsState()
    val oledExtraDimPercent by viewModel.oledExtraDimPercent.collectAsState()
    val trashRetentionDays by viewModel.trashRetentionDays.collectAsState()
    val albumMetadata by viewModel.albumMetadata.collectAsState()
    val unlockedAlbumFolders by viewModel.unlockedAlbumFolders.collectAsState()
    val allUserTags by viewModel.allUserTags.collectAsState()
    val showGlobalSearch by viewModel.showGlobalSearch.collectAsState()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsState()
    val notePlaintextCache by viewModel.notePlaintextCache.collectAsState()
    val browserBookmarks by viewModel.browserBookmarks.collectAsState()
    val walletEntries by viewModel.walletEntries.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()
    val activeFilterChip by viewModel.activeFilterChip.collectAsState()
    val autoLockSeconds by viewModel.autoLockSecondsFlow.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val selectedFolder by viewModel.selectedFolder.collectAsState()
    val isMasonryGrid by viewModel.isMasonryGrid.collectAsState()
    val importProgress by viewModel.importProgress.collectAsState()

    if (state.showToolsDrawer) {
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
            onOpenFileManager = { viewModel.selectTab(VaultTab.FILES) },
            onOpenFarGallery = { viewModel.navigateTo(Screen.FarGallery) },
            onOpenCamera = { viewModel.navigateTo(Screen.PrivateCamera()) },
            onOpenBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
            onOpenStorageAnalyzer = { viewModel.navigateTo(Screen.StorageAnalyzer) },
            onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
            onOpenIntruderLogs = { viewModel.navigateTo(Screen.IntruderLogs) },
            onOpenDuplicates = { viewModel.navigateTo(Screen.Duplicates) },
            onOpenErrorLog = { viewModel.navigateTo(Screen.ErrorLog) },
            onOpenTrash = { viewModel.selectTab(VaultTab.TRASH) },
            onDismiss = state.onDismissToolsDrawer
        )
    }

    if (state.showUnifiedFilterSheet) {
        val timelineGroupingMode by viewModel.timelineGroupingMode.collectAsState()
        val showGridFilenames by viewModel.showGridFilenames.collectAsState()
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
            showTimelineHeaders = state.isTimelineView,
            onToggleTimelineHeaders = state.onToggleTimelineView,
            timelineGroupingMode = timelineGroupingMode,
            onSelectTimelineGroupingMode = viewModel::setTimelineGroupingMode,
            showGridFilenames = showGridFilenames,
            onToggleGridFilenames = viewModel::toggleGridFilenames,
            onResetAll = viewModel::resetAllFilters,
            onSaveFilterView = viewModel::saveCurrentFilterView,
            onDismiss = state.onDismissUnifiedFilterSheet
        )
    }

    if (state.showQuickThemeSheet) {
        val activePalette by viewModel.activePalette.collectAsState()
        val themeMode by viewModel.themeMode.collectAsState()
        val darkSurfaceStyle by viewModel.darkSurfaceStyle.collectAsState()
        val lightSurfaceStyle by viewModel.lightSurfaceStyle.collectAsState()
        val textScalePreset by viewModel.textScalePreset.collectAsState()
        val scheduleStartMinutes by viewModel.scheduleStartMinutes.collectAsState()
        val scheduleEndMinutes by viewModel.scheduleEndMinutes.collectAsState()
        val ambientTintEnabled by viewModel.ambientTintEnabled.collectAsState()
        val reduceMotionEnabled by viewModel.reduceMotionEnabled.collectAsState()
        val reduceBlurEnabled by viewModel.reduceBlurEnabled.collectAsState()

        QuickAppearanceSheet(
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
            reduceMotionEnabled = reduceMotionEnabled,
            onToggleReduceMotion = viewModel::setReduceMotionEnabled,
            reduceBlurEnabled = reduceBlurEnabled,
            onToggleReduceBlur = viewModel::setReduceBlurEnabled,
            oledExtraDimPercent = oledExtraDimPercent,
            onOledExtraDimChange = viewModel::setOledExtraDimPercent,
            onOpenFullSettings = { viewModel.selectTab(VaultTab.SETTINGS) },
            onDismiss = state.onDismissQuickThemeSheet
        )
    }

    if (state.showImportChoiceDialog) {
        VaultImportChoiceDialog(
            onSelectMode = state.onSelectImportMode,
            onDismiss = state.onDismissImportChoice
        )
    }

    if (state.showBatchDeleteConfirm) {
        BatchDeleteConfirmDialog(
            count = selectedItemIds.size,
            retentionDays = trashRetentionDays,
            onConfirm = { state.onDismissBatchDelete(); viewModel.deleteSelectedItems() },
            onDismiss = state.onDismissBatchDelete
        )
    }

    if (state.showEmptyTrashConfirm) {
        EmptyTrashConfirmDialog(
            secureShred = state.showSecureShredOption,
            onSecureShredChange = state.onSecureShredChange,
            onConfirm = { state.onDismissEmptyTrash(); viewModel.emptyTrash(state.showSecureShredOption) },
            onDismiss = state.onDismissEmptyTrash
        )
    }

    state.itemToPurge?.takeIf { state.showPurgeConfirm }?.let { target ->
        SinglePurgeConfirmDialog(
            fileName = target.fileName,
            secureShred = state.showSecureShredOption,
            onSecureShredChange = state.onSecureShredChange,
            onConfirm = { viewModel.permanentDeleteItem(target, state.showSecureShredOption); state.onClearPurgeItem() },
            onDismiss = state.onClearPurgeItem
        )
    }

    if (state.showPurgeBatchConfirm) {
        BatchPurgeConfirmDialog(
            count = selectedItemIds.size,
            secureShred = state.showSecureShredOption,
            onSecureShredChange = state.onSecureShredChange,
            onConfirm = { state.onDismissPurgeBatch(); viewModel.permanentlyDeleteSelected(state.showSecureShredOption) },
            onDismiss = state.onDismissPurgeBatch
        )
    }

    importProgress?.let { progress ->
        ImportProgressDialog(progress = progress, onDismiss = viewModel::dismissImportDialog)
    }

    if (state.showFirstTimeSetup) {
        FirstTimeSetupDialog(viewModel = viewModel, onComplete = state.onCompleteFirstTimeSetup)
    }

    if (state.showFabActionMenu) {
        VaultFabActionDialog(
            isDecoyActive = isDecoyActive,
            onImportPhotosVideos = { state.onDismissFabActionMenu(); state.onOpenImportChoice() },
            onImportDocuments = { state.onDismissFabActionMenu(); state.onOpenDocsPicker() },
            onWriteSecretNote = { state.onDismissFabActionMenu(); state.onOpenCreateNote() },
            onCreateAlbum = { state.onDismissFabActionMenu(); state.onOpenCreateFolder() },
            onRecordVoiceNote = { state.onDismissFabActionMenu(); state.onOpenVoiceRecorder() },
            onOpenCamera = { state.onDismissFabActionMenu(); viewModel.navigateTo(Screen.PrivateCamera()) },
            onOpenBrowser = { state.onDismissFabActionMenu(); viewModel.navigateTo(Screen.PrivateBrowser) },
            onOpenWallet = { state.onDismissFabActionMenu(); viewModel.navigateTo(Screen.SecretWallet) },
            onDismiss = state.onDismissFabActionMenu
        )
    }

    if (state.showCreateNoteDialog) {
        CreateSecretNoteDialog(
            onSave = { title, body ->
                viewModel.createNote(title, body, selectedFolder ?: state.currentAlbumPath ?: "Default")
                state.onDismissCreateNote()
            },
            onDismiss = state.onDismissCreateNote
        )
    }

    if (state.showCreateFolderDialog) {
        CreateAlbumOrSubfolderDialog(
            initialParentFolder = state.currentAlbumPath,
            availableParents = (allFolders + albumMetadata.keys).distinct(),
            onCreate = { parent, leaf ->
                viewModel.createNestedAlbum(
                    parentFolder = parent,
                    leafName = leaf,
                    iconKey = "folder",
                    accentHex = 0xFF10B981L,
                    isPinned = false
                )
                state.onDismissCreateFolder()
            },
            onDismiss = state.onDismissCreateFolder
        )
    }

    if (state.showMoveToFolderDialog) {
        MoveToAlbumDialog(
            selectedCount = selectedItemIds.size,
            allFolders = (allFolders + albumMetadata.keys).distinct(),
            isLinkMode = false,
            onMoveToFolder = { targetFolder ->
                viewModel.batchMoveSelected(targetFolder)
                state.onDismissMoveToFolder()
            },
            onDismiss = state.onDismissMoveToFolder
        )
    }

    if (state.showLinkToFolderDialog) {
        MoveToAlbumDialog(
            selectedCount = selectedItemIds.size,
            allFolders = (allFolders + albumMetadata.keys).distinct(),
            isLinkMode = true,
            onMoveToFolder = { targetFolder ->
                viewModel.linkSelectedToAlbum(targetFolder)
                state.onDismissLinkToFolder()
            },
            onDismiss = state.onDismissLinkToFolder
        )
    }

    if (state.showBatchRenameDialog) {
        val selectedItems = allMedia.filter { selectedItemIds.contains(it.id) }
        BatchRenameDialog(
            selectedItems = selectedItems,
            onDismiss = state.onDismissBatchRename,
            onApplyRename = { renamedPairs ->
                viewModel.batchRenameSelected(renamedPairs)
                state.onDismissBatchRename()
            }
        )
    }

    if (state.showVoiceRecorderDialog) {
        VoiceRecorderDialog(
            onDismiss = state.onDismissVoiceRecorder,
            onSaveRecording = { file, title ->
                viewModel.saveVoiceNote(file, title)
                state.onDismissVoiceRecorder()
            }
        )
    }

    if (state.showBatchTagsDialog) {
        val selectedItems = allMedia.filter { selectedItemIds.contains(it.id) }
        val existingTags = selectedItems.flatMap { it.parsedUserTags() }.distinct()
        BatchTagsDialog(
            itemCount = selectedItems.size,
            initialTags = existingTags,
            suggestedTags = allUserTags,
            onApply = { tags -> viewModel.updateTagsForSelected(tags); state.onDismissBatchTags() },
            onDismiss = state.onDismissBatchTags
        )
    }

    state.albumToCustomize?.let { editingAlbum ->
        val mediaAlbumRefs by viewModel.mediaAlbumRefs.collectAsState()
        val albumPhotoCandidates = allMedia.filter { item ->
            (item.folderName.equals(editingAlbum, ignoreCase = true) ||
                item.folderName.startsWith("$editingAlbum/", ignoreCase = true) ||
                mediaAlbumRefs.any { it.mediaId == item.id && it.albumFolderName.equals(editingAlbum, ignoreCase = true) }) &&
                (item.mediaType == com.example.data.model.MediaType.PHOTO.name || item.mediaType == com.example.data.model.MediaType.VIDEO.name)
        }
        AlbumCustomizeDialog(
            folderName = editingAlbum,
            existing = albumMetadata[editingAlbum],
            albumPhotos = albumPhotoCandidates,
            thumbnailGenerator = viewModel.thumbnailGenerator,
            onSave = { iconKey, accentHex, isPinned, description, isHiddenInMainGallery, coverMediaUri ->
                viewModel.upsertAlbumMetadata(
                    folderName = editingAlbum,
                    iconKey = iconKey,
                    accentHex = accentHex,
                    isPinned = isPinned,
                    description = description,
                    isHiddenInMainGallery = isHiddenInMainGallery,
                    coverMediaUri = coverMediaUri
                )
                state.onDismissAlbumCustomize()
            },
            onManagePinLock = {
                state.onManageAlbumPin(editingAlbum)
            },
            onRename = { newLeaf ->
                viewModel.renameAlbum(editingAlbum, newLeaf)
                state.onDismissAlbumCustomize()
            },
            onDeleteAlbum = {
                viewModel.deleteAlbum(editingAlbum)
                state.onDismissAlbumCustomize()
            },
            onDismiss = state.onDismissAlbumCustomize
        )
    }

    state.albumToPinConfig?.let { targetFolder ->
        AlbumPinLockConfigDialog(
            folderName = targetFolder,
            isCurrentlyLocked = albumMetadata[targetFolder]?.isLocked == true,
            onSetPin = { pin ->
                viewModel.setAlbumPinLock(targetFolder, pin)
                state.onDismissAlbumPinConfig()
            },
            onRemovePin = {
                viewModel.clearAlbumPinLock(targetFolder)
                state.onDismissAlbumPinConfig()
            },
            onDismiss = state.onDismissAlbumPinConfig
        )
    }

    state.pendingUnlockRequest?.let { (lockedAlbum, afterUnlock) ->
        AlbumUnlockPinDialog(
            album = lockedAlbum,
            onVerifyPin = { pin -> viewModel.verifyAndUnlockAlbum(lockedAlbum, pin) },
            onUnlocked = {
                state.onSetPendingUnlock(null)
                afterUnlock()
            },
            onDismiss = { state.onSetPendingUnlock(null) }
        )
    }

    state.exifScrubTargets?.let { targets ->
        BatchExifScrubDialog(
            selectedPhotos = targets,
            onInspect = viewModel::inspectSelectedPhotosExif,
            onScrub = { items ->
                viewModel.scrubSelectedPhotosExif(items)
                state.onDismissExifScrub()
            },
            onDismiss = state.onDismissExifScrub
        )
    }

    if (showGlobalSearch) {
        GlobalSearchModalSheet(
            query = globalSearchQuery,
            onQueryChange = viewModel::setGlobalSearchQuery,
            allMedia = allMedia,
            notePlaintextCache = notePlaintextCache,
            allFolders = allFolders,
            albumMetadata = albumMetadata,
            allUserTags = allUserTags,
            walletEntries = walletEntries,
            browserBookmarks = browserBookmarks,
            isDecoyActive = isDecoyActive,
            onOpenMedia = { item ->
                viewModel.setShowGlobalSearch(false)
                onOpenMediaItem(item)
            },
            onOpenAlbum = { folderName ->
                viewModel.setShowGlobalSearch(false)
                val meta = albumMetadata[folderName]
                if (meta != null && meta.isLocked && !unlockedAlbumFolders.contains(folderName)) {
                    state.onSetPendingUnlock(
                        meta to {
                            viewModel.selectFolder(folderName)
                            viewModel.selectTab(VaultTab.PHOTOS)
                        }
                    )
                } else {
                    viewModel.selectFolder(folderName)
                    viewModel.selectTab(VaultTab.PHOTOS)
                }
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
            onCopyWalletSecret = { entry, payload ->
                viewModel.copySensitive("${entry.title} Secret", payload.primarySecret)
            },
            onOpenBookmark = { bookmark ->
                viewModel.setShowGlobalSearch(false)
                viewModel.openUrlInPrivateBrowser(bookmark.url)
            },
            onDismiss = { viewModel.setShowGlobalSearch(false) }
        )
    }
}
