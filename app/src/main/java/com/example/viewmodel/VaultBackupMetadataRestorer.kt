package com.example.viewmodel

import com.example.data.backup.BackupData
import com.example.data.db.VaultDatabase
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository

internal object VaultBackupMetadataRestorer {
    suspend fun applyRestoredMetadata(
        database: VaultDatabase,
        repository: VaultRepository,
        miniAppStateStore: MiniAppStateStore,
        data: BackupData,
        currentMedia: List<VaultMediaItem>,
        applySettings: (Map<String, Any>) -> Unit
    ) {
        if (data.favorites.isNotEmpty()) {
            val favSet = data.favorites.toSet()
            val toFav = currentMedia.filter { it.fileName in favSet }.map { it.id }
            if (toFav.isNotEmpty()) repository.batchSetFavorite(toFav, true)
        }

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

        if (data.personalRecords.isNotEmpty()) {
            val mediaByUri = currentMedia.associateBy { it.uriString }
            val mediaByOrigUri = currentMedia
                .filter { it.originalPathOrUri.isNotBlank() }
                .associateBy { it.originalPathOrUri }
            for (rec in data.personalRecords) {
                val resolvedMediaId = rec.linkedMediaUri?.let { uri ->
                    mediaByUri[uri]?.id ?: mediaByOrigUri[uri]?.id
                }
                val resolvedBackMediaId = rec.backLinkedMediaUri?.let { uri ->
                    mediaByUri[uri]?.id ?: mediaByOrigUri[uri]?.id
                }
                val parsedPayload = PersonalRecordPayload.fromJsonString(rec.payloadJson)
                val finalPayload = if (rec.backLinkedMediaUri != null) {
                    parsedPayload.copy(backMediaId = resolvedBackMediaId)
                } else {
                    parsedPayload
                }
                database.personalRecordDao().insert(
                    PersonalRecordEntity.createSealed(
                        recordType = PersonalRecordType.fromId(rec.recordType),
                        title = rec.title,
                        subtitleOrHint = rec.subtitleOrHint,
                        tagsCsv = rec.tagsCsv,
                        expiryEpochDay = rec.expiryEpochDay,
                        linkedMediaId = resolvedMediaId,
                        isPinned = rec.isPinned,
                        isFavorite = rec.isFavorite,
                        payload = finalPayload,
                        createdAt = rec.createdAt,
                        updatedAt = rec.updatedAt
                    )
                )
            }
        }

        restoreFarGalleryRecords(database, data, currentMedia)
        restorePdfStates(database, miniAppStateStore, data, currentMedia)
        applySettings(data.settings)
    }

    private suspend fun restoreFarGalleryRecords(
        database: VaultDatabase,
        data: BackupData,
        currentMedia: List<VaultMediaItem>
    ) {
        var primaryConnectionId: Long? = null
        if (data.farGalleryConnections.isNotEmpty()) {
            val existingConns = database.farGalleryDao().getAllConnectionsOnce()
            for (conn in data.farGalleryConnections) {
                val normalizedAlbum = if (conn.targetAlbumName.equals("Far Gallery", true)) "Far-Gallery" else conn.targetAlbumName
                val normalizedPath = if (conn.targetDirectoryPath.equals("/Far Gallery", true)) "/Far-Gallery" else conn.targetDirectoryPath
                val match = existingConns.firstOrNull {
                    it.displayName == conn.displayName && it.connectionMethod == conn.connectionMethod
                }
                val id = if (match != null) {
                    database.farGalleryDao().updateConnection(
                        match.copy(
                            targetAlbumName = normalizedAlbum,
                            targetDirectoryPath = normalizedPath,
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
                            targetAlbumName = normalizedAlbum,
                            targetDirectoryPath = normalizedPath,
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
    }

    private suspend fun restorePdfStates(
        database: VaultDatabase,
        miniAppStateStore: MiniAppStateStore,
        data: BackupData,
        currentMedia: List<VaultMediaItem>
    ) {
        if (data.pdfStates.isEmpty()) return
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
}
