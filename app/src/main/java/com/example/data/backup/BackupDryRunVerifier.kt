package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.core.AppError
import com.example.core.DefaultDispatcherProvider
import com.example.core.DispatcherProvider
import com.example.core.Outcome
import com.example.security.MasterVaultCipher
import com.example.security.SecureTempFiles
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream
import javax.crypto.AEADBadTagException

data class BackupDryRunReport(
    val format: BackupFormat,
    val headerValid: Boolean,
    val chunksVerified: Int,
    val archiveZipEntries: Int,
    val mediaCount: Int,
    val noteCount: Int,
    val walletCount: Int,
    val bookmarkCount: Int,
    val folderCount: Int,
    val favoriteCount: Int,
    val verifiedPlaintextBytes: Long,
    val manifestCreatedAt: Long,
    val directoryCount: Int = 0,
    val farGallerySyncCount: Int = 0,
    val pdfAnnotationCount: Int = 0,
    val personalRecordCount: Int = 0,
    val linkedPersonalMediaCount: Int = 0,
    val missingPersonalMediaCount: Int = 0,
    val warnings: List<String> = emptyList()
)

sealed interface DryRunVerificationState {
    data object Idle : DryRunVerificationState
    data class Verifying(val stage: String) : DryRunVerificationState
    data class Verified(val report: BackupDryRunReport) : DryRunVerificationState
    data class Failed(val message: String) : DryRunVerificationState
}

/**
 * Dry-run encrypted backup verifier for VBK3 (.vaultpack), VBK2 (.vbk), and V1 (.gz) archives.
 * Authenticates headers, AES-256-GCM frames, and ZIP manifest entries in a scratch stream
 * without modifying live Room tables or vault blobs.
 */
object BackupDryRunVerifier {

    suspend fun verifyUriDryRun(
        context: Context,
        src: Uri,
        passphrase: CharArray?,
        dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider,
        onStage: (String) -> Unit = {}
    ): Outcome<BackupDryRunReport> = withContext(dispatcherProvider.io) {
        try {
            val stream = context.contentResolver.openInputStream(src)
                ?: return@withContext Outcome.Fail(AppError.Storage(false, "Cannot open backup file stream"))
            stream.use { input ->
                val report = verifyStreamDryRun(
                    input = input,
                    passphrase = passphrase,
                    tempDir = context.cacheDir,
                    onStage = onStage
                )
                Outcome.Ok(report)
            }
        } catch (_: AEADBadTagException) {
            Outcome.Fail(AppError.Permission("Incorrect passphrase or tampered encrypted archive (AEAD tag mismatch)."))
        } catch (e: Exception) {
            Outcome.Fail(AppError.Unknown(e.message ?: "Unable to verify backup archive."))
        } finally {
            passphrase?.fill('\u0000')
        }
    }

    fun verifyStreamDryRun(
        input: InputStream,
        passphrase: CharArray?,
        tempDir: File? = null,
        onStage: (String) -> Unit = {},
        manifestParser: (String) -> BackupData = { BackupJsonSerializer.deserialize(it) }
    ): BackupDryRunReport {
        val buffered = BufferedInputStream(input, MasterVaultCipher.CHUNK_SIZE)
        buffered.mark(64)
        val probe = ByteArray(16)
        val probeRead = buffered.read(probe).coerceAtLeast(0)
        buffered.reset()

        val format = BackupManager.detectFormat(probe.copyOf(probeRead))
        return when (format) {
            BackupFormat.V3_PORTABLE_VAULTPACK -> verifyV3Stream(buffered, passphrase, tempDir, onStage, manifestParser)
            BackupFormat.V2_ENCRYPTED_METADATA -> verifyV2Stream(buffered, passphrase, onStage, manifestParser)
            BackupFormat.V1_LEGACY_GZIP -> verifyV1Stream(buffered, onStage, manifestParser)
        }
    }

