package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID

data class PendingShareImport(
    val uris: List<Uri> = emptyList(),
    val sharedText: String? = null,
    val sharedSubject: String? = null,
    val mimeType: String = "*/*",
    val isFarGalleryTransfer: Boolean = false,
    val transferId: String = "",
    val itemIds: List<String> = emptyList(),
    val protocolVersion: Int = 0,
    val destinationFolder: String = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE
) {
    val totalCount: Int get() = uris.size + if (!sharedText.isNullOrBlank()) 1 else 0
}

data class FarGalleryTransferUiState(
    val transferId: String,
    val protocolVersion: Int,
    val totalCount: Int,
    val itemIds: List<String>,
    val isTransferring: Boolean = false,
    val currentIndex: Int = 0,
    val currentFileName: String = "",
    val stageLabel: String = "Ready to encrypt & verify"
)

data class FarGalleryTransferOutcome(
    val transferId: String,
    val protocolVersion: Int,
    val resultCode: Int,
    val results: List<FarGalleryTransferResult>
)

/** Per-item result returned by Vault to Far-Gallery after protocol import. */
data class FarGalleryTransferResult(
    val itemId: String,
    val status: String,
    val sha256: String? = null,
    val sizeBytes: Long = 0,
    val errorCode: String? = null
)

/**
 * Wraps an [InputStream] to compute a SHA-256 digest of all bytes read,
 * without writing plaintext to disk.
 */
private class DigestInputStream(
    private val inner: InputStream,
    private val digest: MessageDigest
) : InputStream() {
    override fun read(): Int {
        val b = inner.read()
        if (b != -1) digest.update(b.toByte())
        return b
    }

    override fun read(buffer: ByteArray, offset: Int, count: Int): Int {
        val n = inner.read(buffer, offset, count)
        if (n > 0) digest.update(buffer, offset, n)
        return n
    }

    override fun available(): Int = inner.available()
    override fun close() = inner.close()
}

