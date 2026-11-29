package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.GalleryEdgeScrubBar
import com.example.ui.components.ScrollStore
import com.example.ui.components.rememberStoredGridState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun PhotosTabPane(
    filteredMedia: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    isTimelineView: Boolean,
    isMasonryGrid: Boolean,
    gridColumns: Int,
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
            artworkResId = R.drawable.img_empty_vault,
            actionText = if (showFavoritesOnly) null else "Import Photos",
            onAction = if (showFavoritesOnly) null else onImportPhotos
        )
        return
    }

    var inspectedItemId by remember { mutableStateOf<Long?>(null) }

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
                        val monthFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
                        val groupedByMonth = remember(filteredMedia) {
                            filteredMedia.groupBy { item -> monthFormat.format(Date(item.dateAdded)) }
                        }
                        val timelineGridState = rememberStoredGridState(key = "grid_photos_timeline", store = scrollStore)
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
                                            thumbnailGenerator = thumbnailGenerator,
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
                                item(key = "photos_timeline_load_more", span = { GridItemSpan(gridColumns) }) {
                                    PagedLoadMoreFooter(
                                        shownCount = filteredMedia.size,
                                        totalCount = totalCount,
                                        onLoadMore = onLoadMore
                                    )
                                }
                            }
                        }
                        GalleryEdgeScrubBar(
                            items = filteredMedia,
                            gridState = timelineGridState,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    isMasonryGrid -> {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(gridColumns),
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
                                    thumbnailGenerator = thumbnailGenerator,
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
                                item(key = "photos_grid_load_more", span = { GridItemSpan(gridColumns) }) {
                                    PagedLoadMoreFooter(
                                        shownCount = filteredMedia.size,
                                        totalCount = totalCount,
                                        onLoadMore = onLoadMore
                                    )
                                }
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

            if (showInspectorPane && inspectorTarget != null) {
                MediaInspectorSidePane(
                    item = inspectorTarget,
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
