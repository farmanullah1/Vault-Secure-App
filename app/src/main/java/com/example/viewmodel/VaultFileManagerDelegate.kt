package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.files.ApkPackageMetadata
import com.example.data.files.FileFormatHelper
import com.example.data.files.PdfQuickProperties
import com.example.data.files.VaultArchiveEngine
import com.example.data.files.VaultTextFileOps
import com.example.data.files.ZipCreationResult
import com.example.data.files.ZipExtractionResult
import com.example.data.files.ZipInspectResult
import com.example.data.health.ErrorCategory
import com.example.data.model.SourceEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.FileConflictEntry
import com.example.data.repository.FileConflictPolicy
import com.example.data.repository.VaultRepository
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingTransferConflict(
    val items: List<VaultMediaItem>,
    val targetDirectory: VaultDirectoryEntity,
    val isMove: Boolean,
    val conflicts: List<FileConflictEntry>
)

class VaultFileManagerDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val miniAppStateStore: MiniAppStateStore,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    private sealed class NavState {
        object Home : NavState()
        data class Dir(val dirId: Long) : NavState()
        data class Category(val category: FileManagerCategory) : NavState()
    }

    private val backStack = mutableListOf<NavState>()
    private val forwardStack = mutableListOf<NavState>()
    private var currentNavState: NavState = NavState.Home

    private val _currentDirectoryId = MutableStateFlow<Long?>(null)
    val currentDirectoryId: StateFlow<Long?> = _currentDirectoryId.asStateFlow()

    private val _activeCategory = MutableStateFlow<FileManagerCategory?>(null)
    val activeCategory: StateFlow<FileManagerCategory?> = _activeCategory.asStateFlow()

    private val _canGoBackDir = MutableStateFlow(false)
    val canGoBackDir: StateFlow<Boolean> = _canGoBackDir.asStateFlow()

    private val _canGoForwardDir = MutableStateFlow(false)
    val canGoForwardDir: StateFlow<Boolean> = _canGoForwardDir.asStateFlow()

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _directorySearchQuery = MutableStateFlow("")
    val directorySearchQuery: StateFlow<String> = _directorySearchQuery.asStateFlow()

    private val _showHiddenDirectories = MutableStateFlow(false)
    val showHiddenDirectories: StateFlow<Boolean> = _showHiddenDirectories.asStateFlow()

    private val _pinnedDirectoryIds = MutableStateFlow(miniAppStateStore.getPinnedDirectoryIds())
    val pinnedDirectoryIds: StateFlow<Set<Long>> = _pinnedDirectoryIds.asStateFlow()

    private val _favoriteDirectoryIds = MutableStateFlow(miniAppStateStore.getFavoriteDirectoryIds())
    val favoriteDirectoryIds: StateFlow<Set<Long>> = _favoriteDirectoryIds.asStateFlow()

    private val _pendingConflict = MutableStateFlow<PendingTransferConflict?>(null)
    val pendingConflict: StateFlow<PendingTransferConflict?> = _pendingConflict.asStateFlow()

    private val _archiveProgress = MutableStateFlow<Triple<Int, Int, String>?>(null)
    val archiveProgress: StateFlow<Triple<Int, Int, String>?> = _archiveProgress.asStateFlow()

    private val _permissionLostSources = MutableStateFlow<List<SourceEntity>>(emptyList())
    val permissionLostSources: StateFlow<List<SourceEntity>> = _permissionLostSources.asStateFlow()

    private fun applyNavState(next: NavState, recordHistory: Boolean) {
        if (recordHistory && currentNavState != next) {
            backStack.add(currentNavState)
            forwardStack.clear()
        }
        currentNavState = next
        when (next) {
            is NavState.Home -> {
                _currentDirectoryId.value = null
                _activeCategory.value = null
            }
            is NavState.Dir -> {
                _currentDirectoryId.value = next.dirId
                _activeCategory.value = null
            }
            is NavState.Category -> {
                _currentDirectoryId.value = null
                _activeCategory.value = next.category
            }
        }
        _directorySearchQuery.value = ""
        _canGoBackDir.value = backStack.isNotEmpty()
        _canGoForwardDir.value = forwardStack.isNotEmpty()
    }

    fun openHome() = applyNavState(NavState.Home, recordHistory = currentNavState != NavState.Home)

    fun openDirectory(directoryId: Long) = applyNavState(NavState.Dir(directoryId), recordHistory = true)

    fun openCategory(category: FileManagerCategory) = applyNavState(NavState.Category(category), recordHistory = true)

    fun navigateBackDirectory(): Boolean {
        val prev = backStack.removeLastOrNull() ?: return false
        forwardStack.add(currentNavState)
        applyNavState(prev, recordHistory = false)
        return true
    }

    fun navigateForwardDirectory(): Boolean {
        val next = forwardStack.removeLastOrNull() ?: return false
        backStack.add(currentNavState)
        applyNavState(next, recordHistory = false)
        return true
    }

    fun navigateUpDirectory(allDirs: List<VaultDirectoryEntity>): Boolean {
        val currentId = _currentDirectoryId.value ?: return false
        val current = allDirs.firstOrNull { it.id == currentId }
        val parentId = current?.parentId
        return if (parentId != null) {
            openDirectory(parentId)
            true
        } else {
            openHome()
            true
        }
    }

    fun resetOnLock() {
        backStack.clear()
        forwardStack.clear()
        applyNavState(NavState.Home, recordHistory = false)
        _pendingConflict.value = null
        _archiveProgress.value = null
    }

    fun toggleGridView() { _isGridView.value = !_isGridView.value }
    fun setSortOption(option: SortOption) { _sortOption.value = option }
    fun setDirectorySearchQuery(q: String) { _directorySearchQuery.value = q }
    fun toggleShowHiddenDirectories() { _showHiddenDirectories.value = !_showHiddenDirectories.value }

    fun togglePinDirectory(directoryId: Long) {
        val updated = _pinnedDirectoryIds.value.toMutableSet()
        if (!updated.add(directoryId)) updated.remove(directoryId)
        _pinnedDirectoryIds.value = updated
        miniAppStateStore.savePinnedDirectoryIds(updated)
    }

    fun toggleFavoriteDirectory(directoryId: Long) {
        val updated = _favoriteDirectoryIds.value.toMutableSet()
        if (!updated.add(directoryId)) updated.remove(directoryId)
        _favoriteDirectoryIds.value = updated
        miniAppStateStore.saveFavoriteDirectoryIds(updated)
    }

    fun refreshExternalSourcePermissions(sources: List<SourceEntity>) {
        if (isDecoyActive.value) {
            _permissionLostSources.value = emptyList()
            return
        }
        scope.launch(Dispatchers.IO) {
            val persisted = application.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission }
                .map { it.uri.toString() }
                .toSet()
            val lost = sources.filter { src ->
                src.enabled &&
                    src.treeUri.startsWith("content://") &&
                    src.treeUri !in persisted &&
                    runCatching {
                        val uri = Uri.parse(src.treeUri)
                        application.contentResolver.openInputStream(uri)?.close()
                        false
                    }.getOrDefault(true)
            }
            _permissionLostSources.value = lost
        }
    }

    fun createDirectory(parentId: Long?, name: String) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val repo = repository.directoryRepository ?: return@launch
                val created = repo.createDirectory(parentId, name)
                messenger.show("Created folder '${created.name}'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Create folder failed", e.message ?: "Could not create folder.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun renameDirectory(directoryId: Long, newName: String) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val ok = repository.directoryRepository?.renameDirectory(directoryId, newName) ?: false
                messenger.show(if (ok) "Folder renamed" else "Could not rename folder (name conflict or system folder)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Rename folder failed", e.message ?: "Unable to rename folder.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun moveDirectory(directoryId: Long, targetParentId: Long?) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val ok = repository.directoryRepository?.moveDirectory(directoryId, targetParentId) ?: false
                messenger.show(if (ok) "Folder moved" else "Cannot move folder to selected destination")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Move folder failed", e.message ?: "Unable to move folder.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun copyDirectory(directoryId: Long, targetParentId: Long?) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val repo = repository.directoryRepository ?: return@launch
                val ops = repository.fileOperations ?: return@launch
                val copied = repo.copyDirectory(directoryId, targetParentId, ops)
                messenger.show(if (copied != null) "Copied folder to '${copied.name}'" else "Unable to copy folder")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Copy folder failed", e.message ?: "Unable to copy folder.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun deleteDirectory(directoryId: Long) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val ok = repository.directoryRepository?.deleteDirectory(directoryId, moveContentsToRootDefault = true) ?: false
                if (ok && _currentDirectoryId.value == directoryId) {
                    navigateUpDirectory(emptyList())
                }
                messenger.show(if (ok) "Folder deleted (contents moved safely to Default)" else "System folders cannot be deleted")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Delete folder failed", e.message ?: "Unable to remove folder.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun setDirectoryHidden(directoryId: Long, hidden: Boolean) {
        if (isDecoyActive.value) return
        scope.launch {
            runCatching { repository.directoryRepository?.setDirectoryHidden(directoryId, hidden) }
            messenger.show(if (hidden) "Folder marked hidden" else "Folder unhidden")
        }
    }

    fun copyOrMoveItems(
        items: List<VaultMediaItem>,
        targetDirectory: VaultDirectoryEntity,
        isMove: Boolean
    ) {
        if (isDecoyActive.value || items.isEmpty()) return
        scope.launch {
            val fileOps = repository.fileOperations ?: return@launch
            try {
                val conflicts = fileOps.detectConflicts(items, targetDirectory.id)
                if (conflicts.isNotEmpty()) {
                    _pendingConflict.value = PendingTransferConflict(
                        items = items,
                        targetDirectory = targetDirectory,
                        isMove = isMove,
                        conflicts = conflicts
                    )
                    return@launch
                }
                executeTransferWithPolicy(items, targetDirectory, isMove, FileConflictPolicy.KEEP_BOTH)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    if (isMove) "Move failed" else "Copy failed",
                    e.message ?: "Transfer could not be started.",
                    ErrorCategory.STORAGE,
                    true
                ) { copyOrMoveItems(items, targetDirectory, isMove) }
            }
        }
    }

    fun resolvePendingConflict(policy: FileConflictPolicy) {
        val pending = _pendingConflict.value ?: return
        _pendingConflict.value = null
        scope.launch {
            executeTransferWithPolicy(pending.items, pending.targetDirectory, pending.isMove, policy)
        }
    }

    fun dismissPendingConflict() {
        _pendingConflict.value = null
    }

    private suspend fun executeTransferWithPolicy(
        items: List<VaultMediaItem>,
        targetDirectory: VaultDirectoryEntity,
        isMove: Boolean,
        policy: FileConflictPolicy
    ) {
        val fileOps = repository.fileOperations ?: return
        val result = if (isMove) {
            fileOps.moveItemsToDirectory(
                items = items,
                targetDirectory = targetDirectory,
                conflictPolicy = policy,
                onTrashReplaced = { existing -> repository.moveToTrash(existing) }
            )
        } else {
            fileOps.copyItemsToDirectory(
                items = items,
                targetDirectory = targetDirectory,
                conflictPolicy = policy,
                onTrashReplaced = { existing -> repository.moveToTrash(existing) }
            )
        }
        val verb = if (isMove) "Moved" else "Copied"
        messenger.show("$verb ${result.succeeded} item(s)" + if (result.skipped > 0) " (${result.skipped} skipped)" else "")
        if (result.failed > 0) {
            reportError(
                "$verb with ${result.failed} failure(s)",
                "Some items could not be verified or written. Original files were preserved.",
                ErrorCategory.STORAGE,
                true
            ) {
                scope.launch { executeTransferWithPolicy(items, targetDirectory, isMove, policy) }
            }
        }
    }

    fun renameFile(item: VaultMediaItem, newName: String) {
        if (isDecoyActive.value) return
        scope.launch {
            val ok = repository.fileOperations?.renameItem(item, newName) ?: false
            messenger.show(if (ok) "Renamed successfully" else "Invalid filename")
        }
    }

    fun cancelActiveTransfer() {
        repository.fileOperations?.cancelActiveTransfer()
    }

    fun clearFinishedTransfers() {
        scope.launch(Dispatchers.IO) {
            runCatching { database.transferHistoryDao().clearFinished() }
        }
    }

    suspend fun computeSha256(item: VaultMediaItem): String? {
        return repository.fileOperations?.computeAndCacheSha256(item)
    }

    suspend fun inspectApk(item: VaultMediaItem): ApkPackageMetadata? {
        return FileFormatHelper.inspectApkMetadata(application, item)
    }

    suspend fun inspectPdf(item: VaultMediaItem): PdfQuickProperties? {
        return FileFormatHelper.inspectPdfProperties(application, item)
    }

    suspend fun buildOpenWithIntent(item: VaultMediaItem): Intent? {
        return FileFormatHelper.buildOpenWithChooserIntent(application, item)
    }

    fun createZipArchive(
        items: List<VaultMediaItem>,
        archiveName: String,
        targetDirectory: VaultDirectoryEntity,
        onCreated: (ZipCreationResult) -> Unit = {}
    ) {
        if (isDecoyActive.value || items.isEmpty()) return
        scope.launch {
            val fileOps = repository.fileOperations ?: return@launch
            val dirRepo = repository.directoryRepository ?: return@launch
            _archiveProgress.value = Triple(0, items.size, archiveName)
            val result = VaultArchiveEngine.createZipArchive(
                context = application,
                items = items,
                archiveBaseName = archiveName,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                openStream = fileOps::openDecryptedStream,
                onProgress = { idx, total, name ->
                    _archiveProgress.value = Triple(idx, total, name)
                }
            )
            _archiveProgress.value = null
            if (result.archiveMediaId != null) {
                messenger.show("Created encrypted archive with ${result.archivedCount} item(s)")
            } else {
                reportError("Archive creation failed", result.errorMessage ?: "Could not create ZIP.", ErrorCategory.STORAGE, false, null)
            }
            onCreated(result)
        }
    }

    suspend fun listZipEntries(item: VaultMediaItem): ZipInspectResult {
        val fileOps = repository.fileOperations
            ?: return ZipInspectResult.Error("File operations unavailable")
        return VaultArchiveEngine.listZipEntries(item, fileOps::openDecryptedStream)
    }

    fun extractZipArchive(
        zipItem: VaultMediaItem,
        selectedEntryNames: Set<String>?,
        targetDirectory: VaultDirectoryEntity,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        onDone: (ZipExtractionResult) -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        scope.launch {
            val fileOps = repository.fileOperations ?: return@launch
            val dirRepo = repository.directoryRepository ?: return@launch
            _archiveProgress.value = Triple(0, selectedEntryNames?.size ?: 1, zipItem.fileName)
            val result = VaultArchiveEngine.extractZipEntries(
                context = application,
                zipItem = zipItem,
                selectedEntryNames = selectedEntryNames,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                openStream = fileOps::openDecryptedStream,
                conflictPolicy = conflictPolicy,
                onProgress = { p, total, name ->
                    _archiveProgress.value = Triple(p, total, name)
                }
            )
            _archiveProgress.value = null
            if (result.errorMessage != null) {
                reportError("ZIP extraction notice", result.errorMessage, ErrorCategory.STORAGE, false, null)
            } else {
                val unsafeSuffix = if (result.skippedUnsafe > 0) " (${result.skippedUnsafe} unsafe paths blocked)" else ""
                messenger.show("Extracted ${result.extractedCount} file(s) to ${targetDirectory.name}$unsafeSuffix")
            }
            onDone(result)
        }
    }

    suspend fun readTextContent(item: VaultMediaItem): Result<String> {
        val fileOps = repository.fileOperations
            ?: return Result.failure(IllegalStateException("File operations unavailable"))
        return VaultTextFileOps.readTextContent(item, fileOps)
    }

    suspend fun saveEditedTextFile(item: VaultMediaItem, newText: String): Result<VaultMediaItem> {
        val res = VaultTextFileOps.saveEditedTextFile(application, item, newText, database.mediaDao())
        if (res.isSuccess) {
            messenger.show("Saved encrypted '${item.fileName}'")
        } else {
            DiagLog.e("file_editor", "Save text failed", res.exceptionOrNull())
        }
        return res
    }

    fun createTextFile(
        fileName: String,
        content: String,
        targetDirectory: VaultDirectoryEntity,
        onCreated: (Long?) -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        scope.launch {
            val dirRepo = repository.directoryRepository ?: return@launch
            val res = VaultTextFileOps.createEncryptedTextFile(
                context = application,
                requestedName = fileName,
                content = content,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo
            )
            res.onSuccess { created ->
                messenger.show("Created '${created.fileName}'")
                onCreated(created.id)
            }.onFailure { err ->
                reportError("Create text file failed", err.message ?: "Could not save file.", ErrorCategory.STORAGE, false, null)
                onCreated(null)
            }
        }
    }

    suspend fun resolveDirectoryByPathOrDefault(folderName: String): VaultDirectoryEntity? =
        withContext(Dispatchers.IO) {
            repository.directoryRepository?.getOrCreatePath(folderName.ifBlank { "Default" })
        }
}
