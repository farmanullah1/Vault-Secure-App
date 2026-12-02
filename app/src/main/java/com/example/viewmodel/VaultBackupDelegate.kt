package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.core.DefaultDispatcherProvider
import com.example.core.DispatcherProvider
import com.example.core.Outcome
import com.example.data.backup.BackupAlbumMetadataRecord
import com.example.data.backup.BackupAlbumRefRecord
import com.example.data.backup.BackupBookmarkRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDirectoryRecord
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupFarGalleryConnectionRecord
import com.example.data.backup.BackupFarGallerySyncItemRecord
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPdfStateRecord
import com.example.data.backup.BackupWalletRecord
import com.example.data.backup.DryRunVerificationState
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository
import com.example.security.MasterVaultCipher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupProgressState(
    val isActive: Boolean = true,
    val isExport: Boolean = true,
    val current: Int = 0,
    val total: Int = 0,
    val currentFileName: String = ""
)

/**
 * ViewModel delegate coordinating Passphrase-encrypted Backup v2 ("VBK2")
 * and Portable Media Backup v3 ("VBK3" .vaultpack) across vault media,
 * virtual directories, multi-album links, Far Gallery sync history, PDF states,
 * Secret Wallet credentials, and settings.
 */
class VaultBackupDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val backupManager: BackupManager,
    private val miniAppStateStore: MiniAppStateStore,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    private val onBackupExported: () -> Unit = {},
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val _backupProgress = MutableStateFlow<BackupProgressState?>(null)
    val backupProgress: StateFlow<BackupProgressState?> = _backupProgress.asStateFlow()
    private val _dryRunState = MutableStateFlow<DryRunVerificationState>(DryRunVerificationState.Idle)
    val dryRunState: StateFlow<DryRunVerificationState> = _dryRunState.asStateFlow()
    private var backupJob: Job? = null
    private var dryRunJob: Job? = null

    suspend fun inspectBackupNeedsPassphrase(srcUri: Uri): Boolean {
        return when (val res = backupManager.inspectNeedsPassphrase(srcUri)) {
            is Outcome.Ok -> res.value
            is Outcome.Fail -> false
        }
    }

    suspend fun inspectBackupFormat(srcUri: Uri): BackupFormat {
        return when (val res = backupManager.inspectBackupFormat(srcUri)) {
            is Outcome.Ok -> res.value
            is Outcome.Fail -> BackupFormat.V1_LEGACY_GZIP
        }
    }

    fun cancelBackupTransfer() {
        backupJob?.cancel()
        backupJob = null
        _backupProgress.value = null
        messenger.show("Backup transfer cancelled")
    }

    fun dismissDryRunVerification() {
        dryRunJob?.cancel()
        dryRunJob = null
        _dryRunState.value = DryRunVerificationState.Idle
    }

    fun verifyBackupArchiveDryRun(srcUri: Uri, passphrase: String?) {
        dryRunJob?.cancel()
        dryRunJob = scope.launch {
            _dryRunState.value = DryRunVerificationState.Verifying("Inspecting archive header...")
            try {
                when (
                    val res = BackupDryRunVerifier.verifyUriDryRun(
                        context = context,
                        src = srcUri,
                        passphrase = passphrase?.toCharArray(),
                        dispatcherProvider = dispatchers
                    ) { stage ->
                        _dryRunState.value = DryRunVerificationState.Verifying(stage)
                    }
                ) {
                    is Outcome.Ok -> _dryRunState.value = DryRunVerificationState.Verified(res.value)
                    is Outcome.Fail -> _dryRunState.value = DryRunVerificationState.Failed(res.error.userMessage)
                }
            } catch (ce: CancellationException) {
                _dryRunState.value = DryRunVerificationState.Idle
                throw ce
            } catch (e: Exception) {
                _dryRunState.value = DryRunVerificationState.Failed(e.message ?: "Unable to verify archive")
            }
        }
    }

    private fun collectWalletRecords(
        includeWalletAndBookmarks: Boolean,
        walletEntries: List<SecretWalletEntry>
    ): List<BackupWalletRecord> {
        if (!includeWalletAndBookmarks) return emptyList()
        return walletEntries.map { entry ->
            val unsealed = entry.unsealPayload()
            BackupWalletRecord(
                title = entry.title,
                category = entry.category,
                usernameOrHint = entry.usernameOrHint,
                primarySecret = unsealed.primarySecret,
                secondarySecret = unsealed.secondarySecret,
                expiryOrMeta = unsealed.expiryOrMeta,
                websiteOrIssuer = unsealed.websiteOrIssuer,
                notes = unsealed.notes,
                totpSecret = unsealed.totpSecret,
                isFavorite = entry.isFavorite
            )
        }
    }

    private suspend fun buildExtendedBackupData(
        version: Int,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackMemoryMap: Map<Long, PlaybackMemoryEntity>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>,
        albumMetadataMap: Map<String, VaultAlbumEntity>,
        albumRefs: List<VaultMediaAlbumCrossRef>
    ): BackupData {
        val mediaById = allMedia.associateBy { it.id }
        val favs = allMedia.filter { it.isFavorite }.map { it.fileName }
        val walletRecords = collectWalletRecords(includeWalletAndBookmarks, walletEntries)
        val bookmarkRecords = if (includeWalletAndBookmarks) {
            bookmarks.map { BackupBookmarkRecord(it.title, it.url) }
        } else emptyList()

        val playRecords = playbackMemoryMap.values.map {
            PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs)
        }

        val allDirs = runCatching { database.directoryDao().getAllOnce() }.getOrDefault(emptyList())
        val dirPathById = allDirs.associate { it.id to it.fullPath }
        val pinnedDirIds = miniAppStateStore.getPinnedDirectoryIds()
        val favDirIds = miniAppStateStore.getFavoriteDirectoryIds()
        val dirRecords = allDirs.map { dir ->
            BackupDirectoryRecord(
                fullPath = dir.fullPath,
                name = dir.name,
                parentFullPath = dir.parentId?.let { dirPathById[it] } ?: "/",
                isHidden = dir.isHidden,
                isSystemVirtual = dir.isSystemVirtual,
                virtualKind = dir.virtualKind,
                isPinned = dir.id in pinnedDirIds,
                isFavorite = dir.id in favDirIds
            )
        }

        val albumMetaRecords = albumMetadataMap.values.map { album ->
            BackupAlbumMetadataRecord(
                folderName = album.folderName,
                parentFolderName = album.parentFolderName,
                iconKey = album.iconKey,
                accentHex = album.accentHex,
                isPinned = album.isPinned,
                description = album.description,
                isHiddenInMainGallery = album.isHiddenInMainGallery,
                sortOrder = album.sortOrder
            )
        }

        val albumRefRecords = albumRefs.mapNotNull { ref ->
            val media = mediaById[ref.mediaId] ?: return@mapNotNull null
            BackupAlbumRefRecord(
                mediaFileName = media.fileName,
                mediaSizeBytes = media.fileSizeBytes,
                albumFolderName = ref.albumFolderName,
                addedAt = ref.addedAt
            )
        }

        val fgConnections = runCatching { database.farGalleryDao().getAllConnectionsOnce() }.getOrDefault(emptyList())
        val fgConnRecords = fgConnections.map { c ->
            BackupFarGalleryConnectionRecord(
                displayName = c.displayName,
                connectionMethod = c.connectionMethod,
                targetAlbumName = c.targetAlbumName,
                targetDirectoryPath = c.targetDirectoryPath,
                status = if (c.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER) {
                    FarGalleryConnectionEntity.STATUS_DISCONNECTED
                } else c.status,
                autoImportPhotos = c.autoImportPhotos,
                autoImportVideos = c.autoImportVideos,
                autoImportAudio = c.autoImportAudio,
                autoImportDocuments = c.autoImportDocuments,
                skipDuplicates = c.skipDuplicates,
                preserveFilenames = c.preserveFilenames,
                preserveMetadata = c.preserveMetadata,
                requireAuthBeforeProcessing = c.requireAuthBeforeProcessing,
                notifyOnSyncResult = c.notifyOnSyncResult,
                manualOnly = c.manualOnly,
                syncOnWifiOnly = c.syncOnWifiOnly,
                syncWhileChargingOnly = c.syncWhileChargingOnly,
                stripExifOnImport = c.stripExifOnImport,
                lastSyncAt = c.lastSyncAt,
                lastSyncedCount = c.lastSyncedCount
            )
        }

        val fgSyncItems = runCatching { database.farGalleryDao().getAllSyncItemsOnce(500) }.getOrDefault(emptyList())
        val fgSyncRecords = fgSyncItems.map { s ->
            BackupFarGallerySyncItemRecord(
                remoteKey = s.remoteKey,
                fileName = s.fileName,
                fileSizeBytes = s.fileSizeBytes,
                sourceLastModified = s.sourceLastModified,
                contentSha256 = s.contentSha256,
                syncState = s.syncState,
                syncedAt = s.syncedAt
            )
        }

        val pdfRecords = allMedia.filter {
            it.fileName.endsWith(".pdf", ignoreCase = true) ||
                it.mimeType.equals("application/pdf", ignoreCase = true)
        }.mapNotNull { doc ->
            val mem = playbackMemoryMap[doc.id]
            val docBookmarks = miniAppStateStore.getDocumentBookmarks(doc.id).sorted()
            val pageNotes = miniAppStateStore.getPdfPageNotes(doc.id)
            val lastPage = mem?.lastPdfPage ?: 0
            val pageCount = mem?.pdfPageCount ?: 0
            if (lastPage == 0 && pageCount == 0 && docBookmarks.isEmpty() && pageNotes.isEmpty()) {
                null
            } else {
                BackupPdfStateRecord(
                    mediaFileName = doc.fileName,
                    mediaSizeBytes = doc.fileSizeBytes,
                    lastPdfPage = lastPage,
                    pdfPageCount = pageCount,
                    bookmarks = docBookmarks,
                    pageNotes = pageNotes
                )
            }
        }

        return BackupData(
            version = version,
            favorites = favs,
            folders = folders,
            playbackPositions = playRecords,
            settings = settingsMap,
            walletRecords = walletRecords,
            browserBookmarks = bookmarkRecords,
            vaultDirectories = dirRecords,
            albumMetadata = albumMetaRecords,
            mediaAlbumRefs = albumRefRecords,
            farGalleryConnections = fgConnRecords,
            farGallerySyncItems = fgSyncRecords,
            pdfStates = pdfRecords
        )
    }

    fun exportPassphraseBackup(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackMemoryMap: Map<Long, PlaybackMemoryEntity>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>,
        albumMetadataMap: Map<String, VaultAlbumEntity> = emptyMap(),
        albumRefs: List<VaultMediaAlbumCrossRef> = emptyList()
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val data = buildExtendedBackupData(
                    version = 2,
                    includeWalletAndBookmarks = includeWalletAndBookmarks,
                    allMedia = allMedia,
                    folders = folders,
                    playbackMemoryMap = playbackMemoryMap,
                    settingsMap = settingsMap,
                    walletEntries = walletEntries,
                    bookmarks = bookmarks,
                    albumMetadataMap = albumMetadataMap,
                    albumRefs = albumRefs
                )
                when (val res = backupManager.exportEncryptedBackup(destUri, passphrase.toCharArray(), data)) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        messenger.show(
                            "Encrypted backup exported (${data.favorites.size} favs, ${data.vaultDirectories.size} dirs, ${data.walletRecords.size} wallet)"
                        )
                    }
                    is Outcome.Fail -> reportError("Backup export failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Backup export failed", e.message ?: "Could not write encrypted backup.", ErrorCategory.BACKUP, null)
            }
        }
    }

    fun exportPortableVaultPack(
        destUri: Uri,
        passphrase: String,
        includeWalletAndBookmarks: Boolean,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playbackMemoryMap: Map<Long, PlaybackMemoryEntity>,
        settingsMap: Map<String, Any>,
        walletEntries: List<SecretWalletEntry>,
        bookmarks: List<BrowserBookmarkEntity>,
        albumMetadataMap: Map<String, VaultAlbumEntity> = emptyMap(),
        albumRefs: List<VaultMediaAlbumCrossRef> = emptyList()
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val baseData = buildExtendedBackupData(
                    version = 3,
                    includeWalletAndBookmarks = includeWalletAndBookmarks,
                    allMedia = allMedia,
                    folders = folders,
                    playbackMemoryMap = playbackMemoryMap,
                    settingsMap = settingsMap,
                    walletEntries = walletEntries,
                    bookmarks = bookmarks,
                    albumMetadataMap = albumMetadataMap,
                    albumRefs = albumRefs
                )
                _backupProgress.value = BackupProgressState(isActive = true, isExport = true, 0, allMedia.size, "Preparing...")
                val res = backupManager.exportPortableVaultPack(
                    context = context,
                    dest = destUri,
                    passphrase = passphrase.toCharArray(),
                    baseData = baseData,
                    mediaItems = allMedia
                ) { done, total, name ->
                    _backupProgress.value = BackupProgressState(true, true, done, total, name)
                }
                _backupProgress.value = null
                when (res) {
                    is Outcome.Ok -> {
                        onBackupExported()
                        messenger.show(
                            "Portable .vaultpack exported (${res.value} item(s), ${baseData.vaultDirectories.size} dirs, ${baseData.walletRecords.size} wallet)"
                        )
                    }
                    is Outcome.Fail -> reportError("Portable backup failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                _backupProgress.value = null
                throw ce
            } catch (e: Exception) {
                _backupProgress.value = null
                reportError("Portable backup failed", e.message ?: "Could not create .vaultpack archive.", ErrorCategory.BACKUP, null)
            }
        }
    }

    fun importPassphraseBackup(
        srcUri: Uri,
        passphrase: String?,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit,
        onNotesRestored: () -> Unit = {}
    ) {
        backupJob?.cancel()
        backupJob = scope.launch {
            try {
                val format = inspectBackupFormat(srcUri)
                if (format == BackupFormat.V3_PORTABLE_VAULTPACK) {
                    val pass = passphrase?.toCharArray() ?: run {
                        reportError("Passphrase required", "Enter the passphrase for this .vaultpack archive.", ErrorCategory.BACKUP, null)
                        return@launch
                    }
                    _backupProgress.value = BackupProgressState(true, false, 0, 1, "Unlocking .vaultpack...")
                    var restoredMediaCount = 0
                    val dirRepo = repository.directoryRepository
                    val newlyRestoredMedia = mutableListOf<VaultMediaItem>()
                    val res = backupManager.importPortableVaultPack(
                        context = context,
                        src = srcUri,
                        passphrase = pass,
                        onMediaRestored = { rec, vUri, sizeBytes ->
                            val isNote = rec.mediaType == MediaType.NOTE.name
                            val sealedNote = if (isNote) MasterVaultCipher.sealText(rec.notePlaintext) else ""
                            val resolvedDirId: Long? = runCatching {
                                dirRepo?.getOrCreatePath(rec.directoryPath.ifBlank { "/${rec.folderName}" })?.id
                            }.getOrNull()
                            val item = VaultMediaItem(
                                uriString = vUri,
                                originalDirectory = rec.originalDirectory,
                                fileName = rec.fileName,
                                mimeType = rec.mimeType,
                                mediaType = rec.mediaType,
                                fileSizeBytes = sizeBytes,
                                durationMs = rec.durationMs,
                                dateAdded = rec.dateAdded,
                                width = rec.width,
                                height = rec.height,
                                isFavorite = rec.isFavorite,
                                folderName = rec.folderName,
                                tagsCsv = rec.tagsCsv,
                                noteContent = sealedNote,
                                isEncryptedInternal = true,
                                directoryId = resolvedDirId,
                                contentSha256 = rec.contentSha256
                            )
                            val insertedId = database.mediaDao().insert(item)
                            newlyRestoredMedia.add(item.copy(id = insertedId))
                            restoredMediaCount++
                        },
                        onProgress = { done, total, name ->
                            _backupProgress.value = BackupProgressState(true, false, done, total, name)
                        }
                    )
                    _backupProgress.value = null
                    when (res) {
                        is Outcome.Ok -> {
                            applyRestoredMetadata(res.value, currentMedia + newlyRestoredMedia, applySettings)
                            onNotesRestored()
                            messenger.show("Restored .vaultpack ($restoredMediaCount item(s), ${res.value.walletRecords.size} wallet)")
                        }
                        is Outcome.Fail -> reportError("Portable restore failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                    }
                    return@launch
                }

                when (val res = backupManager.importEncryptedBackup(srcUri, passphrase?.toCharArray())) {
                    is Outcome.Ok -> {
                        val data = res.value
                        applyRestoredMetadata(data, currentMedia, applySettings)
                        messenger.show(
                            "Restored backup (${data.favorites.size} favs, ${data.vaultDirectories.size} dirs, ${data.walletRecords.size} wallet)"
                        )
                    }
                    is Outcome.Fail -> reportError("Backup restore failed", res.error.userMessage, ErrorCategory.BACKUP, null)
                }
            } catch (ce: CancellationException) {
                _backupProgress.value = null
                throw ce
            } catch (e: Exception) {
                _backupProgress.value = null
                reportError("Backup restore failed", e.message ?: "Unreadable backup archive.", ErrorCategory.BACKUP, null)
            }
        }
    }

    internal suspend fun applyRestoredMetadata(
        data: BackupData,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit
    ) {
        if (data.favorites.isNotEmpty()) {
            val favSet = data.favorites.toSet()
            val toFav = currentMedia.filter { it.fileName in favSet }.map { it.id }
            if (toFav.isNotEmpty()) repository.batchSetFavorite(toFav, true)
        }

        // Restore virtual directory tree and pin/favorite flags
        if (data.vaultDirectories.isNotEmpty()) {
            val dirDao = database.directoryDao()
            val dirRepo = repository.directoryRepository
            val pinnedIds = miniAppStateStore.getPinnedDirectoryIds().toMutableSet()
            val favIds = miniAppStateStore.getFavoriteDirectoryIds().toMutableSet()
            val sortedDirs = data.vaultDirectories.sortedBy { it.fullPath.count { ch -> ch == '/' } }
            for (d in sortedDirs) {
                if (d.fullPath == "/" || d.fullPath.isBlank()) continue
                val existing = dirDao.getByFullPath(d.fullPath)
                val targetDir = existing ?: runCatching { dirRepo?.getOrCreatePath(d.fullPath) }.getOrNull()
                if (targetDir != null) {
                    if (d.isHidden && !targetDir.isHidden) {
                        dirDao.setHidden(targetDir.id, true)
                    }
                    if (d.isPinned) pinnedIds.add(targetDir.id)
                    if (d.isFavorite) favIds.add(targetDir.id)
                }
            }
            miniAppStateStore.savePinnedDirectoryIds(pinnedIds)
            miniAppStateStore.saveFavoriteDirectoryIds(favIds)
        }

        // Restore album folder list and rich metadata
        if (data.folders.isNotEmpty()) {
            for (folder in data.folders) {
                if (database.albumDao().getAlbum(folder) == null) {
                    val parent = folder.substringBeforeLast('/', "").takeIf { folder.contains('/') } ?: ""
                    database.albumDao().upsert(VaultAlbumEntity(folderName = folder, parentFolderName = parent))
                }
            }
        }
        if (data.albumMetadata.isNotEmpty()) {
            for (meta in data.albumMetadata) {
                val existing = database.albumDao().getAlbum(meta.folderName)
                database.albumDao().upsert(
                    VaultAlbumEntity(
                        folderName = meta.folderName,
                        parentFolderName = meta.parentFolderName,
                        iconKey = meta.iconKey,
                        accentHex = meta.accentHex,
                        isPinned = meta.isPinned,
                        isLocked = existing?.isLocked ?: false,
                        pinHashHex = existing?.pinHashHex ?: "",
                        pinSaltHex = existing?.pinSaltHex ?: "",
                        pinIterations = existing?.pinIterations ?: 210_000,
                        description = meta.description,
                        isHiddenInMainGallery = meta.isHiddenInMainGallery,
                        coverMediaUri = existing?.coverMediaUri,
                        sortOrder = meta.sortOrder
                    )
                )
            }
        }

        // Restore multi-album cross-refs matching restored/current media
        if (data.mediaAlbumRefs.isNotEmpty()) {
            val refsToInsert = data.mediaAlbumRefs.mapNotNull { r ->
                val match = currentMedia.firstOrNull {
                    it.fileName == r.mediaFileName && (r.mediaSizeBytes <= 0L || it.fileSizeBytes == r.mediaSizeBytes)
                } ?: currentMedia.firstOrNull { it.fileName == r.mediaFileName }
                match?.let {
                    VaultMediaAlbumCrossRef(
                        mediaId = it.id,
                        albumFolderName = r.albumFolderName,
                        addedAt = r.addedAt.takeIf { ts -> ts > 0L } ?: System.currentTimeMillis()
                    )
                }
            }
            if (refsToInsert.isNotEmpty()) {
                database.mediaAlbumRefDao().insertAll(refsToInsert)
            }
        }

        // Restore Secret Wallet credentials & Browser bookmarks
        if (data.walletRecords.isNotEmpty()) {
            for (rec in data.walletRecords) {
                database.secretWalletDao().upsert(
                    SecretWalletEntry.createSealed(
                        title = rec.title,
                        category = WalletCategory.fromId(rec.category),
                        usernameOrHint = rec.usernameOrHint,
                        payload = SecretWalletPayload(
                            primarySecret = rec.primarySecret,
                            secondarySecret = rec.secondarySecret,
                            expiryOrMeta = rec.expiryOrMeta,
                            websiteOrIssuer = rec.websiteOrIssuer,
                            notes = rec.notes,
                            totpSecret = rec.totpSecret
                        ),
                        isFavorite = rec.isFavorite
                    )
                )
            }
        }
        if (data.browserBookmarks.isNotEmpty()) {
            for (bm in data.browserBookmarks) {
                database.browserBookmarkDao().insert(BrowserBookmarkEntity(title = bm.title, url = bm.url))
            }
        }

        // Restore Far Gallery connection settings & deduplication log
        var primaryConnectionId: Long? = null
        if (data.farGalleryConnections.isNotEmpty()) {
            val existingConns = database.farGalleryDao().getAllConnectionsOnce()
            for (conn in data.farGalleryConnections) {
                val match = existingConns.firstOrNull {
                    it.displayName == conn.displayName && it.connectionMethod == conn.connectionMethod
                }
                val id = if (match != null) {
                    database.farGalleryDao().updateConnection(
                        match.copy(
                            targetAlbumName = conn.targetAlbumName,
                            targetDirectoryPath = conn.targetDirectoryPath,
                            autoImportPhotos = conn.autoImportPhotos,
                            autoImportVideos = conn.autoImportVideos,
                            autoImportAudio = conn.autoImportAudio,
                            autoImportDocuments = conn.autoImportDocuments,
                            skipDuplicates = conn.skipDuplicates,
                            preserveFilenames = conn.preserveFilenames,
                            preserveMetadata = conn.preserveMetadata,
                            requireAuthBeforeProcessing = conn.requireAuthBeforeProcessing,
                            notifyOnSyncResult = conn.notifyOnSyncResult,
                            manualOnly = conn.manualOnly,
                            syncOnWifiOnly = conn.syncOnWifiOnly,
                            syncWhileChargingOnly = conn.syncWhileChargingOnly,
                            stripExifOnImport = conn.stripExifOnImport,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    match.id
                } else {
                    database.farGalleryDao().upsertConnection(
                        FarGalleryConnectionEntity(
                            displayName = conn.displayName,
                            connectionMethod = conn.connectionMethod,
                            treeUri = "",
                            targetAlbumName = conn.targetAlbumName,
                            targetDirectoryPath = conn.targetDirectoryPath,
                            status = if (conn.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER) {
                                FarGalleryConnectionEntity.STATUS_DISCONNECTED
                            } else conn.status,
                            autoImportPhotos = conn.autoImportPhotos,
                            autoImportVideos = conn.autoImportVideos,
                            autoImportAudio = conn.autoImportAudio,
                            autoImportDocuments = conn.autoImportDocuments,
                            skipDuplicates = conn.skipDuplicates,
                            preserveFilenames = conn.preserveFilenames,
                            preserveMetadata = conn.preserveMetadata,
                            requireAuthBeforeProcessing = conn.requireAuthBeforeProcessing,
                            notifyOnSyncResult = conn.notifyOnSyncResult,
                            manualOnly = conn.manualOnly,
                            syncOnWifiOnly = conn.syncOnWifiOnly,
                            syncWhileChargingOnly = conn.syncWhileChargingOnly,
                            stripExifOnImport = conn.stripExifOnImport,
                            lastSyncAt = conn.lastSyncAt,
                            lastSyncedCount = conn.lastSyncedCount
                        )
                    )
                }
                if (primaryConnectionId == null) primaryConnectionId = id
            }
        }
        if (data.farGallerySyncItems.isNotEmpty()) {
            val connId = primaryConnectionId ?: database.farGalleryDao().getPrimaryConnection()?.id
            if (connId != null) {
                for (syncItem in data.farGallerySyncItems) {
                    val matchedMedia = currentMedia.firstOrNull {
                        (!syncItem.contentSha256.isBlank() && it.contentSha256 == syncItem.contentSha256) ||
                            it.fileName == syncItem.fileName
                    }
                    database.farGalleryDao().upsertSyncItem(
                        FarGallerySyncItemEntity(
                            connectionId = connId,
                            remoteKey = syncItem.remoteKey,
                            fileName = syncItem.fileName,
                            fileSizeBytes = syncItem.fileSizeBytes,
                            sourceLastModified = syncItem.sourceLastModified,
                            contentSha256 = syncItem.contentSha256,
                            localMediaId = matchedMedia?.id,
                            syncState = syncItem.syncState,
                            syncedAt = syncItem.syncedAt
                        )
                    )
                }
            }
        }

        // Restore PDF page positions, bookmarks & page notes
        if (data.pdfStates.isNotEmpty()) {
            for (pdf in data.pdfStates) {
                val match = currentMedia.firstOrNull {
                    it.fileName == pdf.mediaFileName && (pdf.mediaSizeBytes <= 0L || it.fileSizeBytes == pdf.mediaSizeBytes)
                } ?: currentMedia.firstOrNull { it.fileName == pdf.mediaFileName }
                if (match != null) {
                    if (pdf.pdfPageCount > 0 || pdf.lastPdfPage > 0) {
                        val existing = database.playbackMemoryDao().get(match.id)
                        database.playbackMemoryDao().upsert(
                            (existing ?: PlaybackMemoryEntity(
                                mediaId = match.id,
                                positionMs = 0L,
                                durationMs = 0L,
                                finished = false
                            )).copy(
                                lastPdfPage = pdf.lastPdfPage,
                                pdfPageCount = pdf.pdfPageCount,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                    if (pdf.bookmarks.isNotEmpty()) {
                        miniAppStateStore.saveDocumentBookmarks(match.id, pdf.bookmarks.toSet())
                    }
                    pdf.pageNotes.forEach { (page, note) ->
                        miniAppStateStore.savePdfPageNote(match.id, page, note)
                    }
                }
            }
        }

        applySettings(data.settings)
    }
}
