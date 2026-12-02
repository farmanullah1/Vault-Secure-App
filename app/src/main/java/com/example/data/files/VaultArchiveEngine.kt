package com.example.data.files

import android.content.Context
import android.webkit.MimeTypeMap
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileConflictPolicy
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ZipEntryInfo(
    val name: String,
    val isDirectory: Boolean,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val crc: Long,
    val timeMs: Long,
    val method: Int,
    val isSuspiciousPath: Boolean = false
)

sealed class ZipInspectResult {
    data class Success(
        val entries: List<ZipEntryInfo>,
        val skippedSuspiciousCount: Int = 0
    ) : ZipInspectResult()

    data class Error(
        val message: String,
        val isPasswordProtected: Boolean = false
    ) : ZipInspectResult()
}

data class ZipExtractionResult(
    val extractedCount: Int,
    val skippedUnsafe: Int,
    val failedCount: Int,
    val createdMediaIds: List<Long>,
    val errorMessage: String? = null,
    val isPasswordProtected: Boolean = false
)

data class ZipCreationResult(
    val archiveMediaId: Long?,
    val archivedCount: Int,
    val archiveSizeBytes: Long,
    val errorMessage: String? = null
)

/**
 * Secure ZIP inspection, extraction (with strict zip-slip & zip-bomb guards),
 * and archive creation directly over AES-256-GCM encrypted `vblob://` streams.
 */
object VaultArchiveEngine {

    private const val MAX_EXTRACT_ENTRIES = 500
    private const val MAX_TOTAL_EXTRACTED_BYTES = 512L * 1024L * 1024L // 512 MB safety ceiling
    private const val MAX_SINGLE_ENTRY_BYTES = 256L * 1024L * 1024L

