package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.security.VaultBlobUri
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.GalleryEdgeScrubBar
import com.example.ui.components.ScrollStore
import com.example.ui.components.VideoListRow
import com.example.ui.components.rememberStoredGridState
import com.example.ui.components.rememberStoredLazyListState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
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
fun VideosTabPane(
    filteredMedia: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    selectedDurationBucket: DurationBucket,
    isGroupByLength: Boolean,
    gridColumns: Int,
    playbackMemory: Map<Long, PlaybackMemoryEntity>,
    scrollStore: ScrollStore,
    thumbnailGenerator: ThumbnailGenerator,
    onClearDurationBucket: () -> Unit,
    onImportVideos: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onOpenVideo: (VaultMediaItem) -> Unit,
    onToggleFavorite: (VaultMediaItem) -> Unit,
    hasMore: Boolean = false,
    totalCount: Int = filteredMedia.size,
    onLoadMore: () -> Unit = {}
) {
    val lastOpenedVideoId = remember { scrollStore.get("videos").lastOpenedId }

    if (filteredMedia.isEmpty()) {
        if (selectedDurationBucket != DurationBucket.ALL) {
            EmptyVaultState(
                title = "No Videos in This Range",
                subtitle = "There are no videos matching the \"${selectedDurationBucket.label}\" length filter.",
                icon = Icons.Default.VideoLibrary,
                actionText = "Clear Length Filter",
                onAction = onClearDurationBucket
            )
        } else {
            EmptyVaultState(
                title = if (showFavoritesOnly) "No Favorite Videos" else "No Secured Videos",
                subtitle = if (showFavoritesOnly) "Star videos to access them instantly." else "Import and hide private video files behind .nomedia protection.",
                icon = Icons.Default.VideoLibrary,
                actionText = if (showFavoritesOnly) null else "Import Videos",
                onAction = if (showFavoritesOnly) null else onImportVideos
            )
        }
        return
    }

    var inspectedItemId by remember { mutableStateOf<Long?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showInspectorPane = maxWidth >= 600.dp && (inspectedItemId != null || selectedItemIds.size == 1)
        val inspectorTarget = remember(filteredMedia, inspectedItemId, selectedItemIds) {
            val targetId = selectedItemIds.singleOrNull() ?: inspectedItemId
            if (targetId != null) filteredMedia.find { it.id == targetId } else null
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = if (showInspectorPane && inspectorTarget != null) Modifier.weight(1f) else Modifier.fillMaxSize()) {
                if (isGroupByLength) {
                    val shortVideos = remember(filteredMedia) { filteredMedia.filter { it.durationMs in 1 until 300_000 } }
                    val mediumVideos = remember(filteredMedia) { filteredMedia.filter { it.durationMs in 300_000 until 1_200_000 } }
                    val longVideos = remember(filteredMedia) { filteredMedia.filter { it.durationMs >= 1_200_000 } }
                    val unknownVideos = remember(filteredMedia) { filteredMedia.filter { it.durationMs <= 0 } }

                    LazyColumn(
                        state = rememberStoredLazyListState(key = "list_videos_grouped", store = scrollStore),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val groups = listOf(
                            "Short (< 5 min)" to shortVideos,
                            "Medium (5–20 min)" to mediumVideos,
                            "Long (> 20 min)" to longVideos,
                            "Unknown Duration" to unknownVideos
                        )
                        groups.forEach { (header, groupItems) ->
                            if (groupItems.isNotEmpty()) {
                                item { LengthGroupHeader(title = header, count = groupItems.size) }
                                items(groupItems, key = { it.id }) { item ->
                                    VideoListRow(
                                        item = item,
                                        playbackMemory = playbackMemory[item.id],
                                        highlighted = (lastOpenedVideoId == item.id),
                                        thumbnailGenerator = thumbnailGenerator,
                                        isSelected = selectedItemIds.contains(item.id),
                                        isSelectionMode = isSelectionMode,
                                        onClick = {
                                            if (isSelectionMode) {
                                                onToggleSelection(item.id)
                                            } else {
                                                scrollStore.markOpened("videos", item.id)
                                                onOpenVideo(item)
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
                            item(key = "videos_grouped_load_more") {
                                PagedLoadMoreFooter(
                                    shownCount = filteredMedia.size,
                                    totalCount = totalCount,
                                    onLoadMore = onLoadMore
                                )
                            }
                        }
                    }
                } else {
                    val videosGridState = rememberStoredGridState(key = "grid_videos", store = scrollStore)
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
                                thumbnailGenerator = thumbnailGenerator,
                                onClick = {
                                    if (isSelectionMode) {
                                        onToggleSelection(item.id)
                                    } else {
                                        scrollStore.markOpened("videos", item.id)
                                        onOpenVideo(item)
                                    }
                                },
                                onLongClick = {
                                    inspectedItemId = item.id
                                    onToggleSelection(item.id)
                                }
                            )
                        }
                        val videoSpanCols = if (gridColumns == 2) 1 else if (gridColumns == 3) 2 else 3
                        if (hasMore) {
                            item(key = "videos_grid_load_more", span = { GridItemSpan(videoSpanCols) }) {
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
                        gridState = videosGridState,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            if (showInspectorPane && inspectorTarget != null) {
                MediaInspectorSidePane(
                    item = inspectorTarget,
                    thumbnailGenerator = thumbnailGenerator,
                    onOpenFullscreen = { onOpenVideo(inspectorTarget) },
                    onToggleFavorite = { onToggleFavorite(inspectorTarget) },
                    onScrubExif = null,
                    onClose = { inspectedItemId = null }
                )
            }
        }
    }
}

@Composable
fun AudioTabPane(
    filteredMedia: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    scrollStore: ScrollStore,
    onOpenVoiceRecorder: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onOpenAudio: (VaultMediaItem) -> Unit,
    hasMore: Boolean = false,
    totalCount: Int = filteredMedia.size,
    onLoadMore: () -> Unit = {}
) {
    if (filteredMedia.isEmpty()) {
        EmptyVaultState(
            title = if (showFavoritesOnly) "No Favorite Audio" else "No Secured Audio",
            subtitle = "Record confidential voice notes or import audio files into your private safe.",
            icon = Icons.Default.Audiotrack,
            actionText = if (showFavoritesOnly) null else "Record Voice Note",
            onAction = if (showFavoritesOnly) null else onOpenVoiceRecorder
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable { onOpenVoiceRecorder() },
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VColor.Outline)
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
            state = rememberStoredLazyListState(key = "list_audio", store = scrollStore),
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
                            onToggleSelection(item.id)
                        } else {
                            onOpenAudio(item)
                        }
                    },
                    onLongClick = { onToggleSelection(item.id) }
                )
            }
            if (hasMore) {
                item(key = "audio_load_more") {
                    PagedLoadMoreFooter(
                        shownCount = filteredMedia.size,
                        totalCount = totalCount,
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Composable
fun DocsNotesTabPane(
    filteredMedia: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    showFavoritesOnly: Boolean,
    scrollStore: ScrollStore,
    onCreateNote: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onOpenDocOrNote: (VaultMediaItem) -> Unit,
    hasMore: Boolean = false,
    totalCount: Int = filteredMedia.size,
    onLoadMore: () -> Unit = {}
) {
    if (filteredMedia.isEmpty()) {
        EmptyArtworkVaultState(
            title = if (showFavoritesOnly) "No Favorite Notes" else "No Documents or Notes",
            subtitle = "Write a Markdown note or scan confidential documents into PDF.",
            artworkResId = R.drawable.img_empty_scanner,
            actionText = "New Private Note",
            onAction = onCreateNote
        )
        return
    }

    LazyColumn(
        state = rememberStoredLazyListState(key = "list_docs", store = scrollStore),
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
                        onToggleSelection(item.id)
                    } else {
                        onOpenDocOrNote(item)
                    }
                },
                onLongClick = { onToggleSelection(item.id) }
            )
        }
        if (hasMore) {
            item(key = "docs_load_more") {
                PagedLoadMoreFooter(
                    shownCount = filteredMedia.size,
                    totalCount = totalCount,
                    onLoadMore = onLoadMore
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaInspectorSidePane(
    item: VaultMediaItem,
    thumbnailGenerator: ThumbnailGenerator?,
    onOpenFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onScrubExif: (() -> Unit)?,
    onClose: () -> Unit
) {
    val isEncrypted = item.isEncryptedInternal || VaultBlobUri.isVaultBlob(item.uriString)
    val isPhoto = item.mediaType == MediaType.PHOTO.name

    Column(
        modifier = Modifier
            .width(320.dp)
            .fillMaxSize()
            .background(VColor.Surface1.copy(alpha = 0.85f))
            .border(1.dp, VColor.Outline)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .testTag("media_inspector_side_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                Text("Inspector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
            }
            IconButton(onClick = onClose, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.Close, contentDescription = "Close Inspector", tint = VColor.TextSecondary)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
                .clip(RoundedCornerShape(14.dp))
                .background(VColor.Surface2)
                .border(1.dp, VColor.Outline, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenFullscreen),
            contentAlignment = Alignment.Center
        ) {
            if (item.mediaType == MediaType.PHOTO.name || item.mediaType == MediaType.VIDEO.name) {
                ThumbnailImage(
                    item = item,
                    thumbnailGenerator = thumbnailGenerator,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = if (item.mediaType == MediaType.AUDIO.name) Icons.Default.Audiotrack else Icons.Default.Description,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Text(
            text = item.fileName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Surface(
            color = if (isEncrypted) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isEncrypted) VColor.AccentSolid.copy(alpha = 0.5f) else VColor.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isEncrypted) Icons.Default.EnhancedEncryption else Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = if (isEncrypted) VColor.AccentSolid else VColor.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = if (isEncrypted) "AES-256-GCM Internal Blob" else "SAF / Legacy Storage",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
            Text("Album: ${item.folderName}", color = VColor.TextSecondary, fontSize = 12.sp)
        }

        val tags = remember(item) { item.parsedUserTags() }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    AssistChip(
                        onClick = {},
                        label = { Text("#$tag", fontSize = 11.sp) }
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenFullscreen,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open")
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                border = BorderStroke(1.dp, VColor.Outline)
            ) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Toggle Favorite",
                    tint = if (item.isFavorite) VColor.Danger else VColor.TextPrimary
                )
            }
        }

        if (isPhoto && onScrubExif != null) {
            OutlinedButton(
                onClick = onScrubExif,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Strip EXIF Metadata")
            }
        }
    }
}
