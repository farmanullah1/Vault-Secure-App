package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.GalleryEdgeScrubBar
import com.example.ui.components.ScrollStore
import com.example.ui.components.VideoListRow
import com.example.ui.components.rememberStoredGridState
import com.example.ui.components.rememberStoredLazyListState
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator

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
    onLoadMore: () -> Unit = {},
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null
) {
    val lastOpenedVideoId = remember { scrollStore.get("videos").lastOpenedId }

    if (filteredMedia.isEmpty()) {
        if (selectedDurationBucket != DurationBucket.ALL) {
            EmptyArtworkVaultState(
                title = androidx.compose.ui.res.stringResource(R.string.videos_empty_range_title),
                subtitle = androidx.compose.ui.res.stringResource(R.string.videos_empty_range_subtitle_fmt, selectedDurationBucket.label),
                artworkResId = R.drawable.img_empty_videos_minimal_1798557785532,
                actionText = androidx.compose.ui.res.stringResource(R.string.videos_clear_length_filter),
                onAction = onClearDurationBucket
            )
        } else {
            EmptyArtworkVaultState(
                title = androidx.compose.ui.res.stringResource(
                    if (showFavoritesOnly) R.string.videos_empty_fav_title else R.string.videos_empty_title
                ),
                subtitle = androidx.compose.ui.res.stringResource(
                    if (showFavoritesOnly) R.string.videos_empty_fav_subtitle else R.string.videos_empty_subtitle
                ),
                artworkResId = R.drawable.img_empty_videos_minimal_1798557785532,
                actionText = if (showFavoritesOnly) null else androidx.compose.ui.res.stringResource(R.string.videos_empty_action),
                onAction = if (showFavoritesOnly) null else onImportVideos
            )
        }
        return
    }

    var inspectedItemId by remember { mutableStateOf<Long?>(null) }
    var detailsTarget by remember { mutableStateOf<VaultMediaItem?>(null) }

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
                                        },
                                        onOpenDetails = { detailsTarget = item }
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
        detailsTarget?.let { target ->
            com.example.ui.components.VaultMediaDetailsWithQuickActionsHost(
                item = target,
                onRenameItem = onRenameItem,
                onUpdateTags = onUpdateTags,
                onDismiss = { detailsTarget = null }
            )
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
    onLoadMore: () -> Unit = {},
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null,
    onToggleFavorite: ((VaultMediaItem) -> Unit)? = null,
    onMoveToTrash: ((VaultMediaItem) -> Unit)? = null
) {
    var detailsTarget by remember { mutableStateOf<VaultMediaItem?>(null) }
    if (filteredMedia.isEmpty()) {
        EmptyArtworkVaultState(
            title = androidx.compose.ui.res.stringResource(
                if (showFavoritesOnly) R.string.audio_empty_fav_title else R.string.audio_empty_title
            ),
            subtitle = androidx.compose.ui.res.stringResource(R.string.audio_empty_subtitle),
            artworkResId = R.drawable.img_empty_audio_minimal_1798368355935,
            actionText = if (showFavoritesOnly) null else androidx.compose.ui.res.stringResource(R.string.audio_empty_action),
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
                        text = androidx.compose.ui.res.stringResource(R.string.audio_record_banner_title),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.audio_record_banner_sub),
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
                com.example.ui.components.SwipeableVaultRow(
                    enabled = !isSelectionMode && (onToggleFavorite != null || onMoveToTrash != null),
                    isFavorite = item.isFavorite,
                    onToggleFavorite = { onToggleFavorite?.invoke(item) },
                    onMoveToTrash = { onMoveToTrash?.invoke(item) }
                ) {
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
                        onLongClick = { onToggleSelection(item.id) },
                        onOpenDetails = { detailsTarget = item }
                    )
                }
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
        detailsTarget?.let { target ->
            com.example.ui.components.VaultMediaDetailsWithQuickActionsHost(
                item = target,
                onRenameItem = onRenameItem,
                onUpdateTags = onUpdateTags,
                onDismiss = { detailsTarget = null }
            )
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
    onLoadMore: () -> Unit = {},
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null
) {
    var detailsTarget by remember { mutableStateOf<VaultMediaItem?>(null) }
    if (filteredMedia.isEmpty()) {
        EmptyArtworkVaultState(
            title = androidx.compose.ui.res.stringResource(
                if (showFavoritesOnly) R.string.docs_empty_fav_title else R.string.docs_empty_title
            ),
            subtitle = androidx.compose.ui.res.stringResource(R.string.docs_empty_subtitle),
            artworkResId = R.drawable.img_empty_notes_minimal_1798368356351,
            actionText = androidx.compose.ui.res.stringResource(R.string.docs_empty_action),
            onAction = onCreateNote
        )
        return
    }

    val realPins by com.example.security.VaultNotePinsStore.pinnedRealIds.collectAsState()
    val decoyPins by com.example.security.VaultNotePinsStore.pinnedDecoyIds.collectAsState()
    val sortedMedia = remember(filteredMedia, realPins, decoyPins) {
        filteredMedia.sortedByDescending { item ->
            if (item.id < 0L) item.id in decoyPins else item.id in realPins
        }
    }

    LazyColumn(
        state = rememberStoredLazyListState(key = "list_docs", store = scrollStore),
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(sortedMedia, key = { it.id }) { item ->
            val isSelected = selectedItemIds.contains(item.id)
            val isPinned = if (item.id < 0L) item.id in decoyPins else item.id in realPins
            DocNoteListItem(
                item = item,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                isPinned = isPinned,
                onTogglePin = if (item.mediaType == com.example.data.model.MediaType.NOTE.name) {
                    { com.example.security.VaultNotePinsStore.togglePin(item.id) }
                } else null,
                onClick = {
                    if (isSelectionMode) {
                        onToggleSelection(item.id)
                    } else {
                        onOpenDocOrNote(item)
                    }
                },
                onLongClick = { onToggleSelection(item.id) },
                onOpenDetails = { detailsTarget = item }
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
    detailsTarget?.let { target ->
        com.example.ui.components.VaultMediaDetailsWithQuickActionsHost(
            item = target,
            onRenameItem = onRenameItem,
            onUpdateTags = onUpdateTags,
            onDismiss = { detailsTarget = null }
        )
    }
}
