package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.components.ScrollStore
import com.example.ui.components.rememberStoredGridState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab

@Composable
fun VaultAlbumsPane(
    allMedia: List<VaultMediaItem>,
    allFolders: List<String>,
    selectedFolder: String?,
    currentAlbumPath: String?,
    selectedAlbumPreview: String?,
    albumMetadata: Map<String, VaultAlbumEntity>,
    unlockedAlbumFolders: Set<String>,
    thumbnailGenerator: ThumbnailGenerator?,
    scrollStore: ScrollStore,
    onNavigateAlbumPath: (String?) -> Unit,
    onSelectAlbumPreview: (String?) -> Unit,
    onRequestUnlockAlbum: (VaultAlbumEntity, onUnlocked: () -> Unit) -> Unit,
    onRequestCustomizeAlbum: (String) -> Unit,
    onRequestPinConfig: (String) -> Unit,
    onLockAlbumNow: (String) -> Unit,
    onCreateSubfolderClick: () -> Unit,
    onOpenFolderInPhotos: (String) -> Unit,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onNavigateTab: (VaultTab) -> Unit,
    onToggleFavorites: () -> Unit,
    onSearchRedacted: () -> Unit,
    onSelectLongVideos: () -> Unit
) {
    val allKnownPaths = remember(allFolders, albumMetadata, allMedia) {
        (allFolders + albumMetadata.keys + allMedia.map { it.folderName })
            .map { it.trim().trim('/') }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { listOf("Default") }
    }

    val childFolders = remember(allKnownPaths, currentAlbumPath, albumMetadata) {
        val directChildren = if (currentAlbumPath == null) {
            allKnownPaths.map { it.substringBefore('/') }.distinct()
        } else {
            val prefix = "$currentAlbumPath/"
            allKnownPaths
                .filter { it.startsWith(prefix, ignoreCase = true) }
                .map { path ->
                    val remainder = path.substring(prefix.length)
                    val childSegment = remainder.substringBefore('/')
                    "$currentAlbumPath/$childSegment"
                }
                .distinct()
        }
        directChildren.sortedWith(
            compareByDescending<String> { albumMetadata[it]?.isPinned == true }
                .thenBy { it.lowercase() }
        )
    }

    val favoritesCount = remember(allMedia) { allMedia.count { it.isFavorite } }
    val redactedCount = remember(allMedia) { allMedia.count { it.fileName.contains("redacted", ignoreCase = true) } }
    val longMediaCount = remember(allMedia) { allMedia.count { it.durationMs >= 20 * 60 * 1000L } }
    val docsCount = remember(allMedia) { allMedia.count { it.mediaType == MediaType.NOTE.name || it.fileName.endsWith(".pdf", ignoreCase = true) } }

    fun isAlbumLockedGate(folderPath: String): Boolean {
        val meta = albumMetadata[folderPath] ?: return false
        return meta.isLocked && !unlockedAlbumFolders.contains(folderPath)
    }

    fun handleFolderAccess(folderPath: String, afterUnlock: () -> Unit) {
        val meta = albumMetadata[folderPath]
        if (meta != null && meta.isLocked && !unlockedAlbumFolders.contains(folderPath)) {
            onRequestUnlockAlbum(meta, afterUnlock)
        } else {
            afterUnlock()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 600.dp
        val columnsCount = if (maxWidth >= 900.dp) 3 else 2

        Row(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columnsCount),
                state = rememberStoredGridState(key = "grid_albums", store = scrollStore),
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (isTwoPane) Modifier.weight(1f) else Modifier.fillMaxSize()
            ) {
                // Hierarchical Breadcrumb Navigation Strip
                if (currentAlbumPath != null) {
                    item(span = { GridItemSpan(columnsCount) }) {
                        val segments = currentAlbumPath.split('/').filter { it.isNotBlank() }
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth().testTag("album_breadcrumb_bar")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onNavigateAlbumPath(null) },
                                        label = { Text("All Albums", fontSize = 11.sp) },
                                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2)
                                    )
                                    var cumulative = ""
                                    segments.forEachIndexed { idx, seg ->
                                        cumulative = if (cumulative.isEmpty()) seg else "$cumulative/$seg"
                                        val targetPath = cumulative
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = VColor.TextTertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        FilterChip(
                                            selected = idx == segments.lastIndex,
                                            onClick = { onNavigateAlbumPath(targetPath) },
                                            label = { Text(seg, fontSize = 11.sp) },
                                            colors = VaultThemeDefaults.filterChipColors(
                                                containerColor = VColor.Surface2,
                                                selectedContainerColor = VColor.AccentSolid,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = onCreateSubfolderClick,
                                        border = BorderStroke(1.dp, VColor.Outline),
                                        modifier = Modifier.weight(1f).testTag("create_subfolder_button")
                                    ) {
                                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("New Subfolder", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            handleFolderAccess(currentAlbumPath) {
                                                onOpenFolderInPhotos(currentAlbumPath)
                                            }
                                        },
                                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.6f)),
                                        modifier = Modifier.weight(1f).testTag("open_current_folder_media_button")
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("View Files", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Smart Albums Section (only shown at root level to keep subfolder hierarchy clean)
                if (currentAlbumPath == null) {
                    item(span = { GridItemSpan(columnsCount) }) {
                        Text(
                            text = "SMART CRITERIA ALBUMS",
                            color = VColor.TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                    }

                    item {
                        SmartAlbumGridCard(
                            title = "Favorites",
                            subtitle = "Starred items",
                            count = favoritesCount,
                            icon = Icons.Default.Favorite,
                            iconTint = Color(0xFFFF5252),
                            onClick = {
                                onToggleFavorites()
                                onNavigateTab(VaultTab.PHOTOS)
                            }
                        )
                    }

                    item {
                        SmartAlbumGridCard(
                            title = "Redacted",
                            subtitle = "Privacy masked",
                            count = redactedCount,
                            icon = Icons.Default.VisibilityOff,
                            iconTint = VColor.AccentB,
                            onClick = {
                                onSearchRedacted()
                                onNavigateTab(VaultTab.PHOTOS)
                            }
                        )
                    }

                    item {
                        SmartAlbumGridCard(
                            title = "Long Media",
                            subtitle = "> 20 minutes",
                            count = longMediaCount,
                            icon = Icons.Default.Movie,
                            iconTint = Color(0xFFF59E0B),
                            onClick = {
                                onSelectLongVideos()
                                onNavigateTab(VaultTab.VIDEOS)
                            }
                        )
                    }

                    item {
                        SmartAlbumGridCard(
                            title = "Docs & PDFs",
                            subtitle = "Notes & documents",
                            count = docsCount,
                            icon = Icons.Default.Description,
                            iconTint = Color(0xFF38BDF8),
                            onClick = { onNavigateTab(VaultTab.DOCS_NOTES) }
                        )
                    }
                }

                // User Folders / Subfolders Section
                item(span = { GridItemSpan(columnsCount) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currentAlbumPath == null) "VAULT FOLDERS" else "SUBFOLDERS IN ${currentAlbumPath.substringAfterLast('/').uppercase()}",
                            color = VColor.TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        IconButton(
                            onClick = onCreateSubfolderClick,
                            modifier = Modifier.size(Dimens.Touch).testTag("add_album_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Folder", tint = VColor.AccentSolid)
                        }
                    }
                }

                if (childFolders.isEmpty() && currentAlbumPath != null) {
                    val directFilesCount = allMedia.count { it.folderName.equals(currentAlbumPath, ignoreCase = true) }
                    item(span = { GridItemSpan(columnsCount) }) {
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No subfolders in ${currentAlbumPath.substringAfterLast('/')}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$directFilesCount item(s) stored directly in this album.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(childFolders, key = { "folder_$it" }) { folderPath ->
                        val folderItems = remember(allMedia, folderPath) {
                            allMedia.filter {
                                it.folderName.equals(folderPath, ignoreCase = true) ||
                                    it.folderName.startsWith("$folderPath/", ignoreCase = true)
                            }
                        }
                        val subCount = remember(allKnownPaths, folderPath) {
                            allKnownPaths.count { it.startsWith("$folderPath/", ignoreCase = true) }
                        }
                        val lockedGate = isAlbumLockedGate(folderPath)
                        AlbumGridCard(
                            folderName = folderPath,
                            displayTitle = folderPath.substringAfterLast('/'),
                            count = folderItems.size,
                            subfolderCount = subCount,
                            previewItems = if (lockedGate) emptyList() else folderItems.take(4),
                            thumbnailGenerator = thumbnailGenerator,
                            albumMeta = albumMetadata[folderPath],
                            isLockedGateActive = lockedGate,
                            isSelected = if (isTwoPane) {
                                (selectedAlbumPreview ?: selectedFolder)?.equals(folderPath, ignoreCase = true) == true
                            } else {
                                selectedFolder?.equals(folderPath, ignoreCase = true) == true
                            },
                            onCustomize = {
                                handleFolderAccess(folderPath) {
                                    onRequestCustomizeAlbum(folderPath)
                                }
                            },
                            onClick = {
                                Haptics.tick()
                                handleFolderAccess(folderPath) {
                                    if (isTwoPane) {
                                        onSelectAlbumPreview(folderPath)
                                        if (subCount > 0 && selectedAlbumPreview?.equals(folderPath, true) == true) {
                                            onNavigateAlbumPath(folderPath)
                                        }
                                    } else {
                                        if (subCount > 0) {
                                            onNavigateAlbumPath(folderPath)
                                        } else {
                                            onOpenFolderInPhotos(folderPath)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Expanded Tablet / Foldable Right-Hand Album Inspector & Quick File List
            if (isTwoPane) {
                val previewPath = selectedAlbumPreview ?: currentAlbumPath ?: childFolders.firstOrNull() ?: "Default"
                val previewMeta = albumMetadata[previewPath]
                val previewLocked = isAlbumLockedGate(previewPath)
                val previewItems = remember(allMedia, previewPath) {
                    allMedia.filter {
                        it.folderName.equals(previewPath, ignoreCase = true) ||
                            it.folderName.startsWith("$previewPath/", ignoreCase = true)
                    }
                }
                val hasSubfolders = remember(allKnownPaths, previewPath) {
                    allKnownPaths.any { it.startsWith("$previewPath/", ignoreCase = true) }
                }

                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxSize()
                        .background(VColor.Surface1.copy(alpha = 0.78f))
                        .border(1.dp, VColor.Outline)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewPath.substringAfterLast('/'),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (previewLocked) "PIN locked album" else "${previewItems.size} file(s) inside",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (previewLocked) VColor.Danger else VColor.TextSecondary
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    handleFolderAccess(previewPath) {
                                        onRequestPinConfig(previewPath)
                                    }
                                },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "Configure Album PIN",
                                    tint = if (previewMeta?.isLocked == true) VColor.AccentSolid else VColor.TextSecondary
                                )
                            }
                            if (previewMeta?.isLocked == true && !previewLocked) {
                                IconButton(
                                    onClick = { onLockAlbumNow(previewPath) },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Lock Album Now",
                                        tint = VColor.Danger
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasSubfolders && currentAlbumPath != previewPath) {
                            OutlinedButton(
                                onClick = {
                                    handleFolderAccess(previewPath) {
                                        onNavigateAlbumPath(previewPath)
                                    }
                                },
                                border = BorderStroke(1.dp, VColor.Outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Subfolders", fontSize = 12.sp)
                            }
                        }
                        TextButton(
                            onClick = {
                                handleFolderAccess(previewPath) {
                                    onOpenFolderInPhotos(previewPath)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Open Grid", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (previewLocked && previewMeta != null) {
                        Surface(
                            color = VColor.Surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Album Contents Locked",
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Unlock with album PIN to inspect files and subfolders.",
                                    color = VColor.TextSecondary,
                                    fontSize = 12.sp
                                )
                                OutlinedButton(onClick = { onRequestUnlockAlbum(previewMeta) {} }) {
                                    Text("Unlock Album")
                                }
                            }
                        }
                    } else if (previewItems.isEmpty()) {
                        EmptyArtworkVaultState(
                            title = "Album Empty",
                            subtitle = "Move files here, add subfolders, or customize this album's tint.",
                            artworkResId = R.drawable.img_empty_albums
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(previewItems.take(20), key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenMedia(item) },
                                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (item.isEncryptedInternal) {
                                            Icon(
                                                imageVector = Icons.Default.EnhancedEncryption,
                                                contentDescription = "AES-256 Encrypted",
                                                tint = VColor.AccentSolid,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = item.fileName,
                                            color = VColor.TextPrimary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatFileSize(item.fileSizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VColor.TextTertiary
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
