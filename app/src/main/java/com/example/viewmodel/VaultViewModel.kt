package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.data.model.IntruderEventEntity
import com.example.data.model.DurationBucket
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import com.example.security.IntruderCaptureManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.data.duplicate.DuplicateFinder
import com.example.data.search.SearchParser

sealed class Screen {
    object SimCover : Screen()
    object CalculatorCover : Screen()
    object NotesCover : Screen()
    object PinEntry : Screen()
    object FirstTimePermissions : Screen()
    object VaultMain : Screen()
    data class PhotoViewer(val mediaId: Long) : Screen()
    data class VideoPlayer(val mediaId: Long) : Screen()
    data class AudioPlayer(val mediaId: Long) : Screen()
    data class NoteViewer(val mediaId: Long) : Screen()
    object GalleryChecklist : Screen()
    object IntruderLogs : Screen()
    object Duplicates : Screen()
    object Diagnostics : Screen()
}

enum class VaultTab {
    ALL,
    PHOTOS,
    VIDEOS,
    AUDIO,
    DOCS_NOTES,
    ALBUMS,
    TRASH,
    SETTINGS
}

enum class SortOption {
    DATE_DESC,
    DATE_ASC,
    NAME_ASC,
    SIZE_DESC,
    DURATION_DESC,
    DURATION_ASC
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    val securityManager = PinSecurityManager(application)
    val messenger = com.example.ui.components.TransientMessenger()
    val thumbnailGenerator = com.example.ui.thumbs.ThumbnailGenerator(application)
    val scrollStore = com.example.ui.components.ScrollStore()
    private val database = VaultDatabase.getInstance(application)
    val repository = VaultRepository(
        application,
        database.mediaDao(),
        database.operationJournalDao(),
        database.sourceDao(),
        securityManager,
        thumbnailGenerator
    )
    val intruderCaptureManager = IntruderCaptureManager(application, securityManager)
    val dbGuard = com.example.data.db.DbGuard(application, "sim_vault_database.db")
    val crashGuard = com.example.core.CrashGuard(application)
    val storageWatcher = com.example.data.storage.StorageWatcher(
        application,
        viewModelScope,
        roots = {
            val uriStr = securityManager.vaultFolderUri
            if (uriStr != null) listOf(android.net.Uri.parse(uriStr)) else emptyList()
        }
    )

    val unseenIntruderCount: StateFlow<Int> = database.intruderEventDao().getUnseenCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allIntruderEvents: StateFlow<List<IntruderEventEntity>> = database.intruderEventDao().getAllEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showSecurityAlertSheet = MutableStateFlow(false)
    val showSecurityAlertSheet: StateFlow<Boolean> = _showSecurityAlertSheet.asStateFlow()

    private val _unseenEventsForAlert = MutableStateFlow<List<IntruderEventEntity>>(emptyList())
    val unseenEventsForAlert: StateFlow<List<IntruderEventEntity>> = _unseenEventsForAlert.asStateFlow()

    private val _currentScreen = MutableStateFlow<Screen>(
        if (securityManager.isDirectPinLaunchEnabled) {
            Screen.PinEntry
        } else {
            when (securityManager.disguiseMode) {
                DisguiseMode.CALCULATOR -> Screen.CalculatorCover
                DisguiseMode.NOTES -> Screen.NotesCover
                else -> Screen.SimCover
            }
        }
    )
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(VaultTab.PHOTOS)
    val selectedTab: StateFlow<VaultTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _hasNoMedia = MutableStateFlow(false)
    val hasNoMedia: StateFlow<Boolean> = _hasNoMedia.asStateFlow()

    // Spec 04 §X-19 / IN-01: Session-level Incognito Mode (resets on lock)
    private val _isIncognito = MutableStateFlow(false)
    val isIncognito: StateFlow<Boolean> = _isIncognito.asStateFlow()

