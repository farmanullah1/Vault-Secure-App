package com.example.data.files

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.data.health.StorageBreakdown
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.DirectoryStats
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory

enum class FileKind(val shortLabel: String) {
    IMAGE("IMG"),
    VIDEO("VID"),
    AUDIO("AUD"),
    PDF("PDF"),
    TEXT("TXT"),
    MARKDOWN("MD"),
    JSON("JSON"),
    XML("XML"),
    CSV("CSV"),
    ZIP("ZIP"),
    ARCHIVE_OTHER("ARC"),
    APK("APK"),
    OFFICE_DOC("DOC"),
    NOTE("NOTE"),
    OTHER("FILE")
}

data class ApkPackageMetadata(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val appLabel: String,
    val minSdk: Int?,
    val targetSdk: Int?,
    val permissionsCount: Int
)

data class PdfQuickProperties(
    val pageCount: Int,
    val firstPageWidthPt: Int,
    val firstPageHeightPt: Int
)

data class DetailedStorageAnalysis(
    val breakdown: StorageBreakdown,
    val documentsBytes: Long,
    val archivesBytes: Long,
    val apkBytes: Long,
    val farGalleryBytes: Long,
    val farGalleryItemCount: Int,
    val otherBytes: Long,
    val largestFiles: List<VaultMediaItem>,
    val largestDirectories: List<Pair<VaultDirectoryEntity, DirectoryStats>>,
    val largeFileCount: Int
)

object FileFormatHelper {

    const val DEFAULT_LARGE_FILE_BYTES = 10L * 1024L * 1024L

    fun extensionOf(fileName: String): String {
        val idx = fileName.lastIndexOf('.')
        if (idx <= 0 || idx == fileName.lastIndex) return ""
        return fileName.substring(idx + 1).lowercase()
    }

    fun classify(item: VaultMediaItem): FileKind {
        if (item.uriString.startsWith("note://", ignoreCase = true) || item.mediaType == MediaType.NOTE.name) {
            return FileKind.NOTE
        }
        return classifyFileName(item.fileName, item.mimeType, item.mediaType)
    }

    fun classifyFileName(
        fileName: String,
        mimeType: String,
        mediaTypeHint: String? = null
    ): FileKind {
        val ext = extensionOf(fileName)
        val mime = mimeType.lowercase()
        return when {
            ext == "pdf" || mime == "application/pdf" -> FileKind.PDF
            ext == "zip" || mime == "application/zip" || mime == "application/x-zip-compressed" -> FileKind.ZIP
            ext in setOf("rar", "7z", "tar", "gz", "tgz", "bz2", "xz") ||
                mime.contains("rar") || mime.contains("7z") -> FileKind.ARCHIVE_OTHER
            ext == "apk" || mime == "application/vnd.android.package-archive" -> FileKind.APK
            ext == "json" || mime == "application/json" -> FileKind.JSON
            ext == "csv" || ext == "tsv" || mime == "text/csv" -> FileKind.CSV
            ext in setOf("xml", "svg") || mime == "text/xml" || mime == "application/xml" -> FileKind.XML
            ext in setOf("md", "markdown") || mime == "text/markdown" -> FileKind.MARKDOWN
            ext in setOf("txt", "log", "ini", "conf", "cfg", "properties", "yaml", "yml") ||
                mime.startsWith("text/plain") -> FileKind.TEXT
            ext in setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf") ||
                mime.contains("word") || mime.contains("excel") || mime.contains("sheet") ||
                mime.contains("powerpoint") || mime.contains("presentation") || mime.contains("opendocument") -> FileKind.OFFICE_DOC
            mime.startsWith("image/") || mediaTypeHint == MediaType.PHOTO.name -> FileKind.IMAGE
            mime.startsWith("video/") || mediaTypeHint == MediaType.VIDEO.name -> FileKind.VIDEO
            mime.startsWith("audio/") || mediaTypeHint == MediaType.AUDIO.name -> FileKind.AUDIO
            mime.startsWith("text/") -> FileKind.TEXT
            else -> FileKind.OTHER
        }
    }

    fun isTextEditable(kind: FileKind): Boolean {
        return kind == FileKind.TEXT ||
            kind == FileKind.MARKDOWN ||
            kind == FileKind.JSON ||
            kind == FileKind.XML ||
            kind == FileKind.CSV ||
            kind == FileKind.NOTE
    }

    fun isDocumentCategory(item: VaultMediaItem): Boolean {
        val kind = classify(item)
        return kind == FileKind.PDF ||
            kind == FileKind.TEXT ||
            kind == FileKind.MARKDOWN ||
            kind == FileKind.JSON ||
            kind == FileKind.XML ||
            kind == FileKind.CSV ||
            kind == FileKind.OFFICE_DOC ||
            kind == FileKind.NOTE ||
            item.mediaType == MediaType.DOCUMENT.name ||
            item.mediaType == MediaType.NOTE.name
    }

