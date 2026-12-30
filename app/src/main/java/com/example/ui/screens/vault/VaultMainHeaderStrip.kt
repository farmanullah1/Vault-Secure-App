package com.example.ui.screens.vault

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.SafeMode
import com.example.core.SafeModeBanner
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.VaultMediaItem
import com.example.data.storage.StorageState
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
internal fun VaultMainHeaderStrip(
    viewModel: VaultViewModel,
    selectedTab: VaultTab,
    filteredMedia: List<VaultMediaItem>,
    activeFilterCount: Int,
    showSearch: Boolean,
    showFavoritesOnly: Boolean,
    selectedDurationBucket: DurationBucket,
    selectedFolder: String?,
    savedFilterViews: List<SavedFilterViewEntity>,
    photoCount: Int,
    videoCount: Int,
    gallerySubView: com.example.viewmodel.GallerySubView,
    isIncognito: Boolean,
    storageState: StorageState,
    onToggleSearch: () -> Unit,
    onOpenFilterSheet: () -> Unit
) {
    val context = LocalContext.current
    val errorBanner by viewModel.errorBanner.collectAsState()
    val currentSort by viewModel.sortOption.collectAsState()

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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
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
            onOpenFilterSheet = onOpenFilterSheet,
            onResetFilters = viewModel::resetAllFilters,
            onToggleSearch = onToggleSearch,
            onToggleFavorites = viewModel::toggleFavoritesOnly,
            onClearDurationBucket = { viewModel.selectDurationBucket(DurationBucket.ALL) },
            onStartSlideshow = {
                val firstPhoto = filteredMedia.firstOrNull { it.mediaType == MediaType.PHOTO.name }
                if (firstPhoto != null) {
                    viewModel.navigateTo(Screen.PhotoSlideshow(firstPhoto.id))
                } else {
                    viewModel.messenger.show(context.getString(R.string.vault_no_photos_slideshow))
                }
            },
            onClearFolder = { viewModel.selectFolder(null) },
            onApplySavedView = viewModel::applySavedFilterView,
            onDeleteSavedView = viewModel::deleteSavedFilterView,
            currentSort = currentSort,
            onSelectSort = viewModel::setSortOption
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
}
