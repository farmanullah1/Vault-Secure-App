package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CrashGuard
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.db.DbGuard
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.ErrorCategory
import com.example.data.health.StorageAnalyzerCalculator
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultBannerError
import com.example.data.health.VaultHealthAuditor
import com.example.data.health.VaultHealthReport
import com.example.data.health.VaultRepairResult
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.DurationBucket
import com.example.data.model.IntruderEventEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.SourceEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.BatchExifInspection
import com.example.data.repository.EncryptedMigrationProgress
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.data.storage.StorageWatcher
import com.example.security.DisguiseMode
import com.example.security.EphemeralShareBridge
import com.example.security.IntruderCaptureManager
import com.example.security.PinSecurityManager
import com.example.security.SourceCleanupCandidate
import com.example.security.TotpConfig
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class CameraCaptureMode {
    PHOTO,
    SCAN_PDF,
    QR_2FA
}

sealed class Screen {
    object SimCover : Screen()
    object CalculatorCover : Screen()
    object NotesCover : Screen()
    object WeatherCover : Screen()
    object ClockCover : Screen()
    object PinEntry : Screen()
    object FirstTimePermissions : Screen()
    object VaultMain : Screen()
    data class PhotoViewer(val mediaId: Long) : Screen()
    data class PhotoSlideshow(val mediaId: Long) : Screen()
    data class VideoPlayer(val mediaId: Long) : Screen()
    data class AudioPlayer(val mediaId: Long) : Screen()
    data class NoteViewer(val mediaId: Long) : Screen()
    data class PdfViewer(val mediaId: Long) : Screen()
    data class PhotoMarkup(val mediaId: Long) : Screen()
    object GalleryChecklist : Screen()
    object IntruderLogs : Screen()
    object Duplicates : Screen()
    object Diagnostics : Screen()
    object SecretWallet : Screen()
    data class PrivateCamera(val initialMode: CameraCaptureMode = CameraCaptureMode.PHOTO) : Screen()
    object PrivateBrowser : Screen()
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

    data class BrowserCredentialFill(
        val title: String,
        val username: String,
        val password: String,
        val url: String
    )

    val securityManager = PinSecurityManager(application)
    val miniAppStateStore = MiniAppStateStore(application)
    val messenger = TransientMessenger()
    val thumbnailGenerator = ThumbnailGenerator(application)
    val scrollStore = ScrollStore()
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
    val dbGuard = DbGuard(application, "sim_vault_database.db")
    val crashGuard = CrashGuard(application)
    val healthAuditor = VaultHealthAuditor(application, database.mediaDao(), repository)
    val storageWatcher = StorageWatcher(
        application,
        viewModelScope,
        roots = {
            val uriStr = securityManager.vaultFolderUri
            if (uriStr != null) listOf(Uri.parse(uriStr)) else emptyList()
        }
    )
    val backupManager by lazy { BackupManager(getApplication<Application>().contentResolver) }

    private val _preferEncryptedInternalVault = MutableStateFlow(securityManager.preferEncryptedInternalVault)
    val preferEncryptedInternalVault: StateFlow<Boolean> = _preferEncryptedInternalVault.asStateFlow()

    private val _hasNoMedia = MutableStateFlow(false)
    val hasNoMedia: StateFlow<Boolean> = _hasNoMedia.asStateFlow()

