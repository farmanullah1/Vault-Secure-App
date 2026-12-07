package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.health.ErrorCategory
import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.ImportProgress
import com.example.data.repository.VaultRepository
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.PinSecurityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Modular ViewModel delegate managing Vault Media operations:
 * - Windowed Room pagination (`mediaPageLimit`, `hasMoreMedia`, `loadNextMediaPage`)
 * - Lock-gated external Share-Into-Vault (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
 * - Far-Gallery protocol transfer orchestration
 * - Duplicate finder scan and safe cleanup
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class VaultMediaLibraryDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val securityManager: PinSecurityManager,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    companion object {
        const val INITIAL_PAGE_LIMIT = 180
        const val PAGE_STEP = 180
    }

    private val transferExecutor = FarGalleryTransferExecutor(context, database, repository)

    private val _mediaPageLimit = MutableStateFlow(INITIAL_PAGE_LIMIT)
    val mediaPageLimit: StateFlow<Int> = _mediaPageLimit.asStateFlow()

    val totalActiveMediaCount: StateFlow<Int> = combine(repository.totalActiveCount, isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val pagedMediaWindow: StateFlow<List<VaultMediaItem>> = combine(_mediaPageLimit, isDecoyActive) { limit, isDecoy ->
        if (isDecoy) 0 else limit
    }.flatMapLatest { limit ->
        if (limit <= 0) kotlinx.coroutines.flow.flowOf(emptyList())
        else repository.getMediaWindowed(limit)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasMoreMedia: StateFlow<Boolean> = combine(totalActiveMediaCount, _mediaPageLimit, isDecoyActive) { total, limit, isDecoy ->
        !isDecoy && total > limit
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), false)

    fun loadNextMediaPage() {
        _mediaPageLimit.value = (_mediaPageLimit.value + PAGE_STEP).coerceAtMost(50_000)
    }

    fun resetMediaPageWindow() {
        _mediaPageLimit.value = INITIAL_PAGE_LIMIT
    }

    private val _pendingShareImport = MutableStateFlow<PendingShareImport?>(null)
    val pendingShareImport: StateFlow<PendingShareImport?> = _pendingShareImport.asStateFlow()

    private val _farGalleryTransferUiState = MutableStateFlow<FarGalleryTransferUiState?>(null)
    val farGalleryTransferUiState: StateFlow<FarGalleryTransferUiState?> = _farGalleryTransferUiState.asStateFlow()

    /** Durable protocol transfer envelope observed by MainActivity for setResult(). */
    private val _farGalleryTransferOutcome = MutableStateFlow<FarGalleryTransferOutcome?>(null)
    val farGalleryTransferOutcome: StateFlow<FarGalleryTransferOutcome?> = _farGalleryTransferOutcome.asStateFlow()

    /** Results of the last Far-Gallery protocol transfer. */
    private val _farGalleryTransferResults = MutableStateFlow<List<FarGalleryTransferResult>?>(null)
    val farGalleryTransferResults: StateFlow<List<FarGalleryTransferResult>?> = _farGalleryTransferResults.asStateFlow()

    fun consumeFarGalleryTransferOutcome() {
        _farGalleryTransferOutcome.value = null
    }

    fun queueIncomingShare(
        uris: List<Uri>,
        sharedText: String?,
        sharedSubject: String?,
        mimeType: String,
        isFarGalleryTransfer: Boolean = false,
        transferId: String = "",
        itemIds: List<String> = emptyList(),
        protocolVersion: Int = 0
    ) {
        val cleanText = sharedText?.trim()?.takeIf { it.isNotBlank() }
        if (uris.isEmpty() && cleanText == null) return
        val distinctUris = uris.distinct()
        val resolvedIds = distinctUris.indices.map { idx ->
            itemIds.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "item_$idx"
        }
        _pendingShareImport.value = PendingShareImport(
            uris = distinctUris,
            sharedText = cleanText,
            sharedSubject = sharedSubject?.trim()?.takeIf { it.isNotBlank() },
            mimeType = mimeType,
            isFarGalleryTransfer = isFarGalleryTransfer,
            transferId = transferId,
            itemIds = resolvedIds,
            protocolVersion = protocolVersion
        )
        if (isFarGalleryTransfer) {
            _farGalleryTransferUiState.value = FarGalleryTransferUiState(
                transferId = transferId,
                protocolVersion = protocolVersion.takeIf { it > 0 } ?: FarGalleryIntegrationContract.PROTOCOL_VERSION,
                totalCount = distinctUris.size,
                itemIds = resolvedIds,
                isTransferring = false
            )
        }
    }

    fun queueFarGalleryProtocolTransfer(parsed: FarGalleryIntegrationContract.ParsedProtocolIntent) {
        if (!parsed.isProtocolIntent) return
        if (!parsed.isValid) {
            val failStatus = parsed.errorStatus ?: FarGalleryIntegrationContract.STATUS_UNSUPPORTED
            val failCode = parsed.errorCode ?: FarGalleryIntegrationContract.ERROR_UNSUPPORTED_PROTOCOL_VERSION
            val ids = parsed.itemIds.ifEmpty { listOf("item_0") }
            val failResults = ids.map { id ->
                FarGalleryTransferResult(itemId = id, status = failStatus, errorCode = failCode)
            }
            _pendingShareImport.value = null
            _farGalleryTransferUiState.value = null
            _farGalleryTransferResults.value = failResults
            _farGalleryTransferOutcome.value = FarGalleryTransferOutcome(
                transferId = parsed.transferId,
                protocolVersion = parsed.protocolVersion,
                resultCode = Activity.RESULT_OK,
                results = failResults
            )
            return
        }

        _pendingShareImport.value = PendingShareImport(
            uris = parsed.uris,
            mimeType = parsed.mimeType,
            isFarGalleryTransfer = true,
            transferId = parsed.transferId,
            itemIds = parsed.itemIds,
            protocolVersion = parsed.protocolVersion,
            destinationFolder = parsed.destinationFolder
        )
        _farGalleryTransferUiState.value = FarGalleryTransferUiState(
            transferId = parsed.transferId,
            protocolVersion = parsed.protocolVersion,
            totalCount = parsed.uris.size,
            itemIds = parsed.itemIds,
            isTransferring = false
        )
    }

    fun dismissPendingShare() {
        _pendingShareImport.value = null
        _farGalleryTransferUiState.value = null
    }

    fun rejectFarGalleryTransfer(isDecoy: Boolean) {
        val pending = _pendingShareImport.value
        val uiState = _farGalleryTransferUiState.value
        _pendingShareImport.value = null
        _farGalleryTransferUiState.value = null

        val transferId = pending?.transferId ?: uiState?.transferId ?: ""
        val protocolVersion = (pending?.protocolVersion ?: uiState?.protocolVersion ?: 0)
            .takeIf { it > 0 } ?: FarGalleryIntegrationContract.PROTOCOL_VERSION
        val ids = (pending?.itemIds ?: uiState?.itemIds).orEmpty().ifEmpty { listOf("item_0") }
        val status = if (isDecoy) FarGalleryIntegrationContract.STATUS_DECOY_BLOCKED else FarGalleryIntegrationContract.STATUS_AUTH_REQUIRED
        val errorCode = if (isDecoy) FarGalleryIntegrationContract.ERROR_DECOY_SESSION else FarGalleryIntegrationContract.ERROR_USER_CANCELLED
        val resultCode = if (isDecoy) Activity.RESULT_OK else Activity.RESULT_CANCELED

        val results = ids.map { id ->
            FarGalleryTransferResult(itemId = id, status = status, errorCode = errorCode)
        }
        _farGalleryTransferResults.value = results
        _farGalleryTransferOutcome.value = FarGalleryTransferOutcome(
            transferId = transferId,
            protocolVersion = protocolVersion,
            resultCode = resultCode,
            results = results
        )
    }

    fun commitPendingShare(
        folderName: String,
        stripExifPhotos: Boolean,
        onImportProgress: (ImportProgress?) -> Unit,
        onNotesChanged: () -> Unit
    ) {
        val pending = _pendingShareImport.value ?: return
        if (isDecoyActive.value) {
            _pendingShareImport.value = null
            messenger.show("Nothing imported in this session")
            return
        }
        _pendingShareImport.value = null
        scope.launch {
            val targetFolder = folderName.ifBlank { "Shared" }
            val isFarGalleryTarget = targetFolder.equals(
                FarGallerySyncRepository.FAR_GALLERY_FOLDER,
                ignoreCase = true
            ) || targetFolder.equals("Far Gallery", ignoreCase = true)
            val normalizedFolder = if (isFarGalleryTarget) FarGallerySyncRepository.FAR_GALLERY_FOLDER else targetFolder
            val tagsCsv = if (isFarGalleryTarget) "shared,far_gallery" else "shared"
            val sourceIdTag = if (isFarGalleryTarget) FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID else "new"
            var importedCount = 0
            try {
                if (!pending.sharedText.isNullOrBlank()) {
                    val title = pending.sharedSubject ?: "Shared Note ${System.currentTimeMillis() % 10000}"
                    repository.saveNote(title, pending.sharedText, normalizedFolder)
                    importedCount++
                    onNotesChanged()
                }
                val total = pending.uris.size
                pending.uris.forEachIndexed { idx, uri ->
                    val nameAndMime = withContext(Dispatchers.IO) { transferExecutor.resolveSharedMeta(uri, pending.mimeType) }
                    onImportProgress(ImportProgress(idx + 1, total.coerceAtLeast(1), nameAndMime.first))
                    val importedId = withContext(Dispatchers.IO) {
                        VaultShareImportHelper.importSharedUri(
                            context = context,
                            database = database,
                            repository = repository,
                            securityManager = securityManager,
                            transferExecutor = transferExecutor,
                            uri = uri,
                            nameAndMime = nameAndMime,
                            stripExifPhotos = stripExifPhotos,
                            normalizedFolder = normalizedFolder,
                            isFarGalleryTarget = isFarGalleryTarget,
                            tagsCsv = tagsCsv,
                            sourceIdTag = sourceIdTag
                        )
                    }
                    if (importedId == null && !securityManager.preferEncryptedInternalVault) {
                        repository.importFiles(listOf(uri), isMove = false) {}
                        importedCount++
                    } else if (importedId != null) {
                        importedCount++
                    }
                }
                onImportProgress(null)
                messenger.show("Encrypted & saved $importedCount shared item(s) to '$normalizedFolder'")
            } catch (ce: CancellationException) {
                onImportProgress(null)
                throw ce
            } catch (e: Exception) {
                onImportProgress(null)
                reportError("Share import failed", e.message ?: "Could not import shared content.", ErrorCategory.STORAGE, false, null)
            }
        }
    }

    fun commitFarGalleryTransfer(
        stripExifPhotos: Boolean = true,
        onComplete: (results: List<FarGalleryTransferResult>) -> Unit = {}
    ) {
        val pending = _pendingShareImport.value ?: return
        if (!pending.isFarGalleryTransfer) {
            onComplete(emptyList())
            return
        }
        if (isDecoyActive.value) {
            rejectFarGalleryTransfer(isDecoy = true)
            onComplete(_farGalleryTransferResults.value.orEmpty())
            return
        }
        _pendingShareImport.value = null

        val total = pending.uris.size
        val protocolVersion = pending.protocolVersion.takeIf { it > 0 } ?: FarGalleryIntegrationContract.PROTOCOL_VERSION
        val startedAt = System.currentTimeMillis()

        scope.launch {
            val results = mutableListOf<FarGalleryTransferResult>()
            val targetFolder = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE
            val tagsCsv = "shared,far_gallery"
            val sourceIdTag = FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID

            val farDirId = transferExecutor.ensureFarGalleryDirectory()
            transferExecutor.ensureFarGalleryAlbum()

            var succeededCount = 0
            var failedCount = 0
            var processedBytes = 0L

            try {
                pending.uris.forEachIndexed { idx, uri ->
                    val resolvedId = pending.itemIds.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "item_$idx"
                    val displayName = withContext(Dispatchers.IO) { transferExecutor.resolveSharedMeta(uri, pending.mimeType).first }
                    _farGalleryTransferUiState.value = FarGalleryTransferUiState(
                        transferId = pending.transferId,
                        protocolVersion = protocolVersion,
                        totalCount = total,
                        itemIds = pending.itemIds,
                        isTransferring = true,
                        currentIndex = idx + 1,
                        currentFileName = displayName,
                        stageLabel = if (stripExifPhotos) "Stripping EXIF & encrypting..." else "Encrypting & verifying SHA-256..."
                    )

                    val result = withContext(Dispatchers.IO) {
                        transferExecutor.importSingleFarGalleryUri(
                            uri = uri,
                            transferId = pending.transferId,
                            itemId = resolvedId,
                            fallbackMime = pending.mimeType,
                            stripExifPhotos = stripExifPhotos,
                            targetFolder = targetFolder,
                            tagsCsv = tagsCsv,
                            sourceIdTag = sourceIdTag,
                            farDirId = farDirId
                        )
                    }
                    results += result
                    if (result.status == FarGalleryIntegrationContract.STATUS_VERIFIED ||
                        result.status == FarGalleryIntegrationContract.STATUS_DUPLICATE_REUSED
                    ) {
                        succeededCount++
                        processedBytes += result.sizeBytes
                    } else {
                        failedCount++
                    }
                }

                withContext(Dispatchers.IO) {
                    runCatching {
                        database.transferHistoryDao().upsert(
                            TransferHistoryEntity(
                                operationId = pending.transferId.ifBlank { "fg_${UUID.randomUUID()}" },
                                operationType = TransferHistoryEntity.TYPE_FAR_SYNC,
                                title = "Far-Gallery Transfer (${results.size} item(s))",
                                sourceSummary = "Far-Gallery Companion",
                                destinationSummary = "/Far-Gallery",
                                totalItems = total,
                                processedItems = succeededCount,
                                failedItems = failedCount,
                                totalBytes = processedBytes,
                                processedBytes = processedBytes,
                                status = if (failedCount > 0 && succeededCount == 0) {
                                    TransferHistoryEntity.STATUS_FAILED
                                } else {
                                    TransferHistoryEntity.STATUS_COMPLETED
                                },
                                errorMessage = if (failedCount > 0) "$failedCount item(s) could not be verified" else "",
                                startedAt = startedAt,
                                finishedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                _farGalleryTransferUiState.value = null
                _farGalleryTransferResults.value = results.toList()
                _farGalleryTransferOutcome.value = FarGalleryTransferOutcome(
                    transferId = pending.transferId,
                    protocolVersion = protocolVersion,
                    resultCode = Activity.RESULT_OK,
                    results = results.toList()
                )
                onComplete(results.toList())
            } catch (ce: CancellationException) {
                _farGalleryTransferUiState.value = null
                val cancelledResults = pending.itemIds.mapIndexed { idx, id ->
                    results.getOrNull(idx) ?: FarGalleryTransferResult(
                        itemId = id,
                        status = FarGalleryIntegrationContract.STATUS_AUTH_REQUIRED,
                        errorCode = FarGalleryIntegrationContract.ERROR_USER_CANCELLED
                    )
                }
                _farGalleryTransferResults.value = cancelledResults
                _farGalleryTransferOutcome.value = FarGalleryTransferOutcome(
                    transferId = pending.transferId,
                    protocolVersion = protocolVersion,
                    resultCode = Activity.RESULT_CANCELED,
                    results = cancelledResults
                )
                throw ce
            }
        }
    }

    fun saveTrimmedVideoClip(originalItem: VaultMediaItem, startMs: Long, endMs: Long, clipName: String) {
        scope.launch {
            if (isDecoyActive.value) return@launch
            try {
                val duration = (endMs - startMs).coerceAtLeast(0L)
                val trimmedName = if (clipName.endsWith(".mp4", ignoreCase = true)) clipName else "$clipName.mp4"
                val estimatedBytes = if (originalItem.durationMs > 0) {
                    ((duration.toDouble() / originalItem.durationMs) * originalItem.fileSizeBytes).toLong().coerceAtLeast(1024L)
                } else {
                    originalItem.fileSizeBytes
                }
                val newItem = VaultMediaItem(
                    uriString = MediaClipUri.formatClipUri(originalItem.uriString, startMs, endMs),
                    originalPathOrUri = originalItem.originalPathOrUri,
                    originalDirectory = originalItem.originalDirectory,
                    fileName = trimmedName,
                    mimeType = "video/mp4",
                    mediaType = MediaType.VIDEO.name,
                    fileSizeBytes = estimatedBytes,
                    durationMs = duration,
                    dateAdded = System.currentTimeMillis(),
                    width = originalItem.width,
                    height = originalItem.height,
                    isFavorite = false,
                    folderName = originalItem.folderName,
                    sourceId = originalItem.sourceId
                )
                database.mediaDao().insert(newItem)
                messenger.show("Saved trimmed clip: $trimmedName")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Trim clip failed",
                    e.message ?: "Could not save trimmed video clip.",
                    ErrorCategory.MEDIA,
                    false
                ) { saveTrimmedVideoClip(originalItem, startMs, endMs, clipName) }
            }
        }
    }

    private val duplicateCoordinator = VaultDuplicateFinderCoordinator(
        context = context,
        scope = scope,
        database = database,
        messenger = messenger,
        reportError = reportError
    )

    val duplicateFinder: DuplicateFinder get() = duplicateCoordinator.duplicateFinder
    val duplicateGroups: StateFlow<List<DuplicateFinder.DuplicateGroup>?> get() = duplicateCoordinator.duplicateGroups
    val isScanningDuplicates: StateFlow<Boolean> get() = duplicateCoordinator.isScanningDuplicates
    val duplicateScanProgress: StateFlow<Pair<Int, Int>> get() = duplicateCoordinator.duplicateScanProgress

    fun scanDuplicates() = duplicateCoordinator.scanDuplicates()
    fun cancelDuplicateScan() = duplicateCoordinator.cancelDuplicateScan()
    fun moveDuplicatesToTrash(itemIds: List<Long>) = duplicateCoordinator.moveDuplicatesToTrash(itemIds)
    fun autoResolveAllKeepOldest() = duplicateCoordinator.autoResolveAllKeepOldest()
}
