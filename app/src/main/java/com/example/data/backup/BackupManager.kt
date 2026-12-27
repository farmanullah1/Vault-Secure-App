package com.example.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.example.core.AppError
import com.example.core.DiagLog
import com.example.core.Outcome
import com.example.core.runOutcome
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.spec.SecretKeySpec


/**
 * BackupManager supporting:
 * - Legacy GZIP v1 backups
 * - Passphrase-encrypted AES-256-GCM v2 metadata archives ("VBK2")
 * - Full streaming passphrase-encrypted portable media+metadata archives ("VBK3" / .vaultpack)
 *
 * V3 binary layout:
 *   [0..4)     Magic = "VBK3"
 *   [4..8)     PBKDF2 iterations (Int, 210_000)
 *   [8..24)    Salt (16 bytes)
 *   [24..36)   DEK Wrap IV (12 bytes)
 *   [36..40)   Wrapped DEK ciphertext length (Int, 48 bytes = 32B key + 16B GCM tag)
 *   [40..40+L) AES-256-GCM(KEK, WrapIV, Random 256-bit DEK, AAD="VBK3")
 *   [40+L..)   Chunked 64KB AES-256-GCM stream encrypted under DEK over a ZIP archive containing:
 *              - "manifest.json" (BackupData v3 including mediaRecords)
 *              - "blobs/<archiveEntryPath>" (decrypted media stream safely re-encrypted inside chunk frames)
 */
