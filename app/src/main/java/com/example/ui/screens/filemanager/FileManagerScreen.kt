package com.example.ui.screens.filemanager

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize
import com.example.viewmodel.FileManagerCategory
import com.example.viewmodel.Screen
import com.example.viewmodel.SortOption
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

@Composable
fun FileManagerScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    embeddedInTab: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fm = viewModel.fileManager

    val allMedia by viewModel.allMedia.collectAsState()
    val trashMedia by viewModel.trashMedia.collectAsState()
    val directories by viewModel.vaultDirectories.collectAsState()
    val dirStats by viewModel.directoryStats.collectAsState()
    val allSources by viewModel.allSources.collectAsState()
    val mediaAlbumRefs by viewModel.mediaAlbumRefs.collectAsState()
    val storageBreakdown by viewModel.storageBreakdown.collectAsState()
    val transferHistory by viewModel.transferHistory.collectAsState()
    val activeTransfer by viewModel.activeTransfer.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    val currentDirId by fm.currentDirectoryId.collectAsState()
    val activeCategory by fm.activeCategory.collectAsState()
    val canGoBackDir by fm.canGoBackDir.collectAsState()
    val canGoForwardDir by fm.canGoForwardDir.collectAsState()
    val isGridView by fm.isGridView.collectAsState()
    val sortOption by fm.sortOption.collectAsState()
    val dirSearchQuery by fm.directorySearchQuery.collectAsState()
    val showHiddenDirs by fm.showHiddenDirectories.collectAsState()
    val pinnedDirIds by fm.pinnedDirectoryIds.collectAsState()
    val favDirIds by fm.favoriteDirectoryIds.collectAsState()
    val pendingConflict by fm.pendingConflict.collectAsState()
    val archiveProgress by fm.archiveProgress.collectAsState()
    val lostSources by fm.permissionLostSources.collectAsState()

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showSearchField by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var propsItem by remember { mutableStateOf<VaultMediaItem?>(null) }
    var propsDir by remember { mutableStateOf<VaultDirectoryEntity?>(null) }
    var showTransferHistory by remember { mutableStateOf(false) }
    var showEmptyFolders by remember { mutableStateOf(false) }
    var showComparePair by remember { mutableStateOf<Pair<VaultMediaItem, VaultMediaItem>?>(null) }
    var pickerMode by remember { mutableStateOf<String?>(null) } // "COPY", "MOVE", "ZIP", "MOVE_DIR:<id>", "COPY_DIR:<id>"
    var textDialogMode by remember { mutableStateOf<String?>(null) } // "NEW_FOLDER", "NEW_TEXT", "RENAME_FILE:<id>", "RENAME_DIR:<id>", "ZIP_NAME:<dirId>"

    LaunchedEffect(allSources) {
        fm.refreshExternalSourcePermissions(allSources)
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importMedia(uris, isMove = false)
    }
    val exportTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val target = propsItem
        if (tree != null && target != null) {
            viewModel.restoreMedia(target, tree, deleteFromVault = false)
        }
    }
    val reauthTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setVaultFolder(tree)
            fm.refreshExternalSourcePermissions(allSources)
        }
    }

    val currentDir = remember(directories, currentDirId) {
        currentDirId?.let { id -> directories.firstOrNull { it.id == id } }
    }
    val isHomeMode = currentDir == null && activeCategory == null

    val breadcrumbTrail = remember(directories, currentDir) {
        if (currentDir == null) emptyList()
        else {
            val map = directories.associateBy { it.id }
            val trail = mutableListOf<VaultDirectoryEntity>()
            var cursor: VaultDirectoryEntity? = currentDir
            while (cursor != null && trail.size < 16) {
                trail.add(cursor)
                cursor = cursor.parentId?.let { map[it] }
            }
            trail.reversed()
        }
    }

    val childDirs = remember(directories, currentDir, dirSearchQuery, showHiddenDirs) {
        if (currentDir == null) emptyList()
        else directories.filter { dir ->
            dir.parentId == currentDir.id &&
                (showHiddenDirs || !dir.isHidden) &&
                (dirSearchQuery.isBlank() || dir.name.contains(dirSearchQuery, ignoreCase = true))
        }.sortedWith(compareByDescending<VaultDirectoryEntity> { it.isSystemVirtual }.thenBy { it.name })
    }

    val rawItems = remember(allMedia, trashMedia, directories, currentDir, activeCategory) {
        when {
            activeCategory != null -> when (activeCategory) {
                FileManagerCategory.DOCS -> allMedia.filter { FileFormatHelper.isDocumentCategory(it) }
                FileManagerCategory.IMAGES -> allMedia.filter { it.mediaType == MediaType.PHOTO.name }
                FileManagerCategory.VIDEOS -> allMedia.filter { it.mediaType == MediaType.VIDEO.name }
                FileManagerCategory.AUDIO -> allMedia.filter { it.mediaType == MediaType.AUDIO.name }
                FileManagerCategory.ARCHIVES -> allMedia.filter { FileFormatHelper.isArchiveCategory(it) }
                FileManagerCategory.APKS -> allMedia.filter { FileFormatHelper.isApkCategory(it) }
                FileManagerCategory.LARGE_FILES -> FileFormatHelper.computeLargeFiles(allMedia)
                FileManagerCategory.HIDDEN_FILES -> {
                    val hiddenIds = directories.filter { it.isHidden }.map { it.id }.toSet()
                    allMedia.filter { it.directoryId in hiddenIds || it.fileName.startsWith(".") }
                }
                FileManagerCategory.RECENTLY_DELETED -> trashMedia
                FileManagerCategory.EXTERNAL_SOURCES -> allMedia.filter { !it.isEncryptedInternal || it.sourceId != "new" }
                FileManagerCategory.FAR_GALLERY -> allMedia.filter {
                    it.sourceId.equals("far_gallery", true) ||
                        it.folderName.equals("Far Gallery", true) ||
                        it.folderName.startsWith("Far Gallery/", true)
                }
                else -> allMedia
            }
            currentDir != null -> {
                allMedia.filter { item ->
                    val effectiveDir = item.directoryId ?: VaultDirectoryEntity.ROOT_ID
                    effectiveDir == currentDir.id ||
                        (currentDir.id != VaultDirectoryEntity.ROOT_ID &&
                            item.folderName.equals(currentDir.fullPath.trimStart('/'), ignoreCase = true))
                }
            }
            else -> emptyList()
        }
    }

    val visibleItems = remember(rawItems, dirSearchQuery, sortOption) {
        val searched = if (dirSearchQuery.isBlank()) rawItems
        else rawItems.filter {
            it.fileName.contains(dirSearchQuery, ignoreCase = true) ||
                it.mimeType.contains(dirSearchQuery, ignoreCase = true)
        }
        when (sortOption) {
            SortOption.DATE_DESC -> searched.sortedByDescending { it.dateAdded }
            SortOption.DATE_ASC -> searched.sortedBy { it.dateAdded }
            SortOption.NAME_ASC -> searched.sortedBy { it.fileName.lowercase() }
            SortOption.SIZE_DESC -> searched.sortedByDescending { it.fileSizeBytes }
            else -> searched.sortedByDescending { it.dateAdded }
        }
    }

    val selectedItems = remember(allMedia, trashMedia, selectedIds) {
        (allMedia + trashMedia).filter { it.id in selectedIds }.distinctBy { it.id }
    }

    fun openFileItem(item: VaultMediaItem) {
        if (selectedIds.isNotEmpty()) {
            selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
            return
        }
        when (FileFormatHelper.classify(item)) {
            FileKind.IMAGE -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
            FileKind.VIDEO -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
            FileKind.AUDIO -> {
                viewModel.setActiveAudio(item)
                viewModel.navigateTo(Screen.AudioPlayer(item.id))
            }
            FileKind.NOTE -> viewModel.navigateTo(Screen.NoteViewer(item.id))
            FileKind.PDF -> viewModel.navigateTo(Screen.PdfViewer(item.id))
            FileKind.ZIP -> viewModel.navigateTo(Screen.ZipArchiveViewer(item.id))
            FileKind.TEXT, FileKind.MARKDOWN, FileKind.JSON, FileKind.XML, FileKind.CSV -> {
                viewModel.navigateTo(Screen.TextFileEditor(item.id))
            }
            else -> propsItem = item
        }
    }

    BackHandler(enabled = !embeddedInTab || selectedIds.isNotEmpty() || showSearchField || activeCategory != null || currentDir != null) {
        when {
            selectedIds.isNotEmpty() -> selectedIds = emptySet()
            showSearchField -> { showSearchField = false; fm.setDirectorySearchQuery("") }
            activeCategory != null -> fm.openHome()
            currentDir != null -> if (!fm.navigateUpDirectory(directories)) fm.openHome()
            else -> onBack()
        }
    }

    val titleText = when {
        selectedIds.isNotEmpty() -> "${selectedIds.size} Selected • ${formatFileSize(selectedItems.sumOf { it.fileSizeBytes })}"
        activeCategory != null -> activeCategory!!.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        currentDir != null -> currentDir.name
        else -> "Private File Manager"
    }

    val topActionsBlock: @Composable () -> Unit = {
        if (!isHomeMode) {
            IconButton(onClick = { fm.navigateBackDirectory(); selectedIds = emptySet() }, enabled = canGoBackDir, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back Folder", tint = if (canGoBackDir) VColor.TextPrimary else VColor.TextTertiary)
            }
            IconButton(onClick = { fm.navigateForwardDirectory(); selectedIds = emptySet() }, enabled = canGoForwardDir, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward Folder", tint = if (canGoForwardDir) VColor.TextPrimary else VColor.TextTertiary)
            }
            IconButton(onClick = { showSearchField = !showSearchField }, modifier = Modifier.size(Dimens.Touch).testTag("fm_search_button")) {
                Icon(Icons.Default.Search, contentDescription = "Search Directory", tint = VColor.TextPrimary)
            }
            IconButton(onClick = { fm.toggleGridView() }, modifier = Modifier.size(Dimens.Touch).testTag("fm_layout_toggle")) {
                Icon(if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView, contentDescription = "Toggle List or Grid", tint = VColor.TextPrimary)
            }
            Box {
                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort Files", tint = VColor.TextPrimary)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, modifier = Modifier.background(VColor.Surface2)) {
                    listOf(
                        SortOption.DATE_DESC to "Newest First",
                        SortOption.DATE_ASC to "Oldest First",
                        SortOption.NAME_ASC to "Name (A-Z)",
                        SortOption.SIZE_DESC to "Largest First"
                    ).forEach { (opt, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { fm.setSortOption(opt); showSortMenu = false })
                    }
                }
            }
        } else if (!embeddedInTab) {
            IconButton(onClick = { viewModel.setShowGlobalSearch(true) }, modifier = Modifier.size(Dimens.Touch).testTag("fm_global_search_btn")) {
                Icon(Icons.Default.Search, contentDescription = "Global Search", tint = VColor.TextPrimary)
            }
        }
        Box {
            IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(Dimens.Touch).testTag("fm_more_menu")) {
                Icon(Icons.Default.MoreVert, contentDescription = "File Manager Tools", tint = VColor.TextPrimary)
            }
            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }, modifier = Modifier.background(VColor.Surface2)) {
                DropdownMenuItem(text = { Text("New Folder") }, onClick = { showMoreMenu = false; textDialogMode = "NEW_FOLDER" })
                DropdownMenuItem(text = { Text("New Text / JSON File") }, onClick = { showMoreMenu = false; textDialogMode = "NEW_TEXT" })
                DropdownMenuItem(text = { Text("Import Files") }, onClick = { showMoreMenu = false; importPicker.launch(arrayOf("*/*")) })
                DropdownMenuItem(text = { Text("Storage Analyzer") }, onClick = { showMoreMenu = false; viewModel.navigateTo(Screen.StorageAnalyzer) })
                DropdownMenuItem(text = { Text("Empty Folders") }, onClick = { showMoreMenu = false; showEmptyFolders = true })
                DropdownMenuItem(text = { Text("Duplicate Finder") }, onClick = { showMoreMenu = false; viewModel.navigateTo(Screen.Duplicates) })
                DropdownMenuItem(text = { Text("Transfer History") }, onClick = { showMoreMenu = false; showTransferHistory = true })
                DropdownMenuItem(text = { Text(if (showHiddenDirs) "Hide Hidden Folders" else "Show Hidden Folders") }, onClick = { showMoreMenu = false; fm.toggleShowHiddenDirectories() })
                DropdownMenuItem(text = { Text("Refresh / Rescan") }, leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) }, onClick = { showMoreMenu = false; viewModel.syncFolder(); fm.refreshExternalSourcePermissions(allSources) })
            }
        }
    }

    val selectionBarBlock: @Composable () -> Unit = {
        if (selectedIds.isNotEmpty()) {
            com.example.ui.theme.GlassPanel(
                radius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeCategory == FileManagerCategory.RECENTLY_DELETED) {
                        TextButton(onClick = {
                            selectedItems.forEach { viewModel.restoreItemFromTrash(it) }
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore")
                        }
                    } else {
                        IconButton(onClick = { pickerMode = "COPY" }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_copy")) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = VColor.AccentSolid)
                        }
                        IconButton(onClick = { pickerMode = "MOVE" }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_move")) {
                            Icon(Icons.Default.DriveFileMove, contentDescription = "Move", tint = VColor.AccentSolid)
                        }
                        IconButton(onClick = { pickerMode = "ZIP" }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_zip")) {
                            Icon(Icons.Default.Archive, contentDescription = "Create ZIP", tint = VColor.Warning)
                        }
                        if (selectedItems.size == 2) {
                            IconButton(onClick = { showComparePair = selectedItems[0] to selectedItems[1] }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_compare")) {
                                Icon(Icons.Default.CompareArrows, contentDescription = "Compare 2 Files", tint = VColor.AccentB)
                            }
                        }
                        IconButton(onClick = {
                            selectedItems.forEach { viewModel.deleteItem(it) }
                            selectedIds = emptySet()
                        }, modifier = Modifier.size(Dimens.Touch).testTag("fm_action_delete")) {
                            Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = VColor.Danger)
                        }
                    }
                    IconButton(onClick = { selectedIds = visibleItems.map { it.id }.toSet() }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.SelectAll, contentDescription = "Select All", tint = VColor.TextPrimary)
                    }
                    IconButton(onClick = { selectedIds = emptySet() }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear Selection", tint = VColor.TextSecondary)
                    }
                }
            }
        }
    }

    val bodyBlock: @Composable (androidx.compose.foundation.layout.ColumnScope.() -> Unit) = {
        if (embeddedInTab) {
            com.example.ui.theme.GlassPanel(
                radius = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
                    .testTag("fm_embedded_toolbar")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isHomeMode) {
                        IconButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) selectedIds = emptySet()
                                else if (!fm.navigateUpDirectory(directories)) fm.openHome()
                            },
                            modifier = Modifier.size(Dimens.Touch).testTag("fm_embedded_up_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Up Folder", tint = VColor.TextPrimary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = if (isHomeMode) 8.dp else 2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHomeMode) "Encrypted directories & archives" else currentDir?.fullPath ?: "${visibleItems.size} file(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    topActionsBlock()
                }
            }
        }
        ActiveTransferBanner(
            state = activeTransfer,
            archiveProgress = archiveProgress,
            onCancel = { fm.cancelActiveTransfer() }
        )
            ExternalSourcePermissionBanner(
                lostSources = lostSources,
                onReauthorize = { reauthTreePicker.launch(null) }
            )
            if (activeCategory == FileManagerCategory.FAR_GALLERY ||
                currentDir?.fullPath.equals("/Far Gallery", ignoreCase = true)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.Surface1,
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Far Gallery Sync", fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            Text("Manage SAF folder sync, rules, & share fallback", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(Screen.FarGallery) },
                            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("fm_open_far_gallery_settings")
                        ) {
                            Text("Sync Settings")
                        }
                    }
                }
            }

            if (showSearchField && !isHomeMode) {
                OutlinedTextField(
                    value = dirSearchQuery,
                    onValueChange = fm::setDirectorySearchQuery,
                    placeholder = { Text("Filter current directory...") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { fm.setDirectorySearchQuery(""); showSearchField = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Search")
                        }
                    },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp).testTag("fm_inline_search")
                )
            }

            if (isHomeMode) {
                FileManagerHomePane(
                    allMedia = allMedia,
                    trashMedia = trashMedia,
                    directories = directories,
                    directoryStats = dirStats,
                    pinnedDirectoryIds = pinnedDirIds,
                    favoriteDirectoryIds = favDirIds,
                    sources = allSources,
                    storageBreakdown = storageBreakdown,
                    transferHistory = transferHistory,
                    onOpenDirectory = { fm.openDirectory(it); selectedIds = emptySet() },
                    onOpenCategory = { fm.openCategory(it); selectedIds = emptySet() },
                    onOpenStorageAnalyzer = { viewModel.navigateTo(Screen.StorageAnalyzer) },
                    onOpenTransferHistory = { showTransferHistory = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                if (breadcrumbTrail.isNotEmpty()) {
                    FileManagerBreadcrumbBar(
                        trail = breadcrumbTrail,
                        onSelectDirectory = { fm.openDirectory(it); selectedIds = emptySet() }
                    )
                }

                if (childDirs.isEmpty() && visibleItems.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(48.dp))
                            Text("This location is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                            Text("Create a folder, compose a text file, or import files into encrypted storage.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { textDialogMode = "NEW_FOLDER" }, modifier = Modifier.heightIn(min = Dimens.Touch)) { Text("New Folder") }
                                Button(onClick = { importPicker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White), modifier = Modifier.heightIn(min = Dimens.Touch)) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import")
                                }
                            }
                        }
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 6.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        items(childDirs, key = { "gdir_${it.id}" }, span = { GridItemSpan(2) }) { dir ->
                            FileManagerDirectoryRow(
                                directory = dir,
                                stats = dirStats[dir.id],
                                isPinned = dir.id in pinnedDirIds,
                                isFavorite = dir.id in favDirIds,
                                onOpen = { fm.openDirectory(dir.id); selectedIds = emptySet() },
                                onRename = { textDialogMode = "RENAME_DIR:${dir.id}" },
                                onMove = { pickerMode = "MOVE_DIR:${dir.id}" },
                                onCopy = { pickerMode = "COPY_DIR:${dir.id}" },
                                onTogglePin = { fm.togglePinDirectory(dir.id) },
                                onToggleFavorite = { fm.toggleFavoriteDirectory(dir.id) },
                                onToggleHidden = { fm.setDirectoryHidden(dir.id, !dir.isHidden) },
                                onProperties = { propsDir = dir },
                                onDelete = { fm.deleteDirectory(dir.id) }
                            )
                        }
                        items(visibleItems, key = { "gfile_${it.id}" }) { item ->
                            FileManagerMediaRow(
                                item = item,
                                isSelected = item.id in selectedIds,
                                isSelectionMode = selectedIds.isNotEmpty(),
                                onClick = { openFileItem(item) },
                                onLongClick = { selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id },
                                onProperties = { propsItem = item }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 6.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        items(childDirs, key = { "dir_${it.id}" }) { dir ->
                            FileManagerDirectoryRow(
                                directory = dir,
                                stats = dirStats[dir.id],
                                isPinned = dir.id in pinnedDirIds,
                                isFavorite = dir.id in favDirIds,
                                onOpen = { fm.openDirectory(dir.id); selectedIds = emptySet() },
                                onRename = { textDialogMode = "RENAME_DIR:${dir.id}" },
                                onMove = { pickerMode = "MOVE_DIR:${dir.id}" },
                                onCopy = { pickerMode = "COPY_DIR:${dir.id}" },
                                onTogglePin = { fm.togglePinDirectory(dir.id) },
                                onToggleFavorite = { fm.toggleFavoriteDirectory(dir.id) },
                                onToggleHidden = { fm.setDirectoryHidden(dir.id, !dir.isHidden) },
                                onProperties = { propsDir = dir },
                                onDelete = { fm.deleteDirectory(dir.id) }
                            )
                        }
                        items(visibleItems, key = { "file_${it.id}" }) { item ->
                            FileManagerMediaRow(
                                item = item,
                                isSelected = item.id in selectedIds,
                                isSelectionMode = selectedIds.isNotEmpty(),
                                onClick = { openFileItem(item) },
                                onLongClick = { selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id },
                                onProperties = { propsItem = item }
                            )
                        }
                    }
                }
            }
            if (embeddedInTab && selectedIds.isNotEmpty()) {
                selectionBarBlock()
            }
        }

    if (embeddedInTab) {
        Column(modifier = modifier.fillMaxSize().testTag("file_manager_embedded_root")) {
            bodyBlock()
        }
    } else {
        VaultScreenScaffold(
            title = titleText,
            subtitle = if (isHomeMode) "Encrypted vault storage & tools" else currentDir?.fullPath ?: "${visibleItems.size} file(s)",
            onBack = {
                when {
                    selectedIds.isNotEmpty() -> selectedIds = emptySet()
                    !isHomeMode -> if (!fm.navigateUpDirectory(directories)) fm.openHome()
                    else -> onBack()
                }
            },
            errorBanner = errorBanner,
            onRetryError = viewModel::retryLastError,
            onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
            onDismissError = viewModel::dismissError,
            topActions = { topActionsBlock() },
            bottomBar = { selectionBarBlock() }
        ) {
            Column(modifier = modifier.fillMaxSize()) {
                bodyBlock()
            }
        }
    }

    // Properties Sheet
    propsItem?.let { item ->
        val dirPath = directories.firstOrNull { it.id == item.directoryId }?.fullPath ?: "/${item.folderName}"
        val albums = mediaAlbumRefs.filter { it.mediaId == item.id }.map { it.albumFolderName } + item.folderName
        FilePropertiesSheet(
            item = item,
            directoryPath = dirPath,
            linkedAlbums = albums,
            onComputeSha256 = fm::computeSha256,
            onInspectApk = fm::inspectApk,
            onInspectPdf = fm::inspectPdf,
            onCopyText = viewModel::copySensitive,
            onOpenWithExternal = { target ->
                scope.launch {
                    val intent = fm.buildOpenWithIntent(target)
                    if (intent != null) {
                        runCatching { context.startActivity(intent) }
                            .onFailure { viewModel.messenger.show("No compatible app found on device") }
                    } else {
                        viewModel.messenger.show("Could not prepare file for external opening")
                    }
                }
            },
            onExportCopy = { target ->
                propsItem = target
                exportTreePicker.launch(null)
            },
            onRename = { target -> textDialogMode = "RENAME_FILE:${target.id}" },
            onDismiss = { propsItem = null }
        )
    }

    propsDir?.let { dir ->
        DirectoryPropertiesDialog(
            directory = dir,
            stats = dirStats[dir.id],
            isPinned = dir.id in pinnedDirIds,
            isFavorite = dir.id in favDirIds,
            onDismiss = { propsDir = null }
        )
    }

    pendingConflict?.let { conflict ->
        TransferConflictDialog(
            conflictState = conflict,
            onResolve = { policy -> fm.resolvePendingConflict(policy); selectedIds = emptySet() },
            onDismiss = fm::dismissPendingConflict
        )
    }

    pickerMode?.let { mode ->
        val excluded = when {
            mode.startsWith("MOVE_DIR:") -> setOfNotNull(mode.substringAfter(':').toLongOrNull())
            mode.startsWith("COPY_DIR:") -> setOfNotNull(mode.substringAfter(':').toLongOrNull())
            else -> emptySet()
        }
        DirectoryPickerDialog(
            title = when {
                mode == "COPY" -> "Copy ${selectedItems.size} item(s) to"
                mode == "MOVE" -> "Move ${selectedItems.size} item(s) to"
                mode == "ZIP" -> "Save ZIP Archive in"
                mode.startsWith("MOVE_DIR:") -> "Move Folder Into"
                else -> "Copy Folder Into"
            },
            directories = directories,
            statsMap = dirStats,
            excludedDirectoryIds = excluded,
            onCreateDirectory = fm::createDirectory,
            onSelectDirectory = { dest ->
                when {
                    mode == "COPY" -> { fm.copyOrMoveItems(selectedItems, dest, isMove = false); selectedIds = emptySet() }
                    mode == "MOVE" -> { fm.copyOrMoveItems(selectedItems, dest, isMove = true); selectedIds = emptySet() }
                    mode == "ZIP" -> textDialogMode = "ZIP_NAME:${dest.id}"
                    mode.startsWith("MOVE_DIR:") -> mode.substringAfter(':').toLongOrNull()?.let { fm.moveDirectory(it, dest.id) }
                    mode.startsWith("COPY_DIR:") -> mode.substringAfter(':').toLongOrNull()?.let { fm.copyDirectory(it, dest.id) }
                }
                pickerMode = null
            },
            onDismiss = { pickerMode = null }
        )
    }

    textDialogMode?.let { mode ->
        val existingFile = mode.takeIf { it.startsWith("RENAME_FILE:") }?.substringAfter(':')?.toLongOrNull()
            ?.let { id -> allMedia.firstOrNull { it.id == id } }
        val existingDir = mode.takeIf { it.startsWith("RENAME_DIR:") }?.substringAfter(':')?.toLongOrNull()
            ?.let { id -> directories.firstOrNull { it.id == id } }
        val title = when {
            mode == "NEW_FOLDER" -> "Create Folder"
            mode == "NEW_TEXT" -> "New Encrypted Text / JSON / CSV"
            mode.startsWith("RENAME_FILE:") -> "Rename File"
            mode.startsWith("RENAME_DIR:") -> "Rename Folder"
            else -> "Archive Name (.zip)"
        }
        val initial = when {
            existingFile != null -> existingFile.fileName
            existingDir != null -> existingDir.name
            mode == "NEW_TEXT" -> "untitled.txt"
            mode.startsWith("ZIP_NAME:") -> "VaultArchive"
            else -> ""
        }
        FileTextInputDialog(
            title = title,
            label = "Name",
            initialValue = initial,
            confirmLabel = "Confirm",
            onConfirm = { input ->
                when {
                    mode == "NEW_FOLDER" -> fm.createDirectory(currentDir?.id ?: VaultDirectoryEntity.ROOT_ID, input)
                    mode == "NEW_TEXT" -> {
                        val targetDir = currentDir ?: directories.firstOrNull { it.id == VaultDirectoryEntity.ROOT_ID }
                        if (targetDir != null) {
                            fm.createTextFile(input, "", targetDir) { newId ->
                                if (newId != null) viewModel.navigateTo(Screen.TextFileEditor(newId))
                            }
                        }
                    }
                    existingFile != null -> fm.renameFile(existingFile, input)
                    existingDir != null -> fm.renameDirectory(existingDir.id, input)
                    mode.startsWith("ZIP_NAME:") -> {
                        val dirId = mode.substringAfter(':').toLongOrNull()
                        val targetDir = directories.firstOrNull { it.id == dirId }
                            ?: directories.firstOrNull { it.id == VaultDirectoryEntity.ROOT_ID }
                        if (targetDir != null) {
                            fm.createZipArchive(selectedItems, input, targetDir) { selectedIds = emptySet() }
                        }
                    }
                }
                textDialogMode = null
            },
            onDismiss = { textDialogMode = null }
        )
    }

    showComparePair?.let { (a, b) ->
        FileCompareDialog(first = a, second = b, onComputeSha256 = fm::computeSha256, onDismiss = { showComparePair = null })
    }

    if (showEmptyFolders) {
        val empties = remember(directories, allMedia) { FileFormatHelper.computeEmptyDirectories(directories, allMedia) }
        EmptyFoldersDialog(emptyDirs = empties, onDeleteDir = fm::deleteDirectory, onDismiss = { showEmptyFolders = false })
    }

    if (showTransferHistory) {
        TransferHistorySheet(history = transferHistory, onClearFinished = fm::clearFinishedTransfers, onDismiss = { showTransferHistory = false })
    }
}
