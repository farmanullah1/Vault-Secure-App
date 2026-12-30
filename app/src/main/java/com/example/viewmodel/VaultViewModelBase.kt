package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dao.TypeCountBytes
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultBannerError
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.IntruderEventEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ActiveTransferState
import com.example.data.repository.DirectoryStats
import com.example.data.repository.ImportProgress
import com.example.ui.player.AudioMiniPlayerState
import com.example.ui.player.AudioPlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds wired delegates and read-only StateFlow streams for [VaultViewModel]
 * so the primary ViewModel stays focused on user actions and comfortably under 500 lines.
 */
abstract class VaultViewModelBase(application: Application) : AndroidViewModel(application) {

    protected val _hasNoMedia = MutableStateFlow(false)
    val hasNoMedia: StateFlow<Boolean> = _hasNoMedia.asStateFlow()

    protected val _importProgress = MutableStateFlow<ImportProgress?>(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    protected val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    internal val wiring = VaultViewModelWiring(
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
    internal val delegates get() = wiring.delegates

    val audioController: AudioPlaybackController get() = delegates.audioController
    val audioMiniState: StateFlow<AudioMiniPlayerState> get() = delegates.audioController.state
    protected val sessionDelegate: VaultSessionDelegate get() = delegates.session
    protected val settingsAndAuditDelegate: VaultSettingsAndAuditDelegate get() = delegates.settingsAndAudit
    protected val healthAndDbDelegate: VaultHealthAndDbDelegate get() = delegates.healthAndDb
    protected val mediaOpsDelegate: VaultMediaOpsDelegate get() = delegates.mediaOps
    protected val backupDelegate: VaultBackupDelegate get() = delegates.backup
    protected val securityAndBackupDelegate: VaultSecurityAndBackupDelegate get() = delegates.securityAndBackup
    protected val mediaLibraryDelegate: VaultMediaLibraryDelegate get() = delegates.mediaLibrary
    protected val notesAndMiniAppsDelegate: VaultNotesAndMiniAppsDelegate get() = delegates.notesAndMiniApps
    protected val filterDelegate: VaultFilterAndSearchDelegate get() = delegates.filter
    val fileManager: VaultFileManagerDelegate get() = delegates.fileManager
    val farGallery: VaultFarGalleryDelegate get() = delegates.farGallery
    val errorLog: ErrorLogDelegate get() = delegates.errorLog
    val personalRecords: PersonalRecordsDelegate get() = delegates.personalRecords
    val privacyAndStudio: VaultPrivacyAndStudioDelegate get() = delegates.privacyAndStudio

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
    val pendingBrowserCredential: StateFlow<VaultViewModel.BrowserCredentialFill?> get() = sessionDelegate.pendingBrowserCredential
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
}
