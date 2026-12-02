package com.example.viewmodel

import android.app.Application
import android.net.Uri
import com.example.data.background.FarGallerySyncScheduler
import com.example.data.db.VaultDatabase
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.fargallery.FarGallerySyncSummary
import com.example.data.health.ErrorCategory
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.repository.VaultDirectoryRepository
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VaultFarGalleryDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    private val directoryRepository: VaultDirectoryRepository by lazy {
        VaultDirectoryRepository(
            database.directoryDao(),
            database.mediaDao(),
            database.albumDao(),
            database.mediaAlbumRefDao()
        )
    }

    val syncRepository: FarGallerySyncRepository by lazy {
        FarGallerySyncRepository(
            context = application,
            farGalleryDao = database.farGalleryDao(),
            mediaDao = database.mediaDao(),
            albumDao = database.albumDao(),
            mediaAlbumRefDao = database.mediaAlbumRefDao(),
            operationJournalDao = database.operationJournalDao(),
            directoryRepository = directoryRepository,
            thumbnailGenerator = thumbnailGenerator
        )
    }

    val primaryConnection: StateFlow<FarGalleryConnectionEntity?> = combine(
        database.farGalleryDao().observePrimaryConnection(),
        isDecoyActive
    ) { conn, decoy ->
        if (decoy) null else conn
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    val syncItems: StateFlow<List<FarGallerySyncItemEntity>> = primaryConnection.flatMapLatest { conn ->
        if (conn == null) flowOf(emptyList())
        else database.farGalleryDao().observeSyncItems(conn.id, 200)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncSummary = MutableStateFlow<FarGallerySyncSummary?>(null)
    val lastSyncSummary: StateFlow<FarGallerySyncSummary?> = _lastSyncSummary.asStateFlow()

    fun connectSafFolder(treeUri: Uri) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                _isSyncing.value = true
                val conn = syncRepository.connectSafFolder(treeUri, takePersistable = true)
                FarGallerySyncScheduler.reschedule(application, conn)
                val summary = syncRepository.syncConnection(conn.id, isVaultUnlocked = true)
                _lastSyncSummary.value = summary
                messenger.show(summary.message.ifBlank { "Far Gallery folder connected" })
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Far Gallery connection failed",
                    e.message ?: "Could not connect selected Far Gallery folder.",
                    ErrorCategory.STORAGE,
                    false
                ) { connectSafFolder(treeUri) }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun enableShareFallback() {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val conn = syncRepository.enableShareFallbackMode()
                FarGallerySyncScheduler.reschedule(application, conn)
                messenger.show("Far Gallery Share Import mode enabled")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Far Gallery update failed",
                    e.message ?: "Could not enable Share Import mode.",
                    ErrorCategory.STORAGE,
                    false,
                    null
                )
            }
        }
    }

    fun syncNow(retryFailedOnly: Boolean = false) {
        if (isDecoyActive.value || _isSyncing.value) return
        scope.launch {
            val conn = database.farGalleryDao().getPrimaryConnection()
            if (conn == null) {
                messenger.show("Choose a Far Gallery folder or enable Share Import first")
                return@launch
            }
            _isSyncing.value = true
            try {
                val summary = syncRepository.syncConnection(
                    connectionId = conn.id,
                    isVaultUnlocked = true,
                    retryFailedOnly = retryFailedOnly
                )
                _lastSyncSummary.value = summary
                if (summary.message.isNotBlank()) messenger.show(summary.message)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Far Gallery sync failed",
                    e.message ?: "Could not complete Far Gallery sync.",
                    ErrorCategory.STORAGE,
                    true
                ) { syncNow(retryFailedOnly) }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun onVaultUnlockedAutoSync() {
        if (isDecoyActive.value || _isSyncing.value) return
        scope.launch {
            try {
                val conn = database.farGalleryDao().getPrimaryConnection() ?: return@launch
                if (!conn.manualOnly &&
                    conn.status == FarGalleryConnectionEntity.STATUS_CONNECTED &&
                    conn.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER
                ) {
                    _isSyncing.value = true
                    val summary = syncRepository.syncConnection(conn.id, isVaultUnlocked = true)
                    _lastSyncSummary.value = summary
                    if (summary.importedCount > 0 || summary.permissionLost) {
                        messenger.show(summary.message)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Silent auto-sync fallback; manual sync surfaces actionable banner
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun togglePause() {
        if (isDecoyActive.value) return
        scope.launch {
            val conn = database.farGalleryDao().getPrimaryConnection() ?: return@launch
            val willPause = conn.status != FarGalleryConnectionEntity.STATUS_PAUSED
            syncRepository.setPaused(conn.id, willPause)
            val refreshed = database.farGalleryDao().getConnectionById(conn.id)
            FarGallerySyncScheduler.reschedule(application, refreshed)
            messenger.show(if (willPause) "Far Gallery sync paused" else "Far Gallery sync resumed")
        }
    }

    fun disconnect() {
        if (isDecoyActive.value) return
        scope.launch {
            val conn = database.farGalleryDao().getPrimaryConnection() ?: return@launch
            syncRepository.disconnect(conn.id)
            FarGallerySyncScheduler.reschedule(application, null)
            messenger.show("Far Gallery disconnected. Encrypted copies stay safe in vault.")
        }
    }

    fun updatePreferences(updated: FarGalleryConnectionEntity) {
        if (isDecoyActive.value) return
        scope.launch {
            syncRepository.updatePreferences(updated)
            FarGallerySyncScheduler.reschedule(application, updated)
        }
    }
}
