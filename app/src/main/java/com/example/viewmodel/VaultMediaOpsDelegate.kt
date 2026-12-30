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

    private val trashSyncHelper = VaultMediaTrashAndSyncHelper(
        scope = scope,
        repository = repository,
        messenger = messenger,
        selectedItemIds = selectedItemIds,
        hasNoMedia = hasNoMedia,
        importProgress = importProgress,
        onItemDeleted = onItemDeleted,
        reportError = reportError
    )

    fun deleteSelectedItems(allMedia: List<VaultMediaItem>) =
        trashSyncHelper.deleteSelectedItems(allMedia)

    fun restoreSelectedFromTrash(trashMedia: List<VaultMediaItem>) =
        trashSyncHelper.restoreSelectedFromTrash(trashMedia)

    fun restoreAllFromTrash(trashMedia: List<VaultMediaItem>) =
        trashSyncHelper.restoreAllFromTrash(trashMedia)

    fun permanentlyDeleteSelected(trashMedia: List<VaultMediaItem>, secureShred: Boolean) =
        trashSyncHelper.permanentlyDeleteSelected(trashMedia, secureShred)

    private fun showWithUndo(text: String, undoAction: suspend () -> Unit) {
        messenger.show(text, actionLabel = "Undo") {
            scope.launch { runCatching { undoAction() } }
        }
    }

    fun batchMoveSelected(folderName: String, allMedia: List<VaultMediaItem> = emptyList()) {
        val ids = selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        val previousFolders = VaultUndoSnapshots.captureFolders(allMedia, ids)
        scope.launch {
            try {
                repository.batchMoveToFolder(ids, folderName)
                selectedItemIds.value = emptySet()
                val msg = "Moved ${ids.size} item(s) to '$folderName'"
                if (previousFolders.isNotEmpty()) {
                    showWithUndo(msg) {
                        VaultUndoSnapshots.groupByFolder(previousFolders).forEach { (oldFolder, groupIds) ->
                            repository.batchMoveToFolder(groupIds, oldFolder)
                        }
                    }
                } else messenger.show(msg)
            } catch (e: Exception) {
                reportError("Move to album failed", e.message ?: "Could not move items into '$folderName'.", ErrorCategory.STORAGE, false) {
                    batchMoveSelected(folderName, allMedia)
                }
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

    fun moveItemToAlbum(mediaId: Long, folderName: String, allMedia: List<VaultMediaItem> = emptyList()) {
        val clean = folderName.trim().ifBlank { return }
        val previousFolder = VaultUndoSnapshots.captureFolders(allMedia, listOf(mediaId))[mediaId]
        scope.launch {
            try {
                repository.batchMoveToFolder(listOf(mediaId), clean)
                if (previousFolder != null && previousFolder != clean) {
                    showWithUndo("Moved to '$clean'") { repository.batchMoveToFolder(listOf(mediaId), previousFolder) }
                } else messenger.show("Moved to '$clean'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Move to album failed", e.message ?: "Could not move item into '$clean'.", ErrorCategory.STORAGE, false) {
                    moveItemToAlbum(mediaId, clean, allMedia)
                }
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
                val msg = if (isFav) "Added ${ids.size} item(s) to Favorites" else "Removed ${ids.size} item(s) from Favorites"
                showWithUndo(msg) { repository.batchSetFavorite(ids, !isFav) }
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

    fun saveRedactedPdf(
        originalItem: VaultMediaItem,
        pdfBytes: ByteArray,
        replaceOriginal: Boolean,
        onSaved: (Long) -> Unit,
        onFailed: () -> Unit = {}
    ) {
        scope.launch {
            try {
                val savedId = repository.saveRedactedPdf(originalItem, pdfBytes, replaceOriginal)
                messenger.show(
                    if (replaceOriginal) "Original PDF replaced securely in vault"
                    else "Encrypted redacted PDF saved to vault"
                )
                onSaved(savedId)
            } catch (e: Exception) {
                onFailed()
                reportError(
                    "PDF redaction save failed",
                    e.message ?: "Unable to write encrypted redacted PDF.",
                    ErrorCategory.MEDIA,
                    false,
                    null
                )
            }
        }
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

    fun refreshNoMediaStatus() = trashSyncHelper.refreshNoMediaStatus()

    fun ensureNoMedia() = trashSyncHelper.ensureNoMedia()

    fun syncFolder() = trashSyncHelper.syncFolder()

    fun importMedia(uris: List<Uri>, isMove: Boolean) = trashSyncHelper.importMedia(uris, isMove)

    fun deleteItem(item: VaultMediaItem) = trashSyncHelper.deleteItem(item)

    fun restoreItemFromTrash(item: VaultMediaItem) = trashSyncHelper.restoreItemFromTrash(item)

    fun permanentDeleteItem(item: VaultMediaItem, secureShred: Boolean) =
        trashSyncHelper.permanentDeleteItem(item, secureShred)

    fun emptyTrash(secureShred: Boolean) = trashSyncHelper.emptyTrash(secureShred)

    fun restoreMedia(item: VaultMediaItem, destinationUri: Uri, deleteFromVault: Boolean) =
        trashSyncHelper.restoreMedia(item, destinationUri, deleteFromVault)

    fun toggleFavorite(item: VaultMediaItem) {
        scope.launch {
            try {
                val nextFav = !item.isFavorite
                repository.toggleFavorite(item)
                val msg = if (nextFav) "Added to Favorites" else "Removed from Favorites"
                showWithUndo(msg) { repository.toggleFavorite(item.copy(isFavorite = nextFav)) }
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

    fun updateItemTags(itemId: Long, tags: List<String>, allMedia: List<VaultMediaItem> = emptyList()) {
        if (isDecoyActive.value) return
        val previous = VaultUndoSnapshots.captureTags(allMedia, listOf(itemId))[itemId]
        scope.launch {
            try {
                repository.updateTagsForItems(listOf(itemId), tags)
                if (previous != null) showWithUndo("Updated tags") { repository.updateTagsForItems(listOf(itemId), previous) }
                else messenger.show("Updated tags")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Update tags failed", e.message ?: "Could not update item tags.", ErrorCategory.STORAGE, false) {
                    updateItemTags(itemId, tags, allMedia)
                }
            }
        }
    }

    fun updateTagsForSelected(tags: List<String>, allMedia: List<VaultMediaItem> = emptyList()) {
        val ids = selectedItemIds.value.toList()
        if (isDecoyActive.value || ids.isEmpty()) return
        val previousTags = VaultUndoSnapshots.captureTags(allMedia, ids)
        scope.launch {
            try {
                repository.updateTagsForItems(ids, tags)
                selectedItemIds.value = emptySet()
                val msg = "Updated tags on ${ids.size} item(s)"
                if (previousTags.isNotEmpty()) {
                    showWithUndo(msg) {
                        VaultUndoSnapshots.groupByTags(previousTags).forEach { (oldTags, groupIds) ->
                            repository.updateTagsForItems(groupIds, oldTags)
                        }
                    }
                } else messenger.show(msg)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Batch tag update failed", e.message ?: "Could not update tags on selected items.", ErrorCategory.STORAGE, false) {
                    updateTagsForSelected(tags, allMedia)
                }
            }
        }
    }
}