    private fun verifyV3Stream(
        input: BufferedInputStream,
        passphrase: CharArray?,
        tempDir: File?,
        onStage: (String) -> Unit,
        manifestParser: (String) -> BackupData
    ): BackupDryRunReport {
        val pass = passphrase?.takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("Passphrase required to verify .vaultpack archive")
        val resolvedDir = tempDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
        val scratchZip = File.createTempFile("vbk3_dryrun_", ".zip", resolvedDir)
        try {
            onStage("Validating VBK3 header & key...")
            val dek = BackupManager.unsealV3Header(input, pass)

            onStage("Verifying AES-256-GCM frames...")
            val plainBytesTotal = BufferedOutputStream(FileOutputStream(scratchZip)).use { zipOut ->
                MasterVaultCipher.readChunkedStream(input, zipOut, dek, BackupManager.MAGIC_V3)
            }

            onStage("Auditing ZIP entries & manifest...")
            var manifestJson: String? = null
            val foundEntries = mutableSetOf<String>()
            var zipEntryCount = 0
            val buf = ByteArray(16 * 1024)

            ZipInputStream(BufferedInputStream(FileInputStream(scratchZip))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val safeName = BackupArchiveSanitizer.sanitizeEntryPath(entry.name)
                        zipEntryCount++
                        foundEntries.add(safeName)
                        if (safeName == "manifest.json") {
                            manifestJson = zis.readBytes().decodeToString()
                        } else {
                            while (zis.read(buf) > 0) {
                                // Drain entry so ZIP CRC32/stream integrity is checked for every blob
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val parsed = manifestParser(manifestJson?.takeIf { it.isNotBlank() } ?: error("Archive is missing manifest.json"))
            val warnings = mutableListOf<String>()
            val expectedBlobs = parsed.mediaRecords.mapNotNull { rec ->
                rec.archiveEntryPath.takeIf { it.isNotBlank() && rec.mediaType != "NOTE" }
            }
            val missingEntries = expectedBlobs.filterNot { it in foundEntries }
            if (missingEntries.isNotEmpty()) {
                warnings += "${missingEntries.size} referenced media payload(s) missing from archive ZIP."
            }

            val (linkedPersonalCount, missingPersonalCount) = evaluatePersonalMediaLinks(
                records = parsed.personalRecords,
                mediaRecords = parsed.mediaRecords,
                foundZipEntries = foundEntries
            )
            if (missingPersonalCount > 0) {
                warnings += "$missingPersonalCount linked Personal Hub ID/media scan(s) missing from archive."
            }

            val chunksVerified = if (plainBytesTotal == 0L) 0 else {
                ((plainBytesTotal + MasterVaultCipher.CHUNK_SIZE - 1L) / MasterVaultCipher.CHUNK_SIZE).toInt()
            }
            val notes = parsed.mediaRecords.count { it.mediaType == "NOTE" }
            val nonNoteMedia = parsed.mediaRecords.size - notes

            return BackupDryRunReport(
                format = BackupFormat.V3_PORTABLE_VAULTPACK,
                headerValid = true,
                chunksVerified = chunksVerified,
                archiveZipEntries = zipEntryCount,
                mediaCount = nonNoteMedia,
                noteCount = notes,
                walletCount = parsed.walletRecords.size,
                bookmarkCount = parsed.browserBookmarks.size,
                folderCount = parsed.folders.size,
                favoriteCount = parsed.favorites.size,
                verifiedPlaintextBytes = plainBytesTotal,
                manifestCreatedAt = parsed.createdAt,
                directoryCount = parsed.vaultDirectories.size,
                farGallerySyncCount = parsed.farGallerySyncItems.size,
                pdfAnnotationCount = parsed.pdfStates.sumOf { it.pageNotes.size + it.bookmarks.size },
                personalRecordCount = parsed.personalRecords.size,
                linkedPersonalMediaCount = linkedPersonalCount,
                missingPersonalMediaCount = missingPersonalCount,
                warnings = warnings
            )
        } finally {
            SecureTempFiles.shredAndDelete(scratchZip)
        }
    }

    private fun verifyV2Stream(
        input: BufferedInputStream,
        passphrase: CharArray?,
        onStage: (String) -> Unit,
        manifestParser: (String) -> BackupData
    ): BackupDryRunReport {
        val pass = passphrase?.takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("Passphrase required to verify .vbk2 archive")
        onStage("Authenticating VBK2 AES-256-GCM payload...")
        val archiveBytes = input.readBytes()
        val plainBytes = BackupManager.unsealWithPassphrase(archiveBytes, pass)
        onStage("Parsing backup manifest...")
        val parsed = manifestParser(plainBytes.decodeToString())
        val notes = parsed.mediaRecords.count { it.mediaType == "NOTE" }
        val (linkedPersonalCount, missingPersonalCount) = evaluatePersonalMediaLinks(
            records = parsed.personalRecords,
            mediaRecords = parsed.mediaRecords,
            foundZipEntries = null
        )
        val v2Warnings = mutableListOf(
            "Metadata-only archive (VBK2): verifies settings, wallet, personal records, directories, Far Gallery, PDF notes & bookmarks."
        )
        if (missingPersonalCount > 0) {
            v2Warnings += "$missingPersonalCount linked Personal Hub ID/media URI(s) not present in metadata index."
        }
        return BackupDryRunReport(
            format = BackupFormat.V2_ENCRYPTED_METADATA,
            headerValid = true,
            chunksVerified = 1,
            archiveZipEntries = 0,
            mediaCount = parsed.mediaRecords.size - notes,
            noteCount = notes,
            walletCount = parsed.walletRecords.size,
            bookmarkCount = parsed.browserBookmarks.size,
            folderCount = parsed.folders.size,
            favoriteCount = parsed.favorites.size,
            verifiedPlaintextBytes = plainBytes.size.toLong(),
            manifestCreatedAt = parsed.createdAt,
            directoryCount = parsed.vaultDirectories.size,
            farGallerySyncCount = parsed.farGallerySyncItems.size,
            pdfAnnotationCount = parsed.pdfStates.sumOf { it.pageNotes.size + it.bookmarks.size },
            personalRecordCount = parsed.personalRecords.size,
            linkedPersonalMediaCount = linkedPersonalCount,
            missingPersonalMediaCount = missingPersonalCount,
            warnings = v2Warnings
        )
    }

    private fun verifyV1Stream(
        input: BufferedInputStream,
        onStage: (String) -> Unit,
        manifestParser: (String) -> BackupData
    ): BackupDryRunReport {
        onStage("Decompressing legacy GZIP v1 backup...")
        val plainBytes = GZIPInputStream(input).use { it.readBytes() }
        val parsed = manifestParser(plainBytes.decodeToString())
        val (linkedPersonalCount, missingPersonalCount) = evaluatePersonalMediaLinks(
            records = parsed.personalRecords,
            mediaRecords = parsed.mediaRecords,
            foundZipEntries = null
        )
        val v1Warnings = mutableListOf(
            "Legacy GZIP v1 backup has no passphrase encryption; consider re-exporting as .vaultpack."
        )
        if (missingPersonalCount > 0) {
            v1Warnings += "$missingPersonalCount linked Personal Hub ID/media URI(s) not present in metadata index."
        }
        return BackupDryRunReport(
            format = BackupFormat.V1_LEGACY_GZIP,
            headerValid = true,
            chunksVerified = 1,
            archiveZipEntries = 0,
            mediaCount = parsed.mediaRecords.size,
            noteCount = 0,
            walletCount = parsed.walletRecords.size,
            bookmarkCount = parsed.browserBookmarks.size,
            folderCount = parsed.folders.size,
            favoriteCount = parsed.favorites.size,
            verifiedPlaintextBytes = plainBytes.size.toLong(),
            manifestCreatedAt = parsed.createdAt,
            directoryCount = parsed.vaultDirectories.size,
            farGallerySyncCount = parsed.farGallerySyncItems.size,
            pdfAnnotationCount = parsed.pdfStates.sumOf { it.pageNotes.size + it.bookmarks.size },
            personalRecordCount = parsed.personalRecords.size,
            linkedPersonalMediaCount = linkedPersonalCount,
            missingPersonalMediaCount = missingPersonalCount,
            warnings = v1Warnings
        )
    }

    internal fun evaluatePersonalMediaLinks(
        records: List<BackupPersonalRecord>,
        mediaRecords: List<BackupMediaRecord>,
        foundZipEntries: Set<String>?
    ): Pair<Int, Int> {
        val byPath = mediaRecords.filter { it.archiveEntryPath.isNotBlank() }.associateBy { it.archiveEntryPath }
        val byName = mediaRecords.filter { it.fileName.isNotBlank() }.groupBy { it.fileName }
        var totalLinked = 0
        var missing = 0
        for (rec in records) {
            val uris = listOfNotNull(
                rec.linkedMediaUri?.takeIf { it.isNotBlank() },
                rec.backLinkedMediaUri?.takeIf { it.isNotBlank() }
            )
            for (uri in uris) {
                totalLinked++
                val tail = uri.substringAfterLast('/').substringBefore('?')
                val matched = byPath[uri] ?: byName[tail]?.firstOrNull()
                val present = if (foundZipEntries != null) {
                    if (uri in foundZipEntries) {
                        true
                    } else {
                        matched != null && (
                            matched.mediaType == "NOTE" ||
                                matched.archiveEntryPath.isBlank() ||
                                matched.archiveEntryPath in foundZipEntries
                            )
                    }
                } else {
                    matched != null
                }
                if (!present) missing++
            }
        }
        return totalLinked to missing
    }
}
