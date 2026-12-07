package com.example.data.fargallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.AlbumDao
import com.example.data.dao.FarGalleryDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.OperationJournalEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.repository.VaultDirectoryRepository
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

data class FarGallerySyncSummary(
    val importedCount: Int = 0,
    val skippedExistingCount: Int = 0,
    val skippedDuplicateCount: Int = 0,
    val failedCount: Int = 0,
    val requiresAuth: Boolean = false,
    val permissionLost: Boolean = false,
    val message: String = ""
)

/**
 * Shared synchronization engine for Far-Gallery integration (SAF folder sync + Android Share fallback).
 * Always uses **COPY AND ENCRYPT** into internal AES-256-GCM `vblob://` storage, writes a single
 * encrypted physical blob shared by both Gallery's "Far-Gallery" collection and File Manager's
 * `/Far-Gallery` virtual folder, preserves original source files untouched, and guarantees idempotency.
 */
class FarGallerySyncRepository(
    private val context: Context,
    private val farGalleryDao: FarGalleryDao,
    private val mediaDao: MediaDao,
    private val albumDao: AlbumDao,
    private val mediaAlbumRefDao: MediaAlbumRefDao,
    private val operationJournalDao: OperationJournalDao,
    private val directoryRepository: VaultDirectoryRepository,
    private val thumbnailGenerator: ThumbnailGenerator
) {
    companion object {
        const val FAR_GALLERY_SOURCE_ID = "far_gallery"
        const val FAR_GALLERY_FOLDER = "Far-Gallery"
        const val FAR_GALLERY_VIRTUAL_PATH = "/Far-Gallery"
        private const val MAX_SINGLE_FILE_BYTES = 512L * 1024L * 1024L // 512 MB guard
        private val syncMutex = Mutex()
    }

    suspend fun ensureFarGalleryDestinations(): Long = withContext(Dispatchers.IO) {
        val dir = directoryRepository.getOrCreatePath(
            FAR_GALLERY_VIRTUAL_PATH,
            virtualKind = VaultDirectoryEntity.KIND_FAR_GALLERY
        )
        if (albumDao.getAlbum(FAR_GALLERY_FOLDER) == null) {
            albumDao.upsert(
                VaultAlbumEntity(
                    folderName = FAR_GALLERY_FOLDER,
                    iconKey = "folder",
                    accentHex = 0xFF6366F1L,
                    isPinned = true,
                    description = "Imported encrypted media from Far-Gallery"
                )
            )
        }
        dir.id
    }

    suspend fun connectSafFolder(treeUri: Uri, takePersistable: Boolean = true): FarGalleryConnectionEntity =
        withContext(Dispatchers.IO) {
            if (takePersistable && treeUri.scheme == "content") {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            ensureFarGalleryDestinations()
            val label = FarGallerySyncHelpers.resolveTreeDisplayName(context, treeUri)
            val existing = farGalleryDao.getPrimaryConnection()
            val now = System.currentTimeMillis()
            val updated = if (existing != null) {
                existing.copy(
                    displayName = label,
                    connectionMethod = FarGalleryConnectionEntity.METHOD_SAF_FOLDER,
                    treeUri = treeUri.toString(),
                    status = FarGalleryConnectionEntity.STATUS_CONNECTED,
                    lastError = "",
                    updatedAt = now
                )
            } else {
                FarGalleryConnectionEntity(
                    displayName = label,
                    connectionMethod = FarGalleryConnectionEntity.METHOD_SAF_FOLDER,
                    treeUri = treeUri.toString(),
                    status = FarGalleryConnectionEntity.STATUS_CONNECTED,
                    createdAt = now,
                    updatedAt = now
                )
            }
            val rowId = farGalleryDao.upsertConnection(updated)
            val resolvedId = if (updated.id > 0L) updated.id else rowId
            updated.copy(id = resolvedId)
        }

    suspend fun enableShareFallbackMode(): FarGalleryConnectionEntity = withContext(Dispatchers.IO) {
        ensureFarGalleryDestinations()
        val existing = farGalleryDao.getPrimaryConnection()
        val now = System.currentTimeMillis()
        val updated = if (existing != null) {
            existing.copy(
                displayName = "Far-Gallery (Share Import)",
                connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                treeUri = "",
                targetAlbumName = FAR_GALLERY_FOLDER,
                targetDirectoryPath = FAR_GALLERY_VIRTUAL_PATH,
                status = FarGalleryConnectionEntity.STATUS_CONNECTED,
                lastError = "",
                updatedAt = now
            )
        } else {
            FarGalleryConnectionEntity(
                displayName = "Far-Gallery (Share Import)",
                connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                treeUri = "",
                targetAlbumName = FAR_GALLERY_FOLDER,
                targetDirectoryPath = FAR_GALLERY_VIRTUAL_PATH,
                status = FarGalleryConnectionEntity.STATUS_CONNECTED,
                createdAt = now,
                updatedAt = now
            )
        }
        val rowId = farGalleryDao.upsertConnection(updated)
        updated.copy(id = if (updated.id > 0L) updated.id else rowId)
    }

    suspend fun setPaused(connectionId: Long, paused: Boolean) = withContext(Dispatchers.IO) {
        val conn = farGalleryDao.getConnectionById(connectionId) ?: return@withContext
        val nextStatus = if (paused) FarGalleryConnectionEntity.STATUS_PAUSED else FarGalleryConnectionEntity.STATUS_CONNECTED
        farGalleryDao.updateConnection(conn.copy(status = nextStatus, updatedAt = System.currentTimeMillis()))
    }

    suspend fun disconnect(connectionId: Long) = withContext(Dispatchers.IO) {
        val conn = farGalleryDao.getConnectionById(connectionId) ?: return@withContext
        if (conn.treeUri.startsWith("content://")) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(conn.treeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        // Keep all already imported encrypted media independent inside SIM Service
        farGalleryDao.updateConnection(
            conn.copy(
                status = FarGalleryConnectionEntity.STATUS_DISCONNECTED,
                lastError = "",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updatePreferences(updated: FarGalleryConnectionEntity) = withContext(Dispatchers.IO) {
        farGalleryDao.updateConnection(updated.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun recordShareImportForFarGallery(
        mediaId: Long,
        fileName: String,
        sizeBytes: Long,
        sha256: String?
    ) = withContext(Dispatchers.IO) {
        ensureFarGalleryDestinations()
        val existing = farGalleryDao.getPrimaryConnection() ?: enableShareFallbackMode()
        val now = System.currentTimeMillis()
        farGalleryDao.upsertSyncItem(
            FarGallerySyncItemEntity(
                connectionId = existing.id,
                remoteKey = "share://$mediaId/${UUID.randomUUID()}",
                fileName = fileName,
                fileSizeBytes = sizeBytes,
                sourceLastModified = now,
                contentSha256 = sha256.orEmpty(),
                localMediaId = mediaId,
                syncState = FarGallerySyncItemEntity.STATE_IMPORTED,
                syncedAt = now
            )
        )
        farGalleryDao.updateConnection(
            existing.copy(
                lastSyncAt = now,
                lastSyncedCount = existing.lastSyncedCount + 1,
                updatedAt = now
            )
        )
    }

    suspend fun syncConnection(
        connectionId: Long,
        isVaultUnlocked: Boolean,
        retryFailedOnly: Boolean = false
    ): FarGallerySyncSummary = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val conn = farGalleryDao.getConnectionById(connectionId)
                ?: return@withContext FarGallerySyncSummary(message = "Far-Gallery is not configured")

            if (conn.status == FarGalleryConnectionEntity.STATUS_DISCONNECTED) {
                return@withContext FarGallerySyncSummary(message = "Far-Gallery is disconnected")
            }
            if (conn.status == FarGalleryConnectionEntity.STATUS_PAUSED) {
                return@withContext FarGallerySyncSummary(message = "Far-Gallery sync is paused")
            }
            if (conn.connectionMethod == FarGalleryConnectionEntity.METHOD_ANDROID_SHARE || conn.treeUri.isBlank()) {
                return@withContext FarGallerySyncSummary(
                    message = "Share-import mode active — share photos or videos from Far-Gallery to SIM Service."
                )
            }
            if (conn.requireAuthBeforeProcessing && !isVaultUnlocked) {
                return@withContext FarGallerySyncSummary(
                    requiresAuth = true,
                    message = "Unlock SIM Service first to process Far-Gallery imports"
                )
            }

            val rootDoc = FarGallerySyncHelpers.resolveTreeDocument(context, conn.treeUri)
            if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
                val msg = "Folder permission lost or folder unavailable. Reauthorize the Far-Gallery folder."
                farGalleryDao.updateConnection(
                    conn.copy(
                        status = FarGalleryConnectionEntity.STATUS_PERMISSION_LOST,
                        lastError = msg,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                FarGallerySyncHelpers.maybeNotify(context, conn, "Far-Gallery attention needed", msg)
                return@withContext FarGallerySyncSummary(permissionLost = true, message = msg)
            }

            farGalleryDao.updateConnection(
                conn.copy(
                    status = FarGalleryConnectionEntity.STATUS_SYNCING,
                    lastError = "",
                    updatedAt = System.currentTimeMillis()
                )
            )

            val farDirId = ensureFarGalleryDestinations()
            val candidates = mutableListOf<DocumentFile>()
            FarGallerySyncHelpers.collectEligibleDocuments(rootDoc, conn, depth = 0, out = candidates)

            val failedKeys = if (retryFailedOnly) {
                farGalleryDao.getFailedItems(conn.id).map { it.remoteKey }.toSet()
            } else emptySet()

            var imported = 0
            var skippedExisting = 0
            var skippedDupes = 0
            var failed = 0
            var lastItemError = ""

            for (doc in candidates) {
                val remoteKey = doc.uri.toString()
                if (retryFailedOnly && remoteKey !in failedKeys) continue

                val docName = doc.name?.takeIf { it.isNotBlank() }
                    ?: "far_item_${System.currentTimeMillis()}"
                val docSize = doc.length().coerceAtLeast(0L)
                val docModified = doc.lastModified()

                val existingSync = farGalleryDao.getSyncItemByRemoteKey(conn.id, remoteKey)
                if (existingSync != null &&
                    existingSync.syncState == FarGallerySyncItemEntity.STATE_IMPORTED &&
                    existingSync.fileSizeBytes == docSize &&
                    (docModified == 0L || existingSync.sourceLastModified == docModified)
                ) {
                    skippedExisting++
                    continue
                }

                if (docSize > MAX_SINGLE_FILE_BYTES) {
                    failed++
                    lastItemError = "$docName exceeds 512 MB safety ceiling"
                    recordSyncOutcome(conn.id, remoteKey, docName, docSize, docModified, "", null, FarGallerySyncItemEntity.STATE_FAILED, lastItemError)
                    continue
                }

                val mime = FarGallerySyncHelpers.resolveMime(doc, docName)
                val shaHex = FarGallerySyncHelpers.computeStreamSha256(context, doc.uri)
                if (shaHex == null) {
                    failed++
                    lastItemError = "Cannot read '$docName' from source folder"
                    recordSyncOutcome(conn.id, remoteKey, docName, docSize, docModified, "", null, FarGallerySyncItemEntity.STATE_FAILED, lastItemError)
                    continue
                }

                if (conn.skipDuplicates) {
                    val alreadySyncedBySha = farGalleryDao.getImportedBySha256(conn.id, shaHex)
                    val alreadyInVault = mediaDao.findActiveBySha256(shaHex)
                    if (alreadySyncedBySha != null || alreadyInVault != null) {
                        skippedDupes++
                        recordSyncOutcome(
                            connectionId = conn.id,
                            remoteKey = remoteKey,
                            fileName = docName,
                            size = docSize,
                            modified = docModified,
                            sha256 = shaHex,
                            localMediaId = alreadySyncedBySha?.localMediaId ?: alreadyInVault?.id,
                            state = FarGallerySyncItemEntity.STATE_SKIPPED_DUPLICATE,
                            error = ""
                        )
                        continue
                    }
                }

                val opId = UUID.randomUUID().toString()
                operationJournalDao.insert(
                    OperationJournalEntity(
                        operationId = opId,
                        operationType = OperationJournalEntity.TYPE_IMPORT_COPY,
                        sourceUri = remoteKey,
                        destinationUri = null,
                        fileSizeBytes = docSize,
                        stage = OperationJournalEntity.STAGE_COPYING
                    )
                )

                val importResult = FarGallerySyncHelpers.importSingleDocumentCopyAndEncrypt(
                    context = context,
                    mediaDao = mediaDao,
                    mediaAlbumRefDao = mediaAlbumRefDao,
                    directoryRepository = directoryRepository,
                    thumbnailGenerator = thumbnailGenerator,
                    doc = doc,
                    docName = docName,
                    mime = mime,
                    docSize = docSize,
                    docModified = docModified,
                    shaHex = shaHex,
                    conn = conn,
                    farDirId = farDirId
                )

                if (importResult != null) {
                    imported++
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_COMPLETED, importResult.fileSizeBytes, null)
                    recordSyncOutcome(
                        connectionId = conn.id,
                        remoteKey = remoteKey,
                        fileName = importResult.fileName,
                        size = importResult.fileSizeBytes,
                        modified = docModified,
                        sha256 = shaHex,
                        localMediaId = importResult.id,
                        state = FarGallerySyncItemEntity.STATE_IMPORTED,
                        error = ""
                    )
                } else {
                    failed++
                    lastItemError = "Encryption or verification failed for '$docName'"
                    operationJournalDao.updateStage(opId, OperationJournalEntity.STAGE_FAILED, 0L, lastItemError)
                    recordSyncOutcome(
                        connectionId = conn.id,
                        remoteKey = remoteKey,
                        fileName = docName,
                        size = docSize,
                        modified = docModified,
                        sha256 = shaHex,
                        localMediaId = null,
                        state = FarGallerySyncItemEntity.STATE_FAILED,
                        error = lastItemError
                    )
                }
            }

            val now = System.currentTimeMillis()
            val finalStatus = if (failed > 0 && imported == 0) {
                FarGalleryConnectionEntity.STATUS_ERROR
            } else {
                FarGalleryConnectionEntity.STATUS_CONNECTED
            }
            farGalleryDao.updateConnection(
                conn.copy(
                    status = finalStatus,
                    lastSyncAt = if (failed == 0 || imported > 0) now else conn.lastSyncAt,
                    lastSyncedCount = imported,
                    lastError = if (failed > 0) lastItemError else "",
                    updatedAt = now
                )
            )

            val summaryText = buildString {
                append("Imported $imported new item(s)")
                if (skippedDupes > 0) append(", $skippedDupes duplicate(s) skipped")
                if (failed > 0) append(", $failed failed")
            }
            if (imported > 0 || failed > 0) {
                FarGallerySyncHelpers.maybeNotify(context, conn, "Far-Gallery Sync", summaryText)
            }
            FarGallerySyncSummary(
                importedCount = imported,
                skippedExistingCount = skippedExisting,
                skippedDuplicateCount = skippedDupes,
                failedCount = failed,
                message = summaryText
            )
        }
    }

    private suspend fun recordSyncOutcome(
        connectionId: Long,
        remoteKey: String,
        fileName: String,
        size: Long,
        modified: Long,
        sha256: String,
        localMediaId: Long?,
        state: String,
        error: String
    ) {
        val prev = farGalleryDao.getSyncItemByRemoteKey(connectionId, remoteKey)
        farGalleryDao.upsertSyncItem(
            FarGallerySyncItemEntity(
                id = prev?.id ?: 0L,
                connectionId = connectionId,
                remoteKey = remoteKey,
                fileName = fileName,
                fileSizeBytes = size,
                sourceLastModified = modified,
                contentSha256 = sha256,
                localMediaId = localMediaId,
                syncState = state,
                errorMessage = error,
                syncedAt = System.currentTimeMillis()
            )
        )
    }
}