    // Spec 04 §X-16 / SE-02: Recent searches (max 8, clearable, suppressed in Incognito)
    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _importProgress = MutableStateFlow<ImportProgress?>(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    private val _activeAudioItem = MutableStateFlow<VaultMediaItem?>(null)
    val activeAudioItem: StateFlow<VaultMediaItem?> = _activeAudioItem.asStateFlow()

    private val _isAudioPlaying = MutableStateFlow(false)
    val isAudioPlaying: StateFlow<Boolean> = _isAudioPlaying.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()

    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = _selectedFolder.asStateFlow()

    // Dynamic grid columns: 2, 3, or 4
    private val _gridColumns = MutableStateFlow(3)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    // Quick filter chip: ALL, FAVORITES, LARGE, RECENT
    private val _activeFilterChip = MutableStateFlow("ALL")
    val activeFilterChip: StateFlow<String> = _activeFilterChip.asStateFlow()

    // Sources new / new2 per Spec Section 44 and Requirement R-05
    val allSources: StateFlow<List<com.example.data.model.SourceEntity>> = repository.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val enabledSources: StateFlow<List<com.example.data.model.SourceEntity>> = repository.enabledSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSourceId = MutableStateFlow<String?>(null) // null = ALL sources, "new", "new2"
    val selectedSourceId: StateFlow<String?> = _selectedSourceId.asStateFlow()

    fun selectSource(sourceId: String?) {
        _selectedSourceId.value = sourceId
        scrollStore.reset("photos")
        scrollStore.reset("videos")
        scrollStore.reset("audio")
    }

    // Video duration bucket & grouping per Code Pack E (R-18)
    private val _selectedDurationBucket = MutableStateFlow(DurationBucket.ALL)
    val selectedDurationBucket: StateFlow<DurationBucket> = _selectedDurationBucket.asStateFlow()

    fun selectDurationBucket(bucket: DurationBucket) {
        _selectedDurationBucket.value = bucket
        scrollStore.reset("videos")
    }

    private val _isGroupByLength = MutableStateFlow(false)
    val isGroupByLength: StateFlow<Boolean> = _isGroupByLength.asStateFlow()

    fun toggleGroupByLength() {
        _isGroupByLength.value = !_isGroupByLength.value
    }

    val allFolders: StateFlow<List<String>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMedia: StateFlow<List<VaultMediaItem>> = repository.allMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashMedia: StateFlow<List<VaultMediaItem>> = repository.trashMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashCount: StateFlow<Int> = repository.trashCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playbackMemory: StateFlow<Map<Long, PlaybackMemoryEntity>> = database.playbackMemoryDao().getAllFlow()
        .map { list -> list.associateBy { it.mediaId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun savePlaybackPosition(mediaId: Long, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0) return
        if (_isIncognito.value) return // Spec 04 §X-19: No resume points in Incognito
        viewModelScope.launch {
            val finished = ResumePolicy.shouldMarkFinished(positionMs, durationMs)
            val entity = PlaybackMemoryEntity(
                mediaId = mediaId,
                positionMs = if (finished) 0L else positionMs,
                durationMs = durationMs,
                finished = finished,
                updatedAt = System.currentTimeMillis()
            )
            database.playbackMemoryDao().upsert(entity)
        }
    }

    fun clearPlaybackPosition(mediaId: Long) {
        viewModelScope.launch {
            database.playbackMemoryDao().delete(mediaId)
        }
    }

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
        allMedia,
        trashMedia,
        _filterCriteria
    ) { allList, trashList, criteria ->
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
            VaultTab.ALBUMS -> if (folder != null) baseFiltered.filter { it.folderName.equals(folder, ignoreCase = true) } else baseFiltered
            VaultTab.TRASH -> trashList
            else -> emptyList()
        }

        val bucketFiltered = if (tab == VaultTab.VIDEOS && durationBucket != DurationBucket.ALL) {
            typeFiltered.filter { item ->
                if (durationBucket == DurationBucket.UNKNOWN) {
                    item.durationMs <= 0
                } else {
                    item.durationMs >= durationBucket.minMs && item.durationMs < durationBucket.maxMs
                }
            }
        } else {
            typeFiltered
        }

        val folderFiltered = if (folder != null && tab != VaultTab.ALBUMS && tab != VaultTab.TRASH) {
            bucketFiltered.filter { it.folderName.equals(folder, ignoreCase = true) }
        } else {
            bucketFiltered
        }

        val favFiltered = if (favsOnly) {
            folderFiltered.filter { it.isFavorite }
        } else {
            folderFiltered
        }

        val chipFiltered = when (filterChip) {
            "FAVORITES" -> favFiltered.filter { it.isFavorite }
            "LARGE" -> favFiltered.filter { it.fileSizeBytes > 50L * 1024 * 1024 } // > 50 MB
            else -> favFiltered
        }

        val searched = if (query.isBlank()) {
            chipFiltered
        } else {
            val parsed = SearchParser.parse(query)
            chipFiltered.filter { item ->
                val matchesText = parsed.text.isBlank() ||
                    item.fileName.contains(parsed.text, ignoreCase = true) ||
                    item.noteContent.contains(parsed.text, ignoreCase = true) ||
                    item.folderName.contains(parsed.text, ignoreCase = true)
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        storageWatcher.start()
        refreshNoMediaStatus()
        viewModelScope.launch {
            repository.reconcilePendingOperations()
            repository.purgeOldTrash()
        }
    }

    override fun onCleared() {
        super.onCleared()
        storageWatcher.stop()
    }

    fun checkDbIntegrity(): Boolean {
        val db = database.openHelper.readableDatabase
        val ok = dbGuard.integrityOk(db)
        com.example.core.DiagLog.i("diagnostics", "DB integrity check: $ok")
        return ok
    }

    fun restoreDbBackup(file: java.io.File): Boolean {
        database.close()
        val ok = dbGuard.restore(file)
        com.example.core.DiagLog.i("diagnostics", "Restore backup ${file.name}: $ok")
        return ok
    }

    fun exitSafeMode() {
        crashGuard.clear()
        com.example.core.SafeMode.active = false
        messenger.show("Safe mode deactivated")
        com.example.core.DiagLog.i("diagnostics", "Safe mode deactivated by user")
    }

    private val screenBackStack = mutableListOf<Screen>()

    fun navigateTo(screen: Screen, addToBackStack: Boolean = true) {
        if (addToBackStack && _currentScreen.value != screen) {
            screenBackStack.add(_currentScreen.value)
        }
        _currentScreen.value = screen
    }

    fun popBackStack(): Boolean {
        if (screenBackStack.isNotEmpty()) {
            val prev = screenBackStack.removeAt(screenBackStack.size - 1)
            _currentScreen.value = prev
            return true
        }
        return false
    }

    fun selectTab(tab: VaultTab) {
        _selectedTab.value = tab
        _selectedItemIds.value = emptySet()
    }

    fun setGridColumns(cols: Int) {
        _gridColumns.value = cols.coerceIn(2, 4)
    }

    fun setActiveFilterChip(chip: String) {
        _activeFilterChip.value = chip
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.trim().length >= 2) {
            addRecentSearch(query)
        }
    }

    // Spec 04 §X-19 / IN-01: Incognito Mode helpers
    fun toggleIncognito() {
        _isIncognito.value = !_isIncognito.value
    }

    fun setIncognito(active: Boolean) {
        _isIncognito.value = active
    }

    // Spec 04 §X-16 / SE-02: Recent searches management (max 8, clearable, suppressed in Incognito)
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

    fun setSortOption(sort: SortOption) {
        _sortOption.value = sort
    }

    fun toggleFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun toggleItemSelection(id: Long) {
        val current = _selectedItemIds.value.toMutableSet()
        if (current.contains(id)) {
            current.remove(id)
        } else {
            current.add(id)
        }
        _selectedItemIds.value = current
    }

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    fun selectAll() {
        _selectedItemIds.value = filteredMedia.value.map { it.id }.toSet()
    }

    fun deleteSelectedItems() {
        val idsToDelete = _selectedItemIds.value
        if (idsToDelete.isEmpty()) return
        viewModelScope.launch {
            val itemsToDelete = allMedia.value.filter { idsToDelete.contains(it.id) }
            repository.moveToTrashBatch(itemsToDelete)
            _selectedItemIds.value = emptySet()
        }
    }

    fun restoreSelectedFromTrash() {
        val idsToRestore = _selectedItemIds.value
        if (idsToRestore.isEmpty()) return
        viewModelScope.launch {
            val items = trashMedia.value.filter { idsToRestore.contains(it.id) }
            repository.restoreFromTrashBatch(items)
            _selectedItemIds.value = emptySet()
        }
    }

    fun permanentlyDeleteSelected(secureShred: Boolean = false) {
        val ids = _selectedItemIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val items = trashMedia.value.filter { ids.contains(it.id) }
            repository.permanentDeleteBatch(items, secureShred)
            _selectedItemIds.value = emptySet()
        }
    }

    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    fun batchMoveSelected(folderName: String) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.batchMoveToFolder(ids, folderName)
            _selectedItemIds.value = emptySet()
        }
    }

    fun batchFavoriteSelected(isFav: Boolean) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.batchSetFavorite(ids, isFav)
            _selectedItemIds.value = emptySet()
        }
    }

    fun createNote(title: String, content: String, folder: String = "Default") {
        viewModelScope.launch {
            repository.saveNote(title, content, folder)
        }
    }

    fun updateNote(id: Long, title: String, content: String) {
        viewModelScope.launch {
            repository.updateNote(id, title, content)
        }
    }

    fun unlockVault() {
        _isUnlocked.value = true

        // Check for unseen intruder events per Spec 32.4
        viewModelScope.launch {
            if (!securityManager.isDecoySessionActive) {
                val unseen = database.intruderEventDao().getUnseenEventsSync()
                if (unseen.isNotEmpty()) {
                    _unseenEventsForAlert.value = unseen
                    _showSecurityAlertSheet.value = true
                }
            }
        }

        if (!securityManager.isFirstTimeSetupDone) {
            _currentScreen.value = Screen.FirstTimePermissions
        } else {
            _currentScreen.value = Screen.VaultMain
        }
        refreshNoMediaStatus()
        syncFolder()
    }

    fun dismissSecurityAlert() {
        _showSecurityAlertSheet.value = false
        viewModelScope.launch {
            database.intruderEventDao().markAllAsSeen()
        }
    }

    fun deleteIntruderPhotos() {
        _showSecurityAlertSheet.value = false
        viewModelScope.launch {
            val events = database.intruderEventDao().getUnseenEventsSync()
            events.forEach { event ->
                event.photoUri?.let { uriStr ->
                    try {
                        val file = java.io.File(android.net.Uri.parse(uriStr).path ?: "")
                        if (file.exists()) file.delete()
                    } catch (e: Exception) { /* ignore */ }
                }
            }
            database.intruderEventDao().clearAll()
        }
    }

    fun lockVault() {
        screenBackStack.clear()
        scrollStore.clearAll()
        _isUnlocked.value = false
        _isIncognito.value = false
        _searchQuery.value = ""
        _activeAudioItem.value = null
        _isAudioPlaying.value = false
        _selectedItemIds.value = emptySet()
        securityManager.isDecoySessionActive = false
        _currentScreen.value = if (securityManager.isDirectPinLaunchEnabled) {
            Screen.PinEntry
        } else {
            when (securityManager.disguiseMode) {
                DisguiseMode.CALCULATOR -> Screen.CalculatorCover
                DisguiseMode.NOTES -> Screen.NotesCover
                else -> Screen.SimCover
            }
        }
    }

    fun refreshNoMediaStatus() {
        viewModelScope.launch {
            _hasNoMedia.value = repository.checkNoMediaStatus()
        }
    }

    fun ensureNoMedia() {
        viewModelScope.launch {
            _hasNoMedia.value = repository.ensureNoMediaFile()
        }
    }

    fun setVaultFolder(uri: Uri) {
        repository.setVaultFolderUri(uri)
        refreshNoMediaStatus()
        syncFolder()
    }

    fun syncFolder() {
        viewModelScope.launch {
            repository.syncVaultFolder()
            refreshNoMediaStatus()
        }
    }

    fun importMedia(uris: List<Uri>, isMove: Boolean) {
        viewModelScope.launch {
            repository.importFiles(uris, isMove) { progress ->
                _importProgress.value = progress
            }
        }
    }

    fun dismissImportDialog() {
        _importProgress.value = null
    }

    fun deleteItem(item: VaultMediaItem) {
        viewModelScope.launch {
            repository.moveToTrash(item)
            if (_activeAudioItem.value?.id == item.id) {
                _activeAudioItem.value = null
                _isAudioPlaying.value = false
            }
        }
    }

    fun restoreItemFromTrash(item: VaultMediaItem) {
        viewModelScope.launch {
            repository.restoreFromTrash(item)
        }
    }

    fun permanentDeleteItem(item: VaultMediaItem, secureShred: Boolean = false) {
        viewModelScope.launch {
            repository.permanentDelete(item, secureShred)
        }
    }

    fun emptyTrash(secureShred: Boolean = false) {
        viewModelScope.launch {
            repository.emptyTrash(secureShred)
        }
    }

    fun restoreMedia(item: VaultMediaItem, destinationUri: Uri, deleteFromVault: Boolean) {
        viewModelScope.launch {
            repository.restoreOrExportMedia(item, destinationUri, deleteFromVault)
        }
    }

    fun toggleFavorite(item: VaultMediaItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun updatePlaybackPosition(id: Long, positionMs: Long) {
        viewModelScope.launch {
            repository.updateLastPlayedPosition(id, positionMs)
        }
    }

    fun setActiveAudio(item: VaultMediaItem?) {
        _activeAudioItem.value = item
        _isAudioPlaying.value = item != null
    }

    fun toggleAudioPlayback() {
        _isAudioPlaying.value = !_isAudioPlaying.value
    }

    fun safeResetApp() {
        viewModelScope.launch {
            repository.safeResetDatabase()
            lockVault()
        }
    }

    // Duplicate Finder & Remover per Spec 04 §X-E
    val duplicateFinder = DuplicateFinder(application.contentResolver, database.mediaDao())

    private val _duplicateGroups = MutableStateFlow<List<DuplicateFinder.DuplicateGroup>?>(null)
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> = _duplicateGroups.asStateFlow()

    private val _isScanningDuplicates = MutableStateFlow(false)
    val isScanningDuplicates: StateFlow<Boolean> = _isScanningDuplicates.asStateFlow()

    private val _duplicateScanProgress = MutableStateFlow(0 to 0)
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> = _duplicateScanProgress.asStateFlow()

    private var duplicateScanJob: Job? = null

    fun scanDuplicates() {
        if (_isScanningDuplicates.value) return
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = true
        _duplicateScanProgress.value = 0 to 0
        duplicateScanJob = viewModelScope.launch {
            try {
                val results = duplicateFinder.find { done, total ->
                    _duplicateScanProgress.value = done to total
                }
                _duplicateGroups.value = results
            } catch (_: kotlinx.coroutines.CancellationException) {
                // Cancelled by user
            } catch (e: Exception) {
                messenger.show("Duplicate scan failed: ${e.message}", isError = true)
            } finally {
                _isScanningDuplicates.value = false
            }
        }
    }

    fun cancelDuplicateScan() {
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = false
    }

    fun moveDuplicatesToTrash(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            database.mediaDao().moveToTrashBatch(itemIds, System.currentTimeMillis())
            val current = _duplicateGroups.value
            if (current != null) {
                val updated = current.mapNotNull { group ->
                    val remainingItems = group.items.filterNot { it.id in itemIds }
                    val remainingIds = group.ids.filterNot { it in itemIds }
                    if (remainingIds.size > 1) {
                        group.copy(ids = remainingIds, items = remainingItems)
                    } else {
                        null
                    }
                }
                _duplicateGroups.value = updated
            }

            messenger.show(
                text = "Moved ${itemIds.size} duplicate(s) to Trash",
                actionLabel = "Undo",
                onAction = {
                    viewModelScope.launch {
                        database.mediaDao().restoreFromTrashBatch(itemIds)
                        scanDuplicates()
                    }
                }
            )
        }
    }

    fun autoResolveAllKeepOldest() {
        val groups = _duplicateGroups.value ?: return
        val toTrash = mutableListOf<Long>()
        for (g in groups) {
            if (g.items.size > 1) {
                toTrash.addAll(g.items.drop(1).map { it.id })
            }
        }
        if (toTrash.isNotEmpty()) {
            moveDuplicatesToTrash(toTrash)
        }
    }
}
