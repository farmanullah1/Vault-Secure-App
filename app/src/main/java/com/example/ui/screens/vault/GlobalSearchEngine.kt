package com.example.ui.screens.vault

import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultMediaItem

enum class GlobalSearchScope(val id: String, val label: String) {
    ALL("ALL", "All"),
    MEDIA("MEDIA", "Media"),
    NOTES("NOTES", "Notes"),
    WALLET("WALLET", "Wallet"),
    BOOKMARKS("BOOKMARKS", "Bookmarks")
}

internal data class GlobalSearchMatchSet(
    val media: List<VaultMediaItem>,
    val notes: List<Pair<VaultMediaItem, String>>,
    val albums: List<String>,
    val tags: List<String>,
    val wallet: List<Pair<SecretWalletEntry, SecretWalletPayload>>,
    val bookmarks: List<BrowserBookmarkEntity>
)

internal object GlobalSearchEngine {
    fun filter(
        query: String,
        scope: GlobalSearchScope,
        allMedia: List<VaultMediaItem>,
        notePlaintextCache: Map<Long, String>,
        allFolders: List<String>,
        allUserTags: List<String>,
        walletEntries: List<SecretWalletEntry>,
        browserBookmarks: List<BrowserBookmarkEntity>,
        isDecoyActive: Boolean
    ): GlobalSearchMatchSet {
        val q = query.trim()

        val includeMedia = scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.MEDIA
        val includeNotes = scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.NOTES
        val includeWallet = !isDecoyActive && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.WALLET)
        val includeBookmarks = !isDecoyActive && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.BOOKMARKS)

        val matchingMedia = if (!includeMedia || q.isBlank()) {
            emptyList()
        } else {
            allMedia.filter { item ->
                item.mediaType != MediaType.NOTE.name && (
                    item.fileName.contains(q, ignoreCase = true) ||
                        item.folderName.contains(q, ignoreCase = true) ||
                        item.tagsCsv.contains(q, ignoreCase = true) ||
                        SmartTagEngine.matchesFilter(item, q)
                    )
            }.take(25)
        }

        val matchingNotes = if (!includeNotes) {
            emptyList()
        } else {
            val notes = allMedia.filter { it.mediaType == MediaType.NOTE.name }
            if (q.isBlank()) {
                if (scope == GlobalSearchScope.NOTES) {
                    notes.take(15).map { item ->
                        val prose = notePlaintextCache[item.id] ?: item.unsealedNoteText()
                        item to prose.trim().replace(Regex("\\s+"), " ").take(90)
                    }
                } else emptyList()
            } else {
                notes.mapNotNull { item ->
                    val prose = notePlaintextCache[item.id] ?: item.unsealedNoteText()
                    val titleHit = item.fileName.contains(q, ignoreCase = true)
                    val tagHit = item.tagsCsv.contains(q, ignoreCase = true) || item.folderName.contains(q, ignoreCase = true)
                    val idx = prose.indexOf(q, ignoreCase = true)
                    if (titleHit || tagHit || idx >= 0) {
                        val snippet = if (idx >= 0) {
                            val start = (idx - 22).coerceAtLeast(0)
                            val end = (idx + q.length + 55).coerceAtMost(prose.length)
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
        } else if (q.isBlank()) {
            allFolders.take(6)
        } else {
            allFolders.filter { it.contains(q, ignoreCase = true) }
        }

        val allTagsCombined = (allUserTags + SmartTagEngine.getAllAvailableFilters()).distinct()
        val matchingTags = if (scope != GlobalSearchScope.ALL && scope != GlobalSearchScope.MEDIA) {
            emptyList()
        } else if (q.isBlank()) {
            allTagsCombined.take(10)
        } else {
            allTagsCombined.filter { it.contains(q, ignoreCase = true) }
        }

        val matchingWallet = if (!includeWallet) {
            emptyList()
        } else if (q.isBlank()) {
            if (scope == GlobalSearchScope.WALLET) {
                walletEntries.take(12).map { it to runCatching { it.unsealPayload() }.getOrDefault(SecretWalletPayload()) }
            } else emptyList()
        } else {
            walletEntries.mapNotNull { entry ->
                val payload = runCatching { entry.unsealPayload() }.getOrDefault(SecretWalletPayload())
                val matched = entry.title.contains(q, ignoreCase = true) ||
                    entry.usernameOrHint.contains(q, ignoreCase = true) ||
                    entry.category.contains(q, ignoreCase = true) ||
                    payload.websiteOrIssuer.contains(q, ignoreCase = true)
                if (matched) entry to payload else null
            }.take(12)
        }

        val matchingBookmarks = if (!includeBookmarks) {
            emptyList()
        } else if (q.isBlank()) {
            if (scope == GlobalSearchScope.BOOKMARKS) browserBookmarks.take(12) else emptyList()
        } else {
            browserBookmarks.filter {
                it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true)
            }.take(12)
        }

        return GlobalSearchMatchSet(
            media = matchingMedia,
            notes = matchingNotes,
            albums = matchingAlbums,
            tags = matchingTags,
            wallet = matchingWallet,
            bookmarks = matchingBookmarks
        )
    }
}
