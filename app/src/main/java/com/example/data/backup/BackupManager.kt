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
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class BackupFormat {
    V1_LEGACY_GZIP,
    V2_ENCRYPTED_METADATA,
    V3_PORTABLE_VAULTPACK
}

data class BackupWalletRecord(
    val title: String,
    val category: String,
    val usernameOrHint: String,
    val primarySecret: String,
    val secondarySecret: String,
    val expiryOrMeta: String,
    val websiteOrIssuer: String,
    val notes: String,
    val totpSecret: String,
    val isFavorite: Boolean
)

data class BackupBookmarkRecord(
    val title: String,
    val url: String
)

data class BackupMediaRecord(
    val archiveEntryPath: String,
    val fileName: String,
    val mimeType: String,
    val mediaType: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val width: Int,
    val height: Int,
    val isFavorite: Boolean,
    val folderName: String,
    val tagsCsv: String,
    val originalDirectory: String,
    val notePlaintext: String = ""
)

data class BackupData(
    val version: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val favorites: List<String> = emptyList(),
    val folders: List<String> = emptyList(),
    val playbackPositions: List<PlaybackPositionRecord> = emptyList(),
    val settings: Map<String, Any> = emptyMap(),
    val walletRecords: List<BackupWalletRecord> = emptyList(),
    val browserBookmarks: List<BackupBookmarkRecord> = emptyList(),
    val mediaRecords: List<BackupMediaRecord> = emptyList(),
    val miniAppStateJson: String? = null
)

data class PlaybackPositionRecord(
    val id: Long,
    val positionMs: Long,
    val durationMs: Long
)

