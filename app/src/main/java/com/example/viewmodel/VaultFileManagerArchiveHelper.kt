package com.example.viewmodel

import android.app.Application
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.files.VaultArchiveEngine
import com.example.data.files.VaultTextFileOps
import com.example.data.files.ZipCreationResult
import com.example.data.files.ZipExtractionResult
import com.example.data.files.ZipInspectResult
import com.example.data.health.ErrorCategory
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileConflictPolicy
import com.example.data.repository.VaultRepository
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class VaultFileManagerArchiveHelper(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val archiveProgress: MutableStateFlow<Triple<Int, Int, String>?>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    fun createZipArchive(
        items: List<VaultMediaItem>,
        archiveName: String,
        targetDirectory: VaultDirectoryEntity,
        onCreated: (ZipCreationResult) -> Unit = {}
    ) {
        if (isDecoyActive.value || items.isEmpty()) return
        scope.launch {
            val fileOps = repository.fileOperations ?: return@launch
            val dirRepo = repository.directoryRepository ?: return@launch
            archiveProgress.value = Triple(0, items.size, archiveName)
            val result = VaultArchiveEngine.createZipArchive(
                context = application,
                items = items,
                archiveBaseName = archiveName,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                openStream = fileOps::openDecryptedStream,
                onProgress = { idx, total, name ->
                    archiveProgress.value = Triple(idx, total, name)
                }
            )
            archiveProgress.value = null
            if (result.archiveMediaId != null) {
                messenger.show("Created encrypted archive with ${result.archivedCount} item(s)")
            } else {
                reportError("Archive creation failed", result.errorMessage ?: "Could not create ZIP.", ErrorCategory.STORAGE, false, null)
            }
            onCreated(result)
        }
    }

    suspend fun listZipEntries(item: VaultMediaItem): ZipInspectResult {
        val fileOps = repository.fileOperations
            ?: return ZipInspectResult.Error("File operations unavailable")
        return VaultArchiveEngine.listZipEntries(item, fileOps::openDecryptedStream)
    }

    fun extractZipArchive(
        zipItem: VaultMediaItem,
        selectedEntryNames: Set<String>?,
        targetDirectory: VaultDirectoryEntity,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        onDone: (ZipExtractionResult) -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        scope.launch {
            val fileOps = repository.fileOperations ?: return@launch
            val dirRepo = repository.directoryRepository ?: return@launch
            archiveProgress.value = Triple(0, selectedEntryNames?.size ?: 1, zipItem.fileName)
            val result = VaultArchiveEngine.extractZipEntries(
                context = application,
                zipItem = zipItem,
                selectedEntryNames = selectedEntryNames,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                openStream = fileOps::openDecryptedStream,
                conflictPolicy = conflictPolicy,
                onProgress = { p, total, name ->
                    archiveProgress.value = Triple(p, total, name)
                }
            )
            archiveProgress.value = null
            if (result.errorMessage != null) {
                reportError("ZIP extraction notice", result.errorMessage, ErrorCategory.STORAGE, false, null)
            } else {
                val unsafeSuffix = if (result.skippedUnsafe > 0) " (${result.skippedUnsafe} unsafe paths blocked)" else ""
                messenger.show("Extracted ${result.extractedCount} file(s) to ${targetDirectory.name}$unsafeSuffix")
            }
            onDone(result)
        }
    }

    suspend fun readTextContent(item: VaultMediaItem): Result<String> {
        val fileOps = repository.fileOperations
            ?: return Result.failure(IllegalStateException("File operations unavailable"))
        return VaultTextFileOps.readTextContent(item, fileOps)
    }

    suspend fun saveEditedTextFile(item: VaultMediaItem, newText: String): Result<VaultMediaItem> {
        val res = VaultTextFileOps.saveEditedTextFile(application, item, newText, database.mediaDao())
        if (res.isSuccess) {
            messenger.show("Saved encrypted '${item.fileName}'")
        } else {
            DiagLog.e("file_editor", "Save text failed", res.exceptionOrNull())
        }
        return res
    }

    fun createTextFile(
        fileName: String,
        content: String,
        targetDirectory: VaultDirectoryEntity,
        onCreated: (Long?) -> Unit = {}
    ) {
        if (isDecoyActive.value) return
        scope.launch {
            val dirRepo = repository.directoryRepository ?: return@launch
            val res = VaultTextFileOps.createEncryptedTextFile(
                context = application,
                requestedName = fileName,
                content = content,
                targetDirectory = targetDirectory,
                mediaDao = database.mediaDao(),
                mediaAlbumRefDao = database.mediaAlbumRefDao(),
                directoryRepository = dirRepo
            )
            res.onSuccess { created ->
                messenger.show("Created '${created.fileName}'")
                onCreated(created.id)
            }.onFailure { err ->
                reportError("Create text file failed", err.message ?: "Could not save file.", ErrorCategory.STORAGE, false, null)
                onCreated(null)
            }
        }
    }
}
