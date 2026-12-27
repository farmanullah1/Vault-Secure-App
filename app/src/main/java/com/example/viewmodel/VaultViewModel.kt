package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupExportFilter
import com.example.data.backup.BackupFormat
import com.example.data.backup.DryRunVerificationState
import com.example.data.dao.TypeCountBytes
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.ErrorCategory
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultBannerError
import com.example.data.health.VaultHealthReport
import com.example.data.health.VaultRepairResult
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.DurationBucket
import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.repository.ActiveTransferState
import com.example.data.repository.BatchExifInspection
import com.example.data.repository.DirectoryStats
import com.example.data.repository.EncryptedMigrationProgress
import com.example.data.repository.ImportProgress
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.DisguiseMode
import com.example.security.EphemeralShareBridge
import com.example.security.SourceCleanupCandidate
import com.example.security.TotpConfig
import com.example.ui.player.AudioMiniPlayerState
import com.example.ui.player.AudioPlaybackController
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    data class BrowserCredentialFill(
        val title: String,
        val username: String,
        val password: String,
        val url: String
    )

    private val _hasNoMedia = MutableStateFlow(false)
    val hasNoMedia: StateFlow<Boolean> = _hasNoMedia.asStateFlow()

    private val _importProgress = MutableStateFlow<ImportProgress?>(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    private val wiring = VaultViewModelWiring(
        application = application,
        viewModelScope = viewModelScope,
        selectedItemIds = _selectedItemIds,
        hasNoMedia = _hasNoMedia,
        importProgress = _importProgress
    )

    val securityManager get() = wiring.securityManager
    val miniAppStateStore get() = wiring.miniAppStateStore
    val messenger get() = wiring.messenger
    val thumbnailGenerator get() = wiring.thumbnailGenerator
    val scrollStore get() = wiring.scrollStore
    val repository get() = wiring.repository
    val intruderCaptureManager get() = wiring.intruderCaptureManager
    val dbGuard get() = wiring.dbGuard
    val crashGuard get() = wiring.crashGuard
    val healthAuditor get() = wiring.healthAuditor
    val storageWatcher get() = wiring.storageWatcher
    val backupManager get() = wiring.backupManager
    private val delegates get() = wiring.delegates

    private val _preferEncryptedInternalVault = MutableStateFlow(securityManager.preferEncryptedInternalVault)
    val preferEncryptedInternalVault: StateFlow<Boolean> = _preferEncryptedInternalVault.asStateFlow()

    val audioController: AudioPlaybackController get() = delegates.audioController
    val audioMiniState: StateFlow<AudioMiniPlayerState> get() = delegates.audioController.state
    private val sessionDelegate: VaultSessionDelegate get() = delegates.session
    private val settingsAndAuditDelegate: VaultSettingsAndAuditDelegate get() = delegates.settingsAndAudit
    private val healthAndDbDelegate: VaultHealthAndDbDelegate get() = delegates.healthAndDb
    private val mediaOpsDelegate: VaultMediaOpsDelegate get() = delegates.mediaOps
    private val backupDelegate: VaultBackupDelegate get() = delegates.backup
    private val securityAndBackupDelegate: VaultSecurityAndBackupDelegate get() = delegates.securityAndBackup
    private val mediaLibraryDelegate: VaultMediaLibraryDelegate get() = delegates.mediaLibrary
    private val notesAndMiniAppsDelegate: VaultNotesAndMiniAppsDelegate get() = delegates.notesAndMiniApps
    private val filterDelegate: VaultFilterAndSearchDelegate get() = delegates.filter
    val fileManager: VaultFileManagerDelegate get() = delegates.fileManager
    val farGallery: VaultFarGalleryDelegate get() = delegates.farGallery
    val errorLog: ErrorLogDelegate get() = delegates.errorLog
    val personalRecords: PersonalRecordsDelegate get() = delegates.personalRecords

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

    val allSources: StateFlow<List<SourceEntity>> get() = delegates.allSources
    val enabledSources: StateFlow<List<SourceEntity>> get() = delegates.enabledSources
    val allFolders: StateFlow<List<String>> get() = delegates.allFolders
    val typeCountsAndBytes: StateFlow<List<TypeCountBytes>> get() = delegates.typeCountsAndBytes
    val favoriteMediaWindow: StateFlow<List<VaultMediaItem>> get() = delegates.favoriteMediaWindow
    val recentMediaWindow: StateFlow<List<VaultMediaItem>> get() = delegates.recentMediaWindow
    val allMedia: StateFlow<List<VaultMediaItem>> get() = delegates.allMedia
    val trashMedia: StateFlow<List<VaultMediaItem>> get() = delegates.trashMedia
    val trashCount: StateFlow<Int> get() = delegates.trashCount
    val savedFilterViews: StateFlow<List<SavedFilterViewEntity>> get() = delegates.savedFilterViews
    val walletEntries: StateFlow<List<SecretWalletEntry>> get() = delegates.walletEntries
    val albumMetadata: StateFlow<Map<String, VaultAlbumEntity>> get() = delegates.albumMetadata
    val allUserTags: StateFlow<List<String>> get() = delegates.allUserTags
    val browserBookmarks: StateFlow<List<BrowserBookmarkEntity>> get() = delegates.browserBookmarks
    val playbackMemory: StateFlow<Map<Long, PlaybackMemoryEntity>> get() = delegates.playbackMemory
    val storageBreakdown: StateFlow<StorageBreakdown> get() = delegates.storageBreakdown
    val vaultDirectories: StateFlow<List<VaultDirectoryEntity>> get() = delegates.vaultDirectories
    val directoryStats: StateFlow<Map<Long, DirectoryStats>> get() = delegates.directoryStats
    val mediaAlbumRefs: StateFlow<List<VaultMediaAlbumCrossRef>> get() = delegates.mediaAlbumRefs
    val transferHistory: StateFlow<List<TransferHistoryEntity>> get() = delegates.transferHistory
    val activeTransfer: StateFlow<ActiveTransferState?> get() = delegates.activeTransfer

    init {
        wiring.delegateScope.launch(Dispatchers.IO) {
            runCatching { EphemeralShareBridge.purgeAll(getApplication()) }
        }
        storageWatcher.start()
        refreshNoMediaStatus()
        delegates.runStartupMaintenance()
    }

    override fun onCleared() {
        super.onCleared()
        storageWatcher.stop()
        delegates.audioController.stopAndClear()
        delegates.errorLog.detachDiagLogHook()
    }

    // Session, error, navigation & cover actions
    fun reportError(
        title: String,
        message: String,
        category: ErrorCategory = ErrorCategory.GENERAL,
        showHealthShortcut: Boolean = false,
        throwable: Throwable? = null,
        retryAction: (() -> Unit)? = null
    ) = sessionDelegate.reportError(title, message, category, showHealthShortcut, throwable, retryAction)

    fun retryLastError() = sessionDelegate.retryLastError()
    fun dismissError() = sessionDelegate.dismissError()
    fun setQuickAutoLockSeconds(seconds: Int) = sessionDelegate.setQuickAutoLockSeconds(seconds)
    fun setShowGlobalSearch(show: Boolean) = sessionDelegate.setShowGlobalSearch(show)
    fun setGlobalSearchQuery(q: String) = sessionDelegate.setGlobalSearchQuery(q)
    fun openUrlInPrivateBrowser(url: String, credential: BrowserCredentialFill? = null) = sessionDelegate.openUrlInPrivateBrowser(url, credential)
    fun consumePendingBrowserUrl(): String? = sessionDelegate.consumePendingBrowserUrl()
    fun consumePendingBrowserCredential(): BrowserCredentialFill? = sessionDelegate.consumePendingBrowserCredential()
    fun setPendingCoverAction(action: String?) = sessionDelegate.setPendingCoverAction(action)
    fun consumePendingCoverAction(): String? = sessionDelegate.consumePendingCoverAction()
    fun copySensitive(label: String, secret: String) = sessionDelegate.copySensitive(label, secret)
    fun navigateTo(screen: Screen, addToBackStack: Boolean = true) = sessionDelegate.navigateTo(screen, addToBackStack)
    fun popBackStack(): Boolean = sessionDelegate.popBackStack()
    fun navigateBackOrDefault(fallback: Screen = Screen.VaultMain) = sessionDelegate.navigateBackOrDefault(fallback)
    fun unlockVault(isDecoy: Boolean = false) = sessionDelegate.unlockVault(isDecoy)
    fun completeFirstTimeOnboarding() = sessionDelegate.completeFirstTimeOnboarding()
    fun checkAutoWipe() = sessionDelegate.checkAutoWipe()
    fun dismissSecurityAlert() = sessionDelegate.dismissSecurityAlert()
    fun deleteIntruderPhotos() = sessionDelegate.deleteIntruderPhotos()
    fun lockVault() = sessionDelegate.lockVault()
    fun triggerPanicLock(activity: Activity? = null) = sessionDelegate.triggerPanicLock(activity)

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
    val gallerySubView: StateFlow<GallerySubView> get() = filterDelegate.gallerySubView
    val timelineGroupingMode: StateFlow<TimelineGroupingMode> get() = filterDelegate.timelineGroupingMode
    val showGridFilenames: StateFlow<Boolean> get() = filterDelegate.showGridFilenames

    fun selectTab(tab: VaultTab) = filterDelegate.selectTab(tab)
    fun openGalleryTab() = filterDelegate.openGalleryTab()
    fun setGridColumns(cols: Int) = filterDelegate.setGridColumns(cols)
    fun selectGallerySubView(subView: GallerySubView) = filterDelegate.selectGallerySubView(subView)
    fun setTimelineGroupingMode(mode: TimelineGroupingMode) = filterDelegate.setTimelineGroupingMode(mode)
    fun toggleGridFilenames() = filterDelegate.toggleGridFilenames()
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
    val reduceMotionEnabled: StateFlow<Boolean> get() = settingsAndAuditDelegate.reduceMotionEnabled
    fun setReduceMotionEnabled(enabled: Boolean) = settingsAndAuditDelegate.setReduceMotionEnabled(enabled)
    val reduceBlurEnabled: StateFlow<Boolean> get() = settingsAndAuditDelegate.reduceBlurEnabled
    fun setReduceBlurEnabled(enabled: Boolean) = settingsAndAuditDelegate.setReduceBlurEnabled(enabled)
    val appLanguage: StateFlow<String> get() = settingsAndAuditDelegate.appLanguage
    fun setAppLanguage(languageCode: String) = settingsAndAuditDelegate.setAppLanguage(languageCode)
    val dashboardHiddenSections: StateFlow<Set<String>> get() = settingsAndAuditDelegate.dashboardHiddenSections
    fun toggleDashboardSection(sectionKey: String) = settingsAndAuditDelegate.toggleDashboardSection(sectionKey)
    fun resetDashboardSections() = settingsAndAuditDelegate.resetDashboardSections()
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
    fun savePdfPageProgress(mediaId: Long, pageIndex: Int, pageCount: Int) =
        settingsAndAuditDelegate.savePdfPageProgress(mediaId, pageIndex, pageCount, isIncognito.value)
    val privacyCurtainEnabled: StateFlow<Boolean> get() = settingsAndAuditDelegate.privacyCurtainEnabled
    fun setPrivacyCurtainEnabled(enabled: Boolean) = settingsAndAuditDelegate.setPrivacyCurtainEnabled(enabled)
    val backupReminderIntervalDays: StateFlow<Int> get() = settingsAndAuditDelegate.backupReminderIntervalDays
    fun setBackupReminderIntervalDays(days: Int) = settingsAndAuditDelegate.setBackupReminderIntervalDays(days)
    val lastBackupTimestampMs: StateFlow<Long> get() = settingsAndAuditDelegate.lastBackupTimestampMs
    val lastBackupVerifiedTimestampMs: StateFlow<Long> get() = settingsAndAuditDelegate.lastBackupVerifiedTimestampMs
    val lastBackupVerifiedFormat: StateFlow<String> get() = settingsAndAuditDelegate.lastBackupVerifiedFormat
    val backupReminderNotifications: StateFlow<Boolean> get() = settingsAndAuditDelegate.backupReminderNotifications
    fun setBackupReminderNotifications(enabled: Boolean) = settingsAndAuditDelegate.setBackupReminderNotifications(enabled)

    // Health, DB diagnostics, reset & metadata backup v1
    val healthReport: StateFlow<VaultHealthReport?> get() = healthAndDbDelegate.healthReport
    val isAuditingHealth: StateFlow<Boolean> get() = healthAndDbDelegate.isAuditingHealth
    val lastRepairResult: StateFlow<VaultRepairResult?> get() = healthAndDbDelegate.lastRepairResult
    fun checkDbIntegrity(): Boolean = healthAndDbDelegate.checkDbIntegrity()
    fun restoreDbBackup(file: File): Boolean = healthAndDbDelegate.restoreDbBackup(file)
    fun exitSafeMode() = healthAndDbDelegate.exitSafeMode()
    fun runVaultHealthCheck() = healthAndDbDelegate.runVaultHealthCheck(allMedia.value, trashMedia.value, trashRetentionDays.value)
    fun repairVaultHealthIssues() = healthAndDbDelegate.repairVaultHealthIssues(allMedia.value, trashMedia.value, trashRetentionDays.value)
    fun purgeUnreferencedBlobs() = healthAndDbDelegate.purgeUnreferencedBlobs(allMedia.value, trashMedia.value, trashRetentionDays.value)
    fun safeResetApp() = healthAndDbDelegate.safeResetApp { lockVault() }
    fun exportMetadataBackup(destUri: Uri) = delegates.exportMetadataBackupWithAudit(destUri)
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
    fun restoreAllFromTrash() = mediaOpsDelegate.restoreAllFromTrash(trashMedia.value)
    fun permanentlyDeleteSelected(secureShred: Boolean = false) = mediaOpsDelegate.permanentlyDeleteSelected(trashMedia.value, secureShred)
    fun batchMoveSelected(folderName: String) = mediaOpsDelegate.batchMoveSelected(folderName)
    fun linkSelectedToAlbum(folderName: String) = mediaOpsDelegate.linkSelectedToAlbum(folderName)
    fun moveItemToAlbum(mediaId: Long, folderName: String) = mediaOpsDelegate.moveItemToAlbum(mediaId, folderName)
    fun linkItemToAlbum(mediaId: Long, folderName: String) = mediaOpsDelegate.linkItemToAlbum(mediaId, folderName)
    fun unlinkItemFromAlbum(mediaId: Long, folderName: String) = mediaOpsDelegate.unlinkItemFromAlbum(mediaId, folderName)
    fun batchFavoriteSelected(isFav: Boolean) = mediaOpsDelegate.batchFavoriteSelected(isFav)
    fun batchExportSelected(destinationTreeUri: Uri) = delegates.batchExportSelectedWithAudit(destinationTreeUri)
    fun saveEditedPhoto(originalItem: VaultMediaItem, bitmap: Bitmap, replaceOriginal: Boolean, onSaved: (Long) -> Unit) =
        mediaOpsDelegate.saveEditedPhoto(originalItem, bitmap, replaceOriginal, onSaved)
    fun saveRedactedPhoto(originalItem: VaultMediaItem, bitmap: Bitmap, onSaved: (Long) -> Unit) = mediaOpsDelegate.saveRedactedPhoto(originalItem, bitmap, onSaved)
    fun saveRedactedPdf(originalItem: VaultMediaItem, pdfBytes: ByteArray, replaceOriginal: Boolean, onFailed: () -> Unit = {}, onSaved: (Long) -> Unit) =
        mediaOpsDelegate.saveRedactedPdf(originalItem, pdfBytes, replaceOriginal, onSaved, onFailed)
    fun saveVoiceNote(file: File, title: String) = mediaOpsDelegate.saveVoiceNote(file, title)
    fun sanitizePhoto(item: VaultMediaItem, onDone: (Boolean) -> Unit) = delegates.sanitizePhotoWithAudit(item, onDone)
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
    fun markMediaViewed(id: Long) = mediaOpsDelegate.markMediaViewed(id)
    fun markMediaPlayed(id: Long) = mediaOpsDelegate.markMediaPlayed(id)
    fun updateItemTags(itemId: Long, tags: List<String>) = mediaOpsDelegate.updateItemTags(itemId, tags)
    fun updateTagsForSelected(tags: List<String>) = mediaOpsDelegate.updateTagsForSelected(tags)
    fun setActiveAudio(item: VaultMediaItem?) {
        if (item == null) audioController.stopAndClear()
        else audioController.startSingleOrOpen(item, allMedia.value.filter { it.mediaType == MediaType.AUDIO.name })
    }
    fun toggleAudioPlayback() = audioController.togglePlayPause()
    fun stopAudioPlayback() = audioController.stopAndClear()

    // Albums, Downloads, EXIF, Migration & Passphrase Backups
    val unlockedAlbumFolders: StateFlow<Set<String>> get() = securityAndBackupDelegate.unlockedAlbumFolders
    val browserDownloadState: StateFlow<BrowserDownloadState?> get() = securityAndBackupDelegate.browserDownloadState
    val browserDownloadHistory: StateFlow<List<BrowserDownloadHistoryItem>> get() = securityAndBackupDelegate.browserDownloadHistory
    val encryptedMigrationProgress: StateFlow<EncryptedMigrationProgress?> get() = securityAndBackupDelegate.encryptedMigrationProgress
    val backupProgress: StateFlow<BackupProgressState?> get() = backupDelegate.backupProgress
    val dryRunVerificationState: StateFlow<DryRunVerificationState> get() = backupDelegate.dryRunState
    fun verifyBackupArchiveDryRun(srcUri: Uri, passphrase: String?) = backupDelegate.verifyBackupArchiveDryRun(srcUri, passphrase)
    fun dismissDryRunVerification() = backupDelegate.dismissDryRunVerification()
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
    fun scrubSelectedPhotosExif(items: List<VaultMediaItem>) = delegates.scrubSelectedPhotosExifWithAudit(items, _selectedItemIds)
    suspend fun inspectBackupNeedsPassphrase(srcUri: Uri): Boolean = backupDelegate.inspectBackupNeedsPassphrase(srcUri)
    suspend fun inspectBackupFormat(srcUri: Uri): BackupFormat = backupDelegate.inspectBackupFormat(srcUri)
    fun cancelBackupTransfer() = backupDelegate.cancelBackupTransfer()
    fun exportPassphraseBackup(destUri: Uri, passphrase: String, includeWalletAndBookmarks: Boolean) =
        delegates.exportPassphraseBackupWithAudit(destUri, passphrase, includeWalletAndBookmarks)
    fun exportPortableVaultPack(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        exportFilter: BackupExportFilter = BackupExportFilter()
    ) = delegates.exportPortableVaultPackWithAudit(destUri, passphrase, includeWalletAndBookmarks, exportFilter)
    fun importPassphraseBackup(srcUri: Uri, passphrase: String?) = delegates.importPassphraseBackupWithAudit(srcUri, passphrase)

    // Paging, Shares, Duplicates, Notes, Wallet, Camera & Browser Bookmarks
    val pagedMediaWindow: StateFlow<List<VaultMediaItem>> get() = mediaLibraryDelegate.pagedMediaWindow
    val totalActiveMediaCount: StateFlow<Int> get() = mediaLibraryDelegate.totalActiveMediaCount
    val hasMoreMedia: StateFlow<Boolean> get() = mediaLibraryDelegate.hasMoreMedia
    val pendingShareImport: StateFlow<PendingShareImport?> get() = mediaLibraryDelegate.pendingShareImport
    val farGalleryTransferUiState: StateFlow<FarGalleryTransferUiState?> get() = mediaLibraryDelegate.farGalleryTransferUiState
    val farGalleryTransferOutcome: StateFlow<FarGalleryTransferOutcome?> get() = mediaLibraryDelegate.farGalleryTransferOutcome
    val farGalleryTransferResults: StateFlow<List<FarGalleryTransferResult>?> get() = mediaLibraryDelegate.farGalleryTransferResults
    val duplicateFinder: DuplicateFinder get() = mediaLibraryDelegate.duplicateFinder
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> get() = mediaLibraryDelegate.duplicateGroups
    val isScanningDuplicates: StateFlow<Boolean> get() = mediaLibraryDelegate.isScanningDuplicates
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> get() = mediaLibraryDelegate.duplicateScanProgress
    val notePlaintextCache: StateFlow<Map<Long, String>> get() = notesAndMiniAppsDelegate.notePlaintextCache
    fun loadNextMediaPage() = mediaLibraryDelegate.loadNextMediaPage()
    fun resetMediaPageWindow() = mediaLibraryDelegate.resetMediaPageWindow()
    fun queueIncomingShare(uris: List<Uri>, sharedText: String?, sharedSubject: String?, mimeType: String) =
        mediaLibraryDelegate.queueIncomingShare(uris, sharedText, sharedSubject, mimeType)
    fun queueIncomingShare(
        uris: List<Uri>, sharedText: String?, sharedSubject: String?, mimeType: String,
        isFarGalleryTransfer: Boolean, transferId: String = "", itemIds: List<String> = emptyList(), protocolVersion: Int = 0
    ) = mediaLibraryDelegate.queueIncomingShare(uris, sharedText, sharedSubject, mimeType, isFarGalleryTransfer, transferId, itemIds, protocolVersion)
    fun queueFarGalleryProtocolTransfer(parsed: FarGalleryIntegrationContract.ParsedProtocolIntent) = mediaLibraryDelegate.queueFarGalleryProtocolTransfer(parsed)
    fun consumeFarGalleryTransferOutcome() = mediaLibraryDelegate.consumeFarGalleryTransferOutcome()
    fun dismissPendingShare() = mediaLibraryDelegate.dismissPendingShare()
    fun rejectFarGalleryTransfer(isDecoy: Boolean) = mediaLibraryDelegate.rejectFarGalleryTransfer(isDecoy)
    fun commitPendingShare(folderName: String, stripExifPhotos: Boolean) =
        mediaLibraryDelegate.commitPendingShare(folderName, stripExifPhotos, { _importProgress.value = it }) { notesAndMiniAppsDelegate.refreshUnlockedNoteIndex() }
    fun commitFarGalleryTransfer(stripExifPhotos: Boolean = true, onComplete: (results: List<FarGalleryTransferResult>) -> Unit = {}) =
        mediaLibraryDelegate.commitFarGalleryTransfer(stripExifPhotos, onComplete)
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
    fun saveBatchTotpEntries(configs: List<TotpConfig>) = delegates.saveBatchTotpWithAudit(configs)
    fun rotateWalletPassword(entry: SecretWalletEntry, newSecret: String) = delegates.rotateWalletPasswordWithAudit(entry, newSecret)
    fun toggleWalletFavorite(entry: SecretWalletEntry) = notesAndMiniAppsDelegate.toggleWalletFavorite(entry)
    fun deleteWalletEntry(entry: SecretWalletEntry) = notesAndMiniAppsDelegate.deleteWalletEntry(entry)
    fun upsertAlbumMetadata(
        folderName: String, iconKey: String, accentHex: Long, isPinned: Boolean,
        description: String = "", isHiddenInMainGallery: Boolean = false, coverMediaUri: String? = null
    ) = notesAndMiniAppsDelegate.upsertAlbumMetadata(folderName, iconKey, accentHex, isPinned, description, isHiddenInMainGallery, coverMediaUri)
    fun renameAlbum(oldFolderPath: String, newLeafName: String) = delegates.renameAlbumAndReselect(oldFolderPath, newLeafName)
    fun deleteAlbum(folderPath: String) = delegates.deleteAlbumAndDeselect(folderPath)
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