    fun isArchiveCategory(item: VaultMediaItem): Boolean {
        val kind = classify(item)
        return kind == FileKind.ZIP || kind == FileKind.ARCHIVE_OTHER
    }

    fun isApkCategory(item: VaultMediaItem): Boolean = classify(item) == FileKind.APK

    fun formatPrettyJson(raw: String): Pair<String, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "" to "Empty JSON"
        return try {
            val tokener = JSONTokener(trimmed).nextValue()
            when (tokener) {
                is JSONObject -> tokener.toString(2) to null
                is JSONArray -> tokener.toString(2) to null
                else -> raw to "Top-level JSON must be an object or array"
            }
        } catch (e: Exception) {
            raw to (e.message ?: "Invalid JSON syntax")
        }
    }

    fun validateXmlWellFormed(raw: String): Pair<Boolean, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false to "Empty XML document"
        return try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                isExpandEntityReferences = false
            }
            val builder = factory.newDocumentBuilder()
            builder.setErrorHandler(null)
            builder.parse(InputSource(StringReader(trimmed)))
            true to null
        } catch (e: Exception) {
            false to (e.message ?: "Malformed XML")
        }
    }

    fun parseCsvRows(raw: String, maxRows: Int = 500): List<List<String>> {
        if (raw.isEmpty()) return emptyList()
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < raw.length && rows.size < maxRows) {
            val ch = raw[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < raw.length && raw[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(cell.toString())
                    cell.setLength(0)
                }
                ch == '\r' -> {
                    // Wait for \n or commit if lone \r
                    if (i + 1 >= raw.length || raw[i + 1] != '\n') {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString())
                    cell.setLength(0)
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if ((cell.isNotEmpty() || currentRow.isNotEmpty()) && rows.size < maxRows) {
            currentRow.add(cell.toString())
            rows.add(currentRow)
        }
        return rows
    }

    suspend fun inspectApkMetadata(context: Context, item: VaultMediaItem): ApkPackageMetadata? =
        withContext(Dispatchers.IO) {
            if (!isApkCategory(item)) return@withContext null
            var tempFile: File? = null
            try {
                val apkPath: String = when {
                    VaultBlobUri.isVaultBlob(item.uriString) -> {
                        val blob = VaultBlobUri.resolveFile(context, item.uriString) ?: return@withContext null
                        if (!blob.exists()) return@withContext null
                        val tmp = File(EphemeralShareBridge.getShareDir(context), "apk_meta_${UUID.randomUUID()}.apk")
                        tempFile = tmp
                        val header = MasterVaultCipher.readHeader(blob) ?: return@withContext null
                        tmp.outputStream().use { out ->
                            val buf = ByteArray(MasterVaultCipher.CHUNK_SIZE)
                            var pos = 0L
                            while (pos < header.plaintextLength) {
                                val toRead = minOf(buf.size.toLong(), header.plaintextLength - pos).toInt()
                                val read = MasterVaultCipher.readSlice(blob, pos, buf, 0, toRead)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                pos += read
                            }
                        }
                        tmp.absolutePath
                    }
                    else -> {
                        val uri = Uri.parse(item.uriString)
                        val uriPath = uri.path
                        if (uri.scheme == "file" && !uriPath.isNullOrBlank()) {
                            uriPath
                        } else {
                            val tmp = File(EphemeralShareBridge.getShareDir(context), "apk_meta_${UUID.randomUUID()}.apk")
                            tempFile = tmp
                            context.contentResolver.openInputStream(uri)?.use { inp ->
                                tmp.outputStream().use { out -> inp.copyTo(out) }
                            } ?: return@withContext null
                            tmp.absolutePath
                        }
                    }
                }

                val flags = PackageManager.GET_PERMISSIONS
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageArchiveInfo(
                        apkPath,
                        PackageManager.PackageInfoFlags.of(flags.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageArchiveInfo(apkPath, flags)
                } ?: return@withContext null

                val appInfo = pkgInfo.applicationInfo
                appInfo?.sourceDir = apkPath
                appInfo?.publicSourceDir = apkPath
                val label = appInfo?.let {
                    runCatching { context.packageManager.getApplicationLabel(it).toString() }.getOrNull()
                }.orEmpty().ifBlank { item.fileName.substringBeforeLast('.') }

                val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }
                val minSdkVal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion else null
                val targetSdkVal = appInfo?.targetSdkVersion

                ApkPackageMetadata(
                    packageName = pkgInfo.packageName.orEmpty(),
                    versionName = pkgInfo.versionName ?: "Unknown",
                    versionCode = verCode,
                    appLabel = label,
                    minSdk = minSdkVal,
                    targetSdk = targetSdkVal,
                    permissionsCount = pkgInfo.requestedPermissions?.size ?: 0
                )
            } catch (_: Exception) {
                null
            } finally {
                tempFile?.let {
                    runCatching { it.writeBytes(ByteArray(0)) }
                    runCatching { it.delete() }
                }
            }
        }

    suspend fun inspectPdfProperties(context: Context, item: VaultMediaItem): PdfQuickProperties? =
        withContext(Dispatchers.IO) {
            if (classify(item) != FileKind.PDF) return@withContext null
            var tempFile: File? = null
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = if (VaultBlobUri.isVaultBlob(item.uriString)) {
                    val blob = VaultBlobUri.resolveFile(context, item.uriString) ?: return@withContext null
                    val bytes = MasterVaultCipher.decryptToBytes(blob)
                    val tmp = File(EphemeralShareBridge.getShareDir(context), "pdf_prop_${UUID.randomUUID()}.pdf")
                    tempFile = tmp
                    tmp.writeBytes(bytes)
                    ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                } else {
                    context.contentResolver.openFileDescriptor(Uri.parse(item.uriString), "r")
                } ?: return@withContext null

                renderer = PdfRenderer(pfd)
                val count = renderer.pageCount
                var w = 0
                var h = 0
                if (count > 0) {
                    renderer.openPage(0).use { page ->
                        w = page.width
                        h = page.height
                    }
                }
                PdfQuickProperties(count, w, h)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
                tempFile?.let { runCatching { it.delete() } }
            }
        }

    suspend fun buildOpenWithChooserIntent(context: Context, item: VaultMediaItem): Intent? {
        val (uri, resolvedMime) = EphemeralShareBridge.prepareShareUri(context, item) ?: return null
        val mime = when {
            classify(item) == FileKind.APK -> "application/vnd.android.package-archive"
            resolvedMime.isNotBlank() -> resolvedMime
            else -> "*/*"
        }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return Intent.createChooser(viewIntent, "Open '${item.fileName}' with")
    }

    fun computeEmptyDirectories(
        dirs: List<VaultDirectoryEntity>,
        allMedia: List<VaultMediaItem>
    ): List<VaultDirectoryEntity> {
        val stats = VaultDirectoryRepository.computeDirectoryStats(dirs, allMedia)
        return dirs.filter { dir ->
            !dir.isSystemVirtual &&
                dir.fullPath != VaultDirectoryEntity.ROOT_PATH &&
                (stats[dir.id]?.recursiveItemCount ?: 0) == 0 &&
                (stats[dir.id]?.childDirCount ?: 0) == 0
        }.sortedBy { it.fullPath }
    }

    fun computeLargeFiles(
        allMedia: List<VaultMediaItem>,
        minBytes: Long = DEFAULT_LARGE_FILE_BYTES
    ): List<VaultMediaItem> {
        return allMedia.filter { it.fileSizeBytes >= minBytes }
            .sortedByDescending { it.fileSizeBytes }
    }

    fun computeDetailedStorageAnalysis(
        activeMedia: List<VaultMediaItem>,
        trashMedia: List<VaultMediaItem>,
        dirs: List<VaultDirectoryEntity>,
        baseBreakdown: StorageBreakdown
    ): DetailedStorageAnalysis {
        var docsBytes = 0L
        var archiveBytes = 0L
        var apkBytes = 0L
        var farBytes = 0L
        var farCount = 0
        var otherBytes = 0L

        for (item in activeMedia) {
            val sz = item.fileSizeBytes.coerceAtLeast(0L)
            if (item.sourceId.equals("far_gallery", ignoreCase = true) ||
                item.folderName.equals("Far-Gallery", ignoreCase = true) ||
                item.folderName.startsWith("Far-Gallery/", ignoreCase = true) ||
                item.folderName.equals("Far Gallery", ignoreCase = true) ||
                item.folderName.startsWith("Far Gallery/", ignoreCase = true)
            ) {
                farBytes += sz
                farCount++
            }
            when {
                isArchiveCategory(item) -> archiveBytes += sz
                isApkCategory(item) -> apkBytes += sz
                isDocumentCategory(item) -> docsBytes += sz
                item.mediaType != MediaType.PHOTO.name &&
                    item.mediaType != MediaType.VIDEO.name &&
                    item.mediaType != MediaType.AUDIO.name -> otherBytes += sz
            }
        }

        val stats = VaultDirectoryRepository.computeDirectoryStats(dirs, activeMedia)
        val topDirs = dirs
            .filter { it.fullPath != VaultDirectoryEntity.ROOT_PATH }
            .mapNotNull { dir -> stats[dir.id]?.let { dir to it } }
            .filter { it.second.recursiveBytes > 0L || it.second.recursiveItemCount > 0 }
            .sortedByDescending { it.second.recursiveBytes }
            .take(10)

        val largeFiles = computeLargeFiles(activeMedia, DEFAULT_LARGE_FILE_BYTES)
        val topFiles = activeMedia.sortedByDescending { it.fileSizeBytes }.take(12)

        return DetailedStorageAnalysis(
            breakdown = baseBreakdown,
            documentsBytes = docsBytes,
            archivesBytes = archiveBytes,
            apkBytes = apkBytes,
            farGalleryBytes = farBytes,
            farGalleryItemCount = farCount,
            otherBytes = otherBytes,
            largestFiles = topFiles,
            largestDirectories = topDirs,
            largeFileCount = largeFiles.size
        )
    }
}
