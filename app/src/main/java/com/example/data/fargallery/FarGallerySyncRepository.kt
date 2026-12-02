package com.example.data.fargallery

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.MainActivity
import com.example.R
import com.example.core.DiagLog
import com.example.data.dao.AlbumDao
import com.example.data.dao.FarGalleryDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.MediaType
import com.example.data.model.OperationJournalEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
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
 * Shared synchronization engine for Far Gallery integration (SAF folder sync + Android Share fallback).
 * Always uses **COPY AND ENCRYPT** into internal AES-256-GCM `vblob://` storage, writes a single
 * encrypted physical blob shared by both Gallery's "Far Gallery" collection and File Manager's
 * `/Far Gallery` virtual folder, preserves original source files untouched, and guarantees idempotency.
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
        const val FAR_GALLERY_FOLDER = "Far Gallery"
        const val FAR_GALLERY_VIRTUAL_PATH = "/Far Gallery"
        private const val MAX_SCAN_DEPTH = 5
        private const val MAX_SINGLE_FILE_BYTES = 512L * 1024L * 1024L // 512 MB guard
        private const val NOTIF_CHANNEL_ID = "far_gallery_sync"
        private const val NOTIF_ID = 44031
        private val syncMutex = Mutex()
    }

    suspend fun ensureFarGalleryDestinations(): Long = withContext(Dispatchers.IO) {
        val dir = directoryRepository.getOrCreatePath(
            FAR_GALLERY_VIRTUAL_PATH,
            virtualKind = com.example.data.model.VaultDirectoryEntity.KIND_FAR_GALLERY
        )
        if (albumDao.getAlbum(FAR_GALLERY_FOLDER) == null) {
            albumDao.upsert(
                VaultAlbumEntity(
                    folderName = FAR_GALLERY_FOLDER,
                    iconKey = "folder",
                    accentHex = 0xFF6366F1L,
                    isPinned = true,
                    description = "Imported encrypted media from Far Gallery"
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
            val label = resolveTreeDisplayName(treeUri)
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
                displayName = "Far Gallery (Share Import)",
                connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                treeUri = "",
                status = FarGalleryConnectionEntity.STATUS_CONNECTED,
                lastError = "",
                updatedAt = now
            )
        } else {
            FarGalleryConnectionEntity(
                displayName = "Far Gallery (Share Import)",
                connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                treeUri = "",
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
                ?: return@withContext FarGallerySyncSummary(message = "Far Gallery is not configured")

            if (conn.status == FarGalleryConnectionEntity.STATUS_DISCONNECTED) {
                return@withContext FarGallerySyncSummary(message = "Far Gallery is disconnected")
            }
            if (conn.status == FarGalleryConnectionEntity.STATUS_PAUSED) {
                return@withContext FarGallerySyncSummary(message = "Far Gallery sync is paused")
            }
            if (conn.connectionMethod == FarGalleryConnectionEntity.METHOD_ANDROID_SHARE || conn.treeUri.isBlank()) {
                return@withContext FarGallerySyncSummary(
                    message = "Share-import mode active — share photos or videos from Far Gallery to SIM Service."
                )
            }
            if (conn.requireAuthBeforeProcessing && !isVaultUnlocked) {
                return@withContext FarGallerySyncSummary(
                    requiresAuth = true,
                    message = "Unlock SIM Service first to process Far Gallery imports"
                )
            }

            val rootDoc = resolveTreeDocument(conn.treeUri)
            if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
                val msg = "Folder permission lost or folder unavailable. Reauthorize the Far Gallery folder."
                farGalleryDao.updateConnection(
                    conn.copy(
                        status = FarGalleryConnectionEntity.STATUS_PERMISSION_LOST,
                        lastError = msg,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                maybeNotify(conn, "Far Gallery attention needed", msg)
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
            collectEligibleDocuments(rootDoc, conn, depth = 0, out = candidates)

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

                val mime = resolveMime(doc, docName)
                val shaHex = computeStreamSha256(doc.uri)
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

                val importResult = importSingleDocumentCopyAndEncrypt(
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
                maybeNotify(conn, "Far Gallery Sync", summaryText)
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

    private suspend fun importSingleDocumentCopyAndEncrypt(
        doc: DocumentFile,
        docName: String,
        mime: String,
        docSize: Long,
        docModified: Long,
        shaHex: String,
        conn: FarGalleryConnectionEntity,
        farDirId: Long
    ): VaultMediaItem? {
        val rawName = if (conn.preserveFilenames) {
            docName.replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_").trim()
        } else {
            val ext = FileFormatHelper.extensionOf(docName).ifBlank { "bin" }
            "FG_${System.currentTimeMillis() % 1_000_000}.$ext"
        }
        val finalName = directoryRepository.resolveUniqueFileName(farDirId, rawName)
        val ext = FileFormatHelper.extensionOf(finalName).ifBlank { "vblob" }
        val blobFile = VaultBlobUri.createNewBlobFile(context, ext)

        var tempSanitizeFile: File? = null
        return try {
            val writtenPlain: Long
            var width = 0
            var height = 0

            if (conn.stripExifOnImport && mime.startsWith("image/jpeg", ignoreCase = true)) {
                val tmp = File.createTempFile("fg_exif_", ".jpg", context.cacheDir)
                tempSanitizeFile = tmp
                context.contentResolver.openInputStream(doc.uri)?.use { inp ->
                    tmp.outputStream().use { out -> inp.copyTo(out) }
                } ?: return null
                ExifSanitizer.sanitizePhotoFile(tmp)
                writtenPlain = FileInputStream(tmp).use { inp ->
                    MasterVaultCipher.encryptStream(inp, blobFile, tmp.length())
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tmp.absolutePath, bounds)
                width = bounds.outWidth.coerceAtLeast(0)
                height = bounds.outHeight.coerceAtLeast(0)
            } else {
                writtenPlain = context.contentResolver.openInputStream(doc.uri)?.use { inp ->
                    MasterVaultCipher.encryptStream(inp, blobFile, docSize.takeIf { it > 0L })
                } ?: -1L
            }

            val header = MasterVaultCipher.readHeader(blobFile)
            val valid = header != null &&
                writtenPlain > 0L &&
                header.plaintextLength == writtenPlain &&
                (docSize <= 0L || conn.stripExifOnImport || writtenPlain == docSize)

            if (!valid) {
                blobFile.delete()
                return null
            }

            val vblobUri = VaultBlobUri.toUriString(blobFile.name)
            val mediaType = MediaType.fromMimeType(mime)
            val meta = if (mediaType == MediaType.VIDEO || mediaType == MediaType.AUDIO) {
                thumbnailGenerator.extractMetadata(vblobUri)
            } else null

            val timestamp = if (conn.preserveMetadata && docModified > 0L) docModified else System.currentTimeMillis()
            val item = VaultMediaItem(
                uriString = vblobUri,
                originalPathOrUri = doc.uri.toString(),
                originalDirectory = "Far Gallery",
                fileName = finalName,
                mimeType = mime,
                mediaType = mediaType.name,
                fileSizeBytes = writtenPlain,
                durationMs = meta?.durationMs ?: 0L,
                dateAdded = timestamp,
                width = meta?.width ?: width,
                height = meta?.height ?: height,
                folderName = FAR_GALLERY_FOLDER,
                directoryId = farDirId,
                sourceId = FAR_GALLERY_SOURCE_ID,
                tagsCsv = "far_gallery",
                isEncryptedInternal = true,
                contentSha256 = shaHex
            )
            val newId = mediaDao.insert(item)
            mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(mediaId = newId, albumFolderName = FAR_GALLERY_FOLDER))
            item.copy(id = newId)
        } catch (e: Exception) {
            DiagLog.e("far_gallery", "Failed importing ${doc.name}", e)
            runCatching { blobFile.delete() }
            null
        } finally {
            tempSanitizeFile?.let { f ->
                runCatching { f.writeBytes(ByteArray(0)) }
                runCatching { f.delete() }
            }
        }
    }

    private fun resolveTreeDocument(treeUriStr: String): DocumentFile? {
        val uri = runCatching { Uri.parse(treeUriStr) }.getOrNull() ?: return null
        if (uri.scheme == "file") {
            val path = uri.path ?: return null
            val dir = File(path)
            return if (dir.exists() && dir.isDirectory) DocumentFile.fromFile(dir) else null
        }
        if (uri.scheme == "content") {
            val persisted = context.contentResolver.persistedUriPermissions
                .any { it.isReadPermission && it.uri == uri }
            if (!persisted) {
                // Verify direct read access in case provider holds runtime URI permission
                val doc = DocumentFile.fromTreeUri(context, uri)
                if (doc == null || !doc.canRead()) return null
                return doc
            }
        }
        return DocumentFile.fromTreeUri(context, uri)
    }

    private fun collectEligibleDocuments(
        dir: DocumentFile,
        conn: FarGalleryConnectionEntity,
        depth: Int,
        out: MutableList<DocumentFile>
    ) {
        if (depth > MAX_SCAN_DEPTH) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            val name = child.name.orEmpty()
            if (name.startsWith(".")) continue
            if (child.isDirectory) {
                collectEligibleDocuments(child, conn, depth + 1, out)
            } else if (child.isFile && child.canRead()) {
                val mime = resolveMime(child, name)
                val kind = FileFormatHelper.classifyFileName(name, mime)
                val eligible = when {
                    kind == FileKind.IMAGE -> conn.autoImportPhotos
                    kind == FileKind.VIDEO -> conn.autoImportVideos
                    kind == FileKind.AUDIO -> conn.autoImportAudio
                    else -> conn.autoImportDocuments
                }
                if (eligible) out.add(child)
            }
        }
    }

    private fun resolveMime(doc: DocumentFile, name: String): String {
        val reported = doc.type?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
        if (reported != null) return reported
        val ext = FileFormatHelper.extensionOf(name)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            else -> "application/octet-stream"
        }
    }

    private fun computeStreamSha256(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { inp ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }.getOrNull()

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

    private fun resolveTreeDisplayName(uri: Uri): String {
        val docName = runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
        val tail = docName?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
        return if (!tail.isNullOrBlank()) "Far Gallery ($tail)" else "Far Gallery Folder"
    }

    private fun maybeNotify(conn: FarGalleryConnectionEntity, title: String, message: String) {
        if (!conn.notifyOnSyncResult) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(NOTIF_CHANNEL_ID, "Far Gallery Sync", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIF_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NOTIF_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIF_ID, notification)
    }
}
