package com.example.ui.screens.vault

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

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
    personalRecords: List<PersonalRecordEntity> = emptyList(),
    onOpenPersonalRecord: (PersonalRecordEntity) -> Unit = {},
    onOpenMedia: (VaultMediaItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onFilterByTag: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onCopyWalletSecret: (SecretWalletEntry, SecretWalletPayload) -> Unit,
    onOpenBookmark: (BrowserBookmarkEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedScope by remember { mutableStateOf(GlobalSearchScope.ALL) }
    var searchBodiesInRam by remember { mutableStateOf(false) }
    val q = query.trim()
    val parsedQuery = remember(q) { GlobalSearchFilterBuilder.parse(q) }
    val availableBuilderTags = remember(allUserTags) {
        (allUserTags + SmartTagEngine.getAllAvailableFilters()).distinct()
    }

    val matches = remember(
        q,
        selectedScope,
        allMedia,
        notePlaintextCache,
        allFolders,
        allUserTags,
        walletEntries,
        browserBookmarks,
        isDecoyActive,
        personalRecords,
        searchBodiesInRam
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
            isDecoyActive = isDecoyActive,
            personalRecords = personalRecords,
            searchBodiesInRam = searchBodiesInRam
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
                .imePadding()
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
                    text = stringResource(R.string.global_search_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.global_search_close), tint = VColor.TextSecondary)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_query_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.AccentSolid) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), tint = VColor.TextSecondary)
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
                    val scopeLabel = when (scope) {
                        GlobalSearchScope.ALL -> stringResource(R.string.global_search_scope_all)
                        GlobalSearchScope.MEDIA -> stringResource(R.string.global_search_scope_media)
                        GlobalSearchScope.NOTES -> stringResource(R.string.global_search_scope_notes)
                        GlobalSearchScope.PERSONAL -> stringResource(R.string.global_search_scope_personal)
                        GlobalSearchScope.WALLET -> stringResource(R.string.global_search_scope_wallet)
                        GlobalSearchScope.BOOKMARKS -> stringResource(R.string.global_search_scope_bookmarks)
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            selectedScope = scope
                        },
                        label = { Text(scopeLabel, fontSize = 12.sp) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface2,
                            selectedContainerColor = VColor.AccentSolid,
                            labelColor = VColor.TextSecondary,
                            selectedLabelColor = onAccentSolid()
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("global_search_scope_${scope.id.lowercase()}")
                    )
                }
            }

            if (!isDecoyActive && (selectedScope == GlobalSearchScope.ALL ||
                    selectedScope == GlobalSearchScope.PERSONAL ||
                    selectedScope == GlobalSearchScope.WALLET)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                FilterChip(
                    selected = searchBodiesInRam,
                    onClick = {
                        Haptics.tick()
                        searchBodiesInRam = !searchBodiesInRam
                    },
                    label = { Text(stringResource(R.string.global_search_deep_ram_toggle), fontSize = 11.sp) },
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("global_search_deep_ram_chip")
                )
            }

            if (selectedScope == GlobalSearchScope.ALL ||
                selectedScope == GlobalSearchScope.MEDIA ||
                selectedScope == GlobalSearchScope.NOTES
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                GlobalSearchFilterChipBar(
                    query = query,
                    parsed = parsedQuery,
                    availableTags = availableBuilderTags,
                    onQueryChange = onQueryChange
                )
            }
            if (q.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                GlobalSearchSmartCollectionsRow(allMedia = allMedia, onApplyQuery = onQueryChange)
            }
            GlobalSearchSavedFiltersSection(query = query, isDecoyActive = isDecoyActive, onApplyQuery = onQueryChange)

            val customization = com.example.security.LocalVaultCustomization.current
            if (!isDecoyActive && q.isEmpty() && customization.recentSearchQueries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.search_recent_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextTertiary
                    )
                    androidx.compose.material3.TextButton(
                        onClick = {
                            Haptics.tick()
                            com.example.security.VaultCustomizationStore.clearRecentSearches()
                        },
                        modifier = Modifier.heightIn(min = Dimens.Touch).testTag("global_search_clear_recents")
                    ) {
                        Text(
                            text = stringResource(R.string.search_recent_clear),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.AccentSolid
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    customization.recentSearchQueries.forEach { recent ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                Haptics.tick()
                                onQueryChange(recent)
                            },
                            label = { Text(recent, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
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
                        GlobalSearchSectionHeader(
                            stringResource(if (q.isBlank()) R.string.global_search_hdr_quick_tags else R.string.global_search_hdr_matching_tags)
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
                                        Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, modifier = Modifier.size(14.dp))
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
                    item(key = "header_albums") {
                        GlobalSearchSectionHeader(
                            stringResource(if (q.isBlank()) R.string.global_search_hdr_albums else R.string.global_search_hdr_matching_albums)
                        )
                    }
                    items(matches.albums, key = { "album_$it" }) { folder ->
                        GlobalSearchAlbumRow(
                            folder = folder,
                            meta = albumMetadata[folder],
                            onClick = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenAlbum(folder)
                            }
                        )
                    }
                }

                if (matches.personal.isNotEmpty()) {
                    item {
                        GlobalSearchSectionHeader(stringResource(R.string.global_search_hdr_personal_fmt, matches.personal.size))
                    }
                    items(matches.personal, key = { "personal_${it.first.id}" }) { (rec, snippet) ->
                        GlobalSearchPersonalRow(
                            record = rec,
                            snippet = snippet,
                            onClick = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenPersonalRecord(rec)
                            }
                        )
                    }
                }

                if (matches.wallet.isNotEmpty()) {
                    item { GlobalSearchSectionHeader(stringResource(R.string.global_search_hdr_wallet_fmt, matches.wallet.size)) }
                    items(matches.wallet, key = { "wallet_${it.first.id}" }) { (entry, payload) ->
                        GlobalSearchWalletRow(
                            entry = entry,
                            payload = payload,
                            onOpenWallet = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenWallet()
                            },
                            onCopyWalletSecret = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onCopyWalletSecret(entry, payload)
                            }
                        )
                    }
                }

                if (matches.bookmarks.isNotEmpty()) {
                    item { GlobalSearchSectionHeader(stringResource(R.string.global_search_hdr_bookmarks_fmt, matches.bookmarks.size)) }
                    items(matches.bookmarks, key = { "bm_${it.id}" }) { bookmark ->
                        GlobalSearchBookmarkRow(
                            bookmark = bookmark,
                            onClick = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenBookmark(bookmark)
                            }
                        )
                    }
                }

                if (matches.notes.isNotEmpty()) {
                    item { GlobalSearchSectionHeader(stringResource(R.string.global_search_hdr_notes_fmt, matches.notes.size)) }
                    items(matches.notes, key = { "note_${it.first.id}" }) { (noteItem, snippet) ->
                        GlobalSearchNoteRow(
                            noteItem = noteItem,
                            snippet = snippet,
                            onClick = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenMedia(noteItem)
                            }
                        )
                    }
                }

                if (matches.media.isNotEmpty()) {
                    item { GlobalSearchSectionHeader(stringResource(R.string.global_search_hdr_media_fmt, matches.media.size)) }
                    items(matches.media, key = { "media_${it.id}" }) { item ->
                        GlobalSearchMediaRow(
                            item = item,
                            onClick = {
                                VaultCustomizationStore.recordRecentSearch(q, isDecoyActive)
                                onOpenMedia(item)
                            }
                        )
                    }
                }

                val hasAnyResults = matches.media.isNotEmpty() ||
                    matches.notes.isNotEmpty() ||
                    matches.albums.isNotEmpty() ||
                    matches.personal.isNotEmpty() ||
                    matches.wallet.isNotEmpty() ||
                    matches.bookmarks.isNotEmpty()
                if (q.isNotBlank() && !hasAnyResults) {
                    item {
                        val scopeDisplay = when (selectedScope) {
                            GlobalSearchScope.ALL -> stringResource(R.string.global_search_scope_all)
                            GlobalSearchScope.MEDIA -> stringResource(R.string.global_search_scope_media)
                            GlobalSearchScope.NOTES -> stringResource(R.string.global_search_scope_notes)
                            GlobalSearchScope.PERSONAL -> stringResource(R.string.global_search_scope_personal)
                            GlobalSearchScope.WALLET -> stringResource(R.string.global_search_scope_wallet)
                            GlobalSearchScope.BOOKMARKS -> stringResource(R.string.global_search_scope_bookmarks)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            com.example.ui.components.MinimalArtworkFrame(
                                resId = R.drawable.img_empty_search_minimal_1798557785282,
                                contentDescription = stringResource(R.string.cd_search_empty_art),
                                modifier = Modifier.size(width = 144.dp, height = 108.dp)
                            )
                            Text(
                                text = stringResource(R.string.global_search_empty_fmt, q, scopeDisplay),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VColor.TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