    /**
     * Validates an archive entry path against zip-slip / directory-traversal attacks.
     * Returns null for any unsafe path (`..`, drive letters, null bytes, empty, root `/`).
     */
    fun sanitizeZipEntryRelativePath(rawEntryName: String): String? {
        if (rawEntryName.isBlank() || rawEntryName.contains('\u0000')) return null
        val normalized = rawEntryName.replace('\\', '/').trim()
        if (normalized.contains(':')) return null // Reject Windows drive paths like C:\
        val stripped = normalized.trimStart('/')
        if (stripped.isBlank()) return null

        val rawSegments = stripped.split('/')
        val cleanSegments = mutableListOf<String>()
        for (seg in rawSegments) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> return null
                else -> {
                    val safeSeg = seg.replace(Regex("[*?\"<>|\\u0000-\\u001F]"), "_").trim()
                    if (safeSeg.isBlank() || safeSeg == "." || safeSeg == "..") return null
                    cleanSegments.add(safeSeg)
                }
            }
        }
        if (cleanSegments.isEmpty()) return null
        return cleanSegments.joinToString("/")
    }

    suspend fun listZipEntries(
        item: VaultMediaItem,
        openStream: (String) -> InputStream?
    ): ZipInspectResult = withContext(Dispatchers.IO) {
        val rawStream = openStream(item.uriString)
            ?: return@withContext ZipInspectResult.Error("Archive source cannot be opened.")

        val entries = mutableListOf<ZipEntryInfo>()
        var suspiciousCount = 0

        try {
            ZipInputStream(BufferedInputStream(rawStream)).use { zis ->
                while (entries.size < MAX_EXTRACT_ENTRIES) {
                    val entry = zis.nextEntry ?: break
                    val clean = sanitizeZipEntryRelativePath(entry.name)
                    if (clean == null) {
                        suspiciousCount++
                        zis.closeEntry()
                        continue
                    }
                    entries.add(
                        ZipEntryInfo(
                            name = clean,
                            isDirectory = entry.isDirectory,
                            compressedSize = entry.compressedSize,
                            uncompressedSize = entry.size,
                            crc = entry.crc,
                            timeMs = entry.time,
                            method = entry.method
                        )
                    )
                    // Probe 1 byte on first non-directory entry to detect encrypted ZIP streams cleanly
                    if (!entry.isDirectory && entries.size == 1) {
                        zis.read()
                    }
                    zis.closeEntry()
                }
            }
            ZipInspectResult.Success(entries = entries, skippedSuspiciousCount = suspiciousCount)
        } catch (ze: ZipException) {
            val msg = ze.message.orEmpty()
            val isEncrypted = msg.contains("encrypt", ignoreCase = true) ||
                msg.contains("password", ignoreCase = true) ||
                msg.contains("invalid CEN header", ignoreCase = true)
            ZipInspectResult.Error(
                message = if (isEncrypted) {
                    "This ZIP archive is encrypted or password-protected and cannot be decrypted by the built-in viewer. Use Open With if you have an external archive tool."
                } else {
                    "Unable to inspect ZIP archive: ${msg.ifBlank { "Corrupt or unsupported format" }}"
                },
                isPasswordProtected = isEncrypted
            )
        } catch (e: Exception) {
            ZipInspectResult.Error(
                message = "Unable to read archive: ${e.message ?: e.javaClass.simpleName}",
                isPasswordProtected = false
            )
        }
    }

    suspend fun extractZipEntries(
        context: Context,
        zipItem: VaultMediaItem,
        selectedEntryNames: Set<String>?,
        targetDirectory: VaultDirectoryEntity,
        mediaDao: MediaDao,
        mediaAlbumRefDao: MediaAlbumRefDao,
        directoryRepository: VaultDirectoryRepository,
        openStream: (String) -> InputStream?,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        onProgress: (processed: Int, total: Int, currentName: String) -> Unit = { _, _, _ -> }
    ): ZipExtractionResult = withContext(Dispatchers.IO) {
        val rawStream = openStream(zipItem.uriString)
            ?: return@withContext ZipExtractionResult(0, 0, 1, emptyList(), "Cannot open ZIP stream")

        val createdIds = mutableListOf<Long>()
        var extracted = 0
        var skippedUnsafe = 0
        var failed = 0
        var totalExtractedBytes = 0L
        var entryIndex = 0
        val expectedTotal = selectedEntryNames?.size ?: 1

        try {
            ZipInputStream(BufferedInputStream(rawStream)).use { zis ->
                while (extracted + failed < MAX_EXTRACT_ENTRIES) {
                    val entry = zis.nextEntry ?: break
                    val cleanRelPath = sanitizeZipEntryRelativePath(entry.name)
                    if (cleanRelPath == null) {
                        skippedUnsafe++
                        zis.closeEntry()
                        continue
                    }

                    if (entry.isDirectory) {
                        val shouldCreateDir = selectedEntryNames == null ||
                            selectedEntryNames.any { it == cleanRelPath || it.startsWith("$cleanRelPath/") }
                        if (shouldCreateDir) {
                            val subPath = buildChildVirtualPath(targetDirectory, cleanRelPath)
                            directoryRepository.getOrCreatePath(subPath)
                        }
                        zis.closeEntry()
                        continue
                    }

                    if (selectedEntryNames != null && cleanRelPath !in selectedEntryNames) {
                        zis.closeEntry()
                        continue
                    }

                    entryIndex++
                    val leafName = cleanRelPath.substringAfterLast('/')
                    onProgress(entryIndex, maxOf(expectedTotal, entryIndex), leafName)

                    val relParent = cleanRelPath.substringBeforeLast('/', "")
                    val destDir = if (relParent.isBlank()) {
                        targetDirectory
                    } else {
                        directoryRepository.getOrCreatePath(buildChildVirtualPath(targetDirectory, relParent))
                    }
                    val destFolderName = directoryRepository.toFolderName(destDir.fullPath)

                    val collision = mediaDao.findInDirectoryByName(destDir.id, leafName)
                    val finalName = if (collision != null) {
                        if (conflictPolicy == FileConflictPolicy.SKIP) {
                            zis.closeEntry()
                            continue
                        } else {
                            directoryRepository.resolveUniqueFileName(destDir.id, leafName)
                        }
                    } else leafName

                    val tempOutFile = File(EphemeralShareBridge.getShareDir(context), "zext_${UUID.randomUUID()}_$finalName")
                    try {
                        var entryBytes = 0L
                        val digest = MessageDigest.getInstance("SHA-256")
                        val buf = ByteArray(32 * 1024)
                        FileOutputStream(tempOutFile).use { fos ->
                            while (true) {
                                val read = zis.read(buf)
                                if (read <= 0) break
                                entryBytes += read
                                totalExtractedBytes += read
                                if (entryBytes > MAX_SINGLE_ENTRY_BYTES || totalExtractedBytes > MAX_TOTAL_EXTRACTED_BYTES) {
                                    throw IllegalStateException("Extraction aborted: archive exceeds 512 MB safety ceiling")
                                }
                                digest.update(buf, 0, read)
                                fos.write(buf, 0, read)
                            }
                            fos.flush()
                        }

                        val ext = FileFormatHelper.extensionOf(finalName).ifBlank { "vblob" }
                        val blobFile = VaultBlobUri.createNewBlobFile(context, ext)
                        val encryptedLen = FileInputStream(tempOutFile).use { inp ->
                            MasterVaultCipher.encryptStream(inp, blobFile, entryBytes)
                        }
                        if (encryptedLen != entryBytes) {
                            blobFile.delete()
                            failed++
                        } else {
                            val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                            val mime = MimeTypeMap.getSingleton()
                                .getMimeTypeFromExtension(ext)
                                ?: inferFallbackMime(ext)
                            val mediaType = MediaType.fromMimeType(mime)
                            val newItem = VaultMediaItem(
                                uriString = VaultBlobUri.toUriString(blobFile.name),
                                originalPathOrUri = zipItem.fileName,
                                originalDirectory = "Archive Extract",
                                fileName = finalName,
                                mimeType = mime,
                                mediaType = mediaType.name,
                                fileSizeBytes = encryptedLen,
                                dateAdded = System.currentTimeMillis(),
                                folderName = destFolderName,
                                directoryId = destDir.id,
                                isEncryptedInternal = true,
                                contentSha256 = shaHex
                            )
                            val newId = mediaDao.insert(newItem)
                            mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(newId, destFolderName))
                            createdIds.add(newId)
                            extracted++
                        }
                    } finally {
                        runCatching {
                            if (tempOutFile.exists()) {
                                tempOutFile.writeBytes(ByteArray(0))
                                tempOutFile.delete()
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            ZipExtractionResult(
                extractedCount = extracted,
                skippedUnsafe = skippedUnsafe,
                failedCount = failed,
                createdMediaIds = createdIds
            )
        } catch (ze: ZipException) {
            val isEncrypted = ze.message.orEmpty().contains("encrypt", ignoreCase = true) ||
                ze.message.orEmpty().contains("password", ignoreCase = true)
            ZipExtractionResult(
                extractedCount = extracted,
                skippedUnsafe = skippedUnsafe,
                failedCount = failed + 1,
                createdMediaIds = createdIds,
                errorMessage = if (isEncrypted) {
                    "Password-protected or encrypted ZIP archives are not supported for built-in extraction."
                } else {
                    "Extraction failed: ${ze.message ?: "Invalid ZIP archive"}"
                },
                isPasswordProtected = isEncrypted
            )
        } catch (e: Exception) {
            ZipExtractionResult(
                extractedCount = extracted,
                skippedUnsafe = skippedUnsafe,
                failedCount = failed + 1,
                createdMediaIds = createdIds,
                errorMessage = e.message ?: "ZIP extraction failed"
            )
        }
    }

    suspend fun createZipArchive(
        context: Context,
        items: List<VaultMediaItem>,
        archiveBaseName: String,
        targetDirectory: VaultDirectoryEntity,
        mediaDao: MediaDao,
        mediaAlbumRefDao: MediaAlbumRefDao,
        directoryRepository: VaultDirectoryRepository,
        openStream: (String) -> InputStream?,
        onProgress: (processed: Int, total: Int, currentName: String) -> Unit = { _, _, _ -> }
    ): ZipCreationResult = withContext(Dispatchers.IO) {
        if (items.isEmpty()) {
            return@withContext ZipCreationResult(null, 0, 0L, "No files selected to archive")
        }

        val cleanBase = archiveBaseName
            .replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_")
            .trim()
            .ifBlank { "VaultArchive_${System.currentTimeMillis() % 100000}" }
            .removeSuffix(".zip")
            .removeSuffix(".ZIP")
        val requestedName = "$cleanBase.zip"
        val finalZipName = directoryRepository.resolveUniqueFileName(targetDirectory.id, requestedName)
        val tempZipFile = File(EphemeralShareBridge.getShareDir(context), "mkzip_${UUID.randomUUID()}.zip")

        try {
            var archivedCount = 0
            val usedEntryNames = HashSet<String>()
            ZipOutputStream(FileOutputStream(tempZipFile)).use { zos ->
                items.forEachIndexed { idx, item ->
                    onProgress(idx + 1, items.size, item.fileName)
                    val entryName = resolveUniqueEntryName(item.fileName, usedEntryNames)
                    usedEntryNames.add(entryName.lowercase())

                    val entry = ZipEntry(entryName).apply {
                        time = item.dateAdded.takeIf { it > 0L } ?: System.currentTimeMillis()
                    }
                    if (item.uriString.startsWith("note://", ignoreCase = true) || item.mediaType == MediaType.NOTE.name) {
                        val noteBytes = item.unsealedNoteText().toByteArray(Charsets.UTF_8)
                        zos.putNextEntry(entry)
                        zos.write(noteBytes)
                        zos.closeEntry()
                        archivedCount++
                    } else {
                        openStream(item.uriString)?.use { inp ->
                            zos.putNextEntry(entry)
                            inp.copyTo(zos, bufferSize = 32 * 1024)
                            zos.closeEntry()
                            archivedCount++
                        }
                    }
                }
                zos.finish()
            }

            if (archivedCount == 0 || !tempZipFile.exists()) {
                return@withContext ZipCreationResult(null, 0, 0L, "No readable files could be added to archive")
            }

            val zipSize = tempZipFile.length()
            val shaHex = FileInputStream(tempZipFile).use { inp ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val read = inp.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }

            val blobFile = VaultBlobUri.createNewBlobFile(context, "zip")
            val encryptedLen = FileInputStream(tempZipFile).use { inp ->
                MasterVaultCipher.encryptStream(inp, blobFile, zipSize)
            }
            if (encryptedLen != zipSize) {
                blobFile.delete()
                return@withContext ZipCreationResult(null, 0, 0L, "Archive encryption verification failed")
            }

            val folderName = directoryRepository.toFolderName(targetDirectory.fullPath)
            val newId = mediaDao.insert(
                VaultMediaItem(
                    uriString = VaultBlobUri.toUriString(blobFile.name),
                    originalPathOrUri = "",
                    originalDirectory = "Archive Manager",
                    fileName = finalZipName,
                    mimeType = "application/zip",
                    mediaType = MediaType.DOCUMENT.name,
                    fileSizeBytes = encryptedLen,
                    dateAdded = System.currentTimeMillis(),
                    folderName = folderName,
                    directoryId = targetDirectory.id,
                    isEncryptedInternal = true,
                    contentSha256 = shaHex,
                    tagsCsv = "archive,zip"
                )
            )
            mediaAlbumRefDao.insert(VaultMediaAlbumCrossRef(newId, folderName))
            ZipCreationResult(newId, archivedCount, encryptedLen)
        } catch (e: Exception) {
            ZipCreationResult(null, 0, 0L, e.message ?: "Failed creating ZIP archive")
        } finally {
            runCatching {
                if (tempZipFile.exists()) {
                    tempZipFile.writeBytes(ByteArray(0))
                    tempZipFile.delete()
                }
            }
        }
    }

    private fun buildChildVirtualPath(parent: VaultDirectoryEntity, relative: String): String {
        val base = parent.fullPath.trim().trim('/')
        return if (base.isBlank()) relative else "$base/$relative"
    }

    private fun resolveUniqueEntryName(rawName: String, usedLower: Set<String>): String {
        val clean = rawName.replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_").ifBlank { "file" }
        if (clean.lowercase() !in usedLower) return clean
        val dot = clean.lastIndexOf('.')
        val base = if (dot > 0) clean.substring(0, dot) else clean
        val ext = if (dot > 0) clean.substring(dot) else ""
        var i = 1
        while (i < 9999) {
            val candidate = "$base ($i)$ext"
            if (candidate.lowercase() !in usedLower) return candidate
            i++
        }
        return "${base}_${System.currentTimeMillis()}$ext"
    }

    private fun inferFallbackMime(ext: String): String = when (ext.lowercase()) {
        "json" -> "application/json"
        "csv" -> "text/csv"
        "xml" -> "text/xml"
        "md" -> "text/markdown"
        "txt", "log" -> "text/plain"
        "pdf" -> "application/pdf"
        "apk" -> "application/vnd.android.package-archive"
        "zip" -> "application/zip"
        else -> "application/octet-stream"
    }
}
