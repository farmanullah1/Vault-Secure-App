package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.example.data.dao.MediaDao
import com.example.data.dao.SourceDao
import com.example.data.model.MediaType
import com.example.data.model.SourceEntity
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import com.example.ui.thumbs.MediaMetadataResult
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class VaultSourceScannerDelegate(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val sourceDao: SourceDao,
    private val securityManager: PinSecurityManager,
    private val thumbnailGenerator: ThumbnailGenerator
) {

    fun getVaultFolderUri(): Uri? {
        val uriStr = securityManager.vaultFolderUri ?: return null
        return Uri.parse(uriStr)
    }

    fun setVaultFolderUri(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        securityManager.vaultFolderUri = uri.toString()
    }

    suspend fun checkNoMediaStatus(): Boolean = withContext(Dispatchers.IO) {
        val folderUri = getVaultFolderUri() ?: return@withContext false
        val dir = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false
        if (!dir.exists() || !dir.isDirectory) return@withContext false

        val existing = dir.findFile(".nomedia")
        existing != null && existing.exists()
    }

    suspend fun ensureNoMediaFile(): Boolean = withContext(Dispatchers.IO) {
        val folderUri = getVaultFolderUri() ?: return@withContext false
        val dir = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false
        if (!dir.exists() || !dir.isDirectory) return@withContext false

        val existing = dir.findFile(".nomedia")
        if (existing != null && existing.exists()) {
            return@withContext true
        }

        try {
            val newFile = dir.createFile("application/octet-stream", ".nomedia")
            if (newFile != null) {
                context.contentResolver.openOutputStream(newFile.uri)?.use { out ->
                    out.write(ByteArray(0))
                }
                return@withContext true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        false
    }

    suspend fun syncVaultFolder(): Int = withContext(Dispatchers.IO) {
        ensureDefaultSourcesInitialized()

        val folderUri = getVaultFolderUri()
        var newCount = 0

        if (folderUri != null) {
            val rootDir = DocumentFile.fromTreeUri(context, folderUri)
            if (rootDir != null && rootDir.exists() && rootDir.isDirectory) {
                val newDir = rootDir.findFile("new")
                val new2Dir = rootDir.findFile("new2")

                if (newDir != null && newDir.isDirectory) {
                    newCount += scanDirectoryInPlace(newDir, sourceId = "new")
                }
                if (new2Dir != null && new2Dir.isDirectory) {
                    newCount += scanDirectoryInPlace(new2Dir, sourceId = "new2")
                }

                newCount += scanDirectoryInPlace(rootDir, sourceId = "new")
            }
        }

        val sources = sourceDao.getAllSourcesSync()
        for (source in sources) {
            if (!source.enabled || source.treeUri.isBlank()) continue
            try {
                val sourceUri = Uri.parse(source.treeUri)
                val dir = DocumentFile.fromTreeUri(context, sourceUri)
                if (dir != null && dir.exists() && dir.isDirectory) {
                    newCount += scanDirectoryInPlace(dir, sourceId = source.label)
                }
            } catch (_: Exception) {}
        }

        newCount
    }

    private suspend fun scanDirectoryInPlace(dir: DocumentFile, sourceId: String): Int {
        val files = dir.listFiles()
        var count = 0
        var totalBytes = 0L
        var hasNoMedia = false

        for (file in files) {
            val name = file.name ?: continue
            if (name == ".nomedia") {
                hasNoMedia = true
                continue
            }
            if (file.isDirectory) continue

            totalBytes += file.length()
            val uriStr = file.uri.toString()
            val existing = mediaDao.getMediaByUri(uriStr)

            if (existing == null) {
                val mime = file.type ?: getMimeTypeFromExtension(name)
                val type = MediaType.fromMimeType(mime)

                val metadata = if (type == MediaType.VIDEO || type == MediaType.AUDIO) {
                    thumbnailGenerator.extractMetadata(uriStr)
                } else {
                    MediaMetadataResult()
                }

                val item = VaultMediaItem(
                    uriString = uriStr,
                    originalPathOrUri = "",
                    originalDirectory = dir.name ?: sourceId,
                    fileName = name,
                    mimeType = mime,
                    mediaType = type.name,
                    fileSizeBytes = file.length(),
                    durationMs = metadata.durationMs,
                    width = metadata.width,
                    height = metadata.height,
                    dateAdded = file.lastModified(),
                    sourceId = sourceId,
                    folderName = dir.name ?: "Default"
                )
                mediaDao.insert(item)
                count++
            } else if (existing.durationMs <= 0L && (existing.mediaType == "VIDEO" || existing.mediaType == "AUDIO")) {
                val metadata = thumbnailGenerator.extractMetadata(uriStr)
                if (metadata.durationMs > 0L) {
                    mediaDao.update(existing.copy(durationMs = metadata.durationMs, width = metadata.width, height = metadata.height))
                }
            }
        }

        val hideState = if (hasNoMedia) SourceEntity.HIDE_STATE_PRESENT else SourceEntity.HIDE_STATE_ABSENT
        sourceDao.updateHideState(sourceId, hideState)
        val totalCountInSource = mediaDao.countBySource(sourceId)
        val totalBytesInSource = mediaDao.totalBytesBySource(sourceId)
        sourceDao.updateStats(sourceId, totalCountInSource, totalBytesInSource, System.currentTimeMillis())

        return count
    }

    private suspend fun ensureDefaultSourcesInitialized() {
        val existing = sourceDao.getAllSourcesSync()
        if (existing.isEmpty()) {
            val folderUri = getVaultFolderUri()?.toString() ?: ""
            sourceDao.insert(
                SourceEntity(
                    label = SourceEntity.DEFAULT_SOURCE_NEW,
                    folderName = SourceEntity.DEFAULT_SOURCE_NEW,
                    treeUri = folderUri,
                    enabled = true
                )
            )
            sourceDao.insert(
                SourceEntity(
                    label = SourceEntity.DEFAULT_SOURCE_NEW2,
                    folderName = SourceEntity.DEFAULT_SOURCE_NEW2,
                    treeUri = "",
                    enabled = true
                )
            )
        }
    }

    suspend fun addSource(label: String, treeUri: String, folderName: String): Long = withContext(Dispatchers.IO) {
        val entity = SourceEntity(label = label, treeUri = treeUri, folderName = folderName, enabled = true)
        sourceDao.insert(entity)
    }

    suspend fun setSourceEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        sourceDao.setEnabled(id, enabled)
    }

    suspend fun removeSource(source: SourceEntity) = withContext(Dispatchers.IO) {
        sourceDao.delete(source)
    }

    private fun getMimeTypeFromExtension(name: String): String {
        val extension = MimeTypeMap.getFileExtensionFromUrl(name)
        if (!extension.isNullOrEmpty()) {
            val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
            if (type != null) return type
        }
        return "application/octet-stream"
    }
}
