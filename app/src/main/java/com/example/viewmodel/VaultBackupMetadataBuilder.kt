package com.example.viewmodel

import com.example.data.backup.BackupAlbumMetadataRecord
import com.example.data.backup.BackupAlbumRefRecord
import com.example.data.backup.BackupBookmarkRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDirectoryRecord
import com.example.data.backup.BackupFarGalleryConnectionRecord
import com.example.data.backup.BackupFarGallerySyncItemRecord
import com.example.data.backup.BackupPdfStateRecord
import com.example.data.backup.BackupPersonalRecord
import com.example.data.backup.BackupWalletRecord
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.db.VaultDatabase
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.SecretWalletCrypto

internal object VaultBackupMetadataBuilder {
    fun collectWalletRecords(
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

    suspend fun buildExtendedBackupData(
        database: VaultDatabase,
        miniAppStateStore: MiniAppStateStore,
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

        val personalRecords = if (includeWalletAndBookmarks) {
            runCatching { database.personalRecordDao().getAllRecordsSnapshot() }
                .getOrDefault(emptyList())
                .map { rec ->
                    val payloadJson = if (rec.sealedPayload.isBlank()) "" else {
                        runCatching { SecretWalletCrypto.unseal(rec.sealedPayload) }.getOrDefault("")
                    }
                    val payload = com.example.data.model.PersonalRecordPayload.fromJsonString(payloadJson)
                    BackupPersonalRecord(
                        recordType = rec.recordType,
                        title = rec.title,
                        subtitleOrHint = rec.subtitleOrHint,
                        tagsCsv = rec.tagsCsv,
                        expiryEpochDay = rec.expiryEpochDay,
                        isPinned = rec.isPinned,
                        isFavorite = rec.isFavorite,
                        payloadJson = payloadJson,
                        linkedMediaUri = rec.linkedMediaId?.let { mediaById[it]?.uriString },
                        backLinkedMediaUri = payload.backMediaId?.let { mediaById[it]?.uriString },
                        createdAt = rec.createdAt,
                        updatedAt = rec.updatedAt
                    )
                }
        } else emptyList()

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
            pdfStates = pdfRecords,
            personalRecords = personalRecords
        )
    }
}
