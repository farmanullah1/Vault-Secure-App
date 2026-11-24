package com.example.viewmodel

import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SmartTagEngine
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
    private val onTabChanged: () -> Unit,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val _selectedTab = MutableStateFlow(VaultTab.PHOTOS)
    val selectedTab: StateFlow<VaultTab> = _selectedTab.asStateFlow()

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

    val activeFilterCount: StateFlow<Int> = combine(
        _showFavoritesOnly,
        _selectedFolder,
        _selectedSourceId,
        _activeFilterChip,
        combine(_selectedDurationBucket, _sortOption) { bucket, sort -> bucket to sort }
    ) { favs, folder, source, chip, pair ->
        var count = 0
        if (favs) count++
        if (folder != null) count++
        if (source != null) count++
        if (chip != "ALL") count++
        if (pair.first != DurationBucket.ALL) count++
        if (pair.second != SortOption.DATE_DESC) count++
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
        val durationBucket: DurationBucket
    )

    private data class FilterCriteria(
        val tab: VaultTab,
        val query: String,
        val sort: SortOption,
        val favsOnly: Boolean,
        val folder: String?,
        val filterChip: String,
        val sourceId: String?,
        val durationBucket: DurationBucket
    )

    private val _filterCriteria = combine(
        _selectedTab,
        _searchQuery,
        _sortOption,
        _showFavoritesOnly,
        combine(_selectedFolder, _activeFilterChip, _selectedSourceId, _selectedDurationBucket) { folder, chip, source, bucket ->
            FilterExtra(folder, chip, source, bucket)
        }
    ) { tab, query, sort, favs, extra ->
        FilterCriteria(tab, query, sort, favs, extra.folder, extra.filterChip, extra.sourceId, extra.durationBucket)
    }

    val filteredMedia: StateFlow<List<VaultMediaItem>> = combine(
        combine(allMedia, trashMedia, _ftsMatchedIds) { all, trash, fts -> Triple(all, trash, fts) },
        _filterCriteria,
        notePlaintextCache
    ) { triple, criteria, noteCache ->
        val allList = triple.first
        val trashList = triple.second
        val ftsMatched = triple.third
        val tab = criteria.tab
        val query = criteria.query
        val sort = criteria.sort
        val favsOnly = criteria.favsOnly
        val folder = criteria.folder
        val filterChip = criteria.filterChip
        val sourceId = criteria.sourceId
        val durationBucket = criteria.durationBucket

        val sourceList = if (tab == VaultTab.TRASH) trashList else allList
        val baseFiltered = if (sourceId != null && tab != VaultTab.TRASH) {
            sourceList.filter { it.sourceId.equals(sourceId, ignoreCase = true) }
        } else {
            sourceList
        }

        val typeFiltered = when (tab) {
            VaultTab.ALL -> baseFiltered
            VaultTab.PHOTOS -> baseFiltered.filter { it.mediaType == MediaType.PHOTO.name }
            VaultTab.VIDEOS -> baseFiltered.filter { it.mediaType == MediaType.VIDEO.name }
            VaultTab.AUDIO -> baseFiltered.filter { it.mediaType == MediaType.AUDIO.name }
            VaultTab.DOCS_NOTES -> baseFiltered.filter { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
            VaultTab.ALBUMS -> if (folder != null) {
                baseFiltered.filter {
                    it.folderName.equals(folder, ignoreCase = true) ||
                        it.folderName.startsWith("$folder/", ignoreCase = true)
                }
            } else baseFiltered
            VaultTab.TRASH -> trashList
            else -> emptyList()
        }

        val bucketFiltered = if (tab == VaultTab.VIDEOS && durationBucket != DurationBucket.ALL) {
            typeFiltered.filter { item ->
                if (durationBucket == DurationBucket.UNKNOWN) item.durationMs <= 0
                else item.durationMs >= durationBucket.minMs && item.durationMs < durationBucket.maxMs
            }
        } else typeFiltered

        val folderFiltered = if (folder != null && tab != VaultTab.ALBUMS && tab != VaultTab.TRASH) {
            bucketFiltered.filter {
                it.folderName.equals(folder, ignoreCase = true) ||
                    it.folderName.startsWith("$folder/", ignoreCase = true)
            }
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

        when (sort) {
            SortOption.DATE_DESC -> searched.sortedByDescending { it.dateAdded }
            SortOption.DATE_ASC -> searched.sortedBy { it.dateAdded }
            SortOption.NAME_ASC -> searched.sortedBy { it.fileName.lowercase() }
            SortOption.SIZE_DESC -> searched.sortedByDescending { it.fileSizeBytes }
            SortOption.DURATION_DESC -> searched.sortedByDescending { it.durationMs }
            SortOption.DURATION_ASC -> searched.sortedBy { it.durationMs }
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: VaultTab) {
        _selectedTab.value = tab
        onTabChanged()
    }

    fun setGridColumns(cols: Int) {
        _gridColumns.value = cols.coerceIn(2, 4)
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
        _gridColumns.value = view.gridColumns.coerceIn(2, 4)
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
    }
}
