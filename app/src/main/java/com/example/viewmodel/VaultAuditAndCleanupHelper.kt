package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.VaultMediaItem
import com.example.security.SourceCleanupCandidate
import com.example.security.VerifiedSourceCleaner
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class VaultAuditAndCleanupHelper(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    val securityAuditEvents: StateFlow<List<SecurityAuditEventEntity>> = combine(
        database.securityAuditDao().observeRecent(250),
        isDecoyActive
    ) { events, isDecoy ->
        if (isDecoy) emptyList() else events
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun logAuditEvent(
        category: AuditCategory,
        severity: AuditSeverity = AuditSeverity.INFO,
        title: String,
        detail: String = ""
    ) {
        if (isDecoyActive.value) return
        scope.launch {
            runCatching {
                database.securityAuditDao().insert(
                    SecurityAuditEventEntity(
                        timestamp = System.currentTimeMillis(),
                        category = category.id,
                        severity = severity.id,
                        title = title,
                        detail = detail
                    )
                )
            }
        }
    }

    fun clearSecurityAuditTimeline() {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                database.securityAuditDao().clearAll()
                messenger.show("Cleared security audit timeline")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Audit clear failed", e.message ?: "Could not clear security timeline.", ErrorCategory.STORAGE, null)
            }
        }
    }

    private val _cleanableSources = MutableStateFlow<List<SourceCleanupCandidate>>(emptyList())
    val cleanableSources: StateFlow<List<SourceCleanupCandidate>> = _cleanableSources.asStateFlow()

    private val _isScanningCleanable = MutableStateFlow(false)
    val isScanningCleanable: StateFlow<Boolean> = _isScanningCleanable.asStateFlow()

    private val _pendingMediaStoreDeleteRequest = MutableStateFlow<Pair<PendingIntent, List<Long>>?>(null)
    val pendingMediaStoreDeleteRequest: StateFlow<Pair<PendingIntent, List<Long>>?> = _pendingMediaStoreDeleteRequest.asStateFlow()

    fun scanCleanableOriginalSources(allMedia: List<VaultMediaItem>) {
        if (isDecoyActive.value || _isScanningCleanable.value) return
        scope.launch {
            _isScanningCleanable.value = true
            try {
                _cleanableSources.value = VerifiedSourceCleaner.findCleanableSources(context, allMedia)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Source scan failed", e.message ?: "Unable to verify original files.", ErrorCategory.STORAGE, null)
            } finally {
                _isScanningCleanable.value = false
            }
        }
    }

    fun cleanVerifiedOriginalSources(candidates: List<SourceCleanupCandidate>) {
        if (isDecoyActive.value || candidates.isEmpty()) return
        scope.launch {
            try {
                val (clearedIds, mediaStoreUris) = VerifiedSourceCleaner.deleteDirectSafAndCollectMediaStoreUris(context, candidates)
                if (clearedIds.isNotEmpty()) {
                    database.mediaDao().clearOriginalSourceUris(clearedIds)
                    val clearedSet = clearedIds.toSet()
                    _cleanableSources.value = _cleanableSources.value.filterNot { it.item.id in clearedSet }
                    logAuditEvent(
                        category = AuditCategory.HYGIENE,
                        severity = AuditSeverity.INFO,
                        title = "Cleaned ${clearedIds.size} unencrypted source(s)",
                        detail = "Verified encrypted vault copies intact before deletion"
                    )
                    messenger.show("Removed ${clearedIds.size} verified original file(s)")
                }
                if (mediaStoreUris.isNotEmpty()) {
                    val pi = VerifiedSourceCleaner.buildMediaStoreDeletePendingIntent(context, mediaStoreUris)
                    val affectedIds = candidates.filter { it.originalUri in mediaStoreUris }.map { it.item.id }
                    if (pi != null) {
                        _pendingMediaStoreDeleteRequest.value = pi to affectedIds
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Cleanup failed", e.message ?: "Could not delete original copies.", ErrorCategory.STORAGE, null)
            }
        }
    }

    fun onMediaStoreDeleteConfirmed(confirmed: Boolean, affectedIds: List<Long>) {
        _pendingMediaStoreDeleteRequest.value = null
        if (!confirmed || affectedIds.isEmpty()) return
        scope.launch {
            runCatching {
                database.mediaDao().clearOriginalSourceUris(affectedIds)
                val set = affectedIds.toSet()
                _cleanableSources.value = _cleanableSources.value.filterNot { it.item.id in set }
                logAuditEvent(
                    category = AuditCategory.HYGIENE,
                    severity = AuditSeverity.INFO,
                    title = "Cleaned ${affectedIds.size} gallery source(s)",
                    detail = "Confirmed via system delete prompt after AES verification"
                )
                messenger.show("Freed space from ${affectedIds.size} verified source file(s)")
            }
        }
    }

    fun observeMediaBookmarks(mediaId: Long): Flow<List<MediaBookmarkEntity>> {
        return if (isDecoyActive.value) flowOf(emptyList())
        else database.mediaBookmarkDao().observeForMedia(mediaId)
    }

    fun addMediaBookmark(mediaId: Long, positionMs: Long, label: String) {
        if (isDecoyActive.value) return
        scope.launch {
            runCatching {
                database.mediaBookmarkDao().insert(
                    MediaBookmarkEntity(
                        mediaId = mediaId,
                        positionMs = positionMs.coerceAtLeast(0L),
                        label = label.trim().ifBlank { "Bookmark" }.take(40)
                    )
                )
                messenger.show("Saved bookmark")
            }
        }
    }

    fun deleteMediaBookmark(bookmarkId: Long) {
        if (isDecoyActive.value) return
        scope.launch {
            runCatching { database.mediaBookmarkDao().deleteById(bookmarkId) }
        }
    }
}
