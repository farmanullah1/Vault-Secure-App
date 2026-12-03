package com.example.viewmodel

import com.example.core.ErrorBreadcrumbTracker
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import com.example.data.search.SearchParser
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel delegate managing vault tabs, FTS + operator search, sorting, saved filter views,
 * duration buckets, incognito mode, and grid layout options.
 */
class VaultFilterAndSearchDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val scrollStore: ScrollStore,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    allMedia: StateFlow<List<VaultMediaItem>>,
    trashMedia: StateFlow<List<VaultMediaItem>>,
    notePlaintextCache: StateFlow<Map<Long, String>>,
    albumMetadata: StateFlow<Map<String, VaultAlbumEntity>>,
    mediaAlbumRefs: StateFlow<List<VaultMediaAlbumCrossRef>>,
    private val onTabChanged: () -> Unit,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val _selectedTab = MutableStateFlow(VaultTab.ALL)
    val selectedTab: StateFlow<VaultTab> = _selectedTab.asStateFlow()

    private val _lastGalleryTab = MutableStateFlow(VaultTab.PHOTOS)
    val lastGalleryTab: StateFlow<VaultTab> = _lastGalleryTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _ftsMatchedIds = MutableStateFlow<Set<Long>?>(null)
    private var ftsSearchJob: Job? = null

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isIncognito = MutableStateFlow(false)
    val isIncognito: StateFlow<Boolean> = _isIncognito.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()

    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = _selectedFolder.asStateFlow()

    private val _gridColumns = MutableStateFlow(3)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    private val _isMasonryGrid = MutableStateFlow(false)
    val isMasonryGrid: StateFlow<Boolean> = _isMasonryGrid.asStateFlow()

    private val _activeFilterChip = MutableStateFlow("ALL")
    val activeFilterChip: StateFlow<String> = _activeFilterChip.asStateFlow()

    private val _selectedSourceId = MutableStateFlow<String?>(null)
    val selectedSourceId: StateFlow<String?> = _selectedSourceId.asStateFlow()

    private val _selectedDurationBucket = MutableStateFlow(DurationBucket.ALL)
    val selectedDurationBucket: StateFlow<DurationBucket> = _selectedDurationBucket.asStateFlow()

    private val _isGroupByLength = MutableStateFlow(false)
    val isGroupByLength: StateFlow<Boolean> = _isGroupByLength.asStateFlow()

    private val _gallerySubView = MutableStateFlow(GallerySubView.ALL)
    val gallerySubView: StateFlow<GallerySubView> = _gallerySubView.asStateFlow()

    private val _timelineGroupingMode = MutableStateFlow(TimelineGroupingMode.DAY)
    val timelineGroupingMode: StateFlow<TimelineGroupingMode> = _timelineGroupingMode.asStateFlow()

    private val _showGridFilenames = MutableStateFlow(false)
    val showGridFilenames: StateFlow<Boolean> = _showGridFilenames.asStateFlow()

    val activeFilterCount: StateFlow<Int> = combine(
        combine(_showFavoritesOnly, _selectedFolder, _selectedSourceId, _activeFilterChip) { f, fl, s, c -> listOf(f, fl, s, c) },
        combine(_selectedDurationBucket, _sortOption, _gallerySubView) { bucket, sort, subView -> Triple(bucket, sort, subView) }
    ) { basics, pair ->
        var count = 0
        if (basics[0] as Boolean) count++
        if (basics[1] != null) count++
        if (basics[2] != null) count++
        if (basics[3] != "ALL") count++
        if (pair.first != DurationBucket.ALL) count++
        if (pair.second != SortOption.DATE_DESC) count++
        if (pair.third != GallerySubView.ALL) count++
        count
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val durationBucketCounts: StateFlow<Map<DurationBucket, Int>> = combine(allMedia, _selectedSourceId) { media, sourceId ->
        val videos = media.filter { it.mediaType == MediaType.VIDEO.name && (sourceId == null || it.sourceId.equals(sourceId, ignoreCase = true)) }
        val counts = mutableMapOf<DurationBucket, Int>()
        counts[DurationBucket.ALL] = videos.size
        counts[DurationBucket.UNDER_1M] = videos.count { it.durationMs in 1 until 60_000 }
        counts[DurationBucket.M1_5] = videos.count { it.durationMs in 60_000 until 300_000 }
        counts[DurationBucket.M5_20] = videos.count { it.durationMs in 300_000 until 1_200_000 }
        counts[DurationBucket.M20_60] = videos.count { it.durationMs in 1_200_000 until 3_600_000 }
        counts[DurationBucket.OVER_60] = videos.count { it.durationMs >= 3_600_000 }
        counts[DurationBucket.UNKNOWN] = videos.count { it.durationMs <= 0 }
        counts
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private data class FilterExtra(
        val folder: String?,
        val filterChip: String,
        val sourceId: String?,
        val durationBucket: DurationBucket,
        val subView: GallerySubView
    )

    private data class FilterCriteria(
        val tab: VaultTab,
        val query: String,
        val sort: SortOption,
        val favsOnly: Boolean,
        val folder: String?,
        val filterChip: String,
        val sourceId: String?,
        val durationBucket: DurationBucket,
        val subView: GallerySubView
    )

    private val _filterCriteria = combine(
        _selectedTab,
        _searchQuery,
        _sortOption,
        _showFavoritesOnly,
        combine(_selectedFolder, _activeFilterChip, _selectedSourceId, _selectedDurationBucket, _gallerySubView) { folder, chip, source, bucket, sub ->
            FilterExtra(folder, chip, source, bucket, sub)
        }
    ) { tab, query, sort, favs, extra ->
        FilterCriteria(tab, query, sort, favs, extra.folder, extra.filterChip, extra.sourceId, extra.durationBucket, extra.subView)
    }

    val filteredMedia: StateFlow<List<VaultMediaItem>> = combine(
        combine(allMedia, trashMedia, _ftsMatchedIds) { all, trash, fts -> Triple(all, trash, fts) },
        _filterCriteria,
        combine(notePlaintextCache, albumMetadata, mediaAlbumRefs) { notes, meta, refs -> Triple(notes, meta, refs) }
    ) { triple, criteria, extraMeta ->
        filterAndSortVaultMedia(
            allList = triple.first,
            trashList = triple.second,
            ftsMatched = triple.third,
            tab = criteria.tab,
            query = criteria.query,
            sort = criteria.sort,
            favsOnly = criteria.favsOnly,
            folder = criteria.folder,
            filterChip = criteria.filterChip,
            sourceId = criteria.sourceId,
            durationBucket = criteria.durationBucket,
            subView = criteria.subView,
            noteCache = extraMeta.first,
            albumMetadata = extraMeta.second,
            albumRefs = extraMeta.third
        )
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: VaultTab) {
        if (tab == VaultTab.PHOTOS || tab == VaultTab.VIDEOS) {
            _lastGalleryTab.value = tab
        }
        if (!isDecoyActive.value) {
            ErrorBreadcrumbTracker.recordScreen("Tab: ${tab.name}")
        }
        _selectedTab.value = tab
        onTabChanged()
    }

    fun openGalleryTab() {
        val target = _lastGalleryTab.value
        val resolved = if (target == VaultTab.VIDEOS) VaultTab.VIDEOS else VaultTab.PHOTOS
        if (!isDecoyActive.value) {
            ErrorBreadcrumbTracker.recordScreen("Tab: ${resolved.name}")
        }
        _selectedTab.value = resolved
        onTabChanged()
    }

    fun setGridColumns(cols: Int) {
        _gridColumns.value = cols.coerceIn(2, 5)
    }

    fun selectGallerySubView(subView: GallerySubView) {
        _gallerySubView.value = subView
        scrollStore.reset("photos")
        scrollStore.reset("videos")
        scrollStore.reset("all")
    }

    fun setTimelineGroupingMode(mode: TimelineGroupingMode) {
        _timelineGroupingMode.value = mode
    }

    fun toggleGridFilenames() {
        _showGridFilenames.value = !_showGridFilenames.value
    }

    fun toggleMasonryGrid() {
        _isMasonryGrid.value = !_isMasonryGrid.value
    }

    fun setActiveFilterChip(chip: String) {
        _activeFilterChip.value = chip
    }

    fun selectSource(sourceId: String?) {
        _selectedSourceId.value = sourceId
        scrollStore.reset("photos")
        scrollStore.reset("videos")
        scrollStore.reset("audio")
    }

    fun selectDurationBucket(bucket: DurationBucket) {
        _selectedDurationBucket.value = bucket
        scrollStore.reset("videos")
    }

    fun toggleGroupByLength() {
        _isGroupByLength.value = !_isGroupByLength.value
    }

    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    fun setSortOption(sort: SortOption) {
        _sortOption.value = sort
    }

    fun toggleFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        ftsSearchJob?.cancel()
        val parsedText = SearchParser.parse(query).text
        if (parsedText.isBlank()) {
            _ftsMatchedIds.value = null
        } else {
            ftsSearchJob = scope.launch {
                delay(45)
                _ftsMatchedIds.value = repository.searchFtsIds(parsedText)
            }
        }
        if (query.trim().length >= 2) {
            addRecentSearch(query)
        }
    }

    fun toggleIncognito() {
        _isIncognito.value = !_isIncognito.value
    }

    fun setIncognito(active: Boolean) {
        _isIncognito.value = active
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank() || _isIncognito.value) return
        _recentSearches.update { list ->
            val updated = list.filterNot { it.equals(trimmed, ignoreCase = true) }.toMutableList()
            updated.add(0, trimmed)
            if (updated.size > 8) updated.take(8) else updated
        }
    }

    fun removeRecentSearch(query: String) {
        _recentSearches.update { list -> list.filterNot { it.equals(query, ignoreCase = true) } }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun resetAllFilters() {
        _showFavoritesOnly.value = false
        _selectedFolder.value = null
        _selectedSourceId.value = null
        _activeFilterChip.value = "ALL"
        _selectedDurationBucket.value = DurationBucket.ALL
        _sortOption.value = SortOption.DATE_DESC
        _gallerySubView.value = GallerySubView.ALL
        _searchQuery.value = ""
    }

    fun saveCurrentFilterView(name: String) {
        val clean = name.trim()
        if (clean.isBlank() || isDecoyActive.value) return
        scope.launch {
            try {
                database.savedFilterViewDao().insert(
                    SavedFilterViewEntity(
                        name = clean.take(28),
                        tabScope = _selectedTab.value.name,
                        sourceId = _selectedSourceId.value,
                        folderName = _selectedFolder.value,
                        tagFilter = _activeFilterChip.value,
                        favoritesOnly = _showFavoritesOnly.value,
                        sortOption = _sortOption.value.name,
                        durationBucket = _selectedDurationBucket.value.name,
                        gridColumns = _gridColumns.value
                    )
                )
                messenger.show("Saved filter view '$clean'")
            } catch (e: Exception) {
                reportError(
                    "Could not save filter view",
                    e.message ?: "Database write failed.",
                    ErrorCategory.STORAGE
                ) { saveCurrentFilterView(name) }
            }
        }
    }

    fun applySavedFilterView(view: SavedFilterViewEntity) {
        _selectedSourceId.value = view.sourceId
        _selectedFolder.value = view.folderName
        _activeFilterChip.value = view.tagFilter
        _showFavoritesOnly.value = view.favoritesOnly
        _sortOption.value = SortOption.entries.find { it.name == view.sortOption } ?: SortOption.DATE_DESC
        _selectedDurationBucket.value = DurationBucket.entries.find { it.name == view.durationBucket } ?: DurationBucket.ALL
        _gridColumns.value = view.gridColumns.coerceIn(2, 5)
        val targetTab = VaultTab.entries.find { it.name == view.tabScope }
        if (targetTab != null && targetTab != VaultTab.TRASH && targetTab != VaultTab.SETTINGS) {
            _selectedTab.value = targetTab
        }
        messenger.show("Applied '${view.name}'")
    }

    fun deleteSavedFilterView(id: Long) {
        scope.launch {
            try {
                database.savedFilterViewDao().deleteById(id)
            } catch (e: Exception) {
                reportError(
                    "Failed removing saved view",
                    e.message ?: "Could not delete filter preset.",
                    ErrorCategory.STORAGE,
                    null
                )
            }
        }
    }

    fun clearOnLock() {
        ftsSearchJob?.cancel()
        _isIncognito.value = false
        _searchQuery.value = ""
        _ftsMatchedIds.value = null
        _gallerySubView.value = GallerySubView.ALL
    }
}

