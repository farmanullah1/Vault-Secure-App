package com.example.viewmodel

import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpiryEvaluator
import com.example.data.model.PersonalRecordExpirySummary
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Decoy-isolated ViewModel delegate for encrypted Personal Records:
 * Private Journal & Checklists, ID Cards with expiry alerts, and Private Contacts.
 */
class PersonalRecordsDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (String, String, ErrorCategory, Throwable?) -> Unit
) {
    private val _selectedFilter = MutableStateFlow<PersonalRecordType?>(null)
    val selectedFilter: StateFlow<PersonalRecordType?> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _warningWindowDays = MutableStateFlow(PersonalRecordExpiryEvaluator.DEFAULT_WARNING_WINDOW_DAYS)
    val warningWindowDays: StateFlow<Long> = _warningWindowDays.asStateFlow()

    val allRecords: StateFlow<List<PersonalRecordEntity>> = combine(
        database.personalRecordDao().getAllRecords(),
        isDecoyActive
    ) { records, isDecoy ->
        if (isDecoy) emptyList() else records
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRecords: StateFlow<List<PersonalRecordEntity>> = combine(
        allRecords,
        _selectedFilter,
        _searchQuery
    ) { records, filterType, query ->
        val q = query.trim().lowercase()
        records.filter { rec ->
            val typeOk = filterType == null || rec.recordType == filterType.id
            val queryOk = q.isEmpty() ||
                rec.title.lowercase().contains(q) ||
                rec.subtitleOrHint.lowercase().contains(q) ||
                rec.tagsCsv.lowercase().contains(q)
            typeOk && queryOk
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expirySummary: StateFlow<PersonalRecordExpirySummary> = combine(
        allRecords,
        _warningWindowDays
    ) { records, windowDays ->
        PersonalRecordExpiryEvaluator.summarize(
            records = records,
            warningWindowDays = windowDays
        )
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), PersonalRecordExpirySummary())

    fun selectFilter(type: PersonalRecordType?) {
        _selectedFilter.value = type
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setWarningWindowDays(days: Long) {
        _warningWindowDays.value = days.coerceIn(7L, 180L)
    }

    fun resetOnLock() {
        _searchQuery.value = ""
        _selectedFilter.value = null
    }

    fun saveRecord(
        id: Long = 0L,
        recordType: PersonalRecordType,
        title: String,
        subtitleOrHint: String = "",
        tagsCsv: String = "",
        expiryEpochDay: Long? = null,
        linkedMediaId: Long? = null,
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        payload: PersonalRecordPayload,
        onSaved: () -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            messenger.show("Title is required", isError = true)
            return
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val now = System.currentTimeMillis()
                val preservedCreatedAt = if (id > 0L) {
                    database.personalRecordDao().getById(id)?.createdAt ?: now
                } else {
                    now
                }
                val sealed = PersonalRecordEntity.createSealed(
                    id = id,
                    recordType = recordType,
                    title = cleanTitle,
                    subtitleOrHint = subtitleOrHint,
                    tagsCsv = tagsCsv,
                    expiryEpochDay = expiryEpochDay,
                    linkedMediaId = linkedMediaId,
                    isPinned = isPinned,
                    isFavorite = isFavorite,
                    payload = payload,
                    createdAt = preservedCreatedAt,
                    updatedAt = now
                )
                if (id > 0L) {
                    database.personalRecordDao().update(sealed)
                } else {
                    database.personalRecordDao().insert(sealed)
                }
            }.onSuccess {
                messenger.show("Saved securely")
                onSaved()
            }.onFailure { err ->
                reportError(
                    "Unable to save record",
                    err.message ?: "Encryption or storage error",
                    ErrorCategory.STORAGE,
                    err
                )
            }
        }
    }

    fun toggleChecklistItem(record: PersonalRecordEntity, checklistItemId: String) {
        if (isDecoyActive.value || record.recordType != PersonalRecordType.JOURNAL.id) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val payload = record.unsealPayload()
                val updatedList = payload.checklist.map { item ->
                    if (item.id == checklistItemId) item.copy(isDone = !item.isDone) else item
                }
                val sealed = PersonalRecordEntity.createSealed(
                    id = record.id,
                    recordType = PersonalRecordType.JOURNAL,
                    title = record.title,
                    subtitleOrHint = record.subtitleOrHint,
                    tagsCsv = record.tagsCsv,
                    expiryEpochDay = record.expiryEpochDay,
                    linkedMediaId = record.linkedMediaId,
                    isPinned = record.isPinned,
                    isFavorite = record.isFavorite,
                    payload = payload.copy(checklist = updatedList),
                    createdAt = record.createdAt,
                    updatedAt = System.currentTimeMillis()
                )
                database.personalRecordDao().update(sealed)
            }.onFailure { err ->
                reportError("Checklist update failed", err.message ?: "Unable to toggle item", ErrorCategory.STORAGE, err)
            }
        }
    }

    fun togglePin(record: PersonalRecordEntity) {
        if (isDecoyActive.value) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                database.personalRecordDao().update(
                    record.copy(isPinned = !record.isPinned, updatedAt = System.currentTimeMillis())
                )
            }
        }
    }

    fun toggleFavorite(record: PersonalRecordEntity) {
        if (isDecoyActive.value) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                database.personalRecordDao().update(
                    record.copy(isFavorite = !record.isFavorite, updatedAt = System.currentTimeMillis())
                )
            }
        }
    }

    fun importVCards(
        rawText: String,
        onImported: (Int) -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        val parsed = com.example.data.personal.PersonalVCardCodec.parseVCards(rawText)
        if (parsed.isEmpty()) {
            onImported(0)
            return
        }
        scope.launch(Dispatchers.IO) {
            var count = 0
            val now = System.currentTimeMillis()
            for (contact in parsed) {
                runCatching {
                    val sealed = PersonalRecordEntity.createSealed(
                        recordType = PersonalRecordType.CONTACT,
                        title = contact.fullName,
                        subtitleOrHint = contact.relationship,
                        tagsCsv = contact.organization,
                        payload = PersonalRecordPayload(
                            organization = contact.organization,
                            phones = contact.phones,
                            emails = contact.emails,
                            address = contact.address,
                            notes = contact.notes
                        ),
                        createdAt = now,
                        updatedAt = now
                    )
                    database.personalRecordDao().insert(sealed)
                    count++
                }
            }
            onImported(count)
        }
    }

    fun deleteRecord(record: PersonalRecordEntity) {
        if (isDecoyActive.value) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                database.personalRecordDao().delete(record)
            }.onSuccess {
                messenger.show("Record deleted")
            }.onFailure { err ->
                reportError("Delete failed", err.message ?: "Unable to remove record", ErrorCategory.STORAGE, err)
            }
        }
    }
}