class BackupManager(
    private val resolver: ContentResolver?
) {
    companion object {
        internal val MAGIC_V2 get() = BackupCryptoHeader.MAGIC_V2
        internal val MAGIC_V3 get() = BackupCryptoHeader.MAGIC_V3
        internal const val HEADER_BYTES = BackupCryptoHeader.HEADER_BYTES
        private const val PBKDF2_ITERATIONS = BackupCryptoHeader.PBKDF2_ITERATIONS

        fun isEncryptedArchiveHeader(bytes: ByteArray): Boolean =
            BackupCryptoHeader.isEncryptedArchiveHeader(bytes)

        fun detectFormat(headerBytes: ByteArray): BackupFormat =
            BackupCryptoHeader.detectFormat(headerBytes)

        fun sealWithPassphrase(
            plainBytes: ByteArray,
            passphrase: CharArray,
            iterations: Int = PBKDF2_ITERATIONS
        ): ByteArray = BackupCryptoHeader.sealWithPassphrase(plainBytes, passphrase, iterations)

        fun unsealWithPassphrase(archiveBytes: ByteArray, passphrase: CharArray): ByteArray =
            BackupCryptoHeader.unsealWithPassphrase(archiveBytes, passphrase)

        fun sealV3Header(
            passphrase: CharArray,
            dek: SecretKeySpec,
            out: OutputStream,
            iterations: Int = PBKDF2_ITERATIONS
        ) = BackupCryptoHeader.sealV3Header(passphrase, dek, out, iterations)

        fun unsealV3Header(input: InputStream, passphrase: CharArray): SecretKeySpec =
            BackupCryptoHeader.unsealV3Header(input, passphrase)
    }

    suspend fun inspectBackupFormat(src: Uri): Outcome<BackupFormat> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Unknown("Cannot read backup file") }) {
            val contentResolver = resolver ?: error("ContentResolver missing")
            val header = ByteArray(4)
            val read = contentResolver.openInputStream(src)?.use { it.read(header) } ?: -1
            if (read < 4) BackupFormat.V1_LEGACY_GZIP else detectFormat(header)
        }
    }

    suspend fun inspectNeedsPassphrase(src: Uri): Outcome<Boolean> = withContext(Dispatchers.IO) {
        when (val fmt = inspectBackupFormat(src)) {
            is Outcome.Ok -> Outcome.Ok(fmt.value != BackupFormat.V1_LEGACY_GZIP)
            is Outcome.Fail -> Outcome.Ok(false)
        }
    }

    suspend fun exportEncryptedBackup(dest: Uri, passphrase: CharArray, data: BackupData): Outcome<Unit> =
        withContext(Dispatchers.IO) {
            runOutcome({ AppError.Storage(false, "Couldn't save encrypted backup") }) {
                val contentResolver = resolver ?: error("ContentResolver missing")
                val jsonBytes = serializeBackupData(data.copy(version = 2)).toByteArray(Charsets.UTF_8)
                val encryptedArchive = sealWithPassphrase(jsonBytes, passphrase)
                passphrase.fill('\u0000')
                contentResolver.openOutputStream(dest, "wt")?.use { out ->
                    out.write(encryptedArchive)
                    out.flush()
                } ?: error("Failed to open output stream for destination: $dest")
                DiagLog.i(
                    "backup",
                    "Exported encrypted v2 backup (${data.favorites.size} favs, ${data.walletRecords.size} wallet, ${data.browserBookmarks.size} bookmarks)"
                )
            }
        }

    /**
     * Streams a complete self-contained passphrase-locked VBK3 .vaultpack archive including
     * metadata, encrypted notes, wallet secrets, bookmarks, AND decrypted-then-re-encrypted
     * media payloads without buffering the full vault in RAM.
     */
    suspend fun exportPortableVaultPack(
        context: Context,
        dest: Uri,
        passphrase: CharArray,
        baseData: BackupData,
        mediaItems: List<VaultMediaItem>,
        onProgress: (done: Int, total: Int, fileName: String) -> Unit = { _, _, _ -> }
    ): Outcome<Int> = withContext(Dispatchers.IO) {
        val tempZip = File.createTempFile("vbk3_stage_", ".zip", context.cacheDir)
        var exportedMediaCount = 0
        try {
            val contentResolver = resolver ?: error("ContentResolver missing")
            val mediaRecords = mutableListOf<BackupMediaRecord>()
            val total = mediaItems.size

            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempZip))).use { zipOut ->
                mediaItems.forEachIndexed { idx, item ->
                    onProgress(idx, total, item.fileName)
                    val safeName = item.fileName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "item_${item.id}" }
                    val archiveEntryPath = if (item.mediaType == "NOTE") {
                        ""
                    } else {
                        "blobs/${item.id}_$safeName"
                    }

                    val notePlain = if (item.mediaType == "NOTE") item.unsealedNoteText() else ""
                    var includedBlob = false

                    if (archiveEntryPath.isNotEmpty()) {
                        if (VaultBlobUri.isVaultBlob(item.uriString)) {
                            val blobFile = VaultBlobUri.resolveFile(context, item.uriString)
                            val header = blobFile?.let { MasterVaultCipher.readHeader(it) }
                            if (blobFile != null && blobFile.exists() && header != null) {
                                zipOut.putNextEntry(ZipEntry(archiveEntryPath))
                                val buf = ByteArray(MasterVaultCipher.CHUNK_SIZE)
                                var pos = 0L
                                while (pos < header.plaintextLength) {
                                    val toRead = minOf(buf.size.toLong(), header.plaintextLength - pos).toInt()
                                    val n = MasterVaultCipher.readSlice(blobFile, pos, buf, 0, toRead)
                                    if (n <= 0) break
                                    zipOut.write(buf, 0, n)
                                    pos += n
                                }
                                zipOut.closeEntry()
                                includedBlob = true
                            }
                        } else {
                            runCatching {
                                val srcUri = Uri.parse(item.uriString)
                                contentResolver.openInputStream(srcUri)?.use { inp ->
                                    zipOut.putNextEntry(ZipEntry(archiveEntryPath))
                                    inp.copyTo(zipOut, MasterVaultCipher.CHUNK_SIZE)
                                    zipOut.closeEntry()
                                    includedBlob = true
                                }
                            }
                        }
                    }

                    if (includedBlob || item.mediaType == "NOTE") {
                        exportedMediaCount++
                        mediaRecords.add(
                            BackupMediaRecord(
                                archiveEntryPath = archiveEntryPath,
                                fileName = item.fileName,
                                mimeType = item.mimeType,
                                mediaType = item.mediaType,
                                fileSizeBytes = item.fileSizeBytes,
                                durationMs = item.durationMs,
                                dateAdded = item.dateAdded,
                                width = item.width,
                                height = item.height,
                                isFavorite = item.isFavorite,
                                folderName = item.folderName,
                                tagsCsv = item.tagsCsv,
                                originalDirectory = item.originalDirectory,
                                notePlaintext = notePlain,
                                directoryPath = "",
                                contentSha256 = item.contentSha256
                            )
                        )
                    }
                }

                val fullData = baseData.copy(version = 3, mediaRecords = mediaRecords)
                val manifestBytes = serializeBackupData(fullData).toByteArray(Charsets.UTF_8)
                zipOut.putNextEntry(ZipEntry("manifest.json"))
                zipOut.write(manifestBytes)
                zipOut.closeEntry()
                zipOut.flush()
            }

            onProgress(total, total, "Encrypting archive...")

            val rng = SecureRandom()
            val rawDek = ByteArray(32).also { rng.nextBytes(it) }
            val dek = SecretKeySpec(rawDek, "AES")

            contentResolver.openOutputStream(dest, "wt")?.use { out ->
                BufferedOutputStream(out).use { bufOut ->
                    sealV3Header(passphrase, dek, bufOut)
                    BufferedInputStream(FileInputStream(tempZip)).use { zipIn ->
                        MasterVaultCipher.writeChunkedStream(zipIn, bufOut, dek, MAGIC_V3)
                    }
                }
            } ?: error("Failed to open output stream for destination: $dest")

            DiagLog.i("backup", "Exported portable VBK3 .vaultpack with $exportedMediaCount item(s)")
            Outcome.Ok(exportedMediaCount)
        } catch (e: Exception) {
            Outcome.Fail(AppError.Storage(false, e.message ?: "Failed creating .vaultpack archive"))
        } finally {
            passphrase.fill('\u0000')
            com.example.security.SecureTempFiles.shredAndDelete(tempZip)
        }
    }

    /**
     * Streams a VBK3 .vaultpack archive open using the passphrase, decrypting each bundled
     * media file directly into an encrypted AES-256-GCM internal vblob:// file.
     */
    suspend fun importPortableVaultPack(
        context: Context,
        src: Uri,
        passphrase: CharArray,
        onMediaRestored: suspend (BackupMediaRecord, uriString: String, sizeBytes: Long) -> Unit,
        onProgress: (done: Int, total: Int, fileName: String) -> Unit = { _, _, _ -> }
    ): Outcome<BackupData> = withContext(Dispatchers.IO) {
        val tempZip = File.createTempFile("vbk3_restore_", ".zip", context.cacheDir)
        try {
            val contentResolver = resolver ?: error("ContentResolver missing")
            contentResolver.openInputStream(src)?.use { rawIn ->
                BufferedInputStream(rawIn).use { bufIn ->
                    val dek = unsealV3Header(bufIn, passphrase)
                    BufferedOutputStream(FileOutputStream(tempZip)).use { zipOut ->
                        MasterVaultCipher.readChunkedStream(bufIn, zipOut, dek, MAGIC_V3)
                    }
                }
            } ?: error("Failed to open archive stream")

            // Pass 1: Read manifest.json cleanly after validating all entry paths
            var manifestJson: String? = null
            ZipInputStream(BufferedInputStream(FileInputStream(tempZip))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val safeName = BackupArchiveSanitizer.sanitizeEntryPath(entry.name)
                        if (safeName == "manifest.json") {
                            manifestJson = zis.readBytes().decodeToString()
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val parsed = deserializeBackupData(manifestJson ?: error("Archive missing manifest.json"))
            val byArchivePath = parsed.mediaRecords
                .filter { it.archiveEntryPath.isNotEmpty() }
                .associateBy { BackupArchiveSanitizer.sanitizeEntryPath(it.archiveEntryPath) }
            val total = parsed.mediaRecords.size
            var processed = 0

            // Restore Note entries first
            for (rec in parsed.mediaRecords.filter { it.mediaType == "NOTE" }) {
                processed++
                onProgress(processed, total, rec.fileName)
                onMediaRestored(rec, "note://${System.currentTimeMillis()}_$processed", rec.notePlaintext.toByteArray(Charsets.UTF_8).size.toLong())
            }

            // Pass 2: Stream each bundled media entry directly into internal vblob:// encryption
            ZipInputStream(BufferedInputStream(FileInputStream(tempZip))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val safeName = BackupArchiveSanitizer.sanitizeEntryPath(entry.name)
                        val rec = byArchivePath[safeName]
                        if (rec != null) {
                            processed++
                            onProgress(processed, total, rec.fileName)
                            val ext = rec.fileName.substringAfterLast('.', "vblob")
                            val destBlob = VaultBlobUri.createNewBlobFile(context, ext)
                            val writtenSize = MasterVaultCipher.encryptStream(zis, destBlob, rec.fileSizeBytes)
                            val vUri = VaultBlobUri.toUriString(destBlob.name)
                            onMediaRestored(rec, vUri, writtenSize)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            Outcome.Ok(parsed)
        } catch (e: javax.crypto.AEADBadTagException) {
            Outcome.Fail(AppError.Permission("Incorrect backup passphrase or tampered .vaultpack archive."))
        } catch (e: Exception) {
            Outcome.Fail(AppError.Unknown(e.message ?: "Unable to unlock .vaultpack archive"))
        } finally {
            passphrase.fill('\u0000')
            com.example.security.SecureTempFiles.shredAndDelete(tempZip)
        }
    }

    suspend fun importEncryptedBackup(src: Uri, passphrase: CharArray?): Outcome<BackupData> =
        withContext(Dispatchers.IO) {
            runOutcome({ e ->
                if (e is javax.crypto.AEADBadTagException) {
                    AppError.Permission("Incorrect backup passphrase or corrupted archive.")
                } else {
                    AppError.Unknown(e.message ?: "Unable to unlock or parse backup archive")
                }
            }) {
                val contentResolver = resolver ?: error("ContentResolver missing")
                val allBytes = contentResolver.openInputStream(src)?.use { it.readBytes() }
                    ?: error("Failed to open backup stream")
                val plainBytes = if (allBytes.size >= HEADER_BYTES && allBytes.copyOfRange(0, 4).contentEquals(MAGIC_V2)) {
                    val pass = passphrase ?: error("This backup is encrypted. Enter your passphrase.")
                    try {
                        unsealWithPassphrase(allBytes, pass)
                    } finally {
                        pass.fill('\u0000')
                    }
                } else {
                    GZIPInputStream(ByteArrayInputStream(allBytes)).use { it.readBytes() }
                }
                deserializeBackupData(plainBytes.decodeToString())
            }
        }

    suspend fun exportBackup(dest: Uri, data: BackupData): Outcome<Unit> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Storage(false, "Couldn't save the backup") }) {
            val contentResolver = resolver ?: error("ContentResolver missing")
            val jsonBytes = serializeBackupData(data.copy(version = 1)).toByteArray(Charsets.UTF_8)
            contentResolver.openOutputStream(dest, "wt")?.use { rawOut ->
                GZIPOutputStream(rawOut).use { gzipOut ->
                    gzipOut.write(jsonBytes)
                }
            } ?: error("Failed to open output stream for destination: $dest")
            DiagLog.i("backup", "Exported backup v1 with ${data.favorites.size} favs, ${data.folders.size} folders")
        }
    }

    suspend fun importBackup(src: Uri): Outcome<BackupData> = importEncryptedBackup(src, null)

    fun serializeBackupData(data: BackupData): String = BackupJsonSerializer.serialize(data)

    fun deserializeBackupData(jsonString: String): BackupData = BackupJsonSerializer.deserialize(jsonString)
}
