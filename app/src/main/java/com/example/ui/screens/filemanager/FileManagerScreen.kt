package com.example.ui.screens.filemanager

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize
import com.example.viewmodel.FileManagerCategory
import com.example.viewmodel.Screen
import com.example.viewmodel.SortOption
import com.example.viewmodel.VaultViewModel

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
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var textDialogMode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(allSources) { fm.refreshExternalSourcePermissions(allSources) }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importMedia(uris, isMove = false)
    }
    val exportTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val target = propsItem
        if (tree != null && target != null) viewModel.restoreMedia(target, tree, deleteFromVault = false)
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
        buildFileManagerBreadcrumbs(directories, currentDir)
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
        computeFileManagerRawItems(allMedia, trashMedia, directories, currentDir, activeCategory)
    }
    val visibleItems = remember(rawItems, dirSearchQuery, sortOption) {
        computeVisibleFileManagerItems(rawItems, dirSearchQuery, sortOption)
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

    val cat = activeCategory
    val titleText = when {
        selectedIds.isNotEmpty() -> "${androidx.compose.ui.res.stringResource(com.example.R.string.fm_items_selected_fmt, selectedIds.size)} • ${formatFileSize(selectedItems.sumOf { it.fileSizeBytes })}"
        cat != null -> cat.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        currentDir != null -> currentDir.name
        else -> androidx.compose.ui.res.stringResource(com.example.R.string.file_manager_title)
    }

    val topActionsBlock: @Composable () -> Unit = {
        if (!isHomeMode) {
            IconButton(onClick = { showSearchField = !showSearchField }, modifier = Modifier.size(Dimens.Touch).testTag("fm_search_button")) {
                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.fm_search_dir_cd), tint = VColor.TextPrimary)
            }
            IconButton(onClick = { fm.toggleGridView() }, modifier = Modifier.size(Dimens.Touch).testTag("fm_layout_toggle")) {
                Icon(if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView, contentDescription = stringResource(R.string.fm_toggle_layout_cd), tint = VColor.TextPrimary)
            }
        } else if (!embeddedInTab) {
            IconButton(onClick = { viewModel.setShowGlobalSearch(true) }, modifier = Modifier.size(Dimens.Touch).testTag("fm_global_search_btn")) {
                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_global_search), tint = VColor.TextPrimary)
            }
        }
        Box {
            IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(Dimens.Touch).testTag("fm_more_menu")) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.fm_tools_cd), tint = VColor.TextPrimary)
            }
            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }, modifier = Modifier.background(VColor.Surface2)) {
                if (!isHomeMode) {
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_prev_folder)) },
                        enabled = canGoBackDir,
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                        onClick = { showMoreMenu = false; fm.navigateBackDirectory(); selectedIds = emptySet() }
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_next_folder)) },
                        enabled = canGoForwardDir,
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                        onClick = { showMoreMenu = false; fm.navigateForwardDirectory(); selectedIds = emptySet() }
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_sort_label)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null) },
                        onClick = { showMoreMenu = false; showSortMenu = true }
                    )
                }
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_new_folder)) }, onClick = { showMoreMenu = false; textDialogMode = "NEW_FOLDER" })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_new_text)) }, onClick = { showMoreMenu = false; textDialogMode = "NEW_TEXT" })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_import_files)) }, onClick = { showMoreMenu = false; importPicker.launch(arrayOf("*/*")) })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_pdf_studio)) }, onClick = { showMoreMenu = false; viewModel.navigateTo(Screen.PdfStudio()) })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_storage_analyzer)) }, onClick = { showMoreMenu = false; viewModel.navigateTo(Screen.StorageAnalyzer) })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_empty_folders)) }, onClick = { showMoreMenu = false; showEmptyFolders = true })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_duplicate_finder)) }, onClick = { showMoreMenu = false; viewModel.navigateTo(Screen.Duplicates) })
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.fm_menu_transfer_history)) }, onClick = { showMoreMenu = false; showTransferHistory = true })
                DropdownMenuItem(text = { Text(stringResource(if (showHiddenDirs) R.string.fm_hide_hidden_folders else R.string.fm_show_hidden_folders)) }, onClick = { showMoreMenu = false; fm.toggleShowHiddenDirectories() })
                DropdownMenuItem(text = { Text(stringResource(R.string.fm_menu_refresh)) }, leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) }, onClick = { showMoreMenu = false; viewModel.syncFolder(); fm.refreshExternalSourcePermissions(allSources) })
            }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, modifier = Modifier.background(VColor.Surface2)) {
                listOf(
                    SortOption.DATE_DESC to stringResource(R.string.sort_newest),
                    SortOption.DATE_ASC to stringResource(R.string.sort_oldest),
                    SortOption.NAME_ASC to stringResource(R.string.sort_name_az),
                    SortOption.SIZE_DESC to stringResource(R.string.sort_largest)
                ).forEach { (opt, label) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { fm.setSortOption(opt); showSortMenu = false })
                }
            }
        }
    }

    val selectionBarBlock: @Composable () -> Unit = {
        FileManagerSelectionBar(
            selectedIds = selectedIds,
            selectedItems = selectedItems,
            activeCategory = activeCategory,
            visibleItems = visibleItems,
            onRestoreItem = viewModel::restoreItemFromTrash,
            onDeleteItem = viewModel::deleteItem,
            onCopy = { pickerMode = "COPY" },
            onMove = { pickerMode = "MOVE" },
            onZip = { pickerMode = "ZIP" },
            onCompare = { a, b -> showComparePair = a to b },
            onOpenPdfStudio = { mode, ids ->
                viewModel.navigateTo(Screen.PdfStudio(initialMode = mode, preselectedIds = ids))
            },
            onSelectAll = { selectedIds = visibleItems.map { it.id }.toSet() },
            onClearSelection = { selectedIds = emptySet() }
        )
    }

    val bodyBlock: @Composable (androidx.compose.foundation.layout.ColumnScope.() -> Unit) = {
        if (embeddedInTab) {
            GlassPanel(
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
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.fm_up_folder_cd), tint = VColor.TextPrimary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = if (isHomeMode) 8.dp else 2.dp)) {
                        Text(titleText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (isHomeMode) stringResource(R.string.fm_subtitle_embedded) else currentDir?.fullPath ?: stringResource(R.string.fm_files_count_fmt, visibleItems.size),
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
        ActiveTransferBanner(state = activeTransfer, archiveProgress = archiveProgress, onCancel = { fm.cancelActiveTransfer() })
        ExternalSourcePermissionBanner(lostSources = lostSources, onReauthorize = { reauthTreePicker.launch(null) })

        if (activeCategory == FileManagerCategory.FAR_GALLERY ||
            currentDir?.fullPath.equals("/Far-Gallery", ignoreCase = true) ||
            currentDir?.fullPath.equals("/Far Gallery", ignoreCase = true)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VColor.Surface1,
                border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.fm_far_gallery_sync_title), fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                        Text(stringResource(R.string.fm_far_gallery_sync_desc), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    }
                    OutlinedButton(onClick = { viewModel.navigateTo(Screen.FarGallery) }, modifier = Modifier.heightIn(min = Dimens.Touch).testTag("fm_open_far_gallery_settings")) {
                        Text(stringResource(R.string.fm_sync_settings_btn))
                    }
                }
            }
        }

        if (showSearchField && !isHomeMode) {
            OutlinedTextField(
                value = dirSearchQuery,
                onValueChange = fm::setDirectorySearchQuery,
                placeholder = { Text(stringResource(R.string.fm_search_placeholder)) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { fm.setDirectorySearchQuery(""); showSearchField = false }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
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
                FileManagerBreadcrumbBar(trail = breadcrumbTrail, onSelectDirectory = { fm.openDirectory(it); selectedIds = emptySet() })
            }
            FileManagerDirectoryContents(
                childDirs = childDirs,
                visibleItems = visibleItems,
                isGridView = isGridView,
                dirStats = dirStats,
                pinnedDirIds = pinnedDirIds,
                favDirIds = favDirIds,
                selectedIds = selectedIds,
                onNewFolder = { textDialogMode = "NEW_FOLDER" },
                onImportFiles = { importPicker.launch(arrayOf("*/*")) },
                onOpenDirectory = { fm.openDirectory(it); selectedIds = emptySet() },
                onRenameDir = { textDialogMode = "RENAME_DIR:$it" },
                onMoveDir = { pickerMode = "MOVE_DIR:$it" },
                onCopyDir = { pickerMode = "COPY_DIR:$it" },
                onTogglePinDir = fm::togglePinDirectory,
                onToggleFavDir = fm::toggleFavoriteDirectory,
                onToggleHiddenDir = { fm.setDirectoryHidden(it.id, !it.isHidden) },
                onDirProperties = { propsDir = it },
                onDeleteDir = fm::deleteDirectory,
                onOpenItem = ::openFileItem,
                onToggleItemSelected = { id -> selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id },
                onItemProperties = { propsItem = it },
                modifier = Modifier.weight(1f)
            )
        }
        if (embeddedInTab && selectedIds.isNotEmpty()) {
            selectionBarBlock()
        }
    }

    if (embeddedInTab) {
        Column(modifier = modifier.fillMaxSize().testTag("file_manager_embedded_root")) { bodyBlock() }
    } else {
        VaultScreenScaffold(
            title = titleText,
            subtitle = if (isHomeMode) stringResource(R.string.fm_subtitle_standalone) else currentDir?.fullPath ?: stringResource(R.string.fm_files_count_fmt, visibleItems.size),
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
            Column(modifier = modifier.fillMaxSize()) { bodyBlock() }
        }
    }

    FileManagerModalHost(
        context = context,
        scope = scope,
        viewModel = viewModel,
        fm = fm,
        allMedia = allMedia,
        directories = directories,
        dirStats = dirStats,
        mediaAlbumRefs = mediaAlbumRefs,
        transferHistory = transferHistory,
        pinnedDirIds = pinnedDirIds,
        favDirIds = favDirIds,
        currentDir = currentDir,
        selectedItems = selectedItems,
        propsItem = propsItem,
        onSetPropsItem = { propsItem = it },
        propsDir = propsDir,
        onSetPropsDir = { propsDir = it },
        pendingConflict = pendingConflict,
        pickerMode = pickerMode,
        onSetPickerMode = { pickerMode = it },
        textDialogMode = textDialogMode,
        onSetTextDialogMode = { textDialogMode = it },
        showComparePair = showComparePair,
        onSetComparePair = { showComparePair = it },
        showEmptyFolders = showEmptyFolders,
        onDismissEmptyFolders = { showEmptyFolders = false },
        showTransferHistory = showTransferHistory,
        onDismissTransferHistory = { showTransferHistory = false },
        onClearSelection = { selectedIds = emptySet() },
        onLaunchExportTreePicker = { exportTreePicker.launch(null) }
    )
}
