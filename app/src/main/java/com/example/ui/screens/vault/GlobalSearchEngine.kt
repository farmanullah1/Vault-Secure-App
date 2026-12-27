package com.example.ui.screens.vault

import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultMediaItem

enum class GlobalSearchScope(val id: String, val label: String) {
    ALL("ALL", "All"),
    MEDIA("MEDIA", "Media"),
    NOTES("NOTES", "Notes"),
    PERSONAL("PERSONAL", "Personal Hub"),
    WALLET("WALLET", "Wallet"),
    BOOKMARKS("BOOKMARKS", "Bookmarks")
}

internal data class GlobalSearchMatchSet(
    val media: List<VaultMediaItem>,
    val notes: List<Pair<VaultMediaItem, String>>,
    val albums: List<String>,
    val tags: List<String>,
    val wallet: List<Pair<SecretWalletEntry, SecretWalletPayload>>,
    val bookmarks: List<BrowserBookmarkEntity>,
    val personal: List<Pair<PersonalRecordEntity, String>> = emptyList()
)

internal object GlobalSearchEngine {
    private const val LARGE_FILE_THRESHOLD_BYTES = 10L * 1024L * 1024L

    fun filter(
        query: String,
        scope: GlobalSearchScope,
        allMedia: List<VaultMediaItem>,
        notePlaintextCache: Map<Long, String>,
        allFolders: List<String>,
        allUserTags: List<String>,
        walletEntries: List<SecretWalletEntry>,
        browserBookmarks: List<BrowserBookmarkEntity>,
        isDecoyActive: Boolean,
        personalRecords: List<PersonalRecordEntity> = emptyList(),
        searchBodiesInRam: Boolean = false
    ): GlobalSearchMatchSet {
        val q = query.trim()
        val parsed = GlobalSearchFilterBuilder.parse(q)
        val freeText = parsed.freeText
        val hasAnyConstraint = parsed.hasStructuredOperators || freeText.isNotBlank()

        val includeMedia = scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.MEDIA
        val includeNotes = scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.NOTES
        val includePersonal = !isDecoyActive && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.PERSONAL)
        val includeWallet = !isDecoyActive && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.WALLET)
        val includeBookmarks = !isDecoyActive && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.BOOKMARKS)

        val allowNonNoteMedia = parsed.types.isEmpty() ||
            parsed.types.any { it != GlobalSearchFilterBuilder.TYPE_NOTE }
        val allowNoteMedia = parsed.types.isEmpty() ||
            GlobalSearchFilterBuilder.TYPE_NOTE in parsed.types

        val matchingMedia = if (!includeMedia || !hasAnyConstraint || !allowNonNoteMedia) {
            emptyList()
        } else {
            allMedia.filter { item ->
                item.mediaType != MediaType.NOTE.name &&
                    matchesStructuredItem(item, parsed) &&
                    (
                        freeText.isBlank() ||
                            item.fileName.contains(freeText, ignoreCase = true) ||
                            item.folderName.contains(freeText, ignoreCase = true) ||
                            item.tagsCsv.contains(freeText, ignoreCase = true) ||
                            SmartTagEngine.matchesFilter(item, freeText)
                        )
            }.take(25)
        }

        val matchingNotes = if (!includeNotes || !allowNoteMedia) {
            emptyList()
        } else {
            val notes = allMedia.filter { it.mediaType == MediaType.NOTE.name }
            if (!hasAnyConstraint) {
                if (scope == GlobalSearchScope.NOTES) {
                    notes.take(15).map { item ->
                        val prose = notePlaintextCache[item.id] ?: item.unsealedNoteText()
                        item to prose.trim().replace(Regex("\\s+"), " ").take(90)
                    }
                } else emptyList()
            } else {
                notes.mapNotNull { item ->
                    if (!matchesStructuredItem(item, parsed)) return@mapNotNull null
                    val prose = notePlaintextCache[item.id] ?: item.unsealedNoteText()
                    if (freeText.isBlank()) {
                        return@mapNotNull item to prose.trim().replace(Regex("\\s+"), " ").take(90)
                    }
                    val titleHit = item.fileName.contains(freeText, ignoreCase = true)
                    val tagHit = item.tagsCsv.contains(freeText, ignoreCase = true) ||
                        item.folderName.contains(freeText, ignoreCase = true)
                    val idx = prose.indexOf(freeText, ignoreCase = true)
                    if (titleHit || tagHit || idx >= 0) {
                        val snippet = if (idx >= 0) {
                            val start = (idx - 22).coerceAtLeast(0)
                            val end = (idx + freeText.length + 55).coerceAtMost(prose.length)
                            val prefix = if (start > 0) "…" else ""
                            val suffix = if (end < prose.length) "…" else ""
                            prefix + prose.substring(start, end).replace(Regex("\\s+"), " ").trim() + suffix
                        } else {
                            prose.trim().replace(Regex("\\s+"), " ").take(90)
                        }
                        item to snippet
                    } else null
                }.take(20)
            }
        }

        val matchingAlbums = if (scope != GlobalSearchScope.ALL && scope != GlobalSearchScope.MEDIA) {
            emptyList()
        } else if (!hasAnyConstraint) {
            allFolders.take(6)
        } else if (freeText.isBlank()) {
            emptyList()
        } else {
            allFolders.filter { it.contains(freeText, ignoreCase = true) }
        }

        val allTagsCombined = (allUserTags + SmartTagEngine.getAllAvailableFilters()).distinct()
        val matchingTags = if (scope != GlobalSearchScope.ALL && scope != GlobalSearchScope.MEDIA) {
            emptyList()
        } else if (freeText.isBlank()) {
            allTagsCombined.take(10)
        } else {
            allTagsCombined.filter { it.contains(freeText, ignoreCase = true) }
        }

        val matchingWallet = if (!includeWallet || (parsed.hasStructuredOperators && freeText.isBlank())) {
            emptyList()
        } else if (freeText.isBlank()) {
            if (scope == GlobalSearchScope.WALLET) {
                walletEntries.take(12).map { it to runCatching { it.unsealPayload() }.getOrDefault(SecretWalletPayload()) }
            } else emptyList()
        } else {
            walletEntries.mapNotNull { entry ->
                val payload = runCatching { entry.unsealPayload() }.getOrDefault(SecretWalletPayload())
                val matched = entry.title.contains(freeText, ignoreCase = true) ||
                    entry.usernameOrHint.contains(freeText, ignoreCase = true) ||
                    entry.category.contains(freeText, ignoreCase = true) ||
                    payload.websiteOrIssuer.contains(freeText, ignoreCase = true) ||
                    (searchBodiesInRam && payload.notes.contains(freeText, ignoreCase = true))
                if (matched) entry to payload else null
            }.take(12)
        }

        val matchingPersonal = if (!includePersonal || (parsed.hasStructuredOperators && freeText.isBlank())) {
            emptyList()
        } else if (freeText.isBlank()) {
            if (scope == GlobalSearchScope.PERSONAL) {
                personalRecords.take(15).map { rec -> rec to rec.subtitleOrHint }
            } else emptyList()
        } else {
            personalRecords.mapNotNull { rec ->
                val metaHit = rec.title.contains(freeText, ignoreCase = true) ||
                    rec.subtitleOrHint.contains(freeText, ignoreCase = true) ||
                    rec.tagsCsv.contains(freeText, ignoreCase = true)
                if (metaHit) {
                    rec to rec.subtitleOrHint
                } else if (searchBodiesInRam) {
                    val payload = runCatching { rec.unsealPayload() }.getOrDefault(PersonalRecordPayload())
                    val snippetSource = when (PersonalRecordType.fromId(rec.recordType)) {
                        PersonalRecordType.JOURNAL -> listOf(
                            payload.journalBody,
                            payload.mood,
                            payload.checklist.joinToString(" ") { it.text }
                        ).firstOrNull { it.contains(freeText, ignoreCase = true) }
                        PersonalRecordType.ID_CARD -> listOf(
                            payload.holderName,
                            payload.issuer,
                            payload.notes
                        ).firstOrNull { it.contains(freeText, ignoreCase = true) }
                        PersonalRecordType.CONTACT -> listOf(
                            payload.organization,
                            payload.phones.joinToString(" "),
                            payload.emails.joinToString(" "),
                            payload.address,
                            payload.notes
                        ).firstOrNull { it.contains(freeText, ignoreCase = true) }
                    }
                    if (snippetSource != null) {
                        val preview = if (rec.recordType == PersonalRecordType.ID_CARD.id) {
                            rec.subtitleOrHint
                        } else {
                            snippetSource.replace(Regex("\\s+"), " ").trim().take(80)
                        }
                        rec to preview
                    } else null
                } else null
            }.take(15)
        }

        val matchingBookmarks = if (!includeBookmarks || (parsed.hasStructuredOperators && freeText.isBlank())) {
            emptyList()
        } else if (freeText.isBlank()) {
            if (scope == GlobalSearchScope.BOOKMARKS) browserBookmarks.take(12) else emptyList()
        } else {
            browserBookmarks.filter {
                it.title.contains(freeText, ignoreCase = true) || it.url.contains(freeText, ignoreCase = true)
            }.take(12)
        }

        return GlobalSearchMatchSet(
            media = matchingMedia,
            notes = matchingNotes,
            albums = matchingAlbums,
            tags = matchingTags,
            wallet = matchingWallet,
            bookmarks = matchingBookmarks,
            personal = matchingPersonal
        )
    }

    private fun matchesStructuredItem(
        item: VaultMediaItem,
        parsed: ParsedGlobalSearchQuery
    ): Boolean {
        if (parsed.types.isNotEmpty() && parsed.types.none { GlobalSearchFilterBuilder.matchesItemType(item, it) }) {
            return false
        }
        if (parsed.favOnly && !item.isFavorite) {
            return false
        }
        if (parsed.largeOnly && item.fileSizeBytes < LARGE_FILE_THRESHOLD_BYTES) {
            return false
        }
        if (parsed.afterMillis != null && item.dateAdded < parsed.afterMillis) {
            return false
        }
        if (parsed.beforeMillis != null && item.dateAdded > parsed.beforeMillis) {
            return false
        }
        if (parsed.tags.isNotEmpty()) {
            val userTags = item.parsedUserTags()
            val allMatch = parsed.tags.all { tag ->
                userTags.any { it.equals(tag, ignoreCase = true) } ||
                    SmartTagEngine.matchesFilter(item, tag)
            }
            if (!allMatch) return false
        }
        return true
    }
}