internal fun filterAndSortVaultMedia(
    allList: List<VaultMediaItem>,
    trashList: List<VaultMediaItem>,
    ftsMatched: Set<Long>?,
    tab: VaultTab,
    query: String,
    sort: SortOption,
    favsOnly: Boolean,
    folder: String?,
    filterChip: String,
    sourceId: String?,
    durationBucket: DurationBucket,
    subView: GallerySubView,
    noteCache: Map<Long, String>,
    albumMetadata: Map<String, VaultAlbumEntity>,
    albumRefs: List<VaultMediaAlbumCrossRef>
): List<VaultMediaItem> {
    val refsByMedia = albumRefs.groupBy({ it.mediaId }, { it.albumFolderName })
    val hiddenAlbums = albumMetadata.values
        .filter { it.isHiddenInMainGallery }
        .map { it.folderName.lowercase() }
        .toSet()

    fun matchesAlbumPrefix(folderCandidate: String, target: String): Boolean {
        return folderCandidate.equals(target, ignoreCase = true) ||
            folderCandidate.startsWith("$target/", ignoreCase = true)
    }

    fun belongsToAlbum(item: VaultMediaItem, targetFolder: String): Boolean {
        if (matchesAlbumPrefix(item.folderName, targetFolder)) return true
        return refsByMedia[item.id]?.any { matchesAlbumPrefix(it, targetFolder) } == true
    }

    fun isInHiddenAlbum(item: VaultMediaItem): Boolean {
        if (hiddenAlbums.isEmpty()) return false
        if (hiddenAlbums.any { h -> matchesAlbumPrefix(item.folderName, h) }) return true
        return refsByMedia[item.id]?.any { ref -> hiddenAlbums.any { h -> matchesAlbumPrefix(ref, h) } } == true
    }

    val sourceList = if (tab == VaultTab.TRASH) trashList else allList
    val baseFiltered = if (sourceId != null && tab != VaultTab.TRASH) {
        sourceList.filter { it.sourceId.equals(sourceId, ignoreCase = true) }
    } else sourceList

    val hiddenRespecting = if (tab != VaultTab.TRASH && tab != VaultTab.ALBUMS && folder == null) {
        when (subView) {
            GallerySubView.HIDDEN_ALBUMS -> baseFiltered.filter { isInHiddenAlbum(it) }
            else -> baseFiltered.filter { item ->
                val allItemAlbums = buildSet {
                    if (item.folderName.isNotBlank()) add(item.folderName)
                    refsByMedia[item.id]?.forEach { add(it) }
                }
                val isHiddenOnly = allItemAlbums.isNotEmpty() &&
                    allItemAlbums.all { alb -> hiddenAlbums.any { h -> matchesAlbumPrefix(alb, h) } }
                !isHiddenOnly
            }
        }
    } else baseFiltered

    val typeFiltered = when (tab) {
        VaultTab.ALL -> hiddenRespecting
        VaultTab.PHOTOS -> hiddenRespecting.filter { it.mediaType == MediaType.PHOTO.name }
        VaultTab.VIDEOS -> hiddenRespecting.filter { it.mediaType == MediaType.VIDEO.name }
        VaultTab.AUDIO -> hiddenRespecting.filter { it.mediaType == MediaType.AUDIO.name }
        VaultTab.DOCS_NOTES -> hiddenRespecting.filter { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
        VaultTab.ALBUMS -> if (folder != null) hiddenRespecting.filter { belongsToAlbum(it, folder) } else hiddenRespecting
        VaultTab.TRASH -> trashList
        else -> emptyList()
    }

    val subViewFiltered = if (tab != VaultTab.TRASH && tab != VaultTab.ALBUMS) {
        when (subView) {
            GallerySubView.ALL, GallerySubView.HIDDEN_ALBUMS -> typeFiltered
            GallerySubView.RECENTLY_ADDED -> typeFiltered
            GallerySubView.RECENTLY_VIEWED -> typeFiltered.filter { it.lastViewedAt > 0L }
            GallerySubView.RECENTLY_PLAYED -> typeFiltered.filter { it.lastPlayedAt > 0L }
            GallerySubView.CONTINUE_PLAYING -> typeFiltered.filter {
                it.lastPlayedPositionMs > 0L && (it.mediaType == MediaType.VIDEO.name || it.mediaType == MediaType.AUDIO.name)
            }
            GallerySubView.FAVORITES -> typeFiltered.filter { it.isFavorite }
            GallerySubView.FAR_GALLERY -> typeFiltered.filter {
                belongsToAlbum(it, "Far Gallery") || it.sourceId.equals("far_gallery", ignoreCase = true)
            }
        }
    } else typeFiltered

    val bucketFiltered = if (tab == VaultTab.VIDEOS && durationBucket != DurationBucket.ALL) {
        subViewFiltered.filter { item ->
            if (durationBucket == DurationBucket.UNKNOWN) item.durationMs <= 0
            else item.durationMs >= durationBucket.minMs && item.durationMs < durationBucket.maxMs
        }
    } else subViewFiltered

    val folderFiltered = if (folder != null && tab != VaultTab.ALBUMS && tab != VaultTab.TRASH) {
        bucketFiltered.filter { belongsToAlbum(it, folder) }
    } else bucketFiltered

    val favFiltered = if (favsOnly) folderFiltered.filter { it.isFavorite } else folderFiltered

    val chipFiltered = when {
        filterChip == "FAVORITES" -> favFiltered.filter { it.isFavorite }
        filterChip == "LARGE" -> favFiltered.filter { it.fileSizeBytes > 50L * 1024 * 1024 }
        filterChip.startsWith("TAG:") -> {
            val tag = filterChip.removePrefix("TAG:")
            favFiltered.filter { SmartTagEngine.matchesFilter(it, tag) }
        }
        else -> favFiltered
    }

    val searched = if (query.isBlank()) {
        chipFiltered
    } else {
        val parsed = SearchParser.parse(query)
        chipFiltered.filter { item ->
            val noteText = noteCache[item.id] ?: item.unsealedNoteText()
            val matchesText = parsed.text.isBlank() ||
                (ftsMatched != null && item.id in ftsMatched) ||
                item.fileName.contains(parsed.text, ignoreCase = true) ||
                noteText.contains(parsed.text, ignoreCase = true) ||
                item.folderName.contains(parsed.text, ignoreCase = true) ||
                item.tagsCsv.contains(parsed.text, ignoreCase = true) ||
                SmartTagEngine.matchesFilter(item, parsed.text)
            val matchesMin = parsed.minMs == null || item.durationMs >= parsed.minMs
            val matchesMax = parsed.maxMs == null || item.durationMs <= parsed.maxMs
            val matchesFav = !parsed.onlyFav || item.isFavorite
            val matchesType = parsed.type == null || item.mediaType.equals(parsed.type.name, ignoreCase = true)
            matchesText && matchesMin && matchesMax && matchesFav && matchesType
        }
    }

    if (tab != VaultTab.TRASH) {
        when (subView) {
            GallerySubView.RECENTLY_ADDED -> return searched.sortedByDescending { it.dateAdded }
            GallerySubView.RECENTLY_VIEWED -> return searched.sortedByDescending { it.lastViewedAt }
            GallerySubView.RECENTLY_PLAYED -> return searched.sortedByDescending { it.lastPlayedAt }
            GallerySubView.CONTINUE_PLAYING -> return searched.sortedByDescending { maxOf(it.lastPlayedAt, it.dateAdded) }
            else -> Unit
        }
    }

    return when (sort) {
        SortOption.DATE_DESC -> searched.sortedByDescending { it.dateAdded }
        SortOption.DATE_ASC -> searched.sortedBy { it.dateAdded }
        SortOption.NAME_ASC -> searched.sortedBy { it.fileName.lowercase() }
        SortOption.SIZE_DESC -> searched.sortedByDescending { it.fileSizeBytes }
        SortOption.DURATION_DESC -> searched.sortedByDescending { it.durationMs }
        SortOption.DURATION_ASC -> searched.sortedBy { it.durationMs }
    }
}