data class ImportSummary(
    val favoriteCount: Int,
    val folderCount: Int,
    val playbackRecordCount: Int,
    val settingsCount: Int,
    val walletCount: Int = 0,
    val bookmarkCount: Int = 0,
    val mediaCount: Int = 0
)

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
        private val MAGIC_V2 = byteArrayOf(0x56, 0x42, 0x4B, 0x32) // "VBK2"
        private val MAGIC_V3 = byteArrayOf(0x56, 0x42, 0x4B, 0x33) // "VBK3"
        private const val HEADER_BYTES = 36
        private const val V3_FIXED_HEADER_BYTES = 40
        private const val SALT_LEN = 16
        private const val IV_LEN = 12
        private const val TAG_BITS = 128
        private const val PBKDF2_ITERATIONS = 210_000

        fun isEncryptedArchiveHeader(bytes: ByteArray): Boolean {
            if (bytes.size < 4) return false
            val magic = bytes.copyOfRange(0, 4)
            return (bytes.size >= HEADER_BYTES && magic.contentEquals(MAGIC_V2)) ||
                (bytes.size >= V3_FIXED_HEADER_BYTES && magic.contentEquals(MAGIC_V3))
        }

        fun detectFormat(headerBytes: ByteArray): BackupFormat {
            if (headerBytes.size >= 4) {
                val m = headerBytes.copyOfRange(0, 4)
                if (m.contentEquals(MAGIC_V3)) return BackupFormat.V3_PORTABLE_VAULTPACK
                if (m.contentEquals(MAGIC_V2)) return BackupFormat.V2_ENCRYPTED_METADATA
            }
            return BackupFormat.V1_LEGACY_GZIP
        }

        private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
            val spec = PBEKeySpec(passphrase, salt, iterations, 256)
            return try {
                val factory = try {
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                } catch (_: Exception) {
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                }
                SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
            } finally {
                spec.clearPassword()
            }
        }

        fun sealWithPassphrase(plainBytes: ByteArray, passphrase: CharArray, iterations: Int = PBKDF2_ITERATIONS): ByteArray {
            require(passphrase.isNotEmpty()) { "Backup passphrase cannot be blank" }
            val rng = SecureRandom()
            val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
            val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
            val key = deriveKey(passphrase, salt, iterations)

            val gzStream = ByteArrayOutputStream()
            GZIPOutputStream(gzStream).use { it.write(plainBytes) }
            val compressed = gzStream.toByteArray()

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(MAGIC_V2)
            val encrypted = cipher.doFinal(compressed)

            return ByteBuffer.allocate(HEADER_BYTES + encrypted.size).apply {
                put(MAGIC_V2)
                putInt(iterations)
                put(salt)
                put(iv)
                put(encrypted)
            }.array()
        }

        fun unsealWithPassphrase(archiveBytes: ByteArray, passphrase: CharArray): ByteArray {
            require(archiveBytes.size >= HEADER_BYTES && archiveBytes.copyOfRange(0, 4).contentEquals(MAGIC_V2)) {
                "Invalid encrypted v2 backup header"
            }
            require(passphrase.isNotEmpty()) { "Passphrase required to unlock encrypted backup" }
            val bb = ByteBuffer.wrap(archiveBytes)
            val magic = ByteArray(4).also { bb.get(it) }
            val iterations = bb.int.coerceIn(10_000, 1_000_000)
            val salt = ByteArray(SALT_LEN).also { bb.get(it) }
            val iv = ByteArray(IV_LEN).also { bb.get(it) }
            val encrypted = ByteArray(bb.remaining()).also { bb.get(it) }

            val key = deriveKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(magic)
            val compressed = cipher.doFinal(encrypted)
            return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
        }

        fun sealV3Header(passphrase: CharArray, dek: SecretKeySpec, out: OutputStream, iterations: Int = PBKDF2_ITERATIONS) {
            require(passphrase.isNotEmpty()) { "Backup passphrase cannot be blank" }
            val rng = SecureRandom()
            val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
            val wrapIv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
            val kek = deriveKey(passphrase, salt, iterations)

            val wrapCipher = Cipher.getInstance("AES/GCM/NoPadding")
            wrapCipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(TAG_BITS, wrapIv))
            wrapCipher.updateAAD(MAGIC_V3)
            val wrappedDek = wrapCipher.doFinal(dek.encoded)

            out.write(
                ByteBuffer.allocate(V3_FIXED_HEADER_BYTES + wrappedDek.size).apply {
                    put(MAGIC_V3)
                    putInt(iterations)
                    put(salt)
                    put(wrapIv)
                    putInt(wrappedDek.size)
                    put(wrappedDek)
                }.array()
            )
        }

        fun unsealV3Header(input: InputStream, passphrase: CharArray): SecretKeySpec {
            require(passphrase.isNotEmpty()) { "Passphrase required to unlock .vaultpack archive" }
            val fixed = ByteArray(V3_FIXED_HEADER_BYTES)
            var off = 0
            while (off < fixed.size) {
                val n = input.read(fixed, off, fixed.size - off)
                if (n <= 0) break
                off += n
            }
            require(off == fixed.size) { "Truncated .vaultpack header" }
            val bb = ByteBuffer.wrap(fixed)
            val magic = ByteArray(4).also { bb.get(it) }
            require(magic.contentEquals(MAGIC_V3)) { "Not a VBK3 portable archive" }
            val iterations = bb.int.coerceIn(10_000, 1_000_000)
            val salt = ByteArray(SALT_LEN).also { bb.get(it) }
            val wrapIv = ByteArray(IV_LEN).also { bb.get(it) }
            val wrappedLen = bb.int
            require(wrappedLen in 32..128) { "Corrupted wrapped key length" }
            val wrappedDek = ByteArray(wrappedLen)
            var wOff = 0
            while (wOff < wrappedLen) {
                val n = input.read(wrappedDek, wOff, wrappedLen - wOff)
                if (n <= 0) break
                wOff += n
            }
            require(wOff == wrappedLen) { "Truncated wrapped DEK" }

            val kek = deriveKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(TAG_BITS, wrapIv))
            cipher.updateAAD(MAGIC_V3)
            val rawDek = cipher.doFinal(wrappedDek)
            return SecretKeySpec(rawDek, "AES")
        }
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
                                notePlaintext = notePlain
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
            tempZip.delete()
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

            // Pass 1: Read manifest.json cleanly
            var manifestJson: String? = null
            ZipInputStream(BufferedInputStream(FileInputStream(tempZip))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json") {
                        manifestJson = zis.readBytes().decodeToString()
                        break
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val parsed = deserializeBackupData(manifestJson ?: error("Archive missing manifest.json"))
            val byArchivePath = parsed.mediaRecords
                .filter { it.archiveEntryPath.isNotEmpty() }
                .associateBy { it.archiveEntryPath }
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
                    val rec = byArchivePath[entry.name]
                    if (rec != null) {
                        processed++
                        onProgress(processed, total, rec.fileName)
                        val ext = rec.fileName.substringAfterLast('.', "vblob")
                        val destBlob = VaultBlobUri.createNewBlobFile(context, ext)
                        val writtenSize = MasterVaultCipher.encryptStream(zis, destBlob, rec.fileSizeBytes)
                        val vUri = VaultBlobUri.toUriString(destBlob.name)
                        onMediaRestored(rec, vUri, writtenSize)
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
            tempZip.delete()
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

    fun serializeBackupData(data: BackupData): String {
        val root = JSONObject().apply {
            put("version", data.version)
            put("createdAt", data.createdAt)

            put("favorites", JSONArray().apply { data.favorites.forEach { put(it) } })
            put("folders", JSONArray().apply { data.folders.forEach { put(it) } })

            put("playbackPositions", JSONArray().apply {
                data.playbackPositions.forEach { pos ->
                    put(JSONObject().apply {
                        put("id", pos.id)
                        put("pos", pos.positionMs)
                        put("dur", pos.durationMs)
                    })
                }
            })

            put("settings", JSONObject().apply {
                data.settings.forEach { (k, v) ->
                    val lower = k.lowercase()
                    if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                        put(k, v)
                    }
                }
            })

            if (data.walletRecords.isNotEmpty()) {
                put("walletRecords", JSONArray().apply {
                    data.walletRecords.forEach { w ->
                        put(JSONObject().apply {
                            put("title", w.title)
                            put("category", w.category)
                            put("usernameOrHint", w.usernameOrHint)
                            put("primarySecret", w.primarySecret)
                            put("secondarySecret", w.secondarySecret)
                            put("expiryOrMeta", w.expiryOrMeta)
                            put("websiteOrIssuer", w.websiteOrIssuer)
                            put("notes", w.notes)
                            put("totpSecret", w.totpSecret)
                            put("isFavorite", w.isFavorite)
                        })
                    }
                })
            }

            if (data.browserBookmarks.isNotEmpty()) {
                put("browserBookmarks", JSONArray().apply {
                    data.browserBookmarks.forEach { b ->
                        put(JSONObject().apply {
                            put("title", b.title)
                            put("url", b.url)
                        })
                    }
                })
            }

            if (data.mediaRecords.isNotEmpty()) {
                put("mediaRecords", JSONArray().apply {
                    data.mediaRecords.forEach { m ->
                        put(JSONObject().apply {
                            put("archiveEntryPath", m.archiveEntryPath)
                            put("fileName", m.fileName)
                            put("mimeType", m.mimeType)
                            put("mediaType", m.mediaType)
                            put("fileSizeBytes", m.fileSizeBytes)
                            put("durationMs", m.durationMs)
                            put("dateAdded", m.dateAdded)
                            put("width", m.width)
                            put("height", m.height)
                            put("isFavorite", m.isFavorite)
                            put("folderName", m.folderName)
                            put("tagsCsv", m.tagsCsv)
                            put("originalDirectory", m.originalDirectory)
                            if (m.notePlaintext.isNotEmpty()) put("notePlaintext", m.notePlaintext)
                        })
                    }
                })
            }

            if (!data.miniAppStateJson.isNullOrBlank()) {
                put("miniAppStateJson", data.miniAppStateJson)
            }
        }
        return root.toString()
    }

    fun deserializeBackupData(jsonString: String): BackupData {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        require(version in 1..3) { "Unsupported backup version: $version" }
        val createdAt = root.optLong("createdAt", System.currentTimeMillis())

        val favorites = mutableListOf<String>()
        root.optJSONArray("favorites")?.let { arr ->
            for (i in 0 until arr.length()) favorites.add(arr.getString(i))
        }

        val folders = mutableListOf<String>()
        root.optJSONArray("folders")?.let { arr ->
            for (i in 0 until arr.length()) folders.add(arr.getString(i))
        }

        val playbackPositions = mutableListOf<PlaybackPositionRecord>()
        root.optJSONArray("playbackPositions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                playbackPositions.add(
                    PlaybackPositionRecord(
                        id = item.getLong("id"),
                        positionMs = item.getLong("pos"),
                        durationMs = item.optLong("dur", 0L)
                    )
                )
            }
        }

        val settings = mutableMapOf<String, Any>()
        root.optJSONObject("settings")?.let { settingsObj ->
            val keys = settingsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val lower = k.lowercase()
                if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                    settings[k] = settingsObj.get(k)
                }
            }
        }

        val walletRecords = mutableListOf<BackupWalletRecord>()
        root.optJSONArray("walletRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                walletRecords.add(
                    BackupWalletRecord(
                        title = obj.optString("title", ""),
                        category = obj.optString("category", "LOGIN"),
                        usernameOrHint = obj.optString("usernameOrHint", ""),
                        primarySecret = obj.optString("primarySecret", ""),
                        secondarySecret = obj.optString("secondarySecret", ""),
                        expiryOrMeta = obj.optString("expiryOrMeta", ""),
                        websiteOrIssuer = obj.optString("websiteOrIssuer", ""),
                        notes = obj.optString("notes", ""),
                        totpSecret = obj.optString("totpSecret", ""),
                        isFavorite = obj.optBoolean("isFavorite", false)
                    )
                )
            }
        }

        val browserBookmarks = mutableListOf<BackupBookmarkRecord>()
        root.optJSONArray("browserBookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                browserBookmarks.add(
                    BackupBookmarkRecord(
                        title = obj.optString("title", ""),
                        url = obj.optString("url", "")
                    )
                )
            }
        }

        val mediaRecords = mutableListOf<BackupMediaRecord>()
        root.optJSONArray("mediaRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                mediaRecords.add(
                    BackupMediaRecord(
                        archiveEntryPath = obj.optString("archiveEntryPath", ""),
                        fileName = obj.optString("fileName", "restored_item"),
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        mediaType = obj.optString("mediaType", "OTHER"),
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        durationMs = obj.optLong("durationMs", 0L),
                        dateAdded = obj.optLong("dateAdded", System.currentTimeMillis()),
                        width = obj.optInt("width", 0),
                        height = obj.optInt("height", 0),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        folderName = obj.optString("folderName", "Default"),
                        tagsCsv = obj.optString("tagsCsv", ""),
                        originalDirectory = obj.optString("originalDirectory", "Restored Backup"),
                        notePlaintext = obj.optString("notePlaintext", "")
                    )
                )
            }
        }

        val miniAppState = root.optString("miniAppStateJson", "").ifBlank { null }

        return BackupData(
            version = version,
            createdAt = createdAt,
            favorites = favorites,
            folders = folders,
            playbackPositions = playbackPositions,
            settings = settings,
            walletRecords = walletRecords,
            browserBookmarks = browserBookmarks,
            mediaRecords = mediaRecords,
            miniAppStateJson = miniAppState
        )
    }
}
