package com.example.viewmodel

import android.app.Application
import android.net.Uri
import com.example.core.DiagLog
import com.example.core.ErrorBreadcrumbTracker
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.ErrorLogRecord
import com.example.data.repository.ErrorLogRepository
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ErrorLogExportFormat(val label: String, val extension: String, val mimeType: String) {
    JSON("Scrubbed JSON", "json", "application/json"),
    TXT("Readable TXT", "txt", "text/plain")
}

enum class ErrorLogExportScope(val label: String) {
    FILTERED("Filtered view"),
    ALL("All saved logs")
}

data class ErrorLogSummary(
    val totalCount: Int = 0,
    val openCount: Int = 0,
    val acknowledgedCount: Int = 0,
    val resolvedCount: Int = 0,
    val fatalOrErrorCount: Int = 0,
    val causeBreakdown: Map<ErrorCause, Int> = emptyMap()
)

class ErrorLogDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>
) {
    val repository = ErrorLogRepository(application, database.errorLogDao())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSeverity = MutableStateFlow<ErrorSeverity?>(null)
    val selectedSeverity: StateFlow<ErrorSeverity?> = _selectedSeverity.asStateFlow()

    private val _selectedCause = MutableStateFlow<ErrorCause?>(null)
    val selectedCause: StateFlow<ErrorCause?> = _selectedCause.asStateFlow()

    private val _selectedStatus = MutableStateFlow<ErrorStatus?>(null)
    val selectedStatus: StateFlow<ErrorStatus?> = _selectedStatus.asStateFlow()

    private val _selectedEntryId = MutableStateFlow<Long?>(null)
    val selectedEntryId: StateFlow<Long?> = _selectedEntryId.asStateFlow()

    private val _retentionLimit = MutableStateFlow(repository.retentionLimit)
    val retentionLimit: StateFlow<Int> = _retentionLimit.asStateFlow()

    private val _dedupWindowMinutes = MutableStateFlow(repository.dedupWindowMinutes)
    val dedupWindowMinutes: StateFlow<Int> = _dedupWindowMinutes.asStateFlow()

    private val _groupByFingerprint = MutableStateFlow(false)
    val groupByFingerprint: StateFlow<Boolean> = _groupByFingerprint.asStateFlow()

    val allLogs: StateFlow<List<ErrorLogRecord>> = combine(
        repository.observeLogs(ErrorLogRepository.MAX_ALLOWED_RETENTION),
        isDecoyActive
    ) { logs, isDecoy ->
        if (isDecoy) emptyList() else logs
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLogs: StateFlow<List<ErrorLogRecord>> = combine(
        allLogs,
        _searchQuery,
        _selectedSeverity,
        _selectedCause,
        _selectedStatus
    ) { logs, query, severity, cause, status ->
        filterRecords(logs, query, severity, cause, status)
    }.combine(_groupByFingerprint) { filtered, grouped ->
        if (grouped) ErrorLogRepository.groupByFingerprint(filtered) else filtered
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summary: StateFlow<ErrorLogSummary> = allLogs.combine(_selectedStatus) { logs, _ ->
        computeSummary(logs)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), ErrorLogSummary())

    val selectedEntry: StateFlow<ErrorLogRecord?> = combine(allLogs, _selectedEntryId) { logs, id ->
        if (id == null) null else logs.firstOrNull { it.id == id }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    fun attachDiagLogHook() {
        DiagLog.persistentHook = { level, tag, msg, throwable ->
            if (!isDecoyActive.value && level >= DiagLog.Level.WARN) {
                val severity = if (level == DiagLog.Level.WARN) ErrorSeverity.WARNING else ErrorSeverity.ERROR
                recordNonFatal(
                    title = if (tag.isBlank()) "Diagnostic Event" else "${tag.replaceFirstChar { it.uppercase() }} Alert",
                    message = msg,
                    severity = severity,
                    category = inferCategoryFromTag(tag),
                    throwable = throwable,
                    contextSummary = "source=diag_log | tag=$tag"
                )
            }
        }
    }

    fun detachDiagLogHook() {
        DiagLog.persistentHook = null
    }

    fun ingestPendingCrashSpools() {
        scope.launch(Dispatchers.IO) {
            runCatching { repository.ingestPendingSpools() }
        }
    }

    fun recordNonFatal(
        title: String,
        message: String,
        severity: ErrorSeverity = ErrorSeverity.ERROR,
        category: ErrorCategory = ErrorCategory.GENERAL,
        throwable: Throwable? = null,
        contextSummary: String = ""
    ) {
        if (isDecoyActive.value) return
        val capturedSteps = ErrorBreadcrumbTracker.snapshotSteps()
        scope.launch(Dispatchers.IO) {
            runCatching {
                repository.recordError(
                    title = title,
                    message = message,
                    severity = severity,
                    category = category,
                    throwable = throwable,
                    contextSummary = contextSummary,
                    isFatal = false,
                    reproSteps = capturedSteps
                )
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSeverity(severity: ErrorSeverity?) {
        _selectedSeverity.value = if (_selectedSeverity.value == severity) null else severity
    }

    fun selectCause(cause: ErrorCause?) {
        _selectedCause.value = if (_selectedCause.value == cause) null else cause
    }

    fun selectStatus(status: ErrorStatus?) {
        _selectedStatus.value = if (_selectedStatus.value == status) null else status
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedSeverity.value = null
        _selectedCause.value = null
        _selectedStatus.value = null
    }

    fun toggleGroupByFingerprint() {
        _groupByFingerprint.value = !_groupByFingerprint.value
    }

    fun setRetentionLimit(limit: Int) {
        repository.retentionLimit = limit
        _retentionLimit.value = repository.retentionLimit
        scope.launch(Dispatchers.IO) {
            runCatching { repository.applyRetentionNow() }
        }
    }

    fun setDedupWindowMinutes(minutes: Int) {
        repository.dedupWindowMinutes = minutes
        _dedupWindowMinutes.value = repository.dedupWindowMinutes
    }

    fun selectEntry(id: Long?) {
        _selectedEntryId.value = id
    }

    fun updateStatus(id: Long, status: ErrorStatus) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) { repository.updateStatus(id, status) }
                ErrorBreadcrumbTracker.recordAction("Marked error #$id as ${status.label}")
                messenger.show("Status set to ${status.label}")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.e("ErrorLog", "Status update failed", e, notifyPersistentHook = false)
            }
        }
    }

    fun saveUserNotes(id: Long, notes: String) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) { repository.updateUserNotes(id, notes) }
                ErrorBreadcrumbTracker.recordAction("Saved reproduction notes on error #$id")
                messenger.show("Reproduction notes saved")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.e("ErrorLog", "Notes update failed", e, notifyPersistentHook = false)
            }
        }
    }

    fun deleteEntry(id: Long) {
        if (isDecoyActive.value) return
        if (_selectedEntryId.value == id) _selectedEntryId.value = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { repository.deleteById(id) }
                messenger.show("Error entry removed")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.e("ErrorLog", "Delete entry failed", e, notifyPersistentHook = false)
            }
        }
    }

    fun clearResolved() {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) { repository.clearResolved() }
                messenger.show("Cleared resolved error entries")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.e("ErrorLog", "Clear resolved failed", e, notifyPersistentHook = false)
            }
        }
    }

    fun clearAll() {
        if (isDecoyActive.value) return
        _selectedEntryId.value = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { repository.clearAll() }
                messenger.show("Cleared all saved error logs")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.e("ErrorLog", "Clear all failed", e, notifyPersistentHook = false)
            }
        }
    }

    fun buildExportContent(
        format: ErrorLogExportFormat,
        exportScope: ErrorLogExportScope
    ): String {
        val target = when (exportScope) {
            ErrorLogExportScope.FILTERED -> filteredLogs.value
            ErrorLogExportScope.ALL -> allLogs.value
        }
        return when (format) {
            ErrorLogExportFormat.JSON -> repository.formatAsJson(target)
            ErrorLogExportFormat.TXT -> repository.formatAsText(target)
        }
    }

    fun prepareShareExport(
        format: ErrorLogExportFormat,
        exportScope: ErrorLogExportScope,
        onReady: (Uri, String) -> Unit
    ) {
        if (isDecoyActive.value) return
        val content = buildExportPayloadSnapshot(format, exportScope)
        scope.launch {
            val pair = withContext(Dispatchers.IO) {
                repository.prepareShareUri(
                    content = content,
                    extension = format.extension,
                    mimeType = format.mimeType
                )
            }
            if (pair != null) {
                onReady(pair.first, pair.second)
            } else {
                messenger.show("Could not prepare scrubbed share file")
            }
        }
    }

    private fun buildExportPayloadSnapshot(
        format: ErrorLogExportFormat,
        exportScope: ErrorLogExportScope
    ): String = buildExportContent(format, exportScope)

    private fun inferCategoryFromTag(tag: String): ErrorCategory {
        val lower = tag.lowercase()
        return when {
            lower.contains("browser") || lower.contains("net") -> ErrorCategory.BROWSER
            lower.contains("backup") -> ErrorCategory.BACKUP
            lower.contains("camera") -> ErrorCategory.CAMERA
            lower.contains("security") || lower.contains("intruder") || lower.contains("crypto") -> ErrorCategory.SECURITY
            lower.contains("media") || lower.contains("video") || lower.contains("audio") -> ErrorCategory.MEDIA
            lower.contains("storage") || lower.contains("file") || lower.contains("saf") || lower.contains("far") -> ErrorCategory.STORAGE
            else -> ErrorCategory.GENERAL
        }
    }

    companion object {
        fun filterRecords(
            logs: List<ErrorLogRecord>,
            query: String,
            severity: ErrorSeverity?,
            cause: ErrorCause?,
            status: ErrorStatus?
        ): List<ErrorLogRecord> {
            val q = query.trim().lowercase()
            return logs.filter { record ->
                if (severity != null && record.severity != severity) return@filter false
                if (cause != null && record.cause != cause) return@filter false
                if (status != null && record.status != status) return@filter false
                if (q.isEmpty()) return@filter true
                record.title.lowercase().contains(q) ||
                    record.errorMessage.lowercase().contains(q) ||
                    record.contextSummary.lowercase().contains(q) ||
                    record.stackTrace.lowercase().contains(q) ||
                    record.cause.label.lowercase().contains(q) ||
                    record.deviceModel.lowercase().contains(q) ||
                    record.userNotes.lowercase().contains(q)
            }
        }

        fun computeSummary(logs: List<ErrorLogRecord>): ErrorLogSummary {
            val openCount = logs.count { it.status == ErrorStatus.OPEN }
            val ackCount = logs.count { it.status == ErrorStatus.ACKNOWLEDGED }
            val resolvedCount = logs.count { it.status == ErrorStatus.RESOLVED }
            val fatalOrError = logs.count {
                it.status != ErrorStatus.RESOLVED &&
                    (it.severity == ErrorSeverity.FATAL || it.severity == ErrorSeverity.ERROR)
            }
            val causeMap = ErrorCause.entries.associateWith { c -> logs.count { it.cause == c } }
            return ErrorLogSummary(
                totalCount = logs.size,
                openCount = openCount,
                acknowledgedCount = ackCount,
                resolvedCount = resolvedCount,
                fatalOrErrorCount = fatalOrError,
                causeBreakdown = causeMap
            )
        }
    }
}
