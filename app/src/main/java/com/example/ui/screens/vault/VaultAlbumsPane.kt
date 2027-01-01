package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.ui.components.ScrollStore
import com.example.ui.components.rememberStoredGridState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultTab

@Composable
fun VaultAlbumsPane(
    allMedia: List<VaultMediaItem>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef> = emptyList(),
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

    val albumViewStyle = com.example.security.LocalVaultCustomization.current.extras.defaultAlbumView
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 600.dp
        val columnsCount = when {
            albumViewStyle == com.example.security.AlbumViewStyle.LIST -> 1
            maxWidth >= 900.dp -> 3
            else -> 2
        }

        Row(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columnsCount),
                state = rememberStoredGridState(key = "grid_albums", store = scrollStore),
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (isTwoPane) Modifier.weight(1f) else Modifier.fillMaxSize()
            ) {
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
                                        label = { Text(stringResource(R.string.albums_all_chip), fontSize = 11.sp) },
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
                                        Text(stringResource(R.string.albums_new_subfolder), fontSize = 12.sp)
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
                                        Text(stringResource(R.string.albums_view_files), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (currentAlbumPath == null) {
                    item(span = { GridItemSpan(columnsCount) }) {
                        Text(
                            text = stringResource(R.string.albums_smart_section),
                            color = VColor.TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                    }

                    item {
                        SmartAlbumGridCard(
                            title = stringResource(R.string.albums_smart_favorites),
                            subtitle = stringResource(R.string.albums_smart_favorites_sub),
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
                            title = stringResource(R.string.albums_smart_redacted),
                            subtitle = stringResource(R.string.albums_smart_redacted_sub),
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
                            title = stringResource(R.string.albums_smart_long_media),
                            subtitle = stringResource(R.string.albums_smart_long_media_sub),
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
                            title = stringResource(R.string.albums_smart_docs),
                            subtitle = stringResource(R.string.albums_smart_docs_sub),
                            count = docsCount,
                            icon = Icons.Default.Description,
                            iconTint = Color(0xFF38BDF8),
                            onClick = { onNavigateTab(VaultTab.DOCS_NOTES) }
                        )
                    }
                }

                item(span = { GridItemSpan(columnsCount) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currentAlbumPath == null) {
                                stringResource(R.string.albums_vault_folders)
                            } else {
                                stringResource(R.string.albums_subfolders_in_fmt, currentAlbumPath.substringAfterLast('/').uppercase())
                            },
                            color = VColor.TextTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        IconButton(
                            onClick = onCreateSubfolderClick,
                            modifier = Modifier.size(Dimens.Touch).testTag("add_album_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.albums_add_folder_cd), tint = VColor.AccentSolid)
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
                                    text = stringResource(R.string.albums_no_subfolders_fmt, currentAlbumPath.substringAfterLast('/')),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.albums_direct_items_fmt, directFilesCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(childFolders, key = { "folder_$it" }) { folderPath ->
                        val folderItems = remember(allMedia, mediaAlbumRefs, folderPath) {
                            val linkedIds = mediaAlbumRefs
                                .asSequence()
                                .filter {
                                    it.albumFolderName.equals(folderPath, ignoreCase = true) ||
                                        it.albumFolderName.startsWith("$folderPath/", ignoreCase = true)
                                }
                                .map { it.mediaId }
                                .toSet()
                            allMedia.filter {
                                it.folderName.equals(folderPath, ignoreCase = true) ||
                                    it.folderName.startsWith("$folderPath/", ignoreCase = true) ||
                                    linkedIds.contains(it.id)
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

            if (isTwoPane) {
                val previewPath = selectedAlbumPreview ?: currentAlbumPath ?: childFolders.firstOrNull() ?: "Default"
                AlbumPreviewSidePane(
                    previewPath = previewPath,
                    currentAlbumPath = currentAlbumPath,
                    allMedia = allMedia,
                    mediaAlbumRefs = mediaAlbumRefs,
                    allKnownPaths = allKnownPaths,
                    previewMeta = albumMetadata[previewPath],
                    previewLocked = isAlbumLockedGate(previewPath),
                    onHandleFolderAccess = ::handleFolderAccess,
                    onRequestUnlockAlbum = onRequestUnlockAlbum,
                    onRequestPinConfig = onRequestPinConfig,
                    onLockAlbumNow = onLockAlbumNow,
                    onNavigateAlbumPath = onNavigateAlbumPath,
                    onOpenFolderInPhotos = onOpenFolderInPhotos,
                    onOpenMedia = onOpenMedia
                )
            }
        }
    }
}
