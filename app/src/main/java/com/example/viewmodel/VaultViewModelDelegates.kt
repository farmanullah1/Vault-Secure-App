package com.example.viewmodel

import android.app.Application
import com.example.core.CrashGuard
import com.example.data.backup.BackupManager
import com.example.data.db.DbGuard
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.health.StorageAnalyzerCalculator
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultHealthAuditor
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.ActiveTransferState
import com.example.data.repository.DirectoryStats
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultDirectoryRepository
import com.example.data.repository.VaultRepository
import com.example.security.PinSecurityManager
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import com.example.ui.player.AudioPlaybackController
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class VaultViewModelDelegates(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val securityManager: PinSecurityManager,
    private val miniAppStateStore: MiniAppStateStore,
    internal val messenger: TransientMessenger,
    private val scrollStore: ScrollStore,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val healthAuditor: VaultHealthAuditor,
    private val dbGuard: DbGuard,
    private val crashGuard: CrashGuard,
    private val backupManager: BackupManager,
    private val selectedItemIds: MutableStateFlow<Set<Long>>,
    private val hasNoMedia: MutableStateFlow<Boolean>,
    private val importProgress: MutableStateFlow<ImportProgress?>
) {

    val session: VaultSessionDelegate = VaultSessionDelegate(
        application = application,
        scope = scope,
        database = database,
        securityManager = securityManager,
        messenger = messenger,
        scrollStore = scrollStore,
        thumbnailGenerator = thumbnailGenerator,
        miniAppStateStore = miniAppStateStore,
        onUnlockedRefresh = { isDecoy ->
            val landingKey = com.example.security.VaultCustomizationRules.resolveUnlockTabKey(
                com.example.security.VaultCustomizationStore.current,
                isDecoy = isDecoy
            )
            val landingTab = when (landingKey) {
                "PHOTOS" -> VaultTab.PHOTOS
                "FILES" -> VaultTab.FILES
                "ALBUMS" -> VaultTab.ALBUMS
                "SETTINGS" -> VaultTab.SETTINGS
                else -> VaultTab.ALL
            }
            filter.selectTab(landingTab)
            if (!isDecoy) {
                notesAndMiniApps.refreshUnlockedNoteIndex()
                farGallery.onVaultUnlockedAutoSync()
                privacyAndStudio.runExpiredSweep(isDecoy = false)
            } else {
                notesAndMiniApps.clearUnlockedNoteIndex()
            }
            mediaOps.refreshNoMediaStatus()
            mediaOps.syncFolder()
        },
        onLogAuditEvent = { cat, sev, title, detail ->
            settingsAndAudit.logAuditEvent(cat, sev, title, detail)
        },
        onLockCleanup = {
            filter.clearOnLock()
            securityAndBackup.lockAllAlbums()
            securityAndBackup.resetAllBrowserDownloadHistory()
            notesAndMiniApps.clearUnlockedNoteIndex()
            audioController.stopAndClear()
            fileManager.resetOnLock()
            personalRecords.resetOnLock()
            privacyAndStudio.resetOnLock()
            errorLog.selectEntry(null)
            selectedItemIds.value = emptySet()
        },
        onAutoWipeReset = { healthAndDb.safeResetApp { session.lockVault() } },
        onRecordErrorLog = { title, message, category, throwable ->
            errorLog.recordNonFatal(
                title = title,
                message = message,
                severity = com.example.core.ErrorSeverity.ERROR,
                category = category,
                throwable = throwable,
                contextSummary = "source=ui_error_banner"
            )
        }
    )

    val errorLog: ErrorLogDelegate by lazy {
        ErrorLogDelegate(
            application = application,
            scope = scope,
            database = database,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive
        )
    }

    val privacyAndStudio: VaultPrivacyAndStudioDelegate by lazy {
        VaultPrivacyAndStudioDelegate(
            application = application,
            scope = scope,
            repository = repository,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            onMigrateUnencrypted = { securityAndBackup.migrateUnencryptedToEncryptedVault() },
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val audioController: AudioPlaybackController by lazy {
        AudioPlaybackController(
            application = application,
            scope = scope,
            database = database,
            miniAppStateStore = miniAppStateStore,
            securityManager = securityManager,
            messenger = messenger
        ) { mediaId, pos, dur, speed, loopMode ->
            settingsAndAudit.savePlaybackState(mediaId, pos, dur, speed, loopMode, filter.isIncognito.value)
        }
    }

    val settingsAndAudit: VaultSettingsAndAuditDelegate by lazy {
        VaultSettingsAndAuditDelegate(
            context = application,
            scope = scope,
            database = database,
            repository = repository,
            securityManager = securityManager,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val healthAndDb: VaultHealthAndDbDelegate by lazy {
        VaultHealthAndDbDelegate(
            scope = scope,
            database = database,
            repository = repository,
            healthAuditor = healthAuditor,
            dbGuard = dbGuard,
            crashGuard = crashGuard,
            backupManager = backupManager,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            hasNoMedia = hasNoMedia,
            reportError = { title, msg, cat, showHealth, retry ->
                session.reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val mediaOps: VaultMediaOpsDelegate by lazy {
        VaultMediaOpsDelegate(
            scope = scope,
            database = database,
            repository = repository,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            isIncognito = filter.isIncognito,
            selectedItemIds = selectedItemIds,
            hasNoMedia = hasNoMedia,
            importProgress = importProgress,
            onItemDeleted = { deletedId ->
                if (audioController.state.value.activeItem?.id == deletedId) {
                    audioController.stopAndClear()
                }
            },
            reportError = { title, msg, cat, showHealth, retry ->
                session.reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val backup: VaultBackupDelegate by lazy {
        VaultBackupDelegate(
            context = application,
            scope = scope,
            database = database,
            repository = repository,
            backupManager = backupManager,
            miniAppStateStore = miniAppStateStore,
            messenger = messenger,
            onBackupExported = { settingsAndAudit.recordBackupExportedNow() },
            onBackupVerified = { fmt -> settingsAndAudit.recordBackupVerifiedNow(fmt) },
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val securityAndBackup: VaultSecurityAndBackupDelegate by lazy {
        VaultSecurityAndBackupDelegate(
            scope = scope,
            database = database,
            repository = repository,
            messenger = messenger,
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val mediaLibrary: VaultMediaLibraryDelegate by lazy {
        VaultMediaLibraryDelegate(
            context = application,
            scope = scope,
            database = database,
            repository = repository,
            securityManager = securityManager,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, showHealth, retry ->
                session.reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val notesAndMiniApps: VaultNotesAndMiniAppsDelegate by lazy {
        VaultNotesAndMiniAppsDelegate(
            scope = scope,
            database = database,
            repository = repository,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    val fileManager: VaultFileManagerDelegate by lazy {
        VaultFileManagerDelegate(
            application = application,
            scope = scope,
            database = database,
            repository = repository,
            miniAppStateStore = miniAppStateStore,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, showHealth, retry ->
                session.reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val farGallery: VaultFarGalleryDelegate by lazy {
        VaultFarGalleryDelegate(
            application = application,
            scope = scope,
            database = database,
            thumbnailGenerator = thumbnailGenerator,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, showHealth, retry ->
                session.reportError(title = title, message = msg, category = cat, showHealthShortcut = showHealth, retryAction = retry)
            }
        )
    }

    val personalRecords: PersonalRecordsDelegate by lazy {
        PersonalRecordsDelegate(
            scope = scope,
            database = database,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            reportError = { title, msg, cat, err ->
                session.reportError(title = title, message = msg, category = cat, throwable = err)
            }
        )
    }

    val allSources: StateFlow<List<SourceEntity>> = repository.allSources
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val enabledSources: StateFlow<List<SourceEntity>> = repository.enabledSources
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allFolders: StateFlow<List<String>> = combine(
        repository.allFolders,
        session.isDecoyActive,
        com.example.security.DecoyStarterVaultStore.items
    ) { folders, isDecoy, decoyItems ->
        if (isDecoy) {
            decoyItems.map { it.folderName }.distinct().sorted().ifEmpty { listOf("Default") }
        } else folders
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val typeCountsAndBytes: StateFlow<List<com.example.data.dao.TypeCountBytes>> = combine(
        database.mediaDao().observeTypeCountsAndBytes(),
        session.isDecoyActive,
        com.example.security.DecoyStarterVaultStore.items
    ) { stats, isDecoy, decoyItems ->
        if (isDecoy) {
            decoyItems.groupBy { it.mediaType }.map { (type, list) ->
                com.example.data.dao.TypeCountBytes(type, list.size, list.sumOf { it.fileSizeBytes })
            }
        } else stats
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteMediaWindow: StateFlow<List<VaultMediaItem>> = combine(
        database.mediaDao().getFavoriteMediaWindow(16),
        session.isDecoyActive,
        com.example.security.DecoyStarterVaultStore.items
    ) { items, isDecoy, decoyItems ->
        if (isDecoy) decoyItems.filter { it.isFavorite }.take(16) else items
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentMediaWindow: StateFlow<List<VaultMediaItem>> = combine(
        database.mediaDao().getRecentMediaWindow(12),
        session.isDecoyActive,
        com.example.security.DecoyStarterVaultStore.items
    ) { items, isDecoy, decoyItems ->
        if (isDecoy) decoyItems.sortedByDescending { it.dateAdded }.take(12) else items
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allMedia: StateFlow<List<VaultMediaItem>> = combine(
        repository.allMedia,
        session.isDecoyActive,
        com.example.security.DecoyStarterVaultStore.items
    ) { media, isDecoy, decoyItems ->
        if (isDecoy) decoyItems else media
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashMedia: StateFlow<List<VaultMediaItem>> = combine(repository.trashMedia, session.isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashCount: StateFlow<Int> = combine(repository.trashCount, session.isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)
    val savedFilterViews: StateFlow<List<SavedFilterViewEntity>> = combine(
        database.savedFilterViewDao().getAllViews(), session.isDecoyActive
    ) { list, isDecoy -> if (isDecoy) emptyList() else list }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val walletEntries: StateFlow<List<SecretWalletEntry>> = combine(
        database.secretWalletDao().getAllEntries(), session.isDecoyActive
    ) { entries, isDecoy -> if (isDecoy) emptyList() else entries }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albumMetadata: StateFlow<Map<String, VaultAlbumEntity>> = combine(
        database.albumDao().getAllAlbums(), session.isDecoyActive
    ) { albums, isDecoy -> if (isDecoy) emptyMap() else albums.associateBy { it.folderName } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val allUserTags: StateFlow<List<String>> = combine(repository.allMedia, session.isDecoyActive) { media, isDecoy ->
        if (isDecoy) emptyList() else media.flatMap { it.parsedUserTags() }.distinct().sorted()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val browserBookmarks: StateFlow<List<BrowserBookmarkEntity>> = combine(
        database.browserBookmarkDao().getAllBookmarks(), session.isDecoyActive
    ) { list, isDecoy -> if (isDecoy) emptyList() else list }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playbackMemory: StateFlow<Map<Long, PlaybackMemoryEntity>> = database.playbackMemoryDao().getAllFlow()
        .map { list -> list.associateBy { it.mediaId } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val storageBreakdown: StateFlow<StorageBreakdown> = combine(allMedia, trashMedia) { active, trash ->
        val (freeBytes, totalBytes) = VaultHealthAuditor.readDeviceStorageStats()
        StorageAnalyzerCalculator.compute(active, trash, freeBytes, totalBytes)
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), StorageBreakdown())

    val vaultDirectories: StateFlow<List<VaultDirectoryEntity>> = combine(
        database.directoryDao().observeAll(),
        session.isDecoyActive
    ) { dirs, isDecoy -> if (isDecoy) emptyList() else dirs }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directoryStats: StateFlow<Map<Long, DirectoryStats>> = combine(
        vaultDirectories,
        allMedia
    ) { dirs, active ->
        VaultDirectoryRepository.computeDirectoryStats(dirs, active)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val mediaAlbumRefs: StateFlow<List<VaultMediaAlbumCrossRef>> = combine(
        database.mediaAlbumRefDao().observeAllRefs(),
        session.isDecoyActive
    ) { refs, isDecoy -> if (isDecoy) emptyList() else refs }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transferHistory: StateFlow<List<TransferHistoryEntity>> = combine(
        database.transferHistoryDao().observeRecent(100),
        session.isDecoyActive
    ) { list, isDecoy -> if (isDecoy) emptyList() else list }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTransfer: StateFlow<ActiveTransferState?> =
        repository.fileOperations?.activeTransfer ?: MutableStateFlow(null)

    val filter: VaultFilterAndSearchDelegate by lazy {
        VaultFilterAndSearchDelegate(
            scope = scope,
            database = database,
            repository = repository,
            scrollStore = scrollStore,
            messenger = messenger,
            isDecoyActive = session.isDecoyActive,
            allMedia = allMedia,
            trashMedia = trashMedia,
            notePlaintextCache = notesAndMiniApps.notePlaintextCache,
            albumMetadata = albumMetadata,
            mediaAlbumRefs = mediaAlbumRefs,
            onTabChanged = { selectedItemIds.value = emptySet() },
            reportError = { title, msg, cat, retry ->
                session.reportError(title = title, message = msg, category = cat, retryAction = retry)
            }
        )
    }

    fun runStartupMaintenance() {
        errorLog.attachDiagLogHook()
        scope.launch {
            try {
                errorLog.ingestPendingCrashSpools()
                withContext(Dispatchers.IO) {
                    repository.directoryRepository?.ensureRootAndStandardDirectories()
                    repository.reconcilePendingOperations()
                    repository.purgeOldTrash(settingsAndAudit.trashRetentionDays.value)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                session.reportError(
                    title = "Startup maintenance failed",
                    message = e.message ?: "Could not finish background vault housekeeping.",
                    category = ErrorCategory.STORAGE,
                    showHealthShortcut = true,
                    throwable = e
                )
            }
        }
    }
}
