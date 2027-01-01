package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.GalleryEdgeScrubBar
import com.example.ui.components.ScrollStore
import com.example.ui.components.rememberStoredGridState
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.util.Haptics
import com.example.viewmodel.GallerySubView
import com.example.viewmodel.TimelineGroupingMode
import com.example.viewmodel.VaultTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun GalleryModeToggleBar(
    selectedTab: VaultTab,
    photoCount: Int,
    videoCount: Int,
    onSelectMode: (VaultTab) -> Unit
) {
    GlassPanel(
        radius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
            .testTag("gallery_mode_toggle_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(VaultTab.PHOTOS, "Photos ($photoCount)", Icons.Default.Image),
                Triple(VaultTab.VIDEOS, "Videos ($videoCount)", Icons.Default.Movie)
            ).forEach { (tab, label, icon) ->
                val isSelected = selectedTab == tab
                val tag = if (tab == VaultTab.PHOTOS) "gallery_mode_photos" else "gallery_mode_videos"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) VColor.AccentSolid else Color.Transparent)
                        .clickable {
                            Haptics.tick()
                            onSelectMode(tab)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag(tag)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else VColor.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else VColor.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
internal fun GallerySubViewStrip(
    activeSubView: GallerySubView,
    isIncognito: Boolean,
    onSelectSubView: (GallerySubView) -> Unit
) {
    val entries = remember {
        listOf(
            GallerySubView.ALL to "All",
            GallerySubView.RECENTLY_ADDED to "Recent",
            GallerySubView.RECENTLY_VIEWED to "Viewed",
            GallerySubView.RECENTLY_PLAYED to "Played",
            GallerySubView.CONTINUE_PLAYING to "Continue",
            GallerySubView.FAVORITES to "Favorites",
            GallerySubView.FAR_GALLERY to "Far-Gallery",
            GallerySubView.HIDDEN_ALBUMS to "Hidden"
        )
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp).testTag("gallery_subview_strip"),
        contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        lazyRowItems(entries, key = { it.first.name }) { (sv, label) ->
            val selected = activeSubView == sv
            val pausedSuffix = if (isIncognito && (sv == GallerySubView.RECENTLY_VIEWED || sv == GallerySubView.RECENTLY_PLAYED)) " (Paused)" else ""
            FilterChip(
                selected = selected,
                onClick = { onSelectSubView(sv) },
                label = { Text(label + pausedSuffix, style = MaterialTheme.typography.labelMedium) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    selectedContainerColor = VColor.AccentSolid,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("gallery_subview_${sv.name.lowercase()}")
            )
        }
    }
}

@Composable
fun PhotosTabPane(
    filteredMedia: List<VaultMediaItem>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef> = emptyList(),
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    isTimelineView: Boolean,
    timelineGroupingMode: TimelineGroupingMode = TimelineGroupingMode.DAY,
    isMasonryGrid: Boolean,
    gridColumns: Int,
    showGridFilenames: Boolean = false,
    collapsedMonths: SnapshotStateList<String>,
    scrollStore: ScrollStore,
    thumbnailGenerator: ThumbnailGenerator?,
    onImportPhotos: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onOpenPhoto: (VaultMediaItem) -> Unit,
    onToggleFavorite: (VaultMediaItem) -> Unit,
    onScrubExif: (VaultMediaItem) -> Unit,
    hasMore: Boolean = false,
    totalCount: Int = filteredMedia.size,
    onLoadMore: () -> Unit = {}
) {
    if (filteredMedia.isEmpty()) {
        EmptyArtworkVaultState(
            title = if (showFavoritesOnly) "No Favorite Photos" else "No Secured Photos",
            subtitle = if (showFavoritesOnly) "Star photos to keep them in quick favorites." else "Import sensitive photos or shoot straight into private storage.",
            artworkResId = R.drawable.img_empty_vault_minimal_1798279077223,
            actionText = if (showFavoritesOnly) null else "Import Photos",
            onAction = if (showFavoritesOnly) null else onImportPhotos
        )
        return
    }

    var inspectedItemId by remember { mutableStateOf<Long?>(null) }
    val customization = com.example.security.LocalVaultCustomization.current
    val effectiveCols = if (customization.galleryGridColumns in 2..4) customization.galleryGridColumns else gridColumns
    val effectiveShowFilenames = customization.showGridCaptions && showGridFilenames

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showInspectorPane = maxWidth >= 600.dp && (
            inspectedItemId != null || selectedItemIds.size == 1
        )
        val inspectorTarget = remember(filteredMedia, inspectedItemId, selectedItemIds) {
            val targetId = selectedItemIds.singleOrNull() ?: inspectedItemId
            if (targetId != null) filteredMedia.find { it.id == targetId } else null
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = if (showInspectorPane && inspectorTarget != null) Modifier.weight(1f) else Modifier.fillMaxSize()) {
                when {
                    isTimelineView -> {
                        val pattern = when (timelineGroupingMode) {
                            TimelineGroupingMode.DAY -> "EEE, MMM d, yyyy"
                            TimelineGroupingMode.MONTH -> "MMMM yyyy"
                            TimelineGroupingMode.YEAR -> "yyyy"
                        }
                        val groupFormat = remember(pattern) { SimpleDateFormat(pattern, Locale.getDefault()) }
                        val groupedByBucket = remember(filteredMedia, pattern) {
                            filteredMedia.groupBy { item -> groupFormat.format(Date(item.dateAdded)) }
                        }
                        val timelineGridState = rememberStoredGridState(key = "grid_photos_timeline", store = scrollStore)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveCols),
                            state = timelineGridState,
                            contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize().testTag("photos_timeline_grid")
                        ) {
                            groupedByBucket.forEach { (month, itemsInMonth) ->
                                val isCollapsed = collapsedMonths.contains(month)
                                item(key = "month_header_$month", span = { GridItemSpan(effectiveCols) }) {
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
                                                    imageVector = if (isCollapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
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
                                            thumbnailGenerator = thumbnailGenerator,
                                            aspectRatio = com.example.security.LocalVaultCustomization.current.extras.thumbnailAspectRatio.ratio,
                                            showFilenames = effectiveShowFilenames,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    onToggleSelection(item.id)
                                                } else {
                                                    inspectedItemId = item.id
                                                    onOpenPhoto(item)
                                                }
                                            },
                                            onLongClick = {
                                                inspectedItemId = item.id
                                                onToggleSelection(item.id)
                                            }
                                        )
                                    }
                                }
                            }
                            if (hasMore) {
                                item(key = "photos_timeline_load_more", span = { GridItemSpan(effectiveCols) }) {
                                    PagedLoadMoreFooter(
                                        shownCount = filteredMedia.size,
                                        totalCount = totalCount,
                                        onLoadMore = onLoadMore
                                    )
                                }
                            }
                        }
                        if (com.example.security.LocalVaultCustomization.current.wave2.screens.showEdgeScrubBar) {
                            GalleryEdgeScrubBar(
                                items = filteredMedia,
                                gridState = timelineGridState,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }

                    isMasonryGrid -> {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(effectiveCols),
                            contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalItemSpacing = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredMedia, key = { it.id }) { item ->
                                val isSelected = selectedItemIds.contains(item.id)
                                val ratio = when (abs(item.id.hashCode()) % 4) {
                                    0 -> 0.72f
                                    1 -> 1.0f
                                    2 -> 1.35f
                                    else -> 0.82f
                                }
                                PhotoGridItem(
                                    item = item,
                                    isSelected = isSelected,
                                    isSelectionMode = isSelectionMode,
                                    thumbnailGenerator = thumbnailGenerator,
                                    aspectRatio = ratio,
                                    showFilenames = effectiveShowFilenames,
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleSelection(item.id)
                                        } else {
                                            inspectedItemId = item.id
                                            onOpenPhoto(item)
                                        }
                                    },
                                    onLongClick = {
                                        inspectedItemId = item.id
                                        onToggleSelection(item.id)
                                    }
                                )
                            }
                            if (hasMore) {
                                item(key = "photos_masonry_load_more", span = StaggeredGridItemSpan.FullLine) {
                                    PagedLoadMoreFooter(
                                        shownCount = filteredMedia.size,
                                        totalCount = totalCount,
                                        onLoadMore = onLoadMore
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val photosGridState = rememberStoredGridState(key = "grid_photos", store = scrollStore)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveCols),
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
                                    thumbnailGenerator = thumbnailGenerator,
                                    aspectRatio = com.example.security.LocalVaultCustomization.current.extras.thumbnailAspectRatio.ratio,
                                    showFilenames = effectiveShowFilenames,
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleSelection(item.id)
                                        } else {
                                            inspectedItemId = item.id
                                            onOpenPhoto(item)
                                        }
                                    },
                                    onLongClick = {
                                        inspectedItemId = item.id
                                        onToggleSelection(item.id)
                                    }
                                )
                            }
                            if (hasMore) {
                                item(key = "photos_grid_load_more", span = { GridItemSpan(effectiveCols) }) {
                                    PagedLoadMoreFooter(
                                        shownCount = filteredMedia.size,
                                        totalCount = totalCount,
                                        onLoadMore = onLoadMore
                                    )
                                }
                            }
                        }
                        if (com.example.security.LocalVaultCustomization.current.wave2.screens.showEdgeScrubBar) {
                            GalleryEdgeScrubBar(
                                items = filteredMedia,
                                gridState = photosGridState,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }
                }
            }

            if (showInspectorPane && inspectorTarget != null) {
                val targetLinkedAlbums = remember(mediaAlbumRefs, inspectorTarget.id) {
                    mediaAlbumRefs.filter { it.mediaId == inspectorTarget.id }.map { it.albumFolderName }
                }
                MediaInspectorSidePane(
                    item = inspectorTarget,
                    linkedAlbums = targetLinkedAlbums,
                    thumbnailGenerator = thumbnailGenerator,
                    onOpenFullscreen = { onOpenPhoto(inspectorTarget) },
                    onToggleFavorite = { onToggleFavorite(inspectorTarget) },
                    onScrubExif = { onScrubExif(inspectorTarget) },
                    onClose = { inspectedItemId = null }
                )
            }
        }
    }
}

@Composable
internal fun PagedLoadMoreFooter(
    shownCount: Int,
    totalCount: Int,
    onLoadMore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface1,
        border = BorderStroke(Dimens.Border, VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("paged_load_more_footer")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Showing $shownCount of $totalCount items",
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            OutlinedButton(
                onClick = onLoadMore,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("load_more_media_button")
            ) {
                Text("Load More", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
