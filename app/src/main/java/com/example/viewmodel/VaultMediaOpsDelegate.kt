package com.example.viewmodel

import android.net.Uri
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel delegate coordinating media CRUD, Recycle Bin, batch actions,
 * redaction/voice notes, playback resume positions, tags, and SAF sync/import.
 */
class VaultMediaOpsDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val isIncognito: StateFlow<Boolean>,
    private val selectedItemIds: MutableStateFlow<Set<Long>>,
    private val hasNoMedia: MutableStateFlow<Boolean>,
    private val importProgress: MutableStateFlow<ImportProgress?>,
    private val onItemDeleted: (Long) -> Unit = {},
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    fun savePlaybackPosition(mediaId: Long, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0 || isIncognito.value) return
        scope.launch {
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
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("playback", "Failed saving resume point: ${e.javaClass.simpleName}")
            }
        }
    }

    fun clearPlaybackPosition(mediaId: Long) {
        scope.launch {
            try {
                database.playbackMemoryDao().delete(mediaId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("playback", "Failed clearing resume point: ${e.javaClass.simpleName}")
            }
        }
    }

    fun deleteSelectedItems(allMedia: List<VaultMediaItem>) {
        val idsToDelete = selectedItemIds.value
        if (idsToDelete.isEmpty()) return
        scope.launch {
            try {
                val itemsToDelete = allMedia.filter { idsToDelete.contains(it.id) }
                repository.moveToTrashBatch(itemsToDelete)
                itemsToDelete.forEach { onItemDeleted(it.id) }
                selectedItemIds.value = emptySet()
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

    fun batchMoveSelected(folderName: String) {
        val ids = selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        scope.launch {
            try {
                repository.batchMoveToFolder(ids, folderName)
                selectedItemIds.value = emptySet()
            } catch (e: Exception) {
                reportError(
                    "Move to album failed",
                    e.message ?: "Could not move items into '$folderName'.",
                    ErrorCategory.STORAGE,
                    false
                ) { batchMoveSelected(folderName) }
            }
        }
    }

    fun linkSelectedToAlbum(folderName: String) {
        val ids = selectedItemIds.value.toList()
        if (ids.isEmpty() || folderName.isBlank()) return
        scope.launch {
            try {
                repository.linkItemsToAlbum(ids, folderName)
                selectedItemIds.value = emptySet()
                messenger.show("Linked ${ids.size} item(s) to '$folderName'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Link to album failed",
                    e.message ?: "Could not link items to '$folderName'.",
                    ErrorCategory.STORAGE,
                    false
                ) { linkSelectedToAlbum(folderName) }
            }
        }
    }

    fun unlinkItemFromAlbum(mediaId: Long, folderName: String) {
        scope.launch {
            try {
                repository.unlinkItemFromAlbum(mediaId, folderName)
                messenger.show("Removed from '$folderName'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("album", "Failed unlinking item: ${e.javaClass.simpleName}")
            }
        }
    }

    fun moveItemToAlbum(mediaId: Long, folderName: String) {
        val clean = folderName.trim().ifBlank { return }
        scope.launch {
            try {
                repository.batchMoveToFolder(listOf(mediaId), clean)
                messenger.show("Moved to '$clean'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Move to album failed",
                    e.message ?: "Could not move item into '$clean'.",
                    ErrorCategory.STORAGE,
                    false
                ) { moveItemToAlbum(mediaId, clean) }
            }
        }
    }

    fun linkItemToAlbum(mediaId: Long, folderName: String) {
        val clean = folderName.trim().ifBlank { return }
        scope.launch {
            try {
                repository.linkItemsToAlbum(listOf(mediaId), clean)
                messenger.show("Linked to '$clean'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Link to album failed",
                    e.message ?: "Could not link item to '$clean'.",
                    ErrorCategory.STORAGE,
                    false
                ) { linkItemToAlbum(mediaId, clean) }
            }
        }
    }

    fun batchFavoriteSelected(isFav: Boolean) {
        val ids = selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        scope.launch {
            try {
                repository.batchSetFavorite(ids, isFav)
                selectedItemIds.value = emptySet()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Update favorites failed",
                    e.message ?: "Could not update favorite state for selected items.",
                    ErrorCategory.STORAGE,
                    false
                ) { batchFavoriteSelected(isFav) }
            }
        }
    }

    fun batchExportSelected(allMedia: List<VaultMediaItem>, destinationTreeUri: Uri) {
        val ids = selectedItemIds.value
        val targets = allMedia.filter { ids.contains(it.id) }
        if (targets.isEmpty()) return
        scope.launch {
            var exported = 0
            try {
                for (item in targets) {
                    if (repository.restoreOrExportMedia(item, destinationTreeUri, deleteFromVault = false)) {
                        exported++
                    }
                }
                selectedItemIds.value = emptySet()
                messenger.show("Exported $exported of ${targets.size} item(s)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Batch export failed",
                    e.message ?: "Could not export selected items.",
                    ErrorCategory.STORAGE,
                    true
                ) { batchExportSelected(allMedia, destinationTreeUri) }
            }
        }
    }

    fun saveEditedPhoto(
        originalItem: VaultMediaItem,
        bitmap: android.graphics.Bitmap,
        replaceOriginal: Boolean,
        onSaved: (Long) -> Unit
    ) {
        scope.launch {
            try {
                val savedId = repository.saveEditedPhoto(originalItem, bitmap, replaceOriginal)
                messenger.show(
                    if (replaceOriginal) "Original replaced cleanly in safe"
                    else "Edited copy saved to safe"
                )
                onSaved(savedId)
            } catch (e: Exception) {
                reportError(
                    "Save edited photo failed",
                    e.message ?: "Unable to write edited image to vault.",
                    ErrorCategory.MEDIA,
                    false
                ) { saveEditedPhoto(originalItem, bitmap, replaceOriginal, onSaved) }
            }
        }
    }

    fun saveRedactedPhoto(originalItem: VaultMediaItem, bitmap: android.graphics.Bitmap, onSaved: (Long) -> Unit) {
        saveEditedPhoto(originalItem, bitmap, replaceOriginal = false, onSaved = onSaved)
    }

    fun saveVoiceNote(file: java.io.File, title: String) {
        scope.launch {
            try {
                repository.saveVoiceNote(file, title)
                messenger.show("Voice note saved to safe")
            } catch (e: Exception) {
                reportError(
                    "Voice note save failed",
                    e.message ?: "Could not move recording into vault.",
                    ErrorCategory.MEDIA,
                    false
                ) { saveVoiceNote(file, title) }
            }
        }
    }

    fun sanitizePhoto(item: VaultMediaItem, onDone: (Boolean) -> Unit) {
        scope.launch {
            try {
                val success = repository.sanitizePhotoExif(item)
                if (success) {
                    messenger.show("GPS & EXIF stripped (Saved clean copy)")
                } else {
                    reportError(
                        "EXIF strip failed",
                        "Could not create sanitized copy of ${item.fileName}.",
                        ErrorCategory.MEDIA,
                        true
                    ) { sanitizePhoto(item, onDone) }
                }
                onDone(success)
            } catch (e: Exception) {
                reportError(
                    "EXIF strip error",
                    e.message ?: "Unexpected image error.",
                    ErrorCategory.MEDIA,
                    true
                ) { sanitizePhoto(item, onDone) }
                onDone(false)
            }
        }
    }

    fun batchRenameSelected(pairs: List<Pair<VaultMediaItem, String>>) {
        scope.launch {
            try {
                repository.batchRename(pairs)
                selectedItemIds.value = emptySet()
                messenger.show("${pairs.size} items renamed")
            } catch (e: Exception) {
                reportError(
                    "Batch rename failed",
                    e.message ?: "Some filenames could not be updated.",
                    ErrorCategory.STORAGE,
                    false
                ) { batchRenameSelected(pairs) }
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

    fun toggleFavorite(item: VaultMediaItem) {
        scope.launch {
            try {
                repository.toggleFavorite(item)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Favorite update failed",
                    e.message ?: "Could not update '${item.fileName}'.",
                    ErrorCategory.STORAGE,
                    false
                ) { toggleFavorite(item) }
            }
        }
    }

    fun updatePlaybackPosition(id: Long, positionMs: Long) {
        scope.launch {
            try {
                repository.updateLastPlayedPosition(id, positionMs)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("playback", "Failed updating play position: ${e.javaClass.simpleName}")
            }
        }
    }

    fun markMediaViewed(id: Long) {
        if (isIncognito.value || isDecoyActive.value) return
        scope.launch {
            runCatching { repository.markMediaViewed(id) }
        }
    }

    fun markMediaPlayed(id: Long) {
        if (isIncognito.value || isDecoyActive.value) return
        scope.launch {
            runCatching { repository.markMediaPlayed(id) }
        }
    }

    fun updateItemTags(itemId: Long, tags: List<String>) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                repository.updateTagsForItems(listOf(itemId), tags)
                messenger.show("Updated tags")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Update tags failed",
                    e.message ?: "Could not update item tags.",
                    ErrorCategory.STORAGE,
                    false
                ) { updateItemTags(itemId, tags) }
            }
        }
    }

    fun updateTagsForSelected(tags: List<String>) {
        val ids = selectedItemIds.value.toList()
        if (isDecoyActive.value || ids.isEmpty()) return
        scope.launch {
            try {
                repository.updateTagsForItems(ids, tags)
                selectedItemIds.value = emptySet()
                messenger.show("Updated tags on ${ids.size} item(s)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Batch tag update failed",
                    e.message ?: "Could not update tags on selected items.",
                    ErrorCategory.STORAGE,
                    false
                ) { updateTagsForSelected(tags) }
            }
        }
    }
}
