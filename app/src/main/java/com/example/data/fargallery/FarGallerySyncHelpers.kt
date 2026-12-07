package com.example.data.fargallery

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.MainActivity
import com.example.R
import com.example.core.DiagLog
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest

internal object FarGallerySyncHelpers {
    private const val MAX_SCAN_DEPTH = 5
    private const val MAX_IN_MEMORY_EXIF_BYTES = 32L * 1024L * 1024L // 32 MB RAM guard
    private const val NOTIF_CHANNEL_ID = "far_gallery_sync"
    private const val NOTIF_ID = 44031

    suspend fun importSingleDocumentCopyAndEncrypt(
        context: Context,
        mediaDao: MediaDao,
        mediaAlbumRefDao: MediaAlbumRefDao,
        directoryRepository: VaultDirectoryRepository,
        thumbnailGenerator: ThumbnailGenerator,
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

        return try {
            val writtenPlain: Long
            var width = 0
            var height = 0

            val canSanitizeInRam = conn.stripExifOnImport &&
                mime.startsWith("image/jpeg", ignoreCase = true) &&
                docSize in 0L..MAX_IN_MEMORY_EXIF_BYTES

            if (canSanitizeInRam) {
                val rawBytes = context.contentResolver.openInputStream(doc.uri)?.use { it.readBytes() }
                    ?: return null
                val cleanBytes = ExifSanitizer.sanitizeJpegBytesInMemory(rawBytes)
                val bounds = ExifSanitizer.readImageBounds(cleanBytes)
                width = bounds.first
                height = bounds.second
                writtenPlain = ByteArrayInputStream(cleanBytes).use { inp ->
                    MasterVaultCipher.encryptStream(inp, blobFile, cleanBytes.size.toLong())
                }
            } else {
                writtenPlain = context.contentResolver.openInputStream(doc.uri)?.use { inp ->
                    MasterVaultCipher.encryptStream(inp, blobFile, docSize.takeIf { it > 0L })
                } ?: -1L
            }

            val header = MasterVaultCipher.readHeader(blobFile)
            val valid = header != null &&
                writtenPlain > 0L &&
                header.plaintextLength == writtenPlain &&
                (docSize <= 0L || canSanitizeInRam || writtenPlain == docSize)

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
                originalDirectory = "Far-Gallery",
                fileName = finalName,
                mimeType = mime,
                mediaType = mediaType.name,
                fileSizeBytes = writtenPlain,
                durationMs = meta?.durationMs ?: 0L,
                dateAdded = timestamp,
                width = meta?.width ?: width,
                height = meta?.height ?: height,
                folderName = FarGallerySyncRepository.FAR_GALLERY_FOLDER,
                directoryId = farDirId,
                sourceId = FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID,
                tagsCsv = "far_gallery",
                isEncryptedInternal = true,
                contentSha256 = shaHex
            )
            val newId = mediaDao.insert(item)
            mediaAlbumRefDao.insert(
                VaultMediaAlbumCrossRef(mediaId = newId, albumFolderName = FarGallerySyncRepository.FAR_GALLERY_FOLDER)
            )
            item.copy(id = newId)
        } catch (e: Exception) {
            DiagLog.e("far_gallery", "Failed importing ${doc.name}", e)
            runCatching { blobFile.delete() }
            null
        }
    }

    fun resolveTreeDocument(context: Context, treeUriStr: String): DocumentFile? {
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
                val doc = DocumentFile.fromTreeUri(context, uri)
                if (doc == null || !doc.canRead()) return null
                return doc
            }
        }
        return DocumentFile.fromTreeUri(context, uri)
    }

    fun collectEligibleDocuments(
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
                val eligible = when (kind) {
                    FileKind.IMAGE -> conn.autoImportPhotos
                    FileKind.VIDEO -> conn.autoImportVideos
                    FileKind.AUDIO -> conn.autoImportAudio
                    else -> conn.autoImportDocuments
                }
                if (eligible) out.add(child)
            }
        }
    }

    fun resolveMime(doc: DocumentFile, name: String): String {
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

    fun computeStreamSha256(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { inp ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
            digest.digest().joinToString("") { "%02x".format(java.util.Locale.US, it) }
        }
    }.getOrNull()

    fun resolveTreeDisplayName(context: Context, uri: Uri): String {
        val docName = runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
        val tail = docName?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
        return if (!tail.isNullOrBlank()) "Far-Gallery ($tail)" else "Far-Gallery Folder"
    }

    fun maybeNotify(context: Context, conn: FarGalleryConnectionEntity, title: String, message: String) {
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
                NotificationChannel(NOTIF_CHANNEL_ID, "Far-Gallery Sync", NotificationManager.IMPORTANCE_LOW)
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
            .setSmallIcon(R.drawable.ic_stat_sim_service)
            .setContentTitle(title)
            .setContentText(message)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching { nm.notify(NOTIF_ID, notification) }
    }
}
