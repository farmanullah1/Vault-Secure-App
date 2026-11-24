package com.example.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.albumIconVector
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.ui.util.formatRelativeTime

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchModalSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    allMedia: List<VaultMediaItem>,
    notePlaintextCache: Map<Long, String>,
    allFolders: List<String>,
    albumMetadata: Map<String, VaultAlbumEntity>,
    allUserTags: List<String>,
    walletEntries: List<SecretWalletEntry>,
    browserBookmarks: List<BrowserBookmarkEntity>,
    isDecoyActive: Boolean,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onFilterByTag: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onCopyWalletSecret: (SecretWalletEntry, SecretWalletPayload) -> Unit,
    onOpenBookmark: (BrowserBookmarkEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedScope by remember { mutableStateOf(GlobalSearchScope.ALL) }
    val q = query.trim()

    val matches = remember(
        q,
        selectedScope,
        allMedia,
        notePlaintextCache,
        allFolders,
        allUserTags,
        walletEntries,
        browserBookmarks,
        isDecoyActive
    ) {
        GlobalSearchEngine.filter(
            query = q,
            scope = selectedScope,
            allMedia = allMedia,
            notePlaintextCache = notePlaintextCache,
            allFolders = allFolders,
            allUserTags = allUserTags,
            walletEntries = walletEntries,
            browserBookmarks = browserBookmarks,
            isDecoyActive = isDecoyActive
        )
    }

    val availableScopes = remember(isDecoyActive) {
        if (isDecoyActive) {
            listOf(GlobalSearchScope.ALL, GlobalSearchScope.MEDIA, GlobalSearchScope.NOTES)
        } else {
            GlobalSearchScope.entries
        }
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 400.dp, max = 660.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("global_search_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Global Vault Search",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Search", tint = VColor.TextSecondary)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search files, notes, logins, websites, bookmarks...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.AccentSolid) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = VColor.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableScopes.forEach { scope ->
                    val selected = selectedScope == scope
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            selectedScope = scope
                        },
                        label = { Text(scope.label, fontSize = 12.sp) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface2,
                            selectedContainerColor = VColor.AccentSolid,
                            labelColor = VColor.TextSecondary,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier.testTag("global_search_scope_${scope.id.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (matches.tags.isNotEmpty()) {
                    item {
                        Text(
                            text = if (q.isBlank()) "QUICK TAGS & SMART FILTERS" else "MATCHING TAGS",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            matches.tags.forEach { tag ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        Haptics.tick()
                                        onFilterByTag(tag)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Label, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text(tag, fontSize = 12.sp) },
                                    colors = VaultThemeDefaults.filterChipColors(
                                        containerColor = VColor.Surface2,
                                        labelColor = VColor.TextPrimary,
                                        iconColor = VColor.AccentSolid
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = false,
                                        borderColor = VColor.Outline
                                    )
                                )
                            }
                        }
                    }
                }

                if (matches.albums.isNotEmpty()) {
                    item {
                        Text(
                            text = if (q.isBlank()) "ALBUMS" else "MATCHING ALBUMS",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matches.albums) { folder ->
                        val meta = albumMetadata[folder]
                        val tint = meta?.let { Color(it.accentHex) } ?: VColor.AccentSolid
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    onOpenAlbum(folder)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = albumIconVector(meta?.iconKey ?: "folder"),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = folder,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Open album",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                            }
                        }
                    }
                }

                if (matches.wallet.isNotEmpty()) {
                    item {
                        Text(
                            text = "SECRET WALLET (${matches.wallet.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matches.wallet, key = { "wallet_${it.first.id}" }) { (entry, payload) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    onOpenWallet()
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (entry.category == "CARD") Icons.Default.CreditCard else Icons.Default.Key,
                                    contentDescription = null,
                                    tint = VColor.AccentSolid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitle = listOf(entry.usernameOrHint, payload.websiteOrIssuer)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (subtitle.isNotBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VColor.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (payload.primarySecret.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            Haptics.tick()
                                            onCopyWalletSecret(entry, payload)
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy secret for ${entry.title}",
                                            tint = VColor.AccentSolid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (matches.bookmarks.isNotEmpty()) {
                    item {
                        Text(
                            text = "BROWSER BOOKMARKS (${matches.bookmarks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matches.bookmarks, key = { "bm_${it.id}" }) { bookmark ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    onOpenBookmark(bookmark)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bookmark.title.ifBlank { bookmark.url },
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bookmark.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = VColor.TextTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (matches.notes.isNotEmpty()) {
                    item {
                        Text(
                            text = "PRIVATE NOTES (${matches.notes.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matches.notes, key = { "note_${it.first.id}" }) { (noteItem, snippet) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    onOpenMedia(noteItem)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = VColor.AccentSolid,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = noteItem.fileName,
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = snippet.ifBlank { "${noteItem.folderName} • ${formatRelativeTime(noteItem.dateAdded)}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (matches.media.isNotEmpty()) {
                    item {
                        Text(
                            text = "VAULT MEDIA & DOCS (${matches.media.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matches.media, key = { "media_${it.id}" }) { item ->
                        val typeIcon = when (item.mediaType) {
                            MediaType.PHOTO.name -> Icons.Default.Image
                            MediaType.VIDEO.name -> Icons.Default.Movie
                            MediaType.AUDIO.name -> Icons.Default.Audiotrack
                            else -> Icons.Default.Description
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    onOpenMedia(item)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(typeIcon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.folderName} • ${formatRelativeTime(item.dateAdded)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                val hasAnyResults = matches.media.isNotEmpty() ||
                    matches.notes.isNotEmpty() ||
                    matches.albums.isNotEmpty() ||
                    matches.wallet.isNotEmpty() ||
                    matches.bookmarks.isNotEmpty()
                if (q.isNotBlank() && !hasAnyResults) {
                    item {
                        Text(
                            text = "No matches found for \"$q\" in ${selectedScope.label}. Try another keyword or switch filter scope.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VColor.TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
