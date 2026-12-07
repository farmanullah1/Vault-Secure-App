package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.data.db.VaultDatabase
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.repository.VaultRepository
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.ExifSanitizer
import com.example.security.PinSecurityManager
import java.util.UUID

internal object VaultShareImportHelper {
    suspend fun importSharedUri(
        context: Context,
        database: VaultDatabase,
        repository: VaultRepository,
        securityManager: PinSecurityManager,
        transferExecutor: FarGalleryTransferExecutor,
        uri: Uri,
        nameAndMime: Triple<String, String, Long>,
        stripExifPhotos: Boolean,
        normalizedFolder: String,
        isFarGalleryTarget: Boolean,
        tagsCsv: String,
        sourceIdTag: String
    ): Long? {
        val canStripInRam = stripExifPhotos &&
            nameAndMime.second.startsWith("image/jpeg", ignoreCase = true) &&
            nameAndMime.third in 0L..FarGalleryTransferExecutor.MAX_IN_MEMORY_EXIF_BYTES
        val importedId: Long? = if (canStripInRam) {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (raw != null) {
                val cleanBytes = ExifSanitizer.sanitizeJpegBytesInMemory(raw)
                val shaHex = transferExecutor.computeSha256(cleanBytes)
                val newId = repository.saveInternalVaultBytes(
                    fileName = nameAndMime.first,
                    mimeType = nameAndMime.second,
                    bytes = cleanBytes,
                    folderName = normalizedFolder,
                    originDir = if (isFarGalleryTarget) "Far-Gallery" else "Shared Into Vault",
                    tagsCsv = tagsCsv
                )
                database.mediaDao().getMediaById(newId)?.let { saved ->
                    database.mediaDao().update(saved.copy(sourceId = sourceIdTag, contentSha256 = shaHex))
                }
                newId
            } else null
        } else if (securityManager.preferEncryptedInternalVault) {
            repository.encryptedStorage.importUriToEncryptedBlob(
                sourceUri = uri,
                fileName = nameAndMime.first,
                mimeType = nameAndMime.second,
                sourceSize = nameAndMime.third,
                directoryGuess = if (isFarGalleryTarget) "Far-Gallery" else "Shared Into Vault",
                folderName = normalizedFolder
            )?.let { item ->
                val shaHex = transferExecutor.computeUriSha256(uri)
                val id = database.mediaDao().insert(
                    item.copy(
                        tagsCsv = tagsCsv,
                        sourceId = sourceIdTag,
                        contentSha256 = shaHex
                    )
                )
                repository.syncNewItemDirectoryAndAlbum(id, normalizedFolder)
                id
            }
        } else {
            null
        }

        if (importedId != null && isFarGalleryTarget) {
            val saved = database.mediaDao().getMediaById(importedId)
            if (saved != null) {
                val conn = database.farGalleryDao().getPrimaryConnection() ?: run {
                    val id = database.farGalleryDao().upsertConnection(
                        FarGalleryConnectionEntity(
                            displayName = "Far-Gallery (Share Import)",
                            connectionMethod = FarGalleryConnectionEntity.METHOD_ANDROID_SHARE,
                            targetAlbumName = FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE,
                            targetDirectoryPath = "/Far-Gallery",
                            status = FarGalleryConnectionEntity.STATUS_CONNECTED
                        )
                    )
                    database.farGalleryDao().getConnectionById(id)
                }
                if (conn != null) {
                    database.farGalleryDao().upsertSyncItem(
                        FarGallerySyncItemEntity(
                            connectionId = conn.id,
                            remoteKey = "share://$importedId/${UUID.randomUUID()}",
                            fileName = saved.fileName,
                            fileSizeBytes = saved.fileSizeBytes,
                            sourceLastModified = saved.dateAdded,
                            contentSha256 = saved.contentSha256.orEmpty(),
                            localMediaId = importedId,
                            syncState = FarGallerySyncItemEntity.STATE_IMPORTED,
                            syncedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
        return importedId
    }
}
