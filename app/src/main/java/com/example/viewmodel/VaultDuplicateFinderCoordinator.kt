package com.example.viewmodel

import android.content.Context
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.ErrorCategory
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates duplicate hashing scans and safe move-to-trash cleanup for [VaultMediaLibraryDelegate].
 */
internal class VaultDuplicateFinderCoordinator(
    context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val messenger: TransientMessenger,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    val duplicateFinder = DuplicateFinder(context.contentResolver, database.mediaDao(), context.applicationContext)

    private val _duplicateGroups = MutableStateFlow<List<DuplicateFinder.DuplicateGroup>?>(null)
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> = _duplicateGroups.asStateFlow()

    private val _isScanningDuplicates = MutableStateFlow(false)
    val isScanningDuplicates: StateFlow<Boolean> = _isScanningDuplicates.asStateFlow()

    private val _duplicateScanProgress = MutableStateFlow(0 to 0)
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> = _duplicateScanProgress.asStateFlow()

    private var duplicateScanJob: Job? = null

    fun scanDuplicates() {
        if (_isScanningDuplicates.value) return
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = true
        _duplicateScanProgress.value = 0 to 0
        duplicateScanJob = scope.launch {
            try {
                val results = duplicateFinder.find { done, total ->
                    _duplicateScanProgress.value = done to total
                }
                _duplicateGroups.value = results
            } catch (_: CancellationException) {
                // Cancelled by user
            } catch (e: Exception) {
                reportError(
                    "Duplicate scan failed",
                    e.message ?: "Could not hash vault files.",
                    ErrorCategory.STORAGE,
                    true
                ) { scanDuplicates() }
            } finally {
                _isScanningDuplicates.value = false
            }
        }
    }

    fun cancelDuplicateScan() {
        duplicateScanJob?.cancel()
        _isScanningDuplicates.value = false
    }

    fun moveDuplicatesToTrash(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        scope.launch {
            try {
                database.mediaDao().moveToTrashBatch(itemIds, System.currentTimeMillis())
                val current = _duplicateGroups.value
                if (current != null) {
                    val updated = current.mapNotNull { group ->
                        val remainingItems = group.items.filterNot { it.id in itemIds }
                        val remainingIds = group.ids.filterNot { it in itemIds }
                        if (remainingIds.size > 1) {
                            group.copy(ids = remainingIds, items = remainingItems)
                        } else {
                            null
                        }
                    }
                    _duplicateGroups.value = updated
                }

                messenger.show(
                    text = "Moved ${itemIds.size} duplicate(s) to Trash",
                    actionLabel = "Undo",
                    onAction = {
                        scope.launch {
                            try {
                                database.mediaDao().restoreFromTrashBatch(itemIds)
                                scanDuplicates()
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                reportError(
                                    "Undo duplicate trash failed",
                                    e.message ?: "Could not restore trashed duplicates.",
                                    ErrorCategory.STORAGE,
                                    false
                                ) { scanDuplicates() }
                            }
                        }
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Could not move duplicates",
                    e.message ?: "Failed moving redundant copies to Trash.",
                    ErrorCategory.STORAGE,
                    false
                ) { moveDuplicatesToTrash(itemIds) }
            }
        }
    }

    fun autoResolveAllKeepOldest() {
        val groups = _duplicateGroups.value ?: return
        val toTrash = mutableListOf<Long>()
        for (g in groups) {
            if (g.items.size > 1) {
                toTrash.addAll(g.items.drop(1).map { it.id })
            }
        }
        if (toTrash.isNotEmpty()) {
            moveDuplicatesToTrash(toTrash)
        }
    }
}
