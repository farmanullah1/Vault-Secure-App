package com.example.viewmodel

import android.net.Uri
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal class VaultMediaTrashAndSyncHelper(
    private val scope: CoroutineScope,
    private val repository: VaultRepository,
    private val messenger: TransientMessenger,
    private val selectedItemIds: MutableStateFlow<Set<Long>>,
    private val hasNoMedia: MutableStateFlow<Boolean>,
    private val importProgress: MutableStateFlow<ImportProgress?>,
    private val onItemDeleted: (Long) -> Unit,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    fun deleteSelectedItems(allMedia: List<VaultMediaItem>) {
        val idsToDelete = selectedItemIds.value
        if (idsToDelete.isEmpty()) return
        scope.launch {
            try {
                val itemsToDelete = allMedia.filter { idsToDelete.contains(it.id) }
                repository.moveToTrashBatch(itemsToDelete)
                itemsToDelete.forEach { onItemDeleted(it.id) }
                selectedItemIds.value = emptySet()
                if (itemsToDelete.isNotEmpty()) {
                    messenger.show(
                        text = "Moved ${itemsToDelete.size} item(s) to Recycle Bin",
                        actionLabel = "Undo"
                    ) {
                        scope.launch {
                            runCatching { repository.restoreFromTrashBatch(itemsToDelete) }
                                .onSuccess { messenger.show("Restored ${itemsToDelete.size} item(s)") }
                        }
                    }
                }
            } catch (e: Exception) {
                reportError(
                    "Move to Recycle Bin failed",
                    e.message ?: "Could not move selected items to Recycle Bin.",
                    ErrorCategory.STORAGE,
                    false
                ) { deleteSelectedItems(allMedia) }
            }
        }
    }

    fun restoreSelectedFromTrash(trashMedia: List<VaultMediaItem>) {
        val idsToRestore = selectedItemIds.value
        if (idsToRestore.isEmpty()) return
        scope.launch {
            try {
                val items = trashMedia.filter { idsToRestore.contains(it.id) }
                repository.restoreFromTrashBatch(items)
                selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    "Restore failed",
                    e.message ?: "Could not restore selected items from Recycle Bin.",
                    ErrorCategory.STORAGE,
                    false
                ) { restoreSelectedFromTrash(trashMedia) }
            }
        }
    }

    fun restoreAllFromTrash(trashMedia: List<VaultMediaItem>) {
        if (trashMedia.isEmpty()) return
        scope.launch {
            try {
                repository.restoreFromTrashBatch(trashMedia)
                selectedItemIds.value = emptySet()
                messenger.show("Restored ${trashMedia.size} item(s) from Recycle Bin")
            } catch (e: Exception) {
                reportError(
                    "Restore all failed",
                    e.message ?: "Could not restore items from Recycle Bin.",
                    ErrorCategory.STORAGE,
                    false
                ) { restoreAllFromTrash(trashMedia) }
            }
        }
    }

    fun permanentlyDeleteSelected(trashMedia: List<VaultMediaItem>, secureShred: Boolean) {
        val ids = selectedItemIds.value
        if (ids.isEmpty()) return
        scope.launch {
            try {
                val items = trashMedia.filter { ids.contains(it.id) }
                repository.permanentDeleteBatch(items, secureShred)
                selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    "Permanent delete failed",
                    e.message ?: "Could not permanently remove selected items.",
                    ErrorCategory.STORAGE,
                    false
                ) { permanentlyDeleteSelected(trashMedia, secureShred) }
            }
        }
    }

    fun refreshNoMediaStatus() {
        scope.launch {
            try {
                hasNoMedia.value = repository.checkNoMediaStatus()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("storage", "Failed checking .nomedia status: ${e.javaClass.simpleName}")
            }
        }
    }

    fun ensureNoMedia() {
        scope.launch {
            try {
                hasNoMedia.value = repository.ensureNoMediaFile()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Gallery shield failed",
                    e.message ?: "Could not write .nomedia shield in vault folder.",
                    ErrorCategory.STORAGE,
                    false
                ) { ensureNoMedia() }
            }
        }
    }

    fun syncFolder() {
        scope.launch {
            try {
                repository.syncVaultFolder()
                refreshNoMediaStatus()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Folder sync failed",
                    e.message ?: "Could not access configured vault storage folder.",
                    ErrorCategory.STORAGE,
                    true
                ) { syncFolder() }
            }
        }
    }

    fun importMedia(uris: List<Uri>, isMove: Boolean) {
        scope.launch {
            try {
                repository.importFiles(uris, isMove) { progress ->
                    importProgress.value = progress
                    if (!progress.errorMessage.isNullOrBlank()) {
                        reportError(
                            "Import incomplete",
                            progress.errorMessage,
                            ErrorCategory.STORAGE,
                            true
                        ) { importMedia(uris, isMove) }
                    }
                }
            } catch (e: Exception) {
                reportError(
                    "Import failed",
                    e.message ?: "Unable to read selected files.",
                    ErrorCategory.STORAGE,
                    true
                ) { importMedia(uris, isMove) }
            }
        }
    }

    fun deleteItem(item: VaultMediaItem) {
        scope.launch {
            try {
                repository.moveToTrash(item)
                onItemDeleted(item.id)
                messenger.show(
                    text = "Moved to Recycle Bin",
                    actionLabel = "Undo"
                ) {
                    scope.launch {
                        runCatching { repository.restoreFromTrash(item) }
                            .onSuccess { messenger.show("Restored '${item.fileName}'") }
                    }
                }
            } catch (e: Exception) {
                reportError(
                    "Could not move to Trash",
                    e.message ?: "Failed updating ${item.fileName}.",
                    ErrorCategory.STORAGE,
                    false
                ) { deleteItem(item) }
            }
        }
    }

    fun restoreItemFromTrash(item: VaultMediaItem) {
        scope.launch {
            try {
                repository.restoreFromTrash(item)
            } catch (e: Exception) {
                reportError(
                    "Restore failed",
                    e.message ?: "Could not restore ${item.fileName}.",
                    ErrorCategory.STORAGE,
                    true
                ) { restoreItemFromTrash(item) }
            }
        }
    }

    fun permanentDeleteItem(item: VaultMediaItem, secureShred: Boolean) {
        scope.launch {
            try {
                repository.permanentDelete(item, secureShred)
            } catch (e: Exception) {
                reportError(
                    "Permanent delete failed",
                    e.message ?: "Unable to erase ${item.fileName}.",
                    ErrorCategory.STORAGE,
                    false
                ) { permanentDeleteItem(item, secureShred) }
            }
        }
    }

    fun emptyTrash(secureShred: Boolean) {
        scope.launch {
            try {
                repository.emptyTrash(secureShred)
            } catch (e: Exception) {
                reportError(
                    "Could not empty Trash",
                    e.message ?: "Some items could not be removed.",
                    ErrorCategory.STORAGE,
                    false
                ) { emptyTrash(secureShred) }
            }
        }
    }

    fun restoreMedia(item: VaultMediaItem, destinationUri: Uri, deleteFromVault: Boolean) {
        scope.launch {
            try {
                repository.restoreOrExportMedia(item, destinationUri, deleteFromVault)
                messenger.show("Exported '${item.fileName}'")
            } catch (e: Exception) {
                reportError(
                    "Export failed",
                    e.message ?: "Could not export ${item.fileName}.",
                    ErrorCategory.STORAGE,
                    true
                ) { restoreMedia(item, destinationUri, deleteFromVault) }
            }
        }
    }
}
