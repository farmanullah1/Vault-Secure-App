package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.ui.util.formatRelativeTime
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun albumIconVector(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "lock" -> Icons.Default.Lock
    "favorite" -> Icons.Default.Favorite
    "work" -> Icons.Default.Work
    "travel" -> Icons.Default.Flight
    "scan" -> Icons.Default.DocumentScanner
    "receipt" -> Icons.Default.ReceiptLong
    "wallet" -> Icons.Default.Key
    else -> Icons.Default.Folder
}

private val ALBUM_ICON_OPTIONS: List<Pair<String, String>> = listOf(
    "folder" to "Folder",
    "lock" to "Secret",
    "favorite" to "Favs",
    "work" to "Work",
    "travel" to "Travel",
    "scan" to "Scans",
    "receipt" to "Docs",
    "wallet" to "IDs"
)

private val ALBUM_ACCENT_OPTIONS: List<Long> = listOf(
    0xFF10B981L, // Emerald
    0xFF6366F1L, // Indigo
    0xFF3B82F6L, // Blue
    0xFFF59E0BL, // Amber
    0xFFEC4899L, // Pink
    0xFF06B6D4L  // Cyan
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchModalSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    allMedia: List<VaultMediaItem>,
    allFolders: List<String>,
    albumMetadata: Map<String, VaultAlbumEntity>,
    allUserTags: List<String>,
    walletEntries: List<SecretWalletEntry>,
    isDecoyActive: Boolean,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onFilterByTag: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    val q = query.trim()
    val matchingMedia = remember(q, allMedia) {
        if (q.isBlank()) emptyList()
        else allMedia.filter { item ->
            item.fileName.contains(q, ignoreCase = true) ||
                item.unsealedNoteText().contains(q, ignoreCase = true) ||
                item.folderName.contains(q, ignoreCase = true) ||
                item.tagsCsv.contains(q, ignoreCase = true) ||
                SmartTagEngine.matchesFilter(item, q)
        }.take(25)
    }

    val matchingAlbums = remember(q, allFolders) {
        if (q.isBlank()) allFolders.take(6)
        else allFolders.filter { it.contains(q, ignoreCase = true) }
    }

    val allTagsCombined = remember(allUserTags) {
        (allUserTags + SmartTagEngine.getAllAvailableFilters()).distinct()
    }
    val matchingTags = remember(q, allTagsCombined) {
        if (q.isBlank()) allTagsCombined.take(10)
        else allTagsCombined.filter { it.contains(q, ignoreCase = true) }
    }

    val matchingWallet = remember(q, walletEntries, isDecoyActive) {
        if (isDecoyActive || q.isBlank()) emptyList()
        else walletEntries.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.usernameOrHint.contains(q, ignoreCase = true) ||
                it.category.lowercase().contains(q.lowercase())
        }.take(8)
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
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
                placeholder = { Text("Files, notes, albums, tags, or wallet entries...") },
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

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (matchingTags.isNotEmpty()) {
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
                            matchingTags.forEach { tag ->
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

                if (matchingAlbums.isNotEmpty()) {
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
                    items(matchingAlbums) { folder ->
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

                if (matchingWallet.isNotEmpty()) {
                    item {
                        Text(
                            text = "SECRET WALLET (${matchingWallet.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matchingWallet, key = { "wallet_${it.id}" }) { entry ->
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
                                modifier = Modifier.padding(12.dp),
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
                                    if (entry.usernameOrHint.isNotBlank()) {
                                        Text(
                                            text = entry.usernameOrHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VColor.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "Wallet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.AccentSolid
                                )
                            }
                        }
                    }
                }

                if (q.isNotBlank()) {
                    item {
                        Text(
                            text = "VAULT ITEMS (${matchingMedia.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (matchingMedia.isEmpty() && matchingAlbums.isEmpty() && matchingWallet.isEmpty()) {
                        item {
                            Text(
                                text = "No matches found for \"$q\". Try another keyword, filename, or tag.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VColor.TextSecondary,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(matchingMedia, key = { "media_${it.id}" }) { item ->
                            val typeIcon = when (item.mediaType) {
                                MediaType.PHOTO.name -> Icons.Default.Image
                                MediaType.VIDEO.name -> Icons.Default.Movie
                                MediaType.AUDIO.name -> Icons.Default.Audiotrack
                                MediaType.NOTE.name -> Icons.Default.Edit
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
                                        val unsealedNote = remember(item.id, item.noteContent) { item.unsealedNoteText() }
                                        val snippet = if (item.mediaType == MediaType.NOTE.name && unsealedNote.isNotBlank()) {
                                            unsealedNote.trim().replace(Regex("\\s+"), " ").take(60)
                                        } else {
                                            "${item.folderName} • ${formatRelativeTime(item.dateAdded)}"
                                        }
                                        Text(
                                            text = snippet,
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
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchTagsDialog(
    itemCount: Int,
    initialTags: List<String>,
    suggestedTags: List<String>,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeTags = remember(initialTags) {
        mutableStateListOf<String>().apply { addAll(initialTags.distinct()) }
    }
    var newTagInput by remember { mutableStateOf("") }
    val allSuggestions = remember(suggestedTags) {
        (suggestedTags + listOf("important", "id", "work", "personal", "receipt", "scan", "travel")).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tag $itemCount Selected Item(s)",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        label = { Text("Add tag") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = newTagInput.trim().lowercase()
                            if (clean.isNotEmpty() && !activeTags.any { it.equals(clean, ignoreCase = true) }) {
                                activeTags.add(clean)
                            }
                            newTagInput = ""
                        },
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Tag", tint = VColor.AccentSolid)
                    }
                }

                if (activeTags.isNotEmpty()) {
                    Text("Applied Tags", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeTags.forEach { tag ->
                            FilterChip(
                                selected = true,
                                onClick = { activeTags.remove(tag) },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Remove $tag", modifier = Modifier.size(14.dp))
                                },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = Color.White,
                                    selectedIconColor = Color.White
                                )
                            )
                        }
                    }
                }

                Text("Quick Suggestions", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allSuggestions.forEach { sug ->
                        val isSelected = activeTags.any { it.equals(sug, ignoreCase = true) }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                Haptics.tick()
                                if (isSelected) {
                                    activeTags.removeAll { it.equals(sug, ignoreCase = true) }
                                } else {
                                    activeTags.add(sug)
                                }
                            },
                            label = { Text("#$sug", fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White,
                                selectedIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Haptics.tick()
                onApply(activeTags.toList())
            }) {
                Text("Apply Tags", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlbumCustomizeDialog(
    folderName: String,
    existing: VaultAlbumEntity?,
    onSave: (iconKey: String, accentHex: Long, isPinned: Boolean) -> Unit,
    onManagePinLock: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "folder") }
    var accentHex by remember { mutableLongStateOf(existing?.accentHex ?: 0xFF10B981L) }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Customize \"$folderName\"", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = Color(accentHex), modifier = Modifier.size(18.dp))
                        Text("Pin Album to Top", color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(accentHex),
                            checkedBorderColor = Color(accentHex),
                            uncheckedThumbColor = VColor.TextSecondary,
                            uncheckedTrackColor = VColor.Surface3,
                            uncheckedBorderColor = VColor.OutlineStrong
                        )
                    )
                }

                if (onManagePinLock != null) {
                    val isLocked = existing?.isLocked == true
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                Haptics.tick()
                                onManagePinLock()
                            }
                            .testTag("manage_album_pin_lock_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isLocked) VColor.Danger else Color(accentHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isLocked) "Album PIN Lock Active" else "Add Per-Album PIN Lock",
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = if (isLocked) "Tap to change or remove PIN" else "Require 4–8 digit PIN to open",
                                        color = VColor.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = VColor.TextTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text("Accent Tint", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ALBUM_ACCENT_OPTIONS.forEach { hex ->
                        val selected = accentHex == hex
                        Box(
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .clip(CircleShape)
                                .clickable {
                                    Haptics.tick()
                                    accentHex = hex
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) VColor.TextPrimary else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected tint", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Text("Album Icon", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ALBUM_ICON_OPTIONS.forEach { (key, label) ->
                        val selected = iconKey == key
                        FilterChip(
                            selected = selected,
                            onClick = {
                                Haptics.tick()
                                iconKey = key
                            },
                            leadingIcon = {
                                Icon(albumIconVector(key), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = Color(accentHex),
                                selectedLabelColor = Color.White,
                                selectedIconColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = Color(accentHex)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Haptics.tick()
                onSave(iconKey, accentHex, isPinned)
            }) {
                Text("Save Album", color = Color(accentHex), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun GalleryEdgeScrubBar(
    items: List<VaultMediaItem>,
    gridState: LazyGridState,
    modifier: Modifier = Modifier
) {
    if (items.size < 9) return

    val scope = rememberCoroutineScope()
    val monthFormat = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()) }
    var isDragging by remember { mutableStateOf(false) }
    var activeFraction by remember { mutableStateOf(0f) }
    var lastIndex by remember { mutableStateOf(-1) }

    val targetIndex = ((activeFraction * (items.size - 1)).roundToInt()).coerceIn(0, items.lastIndex)
    val currentLabel = remember(targetIndex, items) {
        monthFormat.format(Date(items[targetIndex].dateAdded))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(34.dp)
            .padding(vertical = 18.dp, horizontal = 4.dp)
            .testTag("gallery_scrub_bar")
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val thumbOffsetPx = (activeFraction * (trackHeightPx - 48f)).roundToInt().coerceAtLeast(0)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items.size, trackHeightPx) {
                    detectTapGestures { offset ->
                        val frac = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        activeFraction = frac
                        val idx = (frac * (items.size - 1)).roundToInt().coerceIn(0, items.lastIndex)
                        Haptics.tick()
                        scope.launch { gridState.scrollToItem(idx) }
                    }
                }
                .pointerInput(items.size, trackHeightPx) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            activeFraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                            activeFraction = frac
                            val idx = (frac * (items.size - 1)).roundToInt().coerceIn(0, items.lastIndex)
                            if (idx != lastIndex) {
                                lastIndex = idx
                                Haptics.tick()
                                scope.launch { gridState.scrollToItem(idx) }
                            }
                        }
                    )
                }
        ) {
            // Subtle track rail
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Outline.copy(alpha = if (isDragging) 0.55f else 0.22f))
            )

            // Thumb pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, thumbOffsetPx) }
                    .width(10.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDragging) VColor.AccentSolid else VColor.AccentSolid.copy(alpha = 0.72f))
            )
        }

        // Floating Date Bubble while scrubbing
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(-132, thumbOffsetPx) }
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Surface2)
                    .border(1.dp, VColor.AccentSolid.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = currentLabel,
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyArtworkVaultState(
    title: String,
    subtitle: String,
    @DrawableRes artworkResId: Int,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = artworkResId),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, VColor.Outline, RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = TextAlign.Center
            )
            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(22.dp))
                PrimaryButton(
                    text = actionText,
                    onClick = {
                        Haptics.tick()
                        onAction()
                    },
                    modifier = Modifier.widthIn(min = 180.dp)
                )
            }
        }
    }
}
