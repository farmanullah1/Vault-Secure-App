package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.files.VaultArchiveEngine
import com.example.data.files.VaultTextFileOps
import com.example.data.files.ZipInspectResult
import com.example.data.health.StorageAnalyzerCalculator
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileConflictPolicy
import com.example.data.repository.FileOperationRepository
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class Phase4FileManagerTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var dirRepo: VaultDirectoryRepository
    private lateinit var fileOps: FileOperationRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dirRepo = VaultDirectoryRepository(
            directoryDao = db.directoryDao(),
            mediaDao = db.mediaDao(),
            albumDao = db.albumDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao()
        )
        fileOps = FileOperationRepository(
            context = context,
            mediaDao = db.mediaDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao(),
            directoryRepository = dirRepo,
            transferHistoryDao = db.transferHistoryDao(),
            operationJournalDao = db.operationJournalDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
        EphemeralShareBridge.purgeAll(context)
    }

    private suspend fun insertEncryptedDoc(
        fileName: String,
        content: String,
        directory: VaultDirectoryEntity,
        mimeType: String = "text/plain",
        sourceId: String = "import"
    ): VaultMediaItem {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val ext = FileFormatHelper.extensionOf(fileName).ifBlank { "txt" }
        val blob = VaultBlobUri.createNewBlobFile(context, ext)
        val written = ByteArrayInputStream(bytes).use { MasterVaultCipher.encryptStream(it, blob, bytes.size.toLong()) }
        assertEquals(bytes.size.toLong(), written)

        val folderName = dirRepo.toFolderName(directory.fullPath)
        val item = VaultMediaItem(
            uriString = VaultBlobUri.toUriString(blob.name),
            fileName = fileName,
            mimeType = mimeType,
            mediaType = MediaType.DOCUMENT.name,
            fileSizeBytes = written,
            dateAdded = System.currentTimeMillis(),
            folderName = folderName,
            directoryId = directory.id,
            isEncryptedInternal = true,
            sourceId = sourceId
        )
        val id = db.mediaDao().insert(item)
        return item.copy(id = id)
    }

    @Test
    fun zipSlipSanitizer_blocksTraversalPathsAndNormalizesValidPaths() {
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("../evil.txt"))
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("docs/../../outside.txt"))
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("..\\windows\\traversal.txt"))
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("C:\\bad\\path.txt"))
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("bad\u0000name.txt"))
        assertNull(VaultArchiveEngine.sanitizeZipEntryRelativePath("   "))

        assertEquals("docs/readme.txt", VaultArchiveEngine.sanitizeZipEntryRelativePath("./docs/readme.txt"))
        assertEquals("nested/file.json", VaultArchiveEngine.sanitizeZipEntryRelativePath("/nested/file.json"))
    }

    @Test
    fun archiveEngine_createInspectAndExtractEncryptedZipWithoutCollisions() = runBlocking {
        dirRepo.ensureRootAndStandardDirectories()
        val docsDir = dirRepo.getOrCreatePath("/Documents")
        val extractDir = dirRepo.getOrCreatePath("/ArchiveOut")

        val txtItem = insertEncryptedDoc("hello.txt", "Encrypted hello world", docsDir)
        val noteItem = VaultMediaItem(
            uriString = "note://12345",
            fileName = "secret_note.md",
            mimeType = "text/markdown",
            mediaType = MediaType.NOTE.name,
            fileSizeBytes = 15L,
            dateAdded = System.currentTimeMillis(),
            folderName = "Documents",
            directoryId = docsDir.id,
            noteContent = MasterVaultCipher.sealText("Top secret note"),
            isEncryptedInternal = true
        ).let { it.copy(id = db.mediaDao().insert(it)) }

        val createRes = VaultArchiveEngine.createZipArchive(
            context = context,
            items = listOf(txtItem, noteItem),
            archiveBaseName = "vault_bundle",
            targetDirectory = docsDir,
            mediaDao = db.mediaDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao(),
            directoryRepository = dirRepo,
            openStream = fileOps::openDecryptedStream
        )
        assertNull(createRes.errorMessage)
        assertEquals(2, createRes.archivedCount)
        assertNotNull(createRes.archiveMediaId)

        val zipItem = db.mediaDao().getMediaById(createRes.archiveMediaId!!)!!
        assertEquals(FileKind.ZIP, FileFormatHelper.classify(zipItem))
        assertEquals(64, zipItem.contentSha256?.length)

        val inspectRes = VaultArchiveEngine.listZipEntries(zipItem, fileOps::openDecryptedStream)
        assertTrue(inspectRes is ZipInspectResult.Success)
        val entries = (inspectRes as ZipInspectResult.Success).entries
        assertEquals(setOf("hello.txt", "secret_note.md"), entries.map { it.name }.toSet())

        // Pre-seed a colliding file in destination to verify KEEP_BOTH safe rename
        insertEncryptedDoc("hello.txt", "Original colliding content", extractDir)

        val extractRes = VaultArchiveEngine.extractZipEntries(
            context = context,
            zipItem = zipItem,
            selectedEntryNames = setOf("hello.txt"),
            targetDirectory = extractDir,
            mediaDao = db.mediaDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao(),
            directoryRepository = dirRepo,
            openStream = fileOps::openDecryptedStream,
            conflictPolicy = FileConflictPolicy.KEEP_BOTH
        )
        assertNull(extractRes.errorMessage)
        assertEquals(1, extractRes.extractedCount)
        assertEquals(1, extractRes.createdMediaIds.size)

        val extractedItem = db.mediaDao().getMediaById(extractRes.createdMediaIds.single())!!
        assertNotEquals("hello.txt", extractedItem.fileName)
        assertTrue(extractedItem.fileName.startsWith("hello"))
        val extractedText = VaultTextFileOps.readTextContent(extractedItem, fileOps).getOrThrow()
        assertEquals("Encrypted hello world", extractedText)
    }

    @Test
    fun archiveEngine_blocksZipSlipEntriesDuringInspectAndExtract() = runBlocking {
        dirRepo.ensureRootAndStandardDirectories()
        val docsDir = dirRepo.getOrCreatePath("/Documents")
        val extractDir = dirRepo.getOrCreatePath("/ExtractTarget")

        val rawZip = java.io.File.createTempFile("slip_test_", ".zip", context.cacheDir)
        try {
            ZipOutputStream(FileOutputStream(rawZip)).use { zos ->
                zos.putNextEntry(ZipEntry("../../etc/passwd"))
                zos.write("malicious".toByteArray())
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("safe/data.txt"))
                zos.write("safe payload".toByteArray())
                zos.closeEntry()
            }

            val zipBlob = VaultBlobUri.createNewBlobFile(context, "zip")
            rawZip.inputStream().use { inp ->
                MasterVaultCipher.encryptStream(inp, zipBlob, rawZip.length())
            }
            val zipItem = VaultMediaItem(
                uriString = VaultBlobUri.toUriString(zipBlob.name),
                fileName = "slip_test.zip",
                mimeType = "application/zip",
                mediaType = MediaType.DOCUMENT.name,
                fileSizeBytes = rawZip.length(),
                folderName = "Documents",
                directoryId = docsDir.id,
                isEncryptedInternal = true
            ).let { it.copy(id = db.mediaDao().insert(it)) }

            val inspectRes = VaultArchiveEngine.listZipEntries(zipItem, fileOps::openDecryptedStream) as ZipInspectResult.Success
            assertEquals(1, inspectRes.skippedSuspiciousCount)
            assertEquals(listOf("safe/data.txt"), inspectRes.entries.map { it.name })

            val extractRes = VaultArchiveEngine.extractZipEntries(
                context = context,
                zipItem = zipItem,
                selectedEntryNames = null,
                targetDirectory = extractDir,
                mediaDao = db.mediaDao(),
                mediaAlbumRefDao = db.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                openStream = fileOps::openDecryptedStream
            )
            assertEquals(1, extractRes.skippedUnsafe)
            assertEquals(1, extractRes.extractedCount)
            val created = db.mediaDao().getMediaById(extractRes.createdMediaIds.single())!!
            assertEquals("data.txt", created.fileName)
            assertEquals("ArchiveOut".takeIf { false } ?: "ExtractTarget/safe", created.folderName)
        } finally {
            rawZip.delete()
        }
    }

    @Test
    fun textFileOpsAndFormatHelper_editReEncryptsShredsOldBlobAndParsesStructuredFormats() = runBlocking {
        dirRepo.ensureRootAndStandardDirectories()
        val docsDir = dirRepo.getOrCreatePath("/Documents")
        val jsonItem = insertEncryptedDoc(
            fileName = "config.json",
            content = """{"vault":"ok","count":2}""",
            directory = docsDir,
            mimeType = "application/json"
        )
        val oldBlobFile = VaultBlobUri.resolveFile(context, jsonItem.uriString)!!
        assertTrue(oldBlobFile.exists())

        val (pretty, jsonErr) = FileFormatHelper.formatPrettyJson("""{"a":1,"b":[true,false]}""")
        assertNull(jsonErr)
        assertTrue(pretty.contains("\n"))

        val (_, invalidErr) = FileFormatHelper.formatPrettyJson("""{"broken":""")
        assertNotNull(invalidErr)

        val (xmlOk, _) = FileFormatHelper.validateXmlWellFormed("<vault><item id=\"1\"/></vault>")
        assertTrue(xmlOk)
        val (xmlBad, _) = FileFormatHelper.validateXmlWellFormed("<vault><unclosed></vault>")
        assertFalse(xmlBad)

        val csvRows = FileFormatHelper.parseCsvRows("name,role,notes\n\"Ada, L.\",admin,\"line \"\"1\"\"\"")
        assertEquals(2, csvRows.size)
        assertEquals("Ada, L.", csvRows[1][0])
        assertEquals("line \"1\"", csvRows[1][2])

        val updated = VaultTextFileOps.saveEditedTextFile(
            context = context,
            item = jsonItem,
            newText = """{"vault":"updated","count":3}""",
            mediaDao = db.mediaDao()
        ).getOrThrow()

        assertNotEquals(jsonItem.uriString, updated.uriString)
        assertFalse("Old blob should be shredded & deleted on save", oldBlobFile.exists())
        assertEquals("""{"vault":"updated","count":3}""", VaultTextFileOps.readTextContent(updated, fileOps).getOrThrow())
        assertEquals(64, updated.contentSha256?.length)
    }

    @Test
    fun directoryOperations_moveCopyEmptyDetectionAndDetailedStorageAnalysis() = runBlocking {
        dirRepo.ensureRootAndStandardDirectories()
        val projectDir = dirRepo.getOrCreatePath("/Work/ProjectA")
        val archiveTarget = dirRepo.getOrCreatePath("/ArchiveDest")
        val emptyCustom = dirRepo.createDirectory(VaultDirectoryEntity.ROOT_ID, "EmptyBucket")
        val farDir = dirRepo.getOrCreatePath("/Far Gallery")

        insertEncryptedDoc("spec.txt", "Specification", projectDir)
        val apkItem = insertEncryptedDoc("installer.apk", "fake-apk-bytes", archiveTarget, "application/vnd.android.package-archive")
        val farPhoto = VaultMediaItem(
            uriString = "content://far/1",
            fileName = "far_pic.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = 2048L,
            dateAdded = System.currentTimeMillis(),
            folderName = "Far Gallery",
            directoryId = farDir.id,
            sourceId = "far_gallery"
        ).let { it.copy(id = db.mediaDao().insert(it)) }
        assertNotNull(apkItem)
        assertNotNull(farPhoto)

        // Prevent cyclic move of parent into its own descendant
        val workDir = dirRepo.getOrCreatePath("/Work")
        assertFalse(dirRepo.moveDirectory(workDir.id, projectDir.id))

        // Copy folder tree & verify new copy has independent item
        val copiedDir = dirRepo.copyDirectory(projectDir.id, archiveTarget.id, fileOps)
        assertNotNull(copiedDir)
        assertEquals("/ArchiveDest/ProjectA", copiedDir!!.fullPath)

        // Empty custom folder detection ignores populated folders and system virtual folders
        val allDirs = db.directoryDao().getAllOnce()
        val activeMedia = db.mediaDao().getAllMedia().first()
        val emptyDirs = FileFormatHelper.computeEmptyDirectories(allDirs, activeMedia)
        assertTrue(emptyDirs.any { it.id == emptyCustom.id })
        assertFalse(emptyDirs.any { it.isSystemVirtual })
        assertFalse(emptyDirs.any { it.id == projectDir.id })

        val baseBreakdown = StorageAnalyzerCalculator.compute(
            activeMedia = activeMedia,
            trashMedia = emptyList(),
            deviceFreeBytes = 4096L,
            deviceTotalBytes = 8192L
        )
        val detailed = FileFormatHelper.computeDetailedStorageAnalysis(activeMedia, emptyList(), allDirs, baseBreakdown)
        assertEquals(2048L, detailed.farGalleryBytes)
        assertEquals(1, detailed.farGalleryItemCount)
        assertEquals(apkItem.fileSizeBytes, detailed.apkBytes)
        assertTrue(detailed.documentsBytes > 0L)
        assertTrue(detailed.largestDirectories.isNotEmpty())
        assertEquals(4096L, detailed.breakdown.deviceFreeBytes)
        assertEquals(8192L, detailed.breakdown.deviceTotalBytes)

        // Conflict detection & SHA-256 caching
        val existingSpec = activeMedia.first { it.directoryId == projectDir.id && it.fileName == "spec.txt" }
        val copiedSpec = activeMedia.first { it.directoryId == copiedDir.id && it.fileName == "spec.txt" }
        val conflicts = fileOps.detectConflicts(listOf(existingSpec), copiedDir.id)
        assertEquals(1, conflicts.size)
        val shaA = fileOps.computeAndCacheSha256(existingSpec)
        val shaB = fileOps.computeAndCacheSha256(copiedSpec)
        assertEquals(shaA, shaB)
    }
}
