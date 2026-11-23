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
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupData
import com.example.data.backup.PlaybackPositionRecord
import com.example.core.Outcome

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

    val securityManager = PinSecurityManager(application)
    val miniAppStateStore = com.example.data.prefs.MiniAppStateStore(application)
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
    val healthAuditor = com.example.data.health.VaultHealthAuditor(application, database.mediaDao(), repository)
    val storageWatcher = com.example.data.storage.StorageWatcher(
        application,
        viewModelScope,
        roots = {
            val uriStr = securityManager.vaultFolderUri
            if (uriStr != null) listOf(android.net.Uri.parse(uriStr)) else emptyList()
        }
    )

    // --- Cycle 4: Global Retryable Error State, Health Audit, Storage Breakdown, Saved Filter Views, Quick Lock Timer ---
    private val _errorBanner = MutableStateFlow<com.example.data.health.VaultBannerError?>(null)
    val errorBanner: StateFlow<com.example.data.health.VaultBannerError?> = _errorBanner.asStateFlow()
    private var pendingRetryAction: (() -> Unit)? = null

    fun reportError(
        title: String,
        message: String,
        category: com.example.data.health.ErrorCategory = com.example.data.health.ErrorCategory.GENERAL,
        showHealthShortcut: Boolean = false,
        retryAction: (() -> Unit)? = null
    ) {
        com.example.core.DiagLog.e("error", "$title: $message")
        pendingRetryAction = retryAction
        _errorBanner.value = com.example.data.health.VaultBannerError(
            id = System.currentTimeMillis(),
            title = title,
            message = message,
            category = category,
            canRetry = retryAction != null,
            showHealthShortcut = showHealthShortcut
        )
    }

    fun retryLastError() {
        val action = pendingRetryAction
        pendingRetryAction = null
        _errorBanner.value = null
        action?.invoke()
    }

    fun dismissError() {
        pendingRetryAction = null
        _errorBanner.value = null
    }

    private val _autoLockSecondsFlow = MutableStateFlow(securityManager.autoLockSeconds)
    val autoLockSecondsFlow: StateFlow<Int> = _autoLockSecondsFlow.asStateFlow()

    fun setQuickAutoLockSeconds(seconds: Int) {
        securityManager.autoLockSeconds = seconds
        _autoLockSecondsFlow.value = seconds
        val label = when (seconds) {
            PinSecurityManager.AUTO_LOCK_IMMEDIATE -> "Immediate on exit"
            PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> "When app closes"
            in 1..59 -> "${seconds}s timer"
            else -> "${seconds / 60}m timer"
        }
        messenger.show("Privacy lock set: $label")
    }

    private val _isDecoyActive = MutableStateFlow(securityManager.isDecoySessionActive)
    val isDecoyActive: StateFlow<Boolean> = _isDecoyActive.asStateFlow()

    val unseenIntruderCount: StateFlow<Int> = combine(database.intruderEventDao().getUnseenCount(), _isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allIntruderEvents: StateFlow<List<IntruderEventEntity>> = combine(database.intruderEventDao().getAllEvents(), _isDecoyActive) { events, isDecoy ->
        if (isDecoy) emptyList() else events
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
                DisguiseMode.WEATHER -> Screen.WeatherCover
                DisguiseMode.CLOCK -> Screen.ClockCover
                else -> Screen.SimCover
            }
        }
    )
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(VaultTab.PHOTOS)
    val selectedTab: StateFlow<VaultTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _ftsMatchedIds = MutableStateFlow<Set<Long>?>(null)
    private var ftsSearchJob: kotlinx.coroutines.Job? = null

    private val _preferEncryptedInternalVault = MutableStateFlow(securityManager.preferEncryptedInternalVault)
    val preferEncryptedInternalVault: StateFlow<Boolean> = _preferEncryptedInternalVault.asStateFlow()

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

    // Masonry vs Uniform Grid layout
    private val _isMasonryGrid = MutableStateFlow(false)
    val isMasonryGrid: StateFlow<Boolean> = _isMasonryGrid.asStateFlow()

    fun toggleMasonryGrid() {
        _isMasonryGrid.value = !_isMasonryGrid.value
    }

    // Dynamic Obsidian Palette
    private val _activePalette = MutableStateFlow(com.example.ui.theme.VaultPalette.fromId(securityManager.activePaletteId))
    val activePalette: StateFlow<com.example.ui.theme.VaultPalette> = _activePalette.asStateFlow()

    fun selectPalette(palette: com.example.ui.theme.VaultPalette) {
        _activePalette.value = palette
        securityManager.activePaletteId = palette.id
    }

    private val _themeMode = MutableStateFlow(com.example.ui.theme.ThemeMode.fromId(securityManager.themeModeId))
    val themeMode: StateFlow<com.example.ui.theme.ThemeMode> = _themeMode.asStateFlow()

    fun selectThemeMode(mode: com.example.ui.theme.ThemeMode) {
        _themeMode.value = mode
        securityManager.themeModeId = mode.id
    }

    private val _coverThemePolicy = MutableStateFlow(com.example.ui.theme.CoverThemePolicy.fromId(securityManager.coverThemePolicyId))
    val coverThemePolicy: StateFlow<com.example.ui.theme.CoverThemePolicy> = _coverThemePolicy.asStateFlow()

    fun selectCoverThemePolicy(policy: com.example.ui.theme.CoverThemePolicy) {
        _coverThemePolicy.value = policy
        securityManager.coverThemePolicyId = policy.id
    }

    private val _typographyStyle = MutableStateFlow(com.example.ui.theme.TypographyStyle.fromId(securityManager.typographyStyleId))
    val typographyStyle: StateFlow<com.example.ui.theme.TypographyStyle> = _typographyStyle.asStateFlow()

    fun selectTypographyStyle(style: com.example.ui.theme.TypographyStyle) {
        _typographyStyle.value = style
        securityManager.typographyStyleId = style.id
    }

    private val _highContrastDaylight = MutableStateFlow(securityManager.isHighContrastDaylightEnabled)
    val highContrastDaylight: StateFlow<Boolean> = _highContrastDaylight.asStateFlow()

    fun setHighContrastDaylight(enabled: Boolean) {
        _highContrastDaylight.value = enabled
        securityManager.isHighContrastDaylightEnabled = enabled
    }

    private val _darkSurfaceStyle = MutableStateFlow(com.example.ui.theme.DarkSurfaceStyle.fromId(securityManager.darkSurfaceStyleId))
    val darkSurfaceStyle: StateFlow<com.example.ui.theme.DarkSurfaceStyle> = _darkSurfaceStyle.asStateFlow()

    fun selectDarkSurfaceStyle(style: com.example.ui.theme.DarkSurfaceStyle) {
        _darkSurfaceStyle.value = style
        securityManager.darkSurfaceStyleId = style.id
    }

    private val _lightSurfaceStyle = MutableStateFlow(com.example.ui.theme.LightSurfaceStyle.fromId(securityManager.lightSurfaceStyleId))
    val lightSurfaceStyle: StateFlow<com.example.ui.theme.LightSurfaceStyle> = _lightSurfaceStyle.asStateFlow()

    fun selectLightSurfaceStyle(style: com.example.ui.theme.LightSurfaceStyle) {
        _lightSurfaceStyle.value = style
        securityManager.lightSurfaceStyleId = style.id
    }

    private val _textScalePreset = MutableStateFlow(com.example.ui.theme.TextScalePreset.fromId(securityManager.textScalePresetId))
    val textScalePreset: StateFlow<com.example.ui.theme.TextScalePreset> = _textScalePreset.asStateFlow()

    fun selectTextScalePreset(preset: com.example.ui.theme.TextScalePreset) {
        _textScalePreset.value = preset
        securityManager.textScalePresetId = preset.id
    }

    private val _scheduleStartMinutes = MutableStateFlow(securityManager.scheduleStartMinutes)
    val scheduleStartMinutes: StateFlow<Int> = _scheduleStartMinutes.asStateFlow()

    private val _scheduleEndMinutes = MutableStateFlow(securityManager.scheduleEndMinutes)
    val scheduleEndMinutes: StateFlow<Int> = _scheduleEndMinutes.asStateFlow()

    fun setDarkScheduleWindow(startMinutes: Int, endMinutes: Int) {
        val normStart = ((startMinutes % 1440) + 1440) % 1440
        val normEnd = ((endMinutes % 1440) + 1440) % 1440
        _scheduleStartMinutes.value = normStart
        _scheduleEndMinutes.value = normEnd
        securityManager.scheduleStartMinutes = normStart
        securityManager.scheduleEndMinutes = normEnd
    }

    private val _ambientTintEnabled = MutableStateFlow(securityManager.isAmbientTintEnabled)
    val ambientTintEnabled: StateFlow<Boolean> = _ambientTintEnabled.asStateFlow()

    fun setAmbientTintEnabled(enabled: Boolean) {
        _ambientTintEnabled.value = enabled
        securityManager.isAmbientTintEnabled = enabled
    }

    // Cycle 3: OLED Extra-Dim, Per-Cover Polarity, Icon Style, Dashboard Greeting, Trash Retention, Coach Tips
    private val _oledExtraDimPercent = MutableStateFlow(securityManager.oledExtraDimPercent)
    val oledExtraDimPercent: StateFlow<Float> = _oledExtraDimPercent.asStateFlow()

    fun setOledExtraDimPercent(percent: Float) {
        val clamped = percent.coerceIn(0f, 0.65f)
        _oledExtraDimPercent.value = clamped
        securityManager.oledExtraDimPercent = clamped
    }

    private val _perCoverPolicies = MutableStateFlow(
        securityManager.getAllPerCoverThemePolicyIds()
            .mapValues { (_, id) -> com.example.ui.theme.CoverThemePolicy.fromId(id) }
    )
    val perCoverPolicies: StateFlow<Map<DisguiseMode, com.example.ui.theme.CoverThemePolicy>> =
        _perCoverPolicies.asStateFlow()

    fun setPerCoverPolicy(mode: DisguiseMode, policy: com.example.ui.theme.CoverThemePolicy?) {
        securityManager.setPerCoverThemePolicyId(mode, policy?.id)
        _perCoverPolicies.value = securityManager.getAllPerCoverThemePolicyIds()
            .mapValues { (_, id) -> com.example.ui.theme.CoverThemePolicy.fromId(id) }
    }

    private val _disguiseIconStyleId = MutableStateFlow(securityManager.disguiseIconStyleId)
    val disguiseIconStyleId: StateFlow<String> = _disguiseIconStyleId.asStateFlow()

    fun selectDisguiseIconStyle(mode: DisguiseMode?) {
        val styleId = mode?.name ?: ""
        securityManager.disguiseIconStyleId = styleId
        _disguiseIconStyleId.value = styleId
        val targetMode = mode ?: securityManager.disguiseMode
        com.example.security.DisguiseLauncherManager.applyDisguise(getApplication(), targetMode)
    }

    private val _dashboardGreeting = MutableStateFlow(securityManager.dashboardGreeting)
    val dashboardGreeting: StateFlow<String> = _dashboardGreeting.asStateFlow()

    fun setDashboardGreeting(greeting: String) {
        val clean = greeting.trim().ifBlank { "Private Safe" }.take(36)
        securityManager.dashboardGreeting = clean
        _dashboardGreeting.value = clean
    }

    private val _trashRetentionDays = MutableStateFlow(securityManager.trashRetentionDays)
    val trashRetentionDays: StateFlow<Int> = _trashRetentionDays.asStateFlow()

    fun setTrashRetentionDays(days: Int) {
        val safe = days.coerceIn(1, 90)
        securityManager.trashRetentionDays = safe
        _trashRetentionDays.value = safe
        viewModelScope.launch {
            try {
                repository.purgeOldTrash(safe)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("trash", "Purge failed on retention change: ${e.javaClass.simpleName}")
            }
        }
    }

    private val _dismissedCoachTips = MutableStateFlow(securityManager.dismissedCoachTips)
    val dismissedCoachTips: StateFlow<Set<String>> = _dismissedCoachTips.asStateFlow()

    fun dismissCoachTip(tipKey: String) {
        securityManager.dismissCoachTip(tipKey)
        _dismissedCoachTips.value = securityManager.dismissedCoachTips
    }

    fun resetCoachTips() {
        securityManager.resetCoachTips()
        _dismissedCoachTips.value = emptySet()
    }

    // Secret Wallet entries (strictly hidden / empty in Decoy mode)
    val walletEntries: StateFlow<List<com.example.data.model.SecretWalletEntry>> = combine(
        database.secretWalletDao().getAllEntries(),
        _isDecoyActive
    ) { entries, isDecoy ->
        if (isDecoy) emptyList() else entries
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Custom Album metadata
    val albumMetadata: StateFlow<Map<String, com.example.data.model.VaultAlbumEntity>> = combine(
        database.albumDao().getAllAlbums(),
        _isDecoyActive
    ) { albums, isDecoy ->
        if (isDecoy) emptyMap() else albums.associateBy { it.folderName }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Distinct user-created tags across vault media
    val allUserTags: StateFlow<List<String>> = combine(
        repository.allMedia,
        _isDecoyActive
    ) { media, isDecoy ->
        if (isDecoy) emptyList()
        else media.flatMap { it.parsedUserTags() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Global Search modal sheet state + query
    private val _showGlobalSearch = MutableStateFlow(false)
    val showGlobalSearch: StateFlow<Boolean> = _showGlobalSearch.asStateFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    fun setShowGlobalSearch(show: Boolean) {
        _showGlobalSearch.value = show
        if (!show) _globalSearchQuery.value = ""
    }

    fun setGlobalSearchQuery(q: String) {
        _globalSearchQuery.value = q
    }

    // Browser session epoch incremented on lock to guarantee incognito wipe
    private val _browserSessionEpoch = MutableStateFlow(0L)
    val browserSessionEpoch: StateFlow<Long> = _browserSessionEpoch.asStateFlow()

    // Private Browser persistent bookmarks (hidden in Decoy mode)
    val browserBookmarks: StateFlow<List<com.example.data.model.BrowserBookmarkEntity>> = combine(
        database.browserBookmarkDao().getAllBookmarks(),
        _isDecoyActive
    ) { list, isDecoy ->
        if (isDecoy) emptyList() else list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Browser launch/autofill bridge from Secret Wallet (unlocked session only)
    data class BrowserCredentialFill(
        val title: String,
        val username: String,
        val password: String,
        val url: String
    )

    private val _pendingBrowserUrl = MutableStateFlow<String?>(null)
    val pendingBrowserUrl: StateFlow<String?> = _pendingBrowserUrl.asStateFlow()

    private val _pendingBrowserCredential = MutableStateFlow<BrowserCredentialFill?>(null)
    val pendingBrowserCredential: StateFlow<BrowserCredentialFill?> = _pendingBrowserCredential.asStateFlow()

    fun openUrlInPrivateBrowser(url: String, credential: BrowserCredentialFill? = null) {
        if (_isDecoyActive.value) return
        val normalized = when {
            url.startsWith("http://", true) || url.startsWith("https://", true) -> url
            url.contains(".") -> "https://$url"
            else -> "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(url, "UTF-8")}"
        }
        _pendingBrowserUrl.value = normalized
        _pendingBrowserCredential.value = credential
        navigateTo(Screen.PrivateBrowser)
    }

    fun consumePendingBrowserUrl(): String? {
        val url = _pendingBrowserUrl.value
        _pendingBrowserUrl.value = null
        return url
    }

    fun consumePendingBrowserCredential(): BrowserCredentialFill? {
        val cred = _pendingBrowserCredential.value
        _pendingBrowserCredential.value = null
        return cred
    }

    // Disguise shortcut / widget deep action (stays inside disguise cover, never bypasses auth)
    private val _pendingCoverAction = MutableStateFlow<String?>(null)
    val pendingCoverAction: StateFlow<String?> = _pendingCoverAction.asStateFlow()

    fun setPendingCoverAction(action: String?) {
        _pendingCoverAction.value = action
    }

    fun consumePendingCoverAction(): String? {
        val action = _pendingCoverAction.value
        _pendingCoverAction.value = null
        return action
    }

    fun copySensitive(label: String, secret: String) {
        val timeout = securityManager.clipboardClearSeconds
        com.example.security.SensitiveClipboardManager.copySensitive(
            context = getApplication(),
            label = label,
            secret = secret,
            timeoutSeconds = timeout
        )
        val suffix = if (timeout > 0) " (auto-clears in ${timeout}s)" else ""
        messenger.show("Copied $label$suffix")
    }

    // Quick filter chip: ALL, FAVORITES, LARGE, RECENT, or TAG:<name>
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

    val allFolders: StateFlow<List<String>> = combine(repository.allFolders, _isDecoyActive) { folders, isDecoy ->
        if (isDecoy) listOf("Default") else folders
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMedia: StateFlow<List<VaultMediaItem>> = combine(repository.allMedia, _isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashMedia: StateFlow<List<VaultMediaItem>> = combine(repository.trashMedia, _isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashCount: StateFlow<Int> = combine(repository.trashCount, _isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val savedFilterViews: StateFlow<List<com.example.data.model.SavedFilterViewEntity>> = combine(
        database.savedFilterViewDao().getAllViews(),
        _isDecoyActive
    ) { list, isDecoy ->
        if (isDecoy) emptyList() else list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageBreakdown: StateFlow<com.example.data.health.StorageBreakdown> = combine(
        allMedia,
        trashMedia
    ) { active, trash ->
        val (freeBytes, totalBytes) = com.example.data.health.VaultHealthAuditor.readDeviceStorageStats()
        com.example.data.health.StorageAnalyzerCalculator.compute(
            activeMedia = active,
            trashMedia = trash,
            deviceFreeBytes = freeBytes,
            deviceTotalBytes = totalBytes
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        com.example.data.health.StorageBreakdown()
    )

    private val _healthReport = MutableStateFlow<com.example.data.health.VaultHealthReport?>(null)
    val healthReport: StateFlow<com.example.data.health.VaultHealthReport?> = _healthReport.asStateFlow()

    private val _isAuditingHealth = MutableStateFlow(false)
    val isAuditingHealth: StateFlow<Boolean> = _isAuditingHealth.asStateFlow()

    private val _lastRepairResult = MutableStateFlow<com.example.data.health.VaultRepairResult?>(null)
    val lastRepairResult: StateFlow<com.example.data.health.VaultRepairResult?> = _lastRepairResult.asStateFlow()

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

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
        if (clean.isBlank() || _isDecoyActive.value) return
        viewModelScope.launch {
            try {
                database.savedFilterViewDao().insert(
                    com.example.data.model.SavedFilterViewEntity(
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
                    title = "Could not save filter view",
                    message = e.message ?: "Database write failed.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { saveCurrentFilterView(name) }
            }
        }
    }

    fun applySavedFilterView(view: com.example.data.model.SavedFilterViewEntity) {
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
        viewModelScope.launch {
            try {
                database.savedFilterViewDao().deleteById(id)
            } catch (e: Exception) {
                reportError(
                    title = "Failed removing saved view",
                    message = e.message ?: "Could not delete filter preset.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                )
            }
        }
    }

    fun runVaultHealthCheck() {
        if (_isAuditingHealth.value) return
        viewModelScope.launch {
            _isAuditingHealth.value = true
            _lastRepairResult.value = null
            try {
                val dbOk = checkDbIntegrity()
                val report = healthAuditor.audit(
                    activeMedia = allMedia.value,
                    trashMedia = trashMedia.value,
                    retentionDays = _trashRetentionDays.value,
                    dbIntegrityOk = dbOk
                )
                _healthReport.value = report
            } catch (e: Exception) {
                reportError(
                    title = "Health scan failed",
                    message = e.message ?: "Unable to inspect vault integrity.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { runVaultHealthCheck() }
            } finally {
                _isAuditingHealth.value = false
            }
        }
    }

    fun repairVaultHealthIssues() {
        val current = _healthReport.value ?: return
        if (_isAuditingHealth.value) return
        viewModelScope.launch {
            _isAuditingHealth.value = true
            try {
                val result = healthAuditor.repair(current, _trashRetentionDays.value)
                _lastRepairResult.value = result
                _hasNoMedia.value = repository.checkNoMediaStatus()
                val dbOk = checkDbIntegrity()
                _healthReport.value = healthAuditor.audit(
                    activeMedia = allMedia.value,
                    trashMedia = trashMedia.value,
                    retentionDays = _trashRetentionDays.value,
                    dbIntegrityOk = dbOk
                )
                messenger.show("Repaired ${result.removedBrokenEntries} broken record(s)")
            } catch (e: Exception) {
                reportError(
                    title = "Health repair failed",
                    message = e.message ?: "Could not repair vault issues.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { repairVaultHealthIssues() }
            } finally {
                _isAuditingHealth.value = false
            }
        }
    }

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
            try {
                val finished = ResumePolicy.shouldMarkFinished(positionMs, durationMs)
                val entity = PlaybackMemoryEntity(
                    mediaId = mediaId,
                    positionMs = if (finished) 0L else positionMs,
                    durationMs = durationMs,
                    finished = finished,
                    updatedAt = System.currentTimeMillis()
                )
                database.playbackMemoryDao().upsert(entity)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("playback", "Failed saving resume point: ${e.javaClass.simpleName}")
            }
        }
    }

    fun clearPlaybackPosition(mediaId: Long) {
        viewModelScope.launch {
            try {
                database.playbackMemoryDao().delete(mediaId)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("playback", "Failed clearing resume point: ${e.javaClass.simpleName}")
            }
        }
    }

    val backupManager by lazy { BackupManager(getApplication<Application>().contentResolver) }

    val securityAndBackupDelegate by lazy {
        VaultSecurityAndBackupDelegate(
            context = getApplication(),
            scope = viewModelScope,
            database = database,
            repository = repository,
            securityManager = securityManager,
            backupManager = backupManager,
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
        notesAndMiniAppsDelegate.notePlaintextCache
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
            bucketFiltered.filter {
                it.folderName.equals(folder, ignoreCase = true) ||
                    it.folderName.startsWith("$folder/", ignoreCase = true)
            }
        } else {
            bucketFiltered
        }

        val favFiltered = if (favsOnly) {
            folderFiltered.filter { it.isFavorite }
        } else {
            folderFiltered
        }

        val chipFiltered = when {
            filterChip == "FAVORITES" -> favFiltered.filter { it.isFavorite }
            filterChip == "LARGE" -> favFiltered.filter { it.fileSizeBytes > 50L * 1024 * 1024 }
            filterChip.startsWith("TAG:") -> {
                val tag = filterChip.removePrefix("TAG:")
                favFiltered.filter { com.example.data.model.SmartTagEngine.matchesFilter(it, tag) }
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
                    com.example.data.model.SmartTagEngine.matchesFilter(item, parsed.text)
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
        com.example.security.EphemeralShareBridge.purgeAll(getApplication())
        storageWatcher.start()
        refreshNoMediaStatus()
        viewModelScope.launch {
            try {
                repository.reconcilePendingOperations()
                repository.purgeOldTrash(_trashRetentionDays.value)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Startup maintenance failed",
                    message = e.message ?: "Could not finish background vault housekeeping.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        storageWatcher.stop()
    }

    fun checkDbIntegrity(): Boolean {
        return try {
            val db = database.openHelper.readableDatabase
            val ok = dbGuard.integrityOk(db)
            com.example.core.DiagLog.i("diagnostics", "DB integrity check: $ok")
            ok
        } catch (e: Exception) {
            com.example.core.DiagLog.e("diagnostics", "DB integrity check threw error", e)
            false
        }
    }

    fun restoreDbBackup(file: java.io.File): Boolean {
        return try {
            database.close()
            val ok = dbGuard.restore(file)
            com.example.core.DiagLog.i("diagnostics", "Restore backup ${file.name}: $ok")
            ok
        } catch (e: Exception) {
            com.example.core.DiagLog.e("diagnostics", "Restore backup failed", e)
            false
        }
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
        ftsSearchJob?.cancel()
        val parsedText = SearchParser.parse(query).text
        if (parsedText.isBlank()) {
            _ftsMatchedIds.value = null
        } else {
            ftsSearchJob = viewModelScope.launch {
                kotlinx.coroutines.delay(45)
                _ftsMatchedIds.value = repository.searchFtsIds(parsedText)
            }
        }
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
            try {
                val itemsToDelete = allMedia.value.filter { idsToDelete.contains(it.id) }
                repository.moveToTrashBatch(itemsToDelete)
                _selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    title = "Move to Recycle Bin failed",
                    message = e.message ?: "Could not move selected items to Recycle Bin.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { deleteSelectedItems() }
            }
        }
    }

    fun restoreSelectedFromTrash() {
        val idsToRestore = _selectedItemIds.value
        if (idsToRestore.isEmpty()) return
        viewModelScope.launch {
            try {
                val items = trashMedia.value.filter { idsToRestore.contains(it.id) }
                repository.restoreFromTrashBatch(items)
                _selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    title = "Restore failed",
                    message = e.message ?: "Could not restore selected items from Recycle Bin.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { restoreSelectedFromTrash() }
            }
        }
    }

    fun permanentlyDeleteSelected(secureShred: Boolean = false) {
        val ids = _selectedItemIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                val items = trashMedia.value.filter { ids.contains(it.id) }
                repository.permanentDeleteBatch(items, secureShred)
                _selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    title = "Permanent delete failed",
                    message = e.message ?: "Could not permanently remove selected items.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { permanentlyDeleteSelected(secureShred) }
            }
        }
    }

    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    fun batchMoveSelected(folderName: String) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.batchMoveToFolder(ids, folderName)
                _selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    title = "Move to album failed",
                    message = e.message ?: "Could not move items into '$folderName'.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { batchMoveSelected(folderName) }
            }
        }
    }

    fun batchFavoriteSelected(isFav: Boolean) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.batchSetFavorite(ids, isFav)
                _selectedItemIds.value = emptySet()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Update favorites failed",
                    message = e.message ?: "Could not update favorite state for selected items.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { batchFavoriteSelected(isFav) }
            }
        }
    }

    fun saveRedactedPhoto(originalItem: VaultMediaItem, bitmap: android.graphics.Bitmap, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                val newId = repository.saveRedactedBitmap(originalItem, bitmap)
                messenger.show("Redacted copy saved to safe")
                onSaved(newId)
            } catch (e: Exception) {
                reportError(
                    title = "Redacted copy failed",
                    message = e.message ?: "Unable to write sanitized image to vault.",
                    category = com.example.data.health.ErrorCategory.MEDIA
                ) { saveRedactedPhoto(originalItem, bitmap, onSaved) }
            }
        }
    }

    fun saveVoiceNote(file: java.io.File, title: String) {
        viewModelScope.launch {
            try {
                repository.saveVoiceNote(file, title)
                messenger.show("Voice note saved to safe")
            } catch (e: Exception) {
                reportError(
                    title = "Voice note save failed",
                    message = e.message ?: "Could not move recording into vault.",
                    category = com.example.data.health.ErrorCategory.MEDIA
                ) { saveVoiceNote(file, title) }
            }
        }
    }

    fun sanitizePhoto(item: VaultMediaItem, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val success = repository.sanitizePhotoExif(item)
                if (success) {
                    messenger.show("GPS & EXIF stripped (Saved clean copy)")
                } else {
                    reportError(
                        title = "EXIF strip failed",
                        message = "Could not create sanitized copy of ${item.fileName}.",
                        category = com.example.data.health.ErrorCategory.MEDIA,
                        showHealthShortcut = true
                    ) { sanitizePhoto(item, onDone) }
                }
                onDone(success)
            } catch (e: Exception) {
                reportError(
                    title = "EXIF strip error",
                    message = e.message ?: "Unexpected image error.",
                    category = com.example.data.health.ErrorCategory.MEDIA,
                    showHealthShortcut = true
                ) { sanitizePhoto(item, onDone) }
                onDone(false)
            }
        }
    }

    fun batchRenameSelected(pairs: List<Pair<VaultMediaItem, String>>) {
        viewModelScope.launch {
            try {
                repository.batchRename(pairs)
                _selectedItemIds.value = emptySet()
                messenger.show("${pairs.size} items renamed")
            } catch (e: Exception) {
                reportError(
                    title = "Batch rename failed",
                    message = e.message ?: "Some filenames could not be updated.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { batchRenameSelected(pairs) }
            }
        }
    }

    val unlockedAlbumFolders: StateFlow<Set<String>> get() = securityAndBackupDelegate.unlockedAlbumFolders
    val browserDownloadState: StateFlow<BrowserDownloadState?> get() = securityAndBackupDelegate.browserDownloadState
    val encryptedMigrationProgress: StateFlow<com.example.data.repository.EncryptedMigrationProgress?>
        get() = securityAndBackupDelegate.encryptedMigrationProgress
    val backupProgress: StateFlow<BackupProgressState?> get() = securityAndBackupDelegate.backupProgress
    val notePlaintextCache: StateFlow<Map<Long, String>> get() = notesAndMiniAppsDelegate.notePlaintextCache
    val pagedMediaWindow: StateFlow<List<VaultMediaItem>> get() = mediaLibraryDelegate.pagedMediaWindow
    val totalActiveMediaCount: StateFlow<Int> get() = mediaLibraryDelegate.totalActiveMediaCount
    val hasMoreMedia: StateFlow<Boolean> get() = mediaLibraryDelegate.hasMoreMedia
    val pendingShareImport: StateFlow<PendingShareImport?> get() = mediaLibraryDelegate.pendingShareImport

    fun loadNextMediaPage() = mediaLibraryDelegate.loadNextMediaPage()
    fun resetMediaPageWindow() = mediaLibraryDelegate.resetMediaPageWindow()

    fun queueIncomingShare(uris: List<Uri>, sharedText: String?, sharedSubject: String?, mimeType: String) {
        mediaLibraryDelegate.queueIncomingShare(uris, sharedText, sharedSubject, mimeType)
    }

    fun dismissPendingShare() = mediaLibraryDelegate.dismissPendingShare()

    fun commitPendingShare(folderName: String, stripExifPhotos: Boolean) {
        mediaLibraryDelegate.commitPendingShare(
            folderName = folderName,
            stripExifPhotos = stripExifPhotos,
            onImportProgress = { _importProgress.value = it },
            onNotesChanged = { notesAndMiniAppsDelegate.refreshUnlockedNoteIndex() }
        )
    }

    fun setPreferEncryptedInternalVault(enabled: Boolean) {
        securityManager.preferEncryptedInternalVault = enabled
        _preferEncryptedInternalVault.value = enabled
        messenger.show(if (enabled) "AES-256-GCM internal vault enabled" else "SAF linked folder mode selected")
    }

    fun migrateUnencryptedToEncryptedVault() {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.migrateUnencryptedToEncryptedVault()
    }

    fun createNestedAlbum(
        parentFolder: String?,
        leafName: String,
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean
    ) {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.createNestedAlbum(parentFolder, leafName, iconKey, accentHex, isPinned)
    }

    fun setAlbumPinLock(folderName: String, pin: String) {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.setAlbumPinLock(folderName, pin)
    }

    fun clearAlbumPinLock(folderName: String) {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.clearAlbumPinLock(folderName)
    }

    fun verifyAndUnlockAlbum(album: com.example.data.model.VaultAlbumEntity, pin: String): Boolean {
        return securityAndBackupDelegate.verifyAndUnlockAlbum(album, pin)
    }

    fun lockAlbumNow(folderName: String) {
        securityAndBackupDelegate.lockAlbumNow(folderName)
    }

    fun startStreamingBrowserDownload(
        url: String,
        fileName: String,
        mimeType: String,
        folderName: String,
        encryptInternal: Boolean,
        stripExifIfImage: Boolean
    ) {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.startStreamingBrowserDownload(
            url = url,
            fileName = fileName,
            mimeType = mimeType,
            folderName = folderName,
            encryptInternal = encryptInternal,
            stripExifIfImage = stripExifIfImage
        )
    }

    fun cancelStreamingBrowserDownload() {
        securityAndBackupDelegate.cancelStreamingBrowserDownload()
    }

    suspend fun inspectSelectedPhotosExif(items: List<VaultMediaItem>): com.example.data.repository.BatchExifInspection {
        return securityAndBackupDelegate.inspectSelectedExif(items)
    }

    fun scrubSelectedPhotosExif(items: List<VaultMediaItem>) {
        if (_isDecoyActive.value) return
        securityAndBackupDelegate.scrubSelectedExif(items) {
            _selectedItemIds.value = emptySet()
        }
    }

    suspend fun inspectBackupNeedsPassphrase(srcUri: Uri): Boolean {
        return securityAndBackupDelegate.inspectBackupNeedsPassphrase(srcUri)
    }

    suspend fun inspectBackupFormat(srcUri: Uri): com.example.data.backup.BackupFormat {
        return securityAndBackupDelegate.inspectBackupFormat(srcUri)
    }

    fun cancelBackupTransfer() {
        securityAndBackupDelegate.cancelBackupTransfer()
    }

    private fun currentSettingsSnapshot(): Map<String, Any> = mapOf(
        "autoLockSeconds" to securityManager.autoLockSeconds,
        "disguiseMode" to securityManager.disguiseMode.name,
        "activePalette" to activePalette.value.id,
        "themeMode" to themeMode.value.id,
        "coverThemePolicy" to coverThemePolicy.value.id,
        "typographyStyle" to typographyStyle.value.id,
        "highContrastDaylight" to highContrastDaylight.value,
        "darkSurfaceStyle" to darkSurfaceStyle.value.id,
        "lightSurfaceStyle" to lightSurfaceStyle.value.id,
        "textScalePreset" to textScalePreset.value.id,
        "scheduleStartMinutes" to scheduleStartMinutes.value,
        "scheduleEndMinutes" to scheduleEndMinutes.value,
        "ambientTintEnabled" to ambientTintEnabled.value,
        "isShakeToLock" to securityManager.isShakeToLockEnabled
    )

    private fun applyRestoredSettings(settings: Map<String, Any>) {
        (settings["activePalette"] as? String)?.let { selectPalette(com.example.ui.theme.VaultPalette.fromId(it)) }
        (settings["themeMode"] as? String)?.let { selectThemeMode(com.example.ui.theme.ThemeMode.fromId(it)) }
        (settings["coverThemePolicy"] as? String)?.let { selectCoverThemePolicy(com.example.ui.theme.CoverThemePolicy.fromId(it)) }
        (settings["typographyStyle"] as? String)?.let { selectTypographyStyle(com.example.ui.theme.TypographyStyle.fromId(it)) }
        (settings["highContrastDaylight"] as? Boolean)?.let { setHighContrastDaylight(it) }
        (settings["darkSurfaceStyle"] as? String)?.let { selectDarkSurfaceStyle(com.example.ui.theme.DarkSurfaceStyle.fromId(it)) }
        (settings["lightSurfaceStyle"] as? String)?.let { selectLightSurfaceStyle(com.example.ui.theme.LightSurfaceStyle.fromId(it)) }
        (settings["textScalePreset"] as? String)?.let { selectTextScalePreset(com.example.ui.theme.TextScalePreset.fromId(it)) }
        val sStart = (settings["scheduleStartMinutes"] as? Number)?.toInt()
        val sEnd = (settings["scheduleEndMinutes"] as? Number)?.toInt()
        if (sStart != null && sEnd != null) setDarkScheduleWindow(sStart, sEnd)
        (settings["ambientTintEnabled"] as? Boolean)?.let { setAmbientTintEnabled(it) }
    }

    fun exportPassphraseBackup(destUri: Uri, passphrase: String, includeWalletAndBookmarks: Boolean) {
        if (_isDecoyActive.value) return
        val playRecords = playbackMemory.value.values.map {
            PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs)
        }
        securityAndBackupDelegate.exportPassphraseBackup(
            destUri = destUri,
            passphrase = passphrase,
            includeWalletAndBookmarks = includeWalletAndBookmarks,
            allMedia = allMedia.value,
            folders = allFolders.value,
            playbackPositions = playRecords,
            settingsMap = currentSettingsSnapshot(),
            walletEntries = walletEntries.value,
            bookmarks = browserBookmarks.value
        )
    }

    fun exportPortableVaultPack(destUri: Uri, passphrase: String, includeWalletAndBookmarks: Boolean) {
        if (_isDecoyActive.value) return
        val playRecords = playbackMemory.value.values.map {
            PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs)
        }
        securityAndBackupDelegate.exportPortableVaultPack(
            destUri = destUri,
            passphrase = passphrase,
            includeWalletAndBookmarks = includeWalletAndBookmarks,
            allMedia = allMedia.value,
            folders = allFolders.value,
            playbackPositions = playRecords,
            settingsMap = currentSettingsSnapshot(),
            walletEntries = walletEntries.value,
            bookmarks = browserBookmarks.value
        )
    }

    fun importPassphraseBackup(srcUri: Uri, passphrase: String?) {
        if (_isDecoyActive.value) {
            messenger.show("Nothing to restore in this backup")
            return
        }
        securityAndBackupDelegate.importPassphraseBackup(
            srcUri = srcUri,
            passphrase = passphrase,
            currentMedia = allMedia.value,
            applySettings = ::applyRestoredSettings,
            onNotesRestored = { notesAndMiniAppsDelegate.refreshUnlockedNoteIndex() }
        )
    }

    fun exportMetadataBackup(destUri: Uri) {
        viewModelScope.launch {
            try {
                val mediaList = allMedia.value
                val favs = mediaList.filter { it.isFavorite }.map { it.fileName }
                val folders = allFolders.value
                val playRecords = playbackMemory.value.values.map {
                    PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs)
                }
                val settingsMap = mapOf(
                    "autoLockSeconds" to securityManager.autoLockSeconds,
                    "disguiseMode" to securityManager.disguiseMode.name,
                    "activePalette" to activePalette.value.id,
                    "themeMode" to themeMode.value.id,
                    "coverThemePolicy" to coverThemePolicy.value.id,
                    "typographyStyle" to typographyStyle.value.id,
                    "highContrastDaylight" to highContrastDaylight.value,
                    "darkSurfaceStyle" to darkSurfaceStyle.value.id,
                    "lightSurfaceStyle" to lightSurfaceStyle.value.id,
                    "textScalePreset" to textScalePreset.value.id,
                    "scheduleStartMinutes" to scheduleStartMinutes.value,
                    "scheduleEndMinutes" to scheduleEndMinutes.value,
                    "ambientTintEnabled" to ambientTintEnabled.value,
                    "isShakeToLock" to securityManager.isShakeToLockEnabled
                )
                val data = BackupData(
                    favorites = favs,
                    folders = folders,
                    playbackPositions = playRecords,
                    settings = settingsMap
                )
                when (val res = backupManager.exportBackup(destUri, data)) {
                    is Outcome.Ok -> messenger.show("Metadata backup exported successfully")
                    is Outcome.Fail -> reportError(
                        title = "Backup export failed",
                        message = res.error.userMessage,
                        category = com.example.data.health.ErrorCategory.BACKUP
                    ) { exportMetadataBackup(destUri) }
                }
            } catch (e: Exception) {
                reportError(
                    title = "Backup export failed",
                    message = e.message ?: "Could not write backup file.",
                    category = com.example.data.health.ErrorCategory.BACKUP
                ) { exportMetadataBackup(destUri) }
            }
        }
    }

    fun importMetadataBackup(srcUri: Uri) {
        viewModelScope.launch {
            if (_isDecoyActive.value) {
                messenger.show("Nothing to restore in this backup")
                return@launch
            }
            try {
                when (val res = backupManager.importBackup(srcUri)) {
                    is Outcome.Ok -> {
                        val data = res.value
                        if (data.favorites.isNotEmpty()) {
                            val favSet = data.favorites.toSet()
                            val toFav = allMedia.value.filter { it.fileName in favSet }.map { it.id }
                            if (toFav.isNotEmpty()) {
                                repository.batchSetFavorite(toFav, true)
                            }
                        }
                        (data.settings["activePalette"] as? String)?.let { palId ->
                            selectPalette(com.example.ui.theme.VaultPalette.fromId(palId))
                        }
                        (data.settings["themeMode"] as? String)?.let { modeId ->
                            selectThemeMode(com.example.ui.theme.ThemeMode.fromId(modeId))
                        }
                        (data.settings["coverThemePolicy"] as? String)?.let { policyId ->
                            selectCoverThemePolicy(com.example.ui.theme.CoverThemePolicy.fromId(policyId))
                        }
                        (data.settings["typographyStyle"] as? String)?.let { styleId ->
                            selectTypographyStyle(com.example.ui.theme.TypographyStyle.fromId(styleId))
                        }
                        (data.settings["highContrastDaylight"] as? Boolean)?.let { hc ->
                            setHighContrastDaylight(hc)
                        }
                        (data.settings["darkSurfaceStyle"] as? String)?.let { id ->
                            selectDarkSurfaceStyle(com.example.ui.theme.DarkSurfaceStyle.fromId(id))
                        }
                        (data.settings["lightSurfaceStyle"] as? String)?.let { id ->
                            selectLightSurfaceStyle(com.example.ui.theme.LightSurfaceStyle.fromId(id))
                        }
                        (data.settings["textScalePreset"] as? String)?.let { id ->
                            selectTextScalePreset(com.example.ui.theme.TextScalePreset.fromId(id))
                        }
                        val restoredStart = (data.settings["scheduleStartMinutes"] as? Number)?.toInt()
                        val restoredEnd = (data.settings["scheduleEndMinutes"] as? Number)?.toInt()
                        if (restoredStart != null && restoredEnd != null) {
                            setDarkScheduleWindow(restoredStart, restoredEnd)
                        }
                        (data.settings["ambientTintEnabled"] as? Boolean)?.let { at ->
                            setAmbientTintEnabled(at)
                        }
                        messenger.show("Restored metadata (${data.favorites.size} favs, ${data.folders.size} albums)")
                    }
                    is Outcome.Fail -> reportError(
                        title = "Backup restore failed",
                        message = res.error.userMessage,
                        category = com.example.data.health.ErrorCategory.BACKUP
                    ) { importMetadataBackup(srcUri) }
                }
            } catch (e: Exception) {
                reportError(
                    title = "Backup restore failed",
                    message = e.message ?: "Unreadable or corrupted backup file.",
                    category = com.example.data.health.ErrorCategory.BACKUP
                ) { importMetadataBackup(srcUri) }
            }
        }
    }

    fun createNote(title: String, content: String, folder: String = "Default") {
        notesAndMiniAppsDelegate.createNote(title, content, folder)
    }

    fun updateNote(id: Long, title: String, content: String) {
        notesAndMiniAppsDelegate.updateNote(id, title, content)
    }

    fun unlockVault(isDecoy: Boolean = false) {
        _isDecoyActive.value = isDecoy
        securityManager.isDecoySessionActive = isDecoy
        _isUnlocked.value = true

        if (!isDecoy) {
            notesAndMiniAppsDelegate.refreshUnlockedNoteIndex()
        } else {
            notesAndMiniAppsDelegate.clearUnlockedNoteIndex()
        }

        // Check for unseen intruder events per Spec 32.4
        viewModelScope.launch {
            if (!isDecoy) {
                try {
                    val unseen = database.intruderEventDao().getUnseenEventsSync()
                    if (unseen.isNotEmpty()) {
                        _unseenEventsForAlert.value = unseen
                        _showSecurityAlertSheet.value = true
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    com.example.core.DiagLog.w("intruder", "Failed checking unseen intruder logs: ${e.javaClass.simpleName}")
                }
            }
        }

        securityManager.lastUnlockTimestamp = System.currentTimeMillis()

        if (!securityManager.isFirstTimeSetupDone) {
            _currentScreen.value = Screen.FirstTimePermissions
        } else {
            _currentScreen.value = Screen.VaultMain
        }
        refreshNoMediaStatus()
        syncFolder()
    }

    fun saveTrimmedVideoClip(originalItem: VaultMediaItem, startMs: Long, endMs: Long, clipName: String) {
        mediaLibraryDelegate.saveTrimmedVideoClip(originalItem, startMs, endMs, clipName)
    }

    fun checkAutoWipe() {
        val days = securityManager.autoWipeDays
        val lastUnlock = securityManager.lastUnlockTimestamp
        if (com.example.security.AutoWipePolicy.shouldAutoWipe(lastUnlock, days)) {
            safeResetApp()
            com.example.core.DiagLog.w("security", "Vault auto-wiped due to $days days of inactivity")
        }
    }

    fun dismissSecurityAlert() {
        _showSecurityAlertSheet.value = false
        viewModelScope.launch {
            try {
                database.intruderEventDao().markAllAsSeen()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("intruder", "Could not mark intruder events seen: ${e.javaClass.simpleName}")
            }
        }
    }

    fun deleteIntruderPhotos() {
        _showSecurityAlertSheet.value = false
        viewModelScope.launch {
            try {
                val events = database.intruderEventDao().getUnseenEventsSync()
                events.forEach { event ->
                    event.photoUri?.let { uriStr ->
                        runCatching {
                            val file = java.io.File(android.net.Uri.parse(uriStr).path ?: "")
                            if (file.exists()) file.delete()
                        }
                    }
                }
                database.intruderEventDao().clearAll()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Clear intruder logs failed",
                    message = e.message ?: "Could not delete intruder log records.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { deleteIntruderPhotos() }
            }
        }
    }

    fun lockVault() {
        screenBackStack.clear()
        scrollStore.clearAll()
        pendingRetryAction = null
        _errorBanner.value = null
        _isUnlocked.value = false
        _isIncognito.value = false
        _showGlobalSearch.value = false
        _globalSearchQuery.value = ""
        _searchQuery.value = ""
        _ftsMatchedIds.value = null
        securityAndBackupDelegate.lockAllAlbums()
        notesAndMiniAppsDelegate.clearUnlockedNoteIndex()
        com.example.security.EphemeralShareBridge.purgeAll(getApplication())
        _activeAudioItem.value = null
        _isAudioPlaying.value = false
        _selectedItemIds.value = emptySet()
        _isDecoyActive.value = false
        _pendingBrowserUrl.value = null
        _pendingBrowserCredential.value = null
        _browserSessionEpoch.value = _browserSessionEpoch.value + 1L
        com.example.security.SensitiveClipboardManager.clearNow(getApplication())
        securityManager.isDecoySessionActive = false
        _currentScreen.value = if (securityManager.isDirectPinLaunchEnabled) {
            Screen.PinEntry
        } else {
            when (securityManager.disguiseMode) {
                DisguiseMode.CALCULATOR -> Screen.CalculatorCover
                DisguiseMode.NOTES -> Screen.NotesCover
                DisguiseMode.WEATHER -> Screen.WeatherCover
                DisguiseMode.CLOCK -> Screen.ClockCover
                else -> Screen.SimCover
            }
        }
    }

    fun triggerPanicLock(activity: android.app.Activity? = null) {
        val controller = com.example.core.PanicController(
            onStopPlayback = {
                _activeAudioItem.value = null
                _isAudioPlaying.value = false
            },
            onLockVault = {
                com.example.security.SensitiveClipboardManager.clearNow(getApplication())
                com.example.security.EphemeralShareBridge.purgeAll(getApplication())
                notesAndMiniAppsDelegate.clearUnlockedNoteIndex()
                miniAppStateStore.clearSavedBrowserTabs()
            },
            onResetToCover = {
                lockVault()
            },
            activityProvider = { activity }
        )
        controller.panic()
    }

    fun refreshNoMediaStatus() {
        viewModelScope.launch {
            try {
                _hasNoMedia.value = repository.checkNoMediaStatus()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("storage", "Failed checking .nomedia status: ${e.javaClass.simpleName}")
            }
        }
    }

    fun ensureNoMedia() {
        viewModelScope.launch {
            try {
                _hasNoMedia.value = repository.ensureNoMediaFile()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Gallery shield failed",
                    message = e.message ?: "Could not write .nomedia shield in vault folder.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { ensureNoMedia() }
            }
        }
    }

    fun setVaultFolder(uri: Uri) {
        repository.setVaultFolderUri(uri)
        refreshNoMediaStatus()
        syncFolder()
    }

    fun syncFolder() {
        viewModelScope.launch {
            try {
                repository.syncVaultFolder()
                refreshNoMediaStatus()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Folder sync failed",
                    message = e.message ?: "Could not access configured vault storage folder.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { syncFolder() }
            }
        }
    }

    fun importMedia(uris: List<Uri>, isMove: Boolean) {
        viewModelScope.launch {
            try {
                repository.importFiles(uris, isMove) { progress ->
                    _importProgress.value = progress
                    if (!progress.errorMessage.isNullOrBlank()) {
                        reportError(
                            title = "Import incomplete",
                            message = progress.errorMessage,
                            category = com.example.data.health.ErrorCategory.STORAGE,
                            showHealthShortcut = true
                        ) { importMedia(uris, isMove) }
                    }
                }
            } catch (e: Exception) {
                reportError(
                    title = "Import failed",
                    message = e.message ?: "Unable to read selected files.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { importMedia(uris, isMove) }
            }
        }
    }

    fun dismissImportDialog() {
        _importProgress.value = null
    }

    fun deleteItem(item: VaultMediaItem) {
        viewModelScope.launch {
            try {
                repository.moveToTrash(item)
                if (_activeAudioItem.value?.id == item.id) {
                    _activeAudioItem.value = null
                    _isAudioPlaying.value = false
                }
            } catch (e: Exception) {
                reportError(
                    title = "Could not move to Trash",
                    message = e.message ?: "Failed updating ${item.fileName}.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { deleteItem(item) }
            }
        }
    }

    fun restoreItemFromTrash(item: VaultMediaItem) {
        viewModelScope.launch {
            try {
                repository.restoreFromTrash(item)
            } catch (e: Exception) {
                reportError(
                    title = "Restore failed",
                    message = e.message ?: "Could not restore ${item.fileName}.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { restoreItemFromTrash(item) }
            }
        }
    }

    fun permanentDeleteItem(item: VaultMediaItem, secureShred: Boolean = false) {
        viewModelScope.launch {
            try {
                repository.permanentDelete(item, secureShred)
            } catch (e: Exception) {
                reportError(
                    title = "Permanent delete failed",
                    message = e.message ?: "Unable to erase ${item.fileName}.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { permanentDeleteItem(item, secureShred) }
            }
        }
    }

    fun emptyTrash(secureShred: Boolean = false) {
        viewModelScope.launch {
            try {
                repository.emptyTrash(secureShred)
            } catch (e: Exception) {
                reportError(
                    title = "Could not empty Trash",
                    message = e.message ?: "Some items could not be removed.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { emptyTrash(secureShred) }
            }
        }
    }

    fun restoreMedia(item: VaultMediaItem, destinationUri: Uri, deleteFromVault: Boolean) {
        viewModelScope.launch {
            try {
                repository.restoreOrExportMedia(item, destinationUri, deleteFromVault)
                messenger.show("Exported '${item.fileName}'")
            } catch (e: Exception) {
                reportError(
                    title = "Export failed",
                    message = e.message ?: "Could not export ${item.fileName}.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { restoreMedia(item, destinationUri, deleteFromVault) }
            }
        }
    }

    fun toggleFavorite(item: VaultMediaItem) {
        viewModelScope.launch {
            try {
                repository.toggleFavorite(item)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Favorite update failed",
                    message = e.message ?: "Could not update '${item.fileName}'.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { toggleFavorite(item) }
            }
        }
    }

    fun updatePlaybackPosition(id: Long, positionMs: Long) {
        viewModelScope.launch {
            try {
                repository.updateLastPlayedPosition(id, positionMs)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.core.DiagLog.w("playback", "Failed updating play position: ${e.javaClass.simpleName}")
            }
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
            try {
                repository.safeResetDatabase()
                lockVault()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Vault reset failed",
                    message = e.message ?: "Could not wipe vault database.",
                    category = com.example.data.health.ErrorCategory.STORAGE,
                    showHealthShortcut = true
                ) { safeResetApp() }
            }
        }
    }

    // Duplicate Finder & Remover delegated to VaultMediaLibraryDelegate
    val duplicateFinder: DuplicateFinder get() = mediaLibraryDelegate.duplicateFinder
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> get() = mediaLibraryDelegate.duplicateGroups
    val isScanningDuplicates: StateFlow<Boolean> get() = mediaLibraryDelegate.isScanningDuplicates
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> get() = mediaLibraryDelegate.duplicateScanProgress

    fun scanDuplicates() = mediaLibraryDelegate.scanDuplicates()
    fun cancelDuplicateScan() = mediaLibraryDelegate.cancelDuplicateScan()
    fun moveDuplicatesToTrash(itemIds: List<Long>) = mediaLibraryDelegate.moveDuplicatesToTrash(itemIds)
    fun autoResolveAllKeepOldest() = mediaLibraryDelegate.autoResolveAllKeepOldest()

    // Wallet, Custom Albums & Tags, Camera/Scan, Browser delegated to VaultNotesAndMiniAppsDelegate
    fun saveWalletEntry(
        id: Long = 0L,
        title: String,
        category: com.example.data.model.WalletCategory,
        usernameOrHint: String,
        payload: com.example.data.model.SecretWalletPayload,
        isFavorite: Boolean = false
    ) {
        notesAndMiniAppsDelegate.saveWalletEntry(id, title, category, usernameOrHint, payload, isFavorite)
    }

    fun rotateWalletPassword(entry: com.example.data.model.SecretWalletEntry, newSecret: String) {
        notesAndMiniAppsDelegate.rotateWalletPassword(entry, newSecret)
    }

    fun toggleWalletFavorite(entry: com.example.data.model.SecretWalletEntry) {
        notesAndMiniAppsDelegate.toggleWalletFavorite(entry)
    }

    fun deleteWalletEntry(entry: com.example.data.model.SecretWalletEntry) {
        notesAndMiniAppsDelegate.deleteWalletEntry(entry)
    }

    fun upsertAlbumMetadata(
        folderName: String,
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean
    ) {
        notesAndMiniAppsDelegate.upsertAlbumMetadata(folderName, iconKey, accentHex, isPinned)
    }

    fun toggleAlbumPin(folderName: String) {
        notesAndMiniAppsDelegate.toggleAlbumPin(folderName)
    }

    fun updateItemTags(itemId: Long, tags: List<String>) {
        if (_isDecoyActive.value) return
        viewModelScope.launch {
            try {
                repository.updateTagsForItems(listOf(itemId), tags)
                messenger.show("Updated tags")
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Update tags failed",
                    message = e.message ?: "Could not update item tags.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { updateItemTags(itemId, tags) }
            }
        }
    }

    fun updateTagsForSelected(tags: List<String>) {
        val ids = _selectedItemIds.value.toList()
        if (_isDecoyActive.value || ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.updateTagsForItems(ids, tags)
                _selectedItemIds.value = emptySet()
                messenger.show("Updated tags on ${ids.size} item(s)")
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    title = "Batch tag update failed",
                    message = e.message ?: "Could not update tags on selected items.",
                    category = com.example.data.health.ErrorCategory.STORAGE
                ) { updateTagsForSelected(tags) }
            }
        }
    }

    fun saveCameraPhoto(bitmap: android.graphics.Bitmap, isScanEnhancement: Boolean, onSaved: (Long) -> Unit = {}) {
        notesAndMiniAppsDelegate.saveCameraPhoto(bitmap, isScanEnhancement, onSaved)
    }

    fun saveDocumentScanPdf(pages: List<android.graphics.Bitmap>, title: String, onSaved: (Long) -> Unit = {}) {
        notesAndMiniAppsDelegate.saveDocumentScanPdf(pages, title, onSaved)
    }

    fun saveBrowserDownloadToVault(fileName: String, mimeType: String, bytes: ByteArray) {
        notesAndMiniAppsDelegate.saveBrowserDownloadToVault(fileName, mimeType, bytes)
    }

    fun toggleBrowserBookmark(title: String, url: String) {
        notesAndMiniAppsDelegate.toggleBrowserBookmark(title, url, browserBookmarks.value)
    }

    fun deleteBrowserBookmark(bookmark: com.example.data.model.BrowserBookmarkEntity) {
        notesAndMiniAppsDelegate.deleteBrowserBookmark(bookmark)
    }
}
