package com.example.ui.screens.filemanager

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.data.files.FileFormatHelper
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.DirectoryStats
import com.example.viewmodel.PendingTransferConflict
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultFileManagerDelegate
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun FileManagerModalHost(
    context: Context,
    scope: CoroutineScope,
    viewModel: VaultViewModel,
    fm: VaultFileManagerDelegate,
    allMedia: List<VaultMediaItem>,
    directories: List<VaultDirectoryEntity>,
    dirStats: Map<Long, DirectoryStats>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef>,
    transferHistory: List<TransferHistoryEntity>,
    pinnedDirIds: Set<Long>,
    favDirIds: Set<Long>,
    currentDir: VaultDirectoryEntity?,
    selectedItems: List<VaultMediaItem>,
    propsItem: VaultMediaItem?,
    onSetPropsItem: (VaultMediaItem?) -> Unit,
    propsDir: VaultDirectoryEntity?,
    onSetPropsDir: (VaultDirectoryEntity?) -> Unit,
    pendingConflict: PendingTransferConflict?,
    pickerMode: String?,
    onSetPickerMode: (String?) -> Unit,
    textDialogMode: String?,
    onSetTextDialogMode: (String?) -> Unit,
    showComparePair: Pair<VaultMediaItem, VaultMediaItem>?,
    onSetComparePair: (Pair<VaultMediaItem, VaultMediaItem>?) -> Unit,
    showEmptyFolders: Boolean,
    onDismissEmptyFolders: () -> Unit,
    showTransferHistory: Boolean,
    onDismissTransferHistory: () -> Unit,
    onClearSelection: () -> Unit,
    onLaunchExportTreePicker: () -> Unit
) {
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
                onSetPropsItem(target)
                onLaunchExportTreePicker()
            },
            onRename = { target -> onSetTextDialogMode("RENAME_FILE:${target.id}") },
            onDismiss = { onSetPropsItem(null) }
        )
    }

    propsDir?.let { dir ->
        DirectoryPropertiesDialog(
            directory = dir,
            stats = dirStats[dir.id],
            isPinned = dir.id in pinnedDirIds,
            isFavorite = dir.id in favDirIds,
            onDismiss = { onSetPropsDir(null) }
        )
    }

    pendingConflict?.let { conflict ->
        TransferConflictDialog(
            conflictState = conflict,
            onResolve = { policy -> fm.resolvePendingConflict(policy); onClearSelection() },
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
                    mode == "COPY" -> { fm.copyOrMoveItems(selectedItems, dest, isMove = false); onClearSelection() }
                    mode == "MOVE" -> { fm.copyOrMoveItems(selectedItems, dest, isMove = true); onClearSelection() }
                    mode == "ZIP" -> onSetTextDialogMode("ZIP_NAME:${dest.id}")
                    mode.startsWith("MOVE_DIR:") -> mode.substringAfter(':').toLongOrNull()?.let { fm.moveDirectory(it, dest.id) }
                    mode.startsWith("COPY_DIR:") -> mode.substringAfter(':').toLongOrNull()?.let { fm.copyDirectory(it, dest.id) }
                }
                onSetPickerMode(null)
            },
            onDismiss = { onSetPickerMode(null) }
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
                            fm.createZipArchive(selectedItems, input, targetDir) { onClearSelection() }
                        }
                    }
                }
                onSetTextDialogMode(null)
            },
            onDismiss = { onSetTextDialogMode(null) }
        )
    }

    showComparePair?.let { (a, b) ->
        FileCompareDialog(first = a, second = b, onComputeSha256 = fm::computeSha256, onDismiss = { onSetComparePair(null) })
    }

    if (showEmptyFolders) {
        val empties = remember(directories, allMedia) { FileFormatHelper.computeEmptyDirectories(directories, allMedia) }
        EmptyFoldersDialog(emptyDirs = empties, onDeleteDir = fm::deleteDirectory, onDismiss = onDismissEmptyFolders)
    }

    if (showTransferHistory) {
        TransferHistorySheet(history = transferHistory, onClearFinished = fm::clearFinishedTransfers, onDismiss = onDismissTransferHistory)
    }
}
