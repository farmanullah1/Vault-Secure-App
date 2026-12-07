package com.example.viewmodel

import android.app.Application
import android.net.Uri
import com.example.core.CrashGuard
import com.example.data.backup.BackupManager
import com.example.data.db.DbGuard
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.health.VaultHealthAuditor
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.data.storage.StorageWatcher
import com.example.security.IntruderCaptureManager
import com.example.security.PinSecurityManager
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.plus

/**
 * Dependency graph & delegate wiring for [VaultViewModel], keeping the public ViewModel
 * surface compact while preserving constructorless Compose creation.
 */
internal class VaultViewModelWiring(
    application: Application,
    viewModelScope: CoroutineScope,
    selectedItemIds: MutableStateFlow<Set<Long>>,
    hasNoMedia: MutableStateFlow<Boolean>,
    importProgress: MutableStateFlow<ImportProgress?>
) {
    val securityManager = PinSecurityManager(application)
    val miniAppStateStore = MiniAppStateStore(application)
    val messenger = TransientMessenger()
    val thumbnailGenerator = ThumbnailGenerator(application)
    val scrollStore = ScrollStore()
    val database = VaultDatabase.getInstance(application)
    val repository = VaultRepository(
        application,
        database.mediaDao(),
        database.operationJournalDao(),
        database.sourceDao(),
        securityManager,
        thumbnailGenerator,
        database.playbackMemoryDao(),
        database.mediaBookmarkDao(),
        miniAppStateStore,
        database.directoryDao(),
        database.albumDao(),
        database.mediaAlbumRefDao(),
        database.transferHistoryDao()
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
    val backupManager by lazy { BackupManager(application.contentResolver) }

    private val coroutineErrorHandler = CoroutineExceptionHandler { _, throwable ->
        com.example.core.DiagLog.e(
            "ViewModel",
            "Unhandled coroutine exception prevented: ${throwable.message}",
            throwable,
            notifyPersistentHook = false
        )
        runCatching {
            delegates.session.reportError(
                title = "Unexpected background error",
                message = throwable.message ?: throwable.javaClass.simpleName,
                category = ErrorCategory.GENERAL,
                throwable = throwable
            )
        }
    }
    val delegateScope = viewModelScope + coroutineErrorHandler

    val delegates: VaultViewModelDelegates = VaultViewModelDelegates(
        application = application,
        scope = delegateScope,
        database = database,
        repository = repository,
        securityManager = securityManager,
        miniAppStateStore = miniAppStateStore,
        messenger = messenger,
        scrollStore = scrollStore,
        thumbnailGenerator = thumbnailGenerator,
        healthAuditor = healthAuditor,
        dbGuard = dbGuard,
        crashGuard = crashGuard,
        backupManager = backupManager,
        selectedItemIds = selectedItemIds,
        hasNoMedia = hasNoMedia,
        importProgress = importProgress
    )
}