    private val _importProgress = MutableStateFlow<ImportProgress?>(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    private val _activeAudioItem = MutableStateFlow<VaultMediaItem?>(null)
    val activeAudioItem: StateFlow<VaultMediaItem?> = _activeAudioItem.asStateFlow()

    private val _isAudioPlaying = MutableStateFlow(false)
    val isAudioPlaying: StateFlow<Boolean> = _isAudioPlaying.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    private val sessionDelegate = VaultSessionDelegate(
        application = application,
        scope = viewModelScope,
        database = database,
        securityManager = securityManager,
        messenger = messenger,
        scrollStore = scrollStore,
        thumbnailGenerator = thumbnailGenerator,
        miniAppStateStore = miniAppStateStore,
        onUnlockedRefresh = { isDecoy ->
            if (!isDecoy) notesAndMiniAppsDelegate.refreshUnlockedNoteIndex()
            else notesAndMiniAppsDelegate.clearUnlockedNoteIndex()
            refreshNoMediaStatus()
            syncFolder()
        },
        onLogAuditEvent = { cat, sev, title, detail ->
            settingsAndAuditDelegate.logAuditEvent(cat, sev, title, detail)
        },
        onLockCleanup = {
            filterDelegate.clearOnLock()
            securityAndBackupDelegate.lockAllAlbums()
            securityAndBackupDelegate.resetAllBrowserDownloadHistory()
            notesAndMiniAppsDelegate.clearUnlockedNoteIndex()
            _activeAudioItem.value = null
            _isAudioPlaying.value = false
            _selectedItemIds.value = emptySet()
        },
        onAutoWipeReset = { safeResetApp() }
    )

    val settingsAndAuditDelegate by lazy {
        VaultSettingsAndAuditDelegate(
            context = getApplication(),
            scope = viewModelScope,
            database = database,
            repository = repository,
            securityManager = securityManager,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            reportError = { title, msg, cat, retry ->
                reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val healthAndDbDelegate by lazy {
        VaultHealthAndDbDelegate(
            scope = viewModelScope,
            database = database,
            repository = repository,
            healthAuditor = healthAuditor,
            dbGuard = dbGuard,
            crashGuard = crashGuard,
            backupManager = backupManager,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            hasNoMedia = _hasNoMedia,
            reportError = { title, msg, cat, showHealth, retry ->
                reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val mediaOpsDelegate by lazy {
        VaultMediaOpsDelegate(
            scope = viewModelScope,
            database = database,
            repository = repository,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            isIncognito = isIncognito,
            selectedItemIds = _selectedItemIds,
            hasNoMedia = _hasNoMedia,
            importProgress = _importProgress,
            activeAudioItem = _activeAudioItem,
            isAudioPlaying = _isAudioPlaying,
            reportError = { title, msg, cat, showHealth, retry ->
                reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val backupDelegate by lazy {
        VaultBackupDelegate(
            context = getApplication(),
            scope = viewModelScope,
            database = database,
            repository = repository,
            backupManager = backupManager,
            messenger = messenger,
            reportError = { title, msg, cat, retry ->
                reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val securityAndBackupDelegate by lazy {
        VaultSecurityAndBackupDelegate(
            scope = viewModelScope,
            database = database,
            repository = repository,
            messenger = messenger,
            reportError = { title, msg, cat, retry ->
                reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val mediaLibraryDelegate by lazy {
        VaultMediaLibraryDelegate(
            context = getApplication(),
            scope = viewModelScope,
            database = database,
            repository = repository,
            securityManager = securityManager,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            reportError = { title, msg, cat, showHealth, retry ->
                reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val notesAndMiniAppsDelegate by lazy {
        VaultNotesAndMiniAppsDelegate(
            scope = viewModelScope,
            database = database,
            repository = repository,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            reportError = { title, msg, cat, retry ->
                reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val isDecoyActive: StateFlow<Boolean> get() = sessionDelegate.isDecoyActive
    val errorBanner: StateFlow<VaultBannerError?> get() = sessionDelegate.errorBanner
    val autoLockSecondsFlow: StateFlow<Int> get() = sessionDelegate.autoLockSecondsFlow
    val unseenIntruderCount: StateFlow<Int> get() = sessionDelegate.unseenIntruderCount
    val allIntruderEvents: StateFlow<List<IntruderEventEntity>> get() = sessionDelegate.allIntruderEvents
    val showSecurityAlertSheet: StateFlow<Boolean> get() = sessionDelegate.showSecurityAlertSheet
    val unseenEventsForAlert: StateFlow<List<IntruderEventEntity>> get() = sessionDelegate.unseenEventsForAlert
    val currentScreen: StateFlow<Screen> get() = sessionDelegate.currentScreen
    val isUnlocked: StateFlow<Boolean> get() = sessionDelegate.isUnlocked
    val showGlobalSearch: StateFlow<Boolean> get() = sessionDelegate.showGlobalSearch
    val globalSearchQuery: StateFlow<String> get() = sessionDelegate.globalSearchQuery
    val browserSessionEpoch: StateFlow<Long> get() = sessionDelegate.browserSessionEpoch
    val pendingBrowserUrl: StateFlow<String?> get() = sessionDelegate.pendingBrowserUrl
    val pendingBrowserCredential: StateFlow<BrowserCredentialFill?> get() = sessionDelegate.pendingBrowserCredential
    val pendingCoverAction: StateFlow<String?> get() = sessionDelegate.pendingCoverAction

    val allSources: StateFlow<List<SourceEntity>> = repository.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val enabledSources: StateFlow<List<SourceEntity>> = repository.enabledSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allFolders: StateFlow<List<String>> = combine(repository.allFolders, isDecoyActive) { folders, isDecoy ->
        if (isDecoy) listOf("Default") else folders
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allMedia: StateFlow<List<VaultMediaItem>> = combine(repository.allMedia, isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashMedia: StateFlow<List<VaultMediaItem>> = combine(repository.trashMedia, isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashCount: StateFlow<Int> = combine(repository.trashCount, isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val savedFilterViews: StateFlow<List<SavedFilterViewEntity>> = combine(
        database.savedFilterViewDao().getAllViews(), isDecoyActive
    ) { list, isDecoy -> if (isDecoy) emptyList() else list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val walletEntries: StateFlow<List<SecretWalletEntry>> = combine(
        database.secretWalletDao().getAllEntries(), isDecoyActive
    ) { entries, isDecoy -> if (isDecoy) emptyList() else entries }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albumMetadata: StateFlow<Map<String, VaultAlbumEntity>> = combine(
        database.albumDao().getAllAlbums(), isDecoyActive
    ) { albums, isDecoy -> if (isDecoy) emptyMap() else albums.associateBy { it.folderName } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val allUserTags: StateFlow<List<String>> = combine(repository.allMedia, isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media.flatMap { it.parsedUserTags() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val browserBookmarks: StateFlow<List<BrowserBookmarkEntity>> = combine(
        database.browserBookmarkDao().getAllBookmarks(), isDecoyActive
    ) { list, isDecoy -> if (isDecoy) emptyList() else list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playbackMemory: StateFlow<Map<Long, PlaybackMemoryEntity>> = database.playbackMemoryDao().getAllFlow()
        .map { list -> list.associateBy { it.mediaId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val storageBreakdown: StateFlow<StorageBreakdown> = combine(allMedia, trashMedia) { active, trash ->
        val (freeBytes, totalBytes) = VaultHealthAuditor.readDeviceStorageStats()
        StorageAnalyzerCalculator.compute(active, trash, freeBytes, totalBytes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageBreakdown())

    val filterDelegate by lazy {
        VaultFilterAndSearchDelegate(
            scope = viewModelScope,
            database = database,
            repository = repository,
            scrollStore = scrollStore,
            messenger = messenger,
            isDecoyActive = isDecoyActive,
            allMedia = allMedia,
            trashMedia = trashMedia,
            notePlaintextCache = notesAndMiniAppsDelegate.notePlaintextCache,
            onTabChanged = { _selectedItemIds.value = emptySet() },
            reportError = { title, msg, cat, retry ->
                reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    init {
        EphemeralShareBridge.purgeAll(getApplication())
        storageWatcher.start()
        refreshNoMediaStatus()
        viewModelScope.launch {
            try {
                repository.reconcilePendingOperations()
                repository.purgeOldTrash(trashRetentionDays.value)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Startup maintenance failed",
                    message = e.message ?: "Could not finish background vault housekeeping.",
                    category = ErrorCategory.STORAGE,
                    showHealthShortcut = true
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        storageWatcher.stop()
    }

    // Session, error, navigation & cover actions
    fun reportError(title: String, message: String, category: ErrorCategory = ErrorCategory.GENERAL, showHealthShortcut: Boolean = false, retryAction: (() -> Unit)? = null) {
        sessionDelegate.reportError(title, message, category, showHealthShortcut, retryAction)
    }
    fun retryLastError(): Unit = sessionDelegate.retryLastError()
    fun dismissError(): Unit = sessionDelegate.dismissError()
    fun setQuickAutoLockSeconds(seconds: Int): Unit = sessionDelegate.setQuickAutoLockSeconds(seconds)
    fun setShowGlobalSearch(show: Boolean): Unit = sessionDelegate.setShowGlobalSearch(show)
    fun setGlobalSearchQuery(q: String): Unit = sessionDelegate.setGlobalSearchQuery(q)
    fun openUrlInPrivateBrowser(url: String, credential: BrowserCredentialFill? = null): Unit = sessionDelegate.openUrlInPrivateBrowser(url, credential)
    fun consumePendingBrowserUrl(): String? = sessionDelegate.consumePendingBrowserUrl()
    fun consumePendingBrowserCredential(): BrowserCredentialFill? = sessionDelegate.consumePendingBrowserCredential()
    fun setPendingCoverAction(action: String?): Unit = sessionDelegate.setPendingCoverAction(action)
    fun consumePendingCoverAction(): String? = sessionDelegate.consumePendingCoverAction()
    fun copySensitive(label: String, secret: String): Unit = sessionDelegate.copySensitive(label, secret)
    fun navigateTo(screen: Screen, addToBackStack: Boolean = true): Unit = sessionDelegate.navigateTo(screen, addToBackStack)
    fun popBackStack(): Boolean = sessionDelegate.popBackStack()
    fun unlockVault(isDecoy: Boolean = false): Unit = sessionDelegate.unlockVault(isDecoy)
    fun checkAutoWipe(): Unit = sessionDelegate.checkAutoWipe()
    fun dismissSecurityAlert(): Unit = sessionDelegate.dismissSecurityAlert()
    fun deleteIntruderPhotos(): Unit = sessionDelegate.deleteIntruderPhotos()
    fun lockVault() { sessionDelegate.lockVault() }
    fun triggerPanicLock(activity: Activity? = null): Unit = sessionDelegate.triggerPanicLock(activity)

    // Filter, search & layout
    val selectedTab: StateFlow<VaultTab> get() = filterDelegate.selectedTab
    val searchQuery: StateFlow<String> get() = filterDelegate.searchQuery
    val sortOption: StateFlow<SortOption> get() = filterDelegate.sortOption
    val isIncognito: StateFlow<Boolean> get() = filterDelegate.isIncognito
    val recentSearches: StateFlow<List<String>> get() = filterDelegate.recentSearches
    val showFavoritesOnly: StateFlow<Boolean> get() = filterDelegate.showFavoritesOnly
    val selectedFolder: StateFlow<String?> get() = filterDelegate.selectedFolder
    val gridColumns: StateFlow<Int> get() = filterDelegate.gridColumns
    val isMasonryGrid: StateFlow<Boolean> get() = filterDelegate.isMasonryGrid
    val activeFilterChip: StateFlow<String> get() = filterDelegate.activeFilterChip
    val selectedSourceId: StateFlow<String?> get() = filterDelegate.selectedSourceId
    val selectedDurationBucket: StateFlow<DurationBucket> get() = filterDelegate.selectedDurationBucket
    val isGroupByLength: StateFlow<Boolean> get() = filterDelegate.isGroupByLength
    val activeFilterCount: StateFlow<Int> get() = filterDelegate.activeFilterCount
    val durationBucketCounts: StateFlow<Map<DurationBucket, Int>> get() = filterDelegate.durationBucketCounts
    val filteredMedia: StateFlow<List<VaultMediaItem>> get() = filterDelegate.filteredMedia

    fun selectTab(tab: VaultTab) = filterDelegate.selectTab(tab)
    fun setGridColumns(cols: Int) = filterDelegate.setGridColumns(cols)
    fun toggleMasonryGrid() = filterDelegate.toggleMasonryGrid()
    fun setActiveFilterChip(chip: String) = filterDelegate.setActiveFilterChip(chip)
    fun selectSource(sourceId: String?) = filterDelegate.selectSource(sourceId)
    fun selectDurationBucket(bucket: DurationBucket) = filterDelegate.selectDurationBucket(bucket)
    fun toggleGroupByLength() = filterDelegate.toggleGroupByLength()
    fun selectFolder(folder: String?) = filterDelegate.selectFolder(folder)
    fun setSortOption(sort: SortOption) = filterDelegate.setSortOption(sort)
    fun toggleFavoritesOnly() = filterDelegate.toggleFavoritesOnly()
    fun setSearchQuery(query: String) = filterDelegate.setSearchQuery(query)
    fun toggleIncognito() = filterDelegate.toggleIncognito()
    fun setIncognito(active: Boolean) = filterDelegate.setIncognito(active)
    fun addRecentSearch(query: String) = filterDelegate.addRecentSearch(query)
    fun removeRecentSearch(query: String) = filterDelegate.removeRecentSearch(query)
    fun clearRecentSearches() = filterDelegate.clearRecentSearches()
    fun resetAllFilters() = filterDelegate.resetAllFilters()
    fun saveCurrentFilterView(name: String) = filterDelegate.saveCurrentFilterView(name)
    fun applySavedFilterView(view: SavedFilterViewEntity) = filterDelegate.applySavedFilterView(view)
    fun deleteSavedFilterView(id: Long) = filterDelegate.deleteSavedFilterView(id)

    // Settings, theme & security audit timeline
    val activePalette: StateFlow<VaultPalette> get() = settingsAndAuditDelegate.activePalette
    fun selectPalette(palette: VaultPalette) = settingsAndAuditDelegate.selectPalette(palette)
    val themeMode: StateFlow<ThemeMode> get() = settingsAndAuditDelegate.themeMode
    fun selectThemeMode(mode: ThemeMode) = settingsAndAuditDelegate.selectThemeMode(mode)
    val coverThemePolicy: StateFlow<CoverThemePolicy> get() = settingsAndAuditDelegate.coverThemePolicy
    fun selectCoverThemePolicy(policy: CoverThemePolicy) = settingsAndAuditDelegate.selectCoverThemePolicy(policy)
    val typographyStyle: StateFlow<TypographyStyle> get() = settingsAndAuditDelegate.typographyStyle
    fun selectTypographyStyle(style: TypographyStyle) = settingsAndAuditDelegate.selectTypographyStyle(style)
    val highContrastDaylight: StateFlow<Boolean> get() = settingsAndAuditDelegate.highContrastDaylight
    fun setHighContrastDaylight(enabled: Boolean) = settingsAndAuditDelegate.setHighContrastDaylight(enabled)
    val darkSurfaceStyle: StateFlow<DarkSurfaceStyle> get() = settingsAndAuditDelegate.darkSurfaceStyle
    fun selectDarkSurfaceStyle(style: DarkSurfaceStyle) = settingsAndAuditDelegate.selectDarkSurfaceStyle(style)
    val lightSurfaceStyle: StateFlow<LightSurfaceStyle> get() = settingsAndAuditDelegate.lightSurfaceStyle
    fun selectLightSurfaceStyle(style: LightSurfaceStyle) = settingsAndAuditDelegate.selectLightSurfaceStyle(style)
    val textScalePreset: StateFlow<TextScalePreset> get() = settingsAndAuditDelegate.textScalePreset
    fun selectTextScalePreset(preset: TextScalePreset) = settingsAndAuditDelegate.selectTextScalePreset(preset)
    val scheduleStartMinutes: StateFlow<Int> get() = settingsAndAuditDelegate.scheduleStartMinutes
    val scheduleEndMinutes: StateFlow<Int> get() = settingsAndAuditDelegate.scheduleEndMinutes
    fun setDarkScheduleWindow(startMinutes: Int, endMinutes: Int) = settingsAndAuditDelegate.setDarkScheduleWindow(startMinutes, endMinutes)
    val ambientTintEnabled: StateFlow<Boolean> get() = settingsAndAuditDelegate.ambientTintEnabled
    fun setAmbientTintEnabled(enabled: Boolean) = settingsAndAuditDelegate.setAmbientTintEnabled(enabled)
    val oledExtraDimPercent: StateFlow<Float> get() = settingsAndAuditDelegate.oledExtraDimPercent
    fun setOledExtraDimPercent(percent: Float) = settingsAndAuditDelegate.setOledExtraDimPercent(percent)
    val perCoverPolicies: StateFlow<Map<DisguiseMode, CoverThemePolicy>> get() = settingsAndAuditDelegate.perCoverPolicies
    fun setPerCoverPolicy(mode: DisguiseMode, policy: CoverThemePolicy?) = settingsAndAuditDelegate.setPerCoverPolicy(mode, policy)
    val disguiseIconStyleId: StateFlow<String> get() = settingsAndAuditDelegate.disguiseIconStyleId
    fun selectDisguiseIconStyle(mode: DisguiseMode?) = settingsAndAuditDelegate.selectDisguiseIconStyle(mode)
    val dashboardGreeting: StateFlow<String> get() = settingsAndAuditDelegate.dashboardGreeting
    fun setDashboardGreeting(greeting: String) = settingsAndAuditDelegate.setDashboardGreeting(greeting)
    val trashRetentionDays: StateFlow<Int> get() = settingsAndAuditDelegate.trashRetentionDays
    fun setTrashRetentionDays(days: Int) = settingsAndAuditDelegate.setTrashRetentionDays(days)
    val dismissedCoachTips: StateFlow<Set<String>> get() = settingsAndAuditDelegate.dismissedCoachTips
    fun dismissCoachTip(tipKey: String) = settingsAndAuditDelegate.dismissCoachTip(tipKey)
    fun resetCoachTips() = settingsAndAuditDelegate.resetCoachTips()
    val securityAuditEvents: StateFlow<List<SecurityAuditEventEntity>> get() = settingsAndAuditDelegate.securityAuditEvents
    fun logSecurityEvent(category: AuditCategory, severity: AuditSeverity = AuditSeverity.INFO, title: String, detail: String = "") =
        settingsAndAuditDelegate.logAuditEvent(category, severity, title, detail)
    fun clearSecurityAuditTimeline() = settingsAndAuditDelegate.clearSecurityAuditTimeline()
    val cleanableSources: StateFlow<List<SourceCleanupCandidate>> get() = settingsAndAuditDelegate.cleanableSources
    val isScanningCleanable: StateFlow<Boolean> get() = settingsAndAuditDelegate.isScanningCleanable
    val pendingMediaStoreDeleteRequest: StateFlow<Pair<PendingIntent, List<Long>>?> get() = settingsAndAuditDelegate.pendingMediaStoreDeleteRequest
    fun scanCleanableOriginalSources() = settingsAndAuditDelegate.scanCleanableOriginalSources(allMedia.value)
    fun cleanVerifiedOriginalSources(candidates: List<SourceCleanupCandidate>) = settingsAndAuditDelegate.cleanVerifiedOriginalSources(candidates)
    fun onMediaStoreDeleteConfirmed(confirmed: Boolean, affectedIds: List<Long>) = settingsAndAuditDelegate.onMediaStoreDeleteConfirmed(confirmed, affectedIds)
    fun observeMediaBookmarks(mediaId: Long) = settingsAndAuditDelegate.observeMediaBookmarks(mediaId)
    fun addMediaBookmark(mediaId: Long, positionMs: Long, label: String) = settingsAndAuditDelegate.addMediaBookmark(mediaId, positionMs, label)
    fun deleteMediaBookmark(bookmarkId: Long) = settingsAndAuditDelegate.deleteMediaBookmark(bookmarkId)
    fun savePlaybackState(mediaId: Long, positionMs: Long, durationMs: Long, speed: Float, loopMode: Int) =
        settingsAndAuditDelegate.savePlaybackState(mediaId, positionMs, durationMs, speed, loopMode, isIncognito.value)

    // Health, DB diagnostics, reset & metadata backup v1
    val healthReport: StateFlow<VaultHealthReport?> get() = healthAndDbDelegate.healthReport
    val isAuditingHealth: StateFlow<Boolean> get() = healthAndDbDelegate.isAuditingHealth
    val lastRepairResult: StateFlow<VaultRepairResult?> get() = healthAndDbDelegate.lastRepairResult
    fun checkDbIntegrity(): Boolean = healthAndDbDelegate.checkDbIntegrity()
    fun restoreDbBackup(file: File): Boolean = healthAndDbDelegate.restoreDbBackup(file)
    fun exitSafeMode() = healthAndDbDelegate.exitSafeMode()
    fun runVaultHealthCheck() = healthAndDbDelegate.runVaultHealthCheck(allMedia.value, trashMedia.value, trashRetentionDays.value)
    fun repairVaultHealthIssues() = healthAndDbDelegate.repairVaultHealthIssues(allMedia.value, trashMedia.value, trashRetentionDays.value)
    fun safeResetApp() { healthAndDbDelegate.safeResetApp { lockVault() } }
    fun exportMetadataBackup(destUri: Uri) {
        val playRecords = playbackMemory.value.values.map { PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs) }
        healthAndDbDelegate.exportMetadataBackup(destUri, allMedia.value, allFolders.value, playRecords, settingsAndAuditDelegate.currentSettingsSnapshot())
    }
    fun importMetadataBackup(srcUri: Uri) = healthAndDbDelegate.importMetadataBackup(srcUri, allMedia.value, settingsAndAuditDelegate)

    // Selection & Media Operations
    fun toggleItemSelection(id: Long) {
        val current = _selectedItemIds.value.toMutableSet()
        if (!current.add(id)) current.remove(id)
        _selectedItemIds.value = current
    }
    fun clearSelection() { _selectedItemIds.value = emptySet() }
    fun selectAll() { _selectedItemIds.value = filteredMedia.value.map { it.id }.toSet() }
    fun deleteSelectedItems() = mediaOpsDelegate.deleteSelectedItems(allMedia.value)
    fun restoreSelectedFromTrash() = mediaOpsDelegate.restoreSelectedFromTrash(trashMedia.value)
    fun permanentlyDeleteSelected(secureShred: Boolean = false) = mediaOpsDelegate.permanentlyDeleteSelected(trashMedia.value, secureShred)
    fun batchMoveSelected(folderName: String) = mediaOpsDelegate.batchMoveSelected(folderName)
    fun batchFavoriteSelected(isFav: Boolean) = mediaOpsDelegate.batchFavoriteSelected(isFav)
    fun saveRedactedPhoto(originalItem: VaultMediaItem, bitmap: Bitmap, onSaved: (Long) -> Unit) = mediaOpsDelegate.saveRedactedPhoto(originalItem, bitmap, onSaved)
    fun saveVoiceNote(file: File, title: String) = mediaOpsDelegate.saveVoiceNote(file, title)
    fun sanitizePhoto(item: VaultMediaItem, onDone: (Boolean) -> Unit) = mediaOpsDelegate.sanitizePhoto(item, onDone)
    fun batchRenameSelected(pairs: List<Pair<VaultMediaItem, String>>) = mediaOpsDelegate.batchRenameSelected(pairs)
    fun savePlaybackPosition(mediaId: Long, positionMs: Long, durationMs: Long) = mediaOpsDelegate.savePlaybackPosition(mediaId, positionMs, durationMs)
    fun clearPlaybackPosition(mediaId: Long) = mediaOpsDelegate.clearPlaybackPosition(mediaId)
    fun refreshNoMediaStatus() = mediaOpsDelegate.refreshNoMediaStatus()
    fun ensureNoMedia() = mediaOpsDelegate.ensureNoMedia()
    fun setVaultFolder(uri: Uri) { repository.setVaultFolderUri(uri); refreshNoMediaStatus(); syncFolder() }
    fun syncFolder() = mediaOpsDelegate.syncFolder()
    fun importMedia(uris: List<Uri>, isMove: Boolean) = mediaOpsDelegate.importMedia(uris, isMove)
    fun dismissImportDialog() { _importProgress.value = null }
    fun deleteItem(item: VaultMediaItem) = mediaOpsDelegate.deleteItem(item)
    fun restoreItemFromTrash(item: VaultMediaItem) = mediaOpsDelegate.restoreItemFromTrash(item)
    fun permanentDeleteItem(item: VaultMediaItem, secureShred: Boolean = false) = mediaOpsDelegate.permanentDeleteItem(item, secureShred)
    fun emptyTrash(secureShred: Boolean = false) = mediaOpsDelegate.emptyTrash(secureShred)
    fun restoreMedia(item: VaultMediaItem, destinationUri: Uri, deleteFromVault: Boolean) = mediaOpsDelegate.restoreMedia(item, destinationUri, deleteFromVault)
    fun toggleFavorite(item: VaultMediaItem) = mediaOpsDelegate.toggleFavorite(item)
    fun updatePlaybackPosition(id: Long, positionMs: Long) = mediaOpsDelegate.updatePlaybackPosition(id, positionMs)
    fun updateItemTags(itemId: Long, tags: List<String>) = mediaOpsDelegate.updateItemTags(itemId, tags)
    fun updateTagsForSelected(tags: List<String>) = mediaOpsDelegate.updateTagsForSelected(tags)
    fun setActiveAudio(item: VaultMediaItem?) { _activeAudioItem.value = item; _isAudioPlaying.value = item != null }
    fun toggleAudioPlayback() { _isAudioPlaying.value = !_isAudioPlaying.value }

    // Albums, Downloads, EXIF, Migration & Passphrase Backups
    val unlockedAlbumFolders: StateFlow<Set<String>> get() = securityAndBackupDelegate.unlockedAlbumFolders
    val browserDownloadState: StateFlow<BrowserDownloadState?> get() = securityAndBackupDelegate.browserDownloadState
    val browserDownloadHistory: StateFlow<List<BrowserDownloadHistoryItem>> get() = securityAndBackupDelegate.browserDownloadHistory
    val encryptedMigrationProgress: StateFlow<EncryptedMigrationProgress?> get() = securityAndBackupDelegate.encryptedMigrationProgress
    val backupProgress: StateFlow<BackupProgressState?> get() = backupDelegate.backupProgress
    fun clearBrowserDownloadHistory() = securityAndBackupDelegate.clearBrowserDownloadHistory()
    fun setPreferEncryptedInternalVault(enabled: Boolean) {
        securityManager.preferEncryptedInternalVault = enabled
        _preferEncryptedInternalVault.value = enabled
        messenger.show(if (enabled) "AES-256-GCM internal vault enabled" else "SAF linked folder mode selected")
    }
    fun migrateUnencryptedToEncryptedVault() { if (!isDecoyActive.value) securityAndBackupDelegate.migrateUnencryptedToEncryptedVault() }
    fun createNestedAlbum(parentFolder: String?, leafName: String, iconKey: String, accentHex: Long, isPinned: Boolean) {
        if (!isDecoyActive.value) securityAndBackupDelegate.createNestedAlbum(parentFolder, leafName, iconKey, accentHex, isPinned)
    }
    fun setAlbumPinLock(folderName: String, pin: String) { if (!isDecoyActive.value) securityAndBackupDelegate.setAlbumPinLock(folderName, pin) }
    fun clearAlbumPinLock(folderName: String) { if (!isDecoyActive.value) securityAndBackupDelegate.clearAlbumPinLock(folderName) }
    fun verifyAndUnlockAlbum(album: VaultAlbumEntity, pin: String) = securityAndBackupDelegate.verifyAndUnlockAlbum(album, pin)
    fun lockAlbumNow(folderName: String) = securityAndBackupDelegate.lockAlbumNow(folderName)
    fun startStreamingBrowserDownload(url: String, fileName: String, mimeType: String, folderName: String, encryptInternal: Boolean, stripExifIfImage: Boolean) {
        if (!isDecoyActive.value) securityAndBackupDelegate.startStreamingBrowserDownload(url, fileName, mimeType, folderName, encryptInternal, stripExifIfImage)
    }
    fun cancelStreamingBrowserDownload() = securityAndBackupDelegate.cancelStreamingBrowserDownload()
    suspend fun inspectSelectedPhotosExif(items: List<VaultMediaItem>): BatchExifInspection = securityAndBackupDelegate.inspectSelectedExif(items)
    fun scrubSelectedPhotosExif(items: List<VaultMediaItem>) {
        if (isDecoyActive.value) return
        securityAndBackupDelegate.scrubSelectedExif(items) {
            _selectedItemIds.value = emptySet()
            logSecurityEvent(AuditCategory.HYGIENE, title = "Stripped EXIF location tags", detail = "Sanitized ${items.size} photo(s)")
        }
    }
    suspend fun inspectBackupNeedsPassphrase(srcUri: Uri): Boolean = backupDelegate.inspectBackupNeedsPassphrase(srcUri)
    suspend fun inspectBackupFormat(srcUri: Uri): BackupFormat = backupDelegate.inspectBackupFormat(srcUri)
    fun cancelBackupTransfer() = backupDelegate.cancelBackupTransfer()
    fun exportPassphraseBackup(destUri: Uri, passphrase: String, includeWalletAndBookmarks: Boolean) {
        if (isDecoyActive.value) return
        val playRecords = playbackMemory.value.values.map { PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs) }
        backupDelegate.exportPassphraseBackup(destUri, passphrase, includeWalletAndBookmarks, allMedia.value, allFolders.value, playRecords, settingsAndAuditDelegate.currentSettingsSnapshot(), walletEntries.value, browserBookmarks.value)
        logSecurityEvent(AuditCategory.BACKUP, title = "Exported passphrase backup (.vbk2)", detail = "${allMedia.value.size} indexed item(s)")
    }
    fun exportPortableVaultPack(destUri: Uri, passphrase: String, includeWalletAndBookmarks: Boolean) {
        if (isDecoyActive.value) return
        val playRecords = playbackMemory.value.values.map { PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs) }
        backupDelegate.exportPortableVaultPack(destUri, passphrase, includeWalletAndBookmarks, allMedia.value, allFolders.value, playRecords, settingsAndAuditDelegate.currentSettingsSnapshot(), walletEntries.value, browserBookmarks.value)
        logSecurityEvent(AuditCategory.BACKUP, title = "Exported portable .vaultpack archive", detail = "${allMedia.value.size} item(s) encrypted with passphrase")
    }
    fun importPassphraseBackup(srcUri: Uri, passphrase: String?) {
        if (isDecoyActive.value) { messenger.show("Nothing to restore in this backup"); return }
        backupDelegate.importPassphraseBackup(srcUri, passphrase, allMedia.value, settingsAndAuditDelegate::applyRestoredSettings) {
            notesAndMiniAppsDelegate.refreshUnlockedNoteIndex()
        }
        logSecurityEvent(AuditCategory.BACKUP, title = "Restored encrypted backup", detail = srcUri.lastPathSegment.orEmpty())
    }

    // Paging, Shares, Duplicates, Notes, Wallet, Camera & Browser Bookmarks
    val pagedMediaWindow: StateFlow<List<VaultMediaItem>> get() = mediaLibraryDelegate.pagedMediaWindow
    val totalActiveMediaCount: StateFlow<Int> get() = mediaLibraryDelegate.totalActiveMediaCount
    val hasMoreMedia: StateFlow<Boolean> get() = mediaLibraryDelegate.hasMoreMedia
    val pendingShareImport: StateFlow<PendingShareImport?> get() = mediaLibraryDelegate.pendingShareImport
    val duplicateFinder: DuplicateFinder get() = mediaLibraryDelegate.duplicateFinder
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> get() = mediaLibraryDelegate.duplicateGroups
    val isScanningDuplicates: StateFlow<Boolean> get() = mediaLibraryDelegate.isScanningDuplicates
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> get() = mediaLibraryDelegate.duplicateScanProgress
    val notePlaintextCache: StateFlow<Map<Long, String>> get() = notesAndMiniAppsDelegate.notePlaintextCache
    fun loadNextMediaPage() = mediaLibraryDelegate.loadNextMediaPage()
    fun resetMediaPageWindow() = mediaLibraryDelegate.resetMediaPageWindow()
    fun queueIncomingShare(uris: List<Uri>, sharedText: String?, sharedSubject: String?, mimeType: String) =
        mediaLibraryDelegate.queueIncomingShare(uris, sharedText, sharedSubject, mimeType)
    fun dismissPendingShare() = mediaLibraryDelegate.dismissPendingShare()
    fun commitPendingShare(folderName: String, stripExifPhotos: Boolean) =
        mediaLibraryDelegate.commitPendingShare(folderName, stripExifPhotos, { _importProgress.value = it }) {
            notesAndMiniAppsDelegate.refreshUnlockedNoteIndex()
        }
    fun saveTrimmedVideoClip(originalItem: VaultMediaItem, startMs: Long, endMs: Long, clipName: String) =
        mediaLibraryDelegate.saveTrimmedVideoClip(originalItem, startMs, endMs, clipName)
    fun scanDuplicates() = mediaLibraryDelegate.scanDuplicates()
    fun cancelDuplicateScan() = mediaLibraryDelegate.cancelDuplicateScan()
    fun moveDuplicatesToTrash(itemIds: List<Long>) = mediaLibraryDelegate.moveDuplicatesToTrash(itemIds)
    fun autoResolveAllKeepOldest() = mediaLibraryDelegate.autoResolveAllKeepOldest()
    fun createNote(title: String, content: String, folder: String = "Default") = notesAndMiniAppsDelegate.createNote(title, content, folder)
    fun updateNote(id: Long, title: String, content: String) = notesAndMiniAppsDelegate.updateNote(id, title, content)
    fun saveWalletEntry(id: Long = 0L, title: String, category: WalletCategory, usernameOrHint: String, payload: SecretWalletPayload, isFavorite: Boolean = false) =
        notesAndMiniAppsDelegate.saveWalletEntry(id, title, category, usernameOrHint, payload, isFavorite)
    fun saveBatchTotpEntries(configs: List<TotpConfig>) {
        if (configs.isEmpty()) return
        notesAndMiniAppsDelegate.saveBatchTotpEntries(configs)
        logSecurityEvent(AuditCategory.HYGIENE, title = "Batch imported ${configs.size} 2FA token(s)", detail = "Sealed otpauth-migration batch into Secret Wallet")
    }
    fun rotateWalletPassword(entry: SecretWalletEntry, newSecret: String) {
        notesAndMiniAppsDelegate.rotateWalletPassword(entry, newSecret)
        logSecurityEvent(AuditCategory.HYGIENE, title = "Rotated Secret Wallet password", detail = entry.title)
    }
    fun toggleWalletFavorite(entry: SecretWalletEntry) = notesAndMiniAppsDelegate.toggleWalletFavorite(entry)
    fun deleteWalletEntry(entry: SecretWalletEntry) = notesAndMiniAppsDelegate.deleteWalletEntry(entry)
    fun upsertAlbumMetadata(folderName: String, iconKey: String, accentHex: Long, isPinned: Boolean) =
        notesAndMiniAppsDelegate.upsertAlbumMetadata(folderName, iconKey, accentHex, isPinned)
    fun toggleAlbumPin(folderName: String) = notesAndMiniAppsDelegate.toggleAlbumPin(folderName)
    fun saveCameraPhoto(bitmap: Bitmap, isScanEnhancement: Boolean, onSaved: (Long) -> Unit = {}) =
        notesAndMiniAppsDelegate.saveCameraPhoto(bitmap, isScanEnhancement, onSaved)
    fun saveDocumentScanPdf(pages: List<Bitmap>, title: String, onSaved: (Long) -> Unit = {}) =
        notesAndMiniAppsDelegate.saveDocumentScanPdf(pages, title, onSaved)
    fun saveBrowserDownloadToVault(fileName: String, mimeType: String, bytes: ByteArray) =
        notesAndMiniAppsDelegate.saveBrowserDownloadToVault(fileName, mimeType, bytes)
    fun toggleBrowserBookmark(title: String, url: String) = notesAndMiniAppsDelegate.toggleBrowserBookmark(title, url, browserBookmarks.value)
    fun deleteBrowserBookmark(bookmark: BrowserBookmarkEntity) = notesAndMiniAppsDelegate.deleteBrowserBookmark(bookmark)
}