internal class FarGalleryTransferExecutor(
    private val context: Context,
    private val database: VaultDatabase,
    private val repository: VaultRepository
) {
    companion object {
        const val MAX_IN_MEMORY_EXIF_BYTES = 32L * 1024L * 1024L
    }

    suspend fun ensureFarGalleryDirectory(): Long {
        val dirRepo = repository.directoryRepository ?: return 1L
        return withContext(Dispatchers.IO) {
            dirRepo.getOrCreatePath(
                "/Far-Gallery",
                virtualKind = VaultDirectoryEntity.KIND_FAR_GALLERY
            ).id
        }
    }

    suspend fun ensureFarGalleryAlbum() {
        val albumDao = database.albumDao()
        withContext(Dispatchers.IO) {
            if (albumDao.getAlbum(FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE) == null) {
                albumDao.upsert(
                    VaultAlbumEntity(
                        folderName = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE,
                        iconKey = "folder",
                        accentHex = 0xFF6366F1L,
                        isPinned = true,
                        description = "Imported encrypted media from Far-Gallery"
                    )
                )
            }
        }
    }

    suspend fun importSingleFarGalleryUri(
        uri: Uri,
        transferId: String,
        itemId: String,
        fallbackMime: String,
        stripExifPhotos: Boolean,
        targetFolder: String,
        tagsCsv: String,
        sourceIdTag: String,
        farDirId: Long
    ): FarGalleryTransferResult {
        if (uri.scheme != "content") {
            return FarGalleryTransferResult(
                itemId = itemId,
                status = FarGalleryIntegrationContract.STATUS_INVALID_URI,
                errorCode = FarGalleryIntegrationContract.ERROR_NON_CONTENT_URI
            )
        }

        val transferKey = if (transferId.isNotBlank()) "fg_tx://$transferId/$itemId" else ""
        if (transferId.isNotBlank()) {
            val prevSync = database.farGalleryDao().getSyncItemByTransferAndKey(transferId, transferKey)
            val prevMedia = prevSync?.localMediaId?.let { database.mediaDao().getMediaById(it) }
            if (prevSync != null &&
                prevSync.syncState == FarGallerySyncItemEntity.STATE_IMPORTED &&
                prevMedia != null &&
                !prevMedia.isTrash
            ) {
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_DUPLICATE_REUSED,
                    sha256 = prevMedia.contentSha256 ?: prevSync.contentSha256,
                    sizeBytes = prevMedia.fileSizeBytes
                )
            }
        }

        val (rawDisplayName, mime, metaSize) = resolveSharedMeta(uri, fallbackMime)
        val cleanDisplayName = rawDisplayName.replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_").trim().ifBlank {
            "fg_${System.currentTimeMillis() % 100000}.bin"
        }
        val uniqueFileName = repository.directoryRepository?.resolveUniqueFileName(farDirId, cleanDisplayName)
            ?: cleanDisplayName
        val ext = uniqueFileName.substringAfterLast('.', "").takeIf { it.isNotBlank() }
            ?: android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            ?: "vblob"
        val blobFile = VaultBlobUri.createNewBlobFile(context, ext)

        var writtenPlain = -1L
        var shaHex: String? = null
        var width = 0
        var height = 0

        try {
            val openedStream = try {
                context.contentResolver.openInputStream(uri)
            } catch (se: SecurityException) {
                runCatching { blobFile.delete() }
                DiagLog.e("far_gallery_protocol", "Permission denied opening shared URI", se)
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_READ_FAILED,
                    sizeBytes = metaSize,
                    errorCode = "READ_PERMISSION_DENIED"
                )
            } catch (fnf: FileNotFoundException) {
                runCatching { blobFile.delete() }
                DiagLog.e("far_gallery_protocol", "Source URI not found", fnf)
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_READ_FAILED,
                    sizeBytes = metaSize,
                    errorCode = "SOURCE_NOT_FOUND"
                )
            }

            if (openedStream == null) {
                runCatching { blobFile.delete() }
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_READ_FAILED,
                    sizeBytes = metaSize,
                    errorCode = "NULL_INPUT_STREAM"
                )
            }

            val canStripInRam = stripExifPhotos &&
                mime.startsWith("image/jpeg", ignoreCase = true) &&
                metaSize in 0L..MAX_IN_MEMORY_EXIF_BYTES

            if (canStripInRam) {
                val rawBytes = try {
                    openedStream.use { it.readBytes() }
                } catch (ioe: IOException) {
                    runCatching { blobFile.delete() }
                    DiagLog.e("far_gallery_protocol", "Failed reading JPEG stream", ioe)
                    return FarGalleryTransferResult(
                        itemId = itemId,
                        status = FarGalleryIntegrationContract.STATUS_READ_FAILED,
                        sizeBytes = metaSize,
                        errorCode = "SOURCE_READ_IO_ERROR"
                    )
                }
                val cleanBytes = ExifSanitizer.sanitizeJpegBytesInMemory(rawBytes)
                val bounds = ExifSanitizer.readImageBounds(cleanBytes)
                width = bounds.first
                height = bounds.second
                shaHex = computeSha256(cleanBytes)
                writtenPlain = ByteArrayInputStream(cleanBytes).use { inp ->
                    MasterVaultCipher.encryptStream(inp, blobFile, cleanBytes.size.toLong())
                }
            } else {
                openedStream.use { input ->
                    val digest = MessageDigest.getInstance("SHA-256")
                    val digestInput = DigestInputStream(input, digest)
                    writtenPlain = MasterVaultCipher.encryptStream(
                        digestInput,
                        blobFile,
                        metaSize.takeIf { it > 0L }
                    )
                    shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                }
            }

            val header = MasterVaultCipher.readHeader(blobFile)
            if (header == null || writtenPlain <= 0L || header.plaintextLength != writtenPlain) {
                runCatching { blobFile.delete() }
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_VERIFY_FAILED,
                    sha256 = shaHex,
                    sizeBytes = writtenPlain.coerceAtLeast(0L),
                    errorCode = "HEADER_MISMATCH"
                )
            }

            val verifyDigest = MessageDigest.getInstance("SHA-256")
            var pos = 0L
            val buf = ByteArray(64 * 1024)
            while (pos < header.plaintextLength) {
                val n = MasterVaultCipher.readSlice(blobFile, pos, buf, 0, buf.size)
                if (n <= 0) break
                verifyDigest.update(buf, 0, n)
                pos += n
            }
            val verifySha = verifyDigest.digest().joinToString("") { "%02x".format(it) }
            if (pos != header.plaintextLength || verifySha != shaHex) {
                runCatching { blobFile.delete() }
                return FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_VERIFY_FAILED,
                    sha256 = shaHex,
                    sizeBytes = writtenPlain.coerceAtLeast(0L),
                    errorCode = "HASH_MISMATCH"
                )
            }

            return commitImportedFarGalleryItem(
                uri = uri,
                transferId = transferId,
                itemId = itemId,
                transferKey = transferKey,
                uniqueFileName = uniqueFileName,
                mime = mime,
                width = width,
                height = height,
                writtenPlain = writtenPlain,
                shaHex = shaHex,
                targetFolder = targetFolder,
                tagsCsv = tagsCsv,
                sourceIdTag = sourceIdTag,
                farDirId = farDirId,
                blobFile = blobFile
            )
        } catch (e: Exception) {
            runCatching { blobFile.delete() }
            DiagLog.e("far_gallery_protocol", "Encryption failed during transfer", e)
            return FarGalleryTransferResult(
                itemId = itemId,
                status = FarGalleryIntegrationContract.STATUS_ENCRYPTION_FAILED,
                sizeBytes = metaSize,
                errorCode = e.javaClass.simpleName
            )
        }
    }

    private suspend fun commitImportedFarGalleryItem(
        uri: Uri,
        transferId: String,
        itemId: String,
        transferKey: String,
        uniqueFileName: String,
        mime: String,
        width: Int,
        height: Int,
        writtenPlain: Long,
        shaHex: String?,
        targetFolder: String,
        tagsCsv: String,
        sourceIdTag: String,
        farDirId: Long,
        blobFile: java.io.File
    ): FarGalleryTransferResult {
        return try {
            val existing = shaHex?.let { database.mediaDao().findActiveBySha256(it) }
            val conn = ensureProtocolConnection()
            if (existing != null) {
                runCatching { blobFile.delete() }
                repository.syncNewItemDirectoryAndAlbum(existing.id, targetFolder)
                database.mediaAlbumRefDao().insert(VaultMediaAlbumCrossRef(existing.id, targetFolder))
                if (conn != null) {
                    val remoteKey = transferKey.ifBlank { "fargallery://${existing.id}/${UUID.randomUUID()}" }
                    database.farGalleryDao().upsertSyncItem(
                        FarGallerySyncItemEntity(
                            connectionId = conn.id,
                            remoteKey = remoteKey,
                            fileName = existing.fileName,
                            fileSizeBytes = existing.fileSizeBytes,
                            sourceLastModified = existing.dateAdded,
                            contentSha256 = shaHex.orEmpty(),
                            localMediaId = existing.id,
                            syncState = FarGallerySyncItemEntity.STATE_SKIPPED_DUPLICATE,
                            syncedAt = System.currentTimeMillis(),
                            transferId = transferId
                        )
                    )
                }
                FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_DUPLICATE_REUSED,
                    sha256 = shaHex,
                    sizeBytes = existing.fileSizeBytes
                )
            } else {
                val vblobUri = VaultBlobUri.toUriString(blobFile.name)
                val mediaType = MediaType.fromMimeType(mime)
                val item = VaultMediaItem(
                    uriString = vblobUri,
                    originalPathOrUri = uri.toString(),
                    originalDirectory = "Far-Gallery",
                    fileName = uniqueFileName,
                    mimeType = mime,
                    mediaType = mediaType.name,
                    fileSizeBytes = writtenPlain.coerceAtLeast(0L),
                    dateAdded = System.currentTimeMillis(),
                    width = width,
                    height = height,
                    folderName = targetFolder,
                    directoryId = farDirId,
                    sourceId = sourceIdTag,
                    tagsCsv = tagsCsv,
                    isEncryptedInternal = true,
                    contentSha256 = shaHex
                )
                val mediaId = database.mediaDao().insert(item)
                database.mediaAlbumRefDao().insert(VaultMediaAlbumCrossRef(mediaId, targetFolder))
                if (conn != null) {
                    val remoteKey = transferKey.ifBlank { "fargallery://$mediaId/${UUID.randomUUID()}" }
                    database.farGalleryDao().upsertSyncItem(
                        FarGallerySyncItemEntity(
                            connectionId = conn.id,
                            remoteKey = remoteKey,
                            fileName = uniqueFileName,
                            fileSizeBytes = writtenPlain.coerceAtLeast(0L),
                            sourceLastModified = item.dateAdded,
                            contentSha256 = shaHex.orEmpty(),
                            localMediaId = mediaId,
                            syncState = FarGallerySyncItemEntity.STATE_IMPORTED,
                            syncedAt = System.currentTimeMillis(),
                            transferId = transferId
                        )
                    )
                }
                FarGalleryTransferResult(
                    itemId = itemId,
                    status = FarGalleryIntegrationContract.STATUS_VERIFIED,
                    sha256 = shaHex,
                    sizeBytes = writtenPlain.coerceAtLeast(0L)
                )
            }
        } catch (dbEx: Exception) {
            runCatching { blobFile.delete() }
            DiagLog.e("far_gallery_protocol", "Database commit failed during transfer", dbEx)
            FarGalleryTransferResult(
                itemId = itemId,
                status = FarGalleryIntegrationContract.STATUS_DATABASE_FAILED,
                sha256 = shaHex,
                sizeBytes = writtenPlain.coerceAtLeast(0L),
                errorCode = dbEx.javaClass.simpleName
            )
        }
    }

    private suspend fun ensureProtocolConnection(): FarGalleryConnectionEntity? {
        return database.farGalleryDao().getPrimaryConnection() ?: run {
            val id = database.farGalleryDao().upsertConnection(
                FarGalleryConnectionEntity(
                    displayName = "Far-Gallery (Protocol Import)",
                    connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                    targetAlbumName = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE,
                    targetDirectoryPath = FarGallerySyncRepository.FAR_GALLERY_VIRTUAL_PATH,
                    status = FarGalleryConnectionEntity.STATUS_CONNECTED
                )
            )
            database.farGalleryDao().getConnectionById(id)
        }
    }

    fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    fun computeUriSha256(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { inp ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }.getOrNull()

    fun resolveSharedMeta(uri: Uri, fallbackMime: String): Triple<String, String, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameCol = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameCol != -1) name = c.getString(nameCol)
                    if (sizeCol != -1) size = c.getLong(sizeCol)
                }
            }
        }
        val mime = context.contentResolver.getType(uri) ?: fallbackMime.takeIf { it != "*/*" } ?: "application/octet-stream"
        val cleanName = name?.takeIf { it.isNotBlank() } ?: run {
            val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
            "shared_${System.currentTimeMillis() % 100000}.$ext"
        }
        return Triple(cleanName, mime, size)
    }
}
