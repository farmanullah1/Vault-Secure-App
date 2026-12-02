package com.example

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.example.core.LocaleHelper
import com.example.data.backup.BackupAlbumMetadataRecord
import com.example.data.backup.BackupAlbumRefRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDirectoryRecord
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupFarGalleryConnectionRecord
import com.example.data.backup.BackupFarGallerySyncItemRecord
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupJsonSerializer
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupMediaRecord
import com.example.data.backup.BackupPdfStateRecord
import com.example.security.PinSecurityManager
import com.example.ui.screens.settings.SettingsHubCategory
import com.example.ui.screens.settings.evaluateSettingsFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
class Phase7SettingsAndBackupTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `extended backup json roundtrip preserves directories albums far gallery and pdf notes`() {
        val original = BackupData(
            version = 3,
            createdAt = 1_760_000_000_000L,
            favorites = listOf("passport.pdf"),
            folders = listOf("Legal", "Far Gallery"),
            settings = mapOf(
                "appLanguage" to "ur",
                "dashboardGreeting" to "Safe Vault",
                "trashRetentionDays" to 14
            ),
            mediaRecords = listOf(
                BackupMediaRecord(
                    archiveEntryPath = "blobs/passport.pdf",
                    fileName = "passport.pdf",
                    mimeType = "application/pdf",
                    mediaType = "DOC",
                    fileSizeBytes = 2048L,
                    durationMs = 0L,
                    dateAdded = 1_760_000_000_000L,
                    width = 0,
                    height = 0,
                    isFavorite = true,
                    folderName = "Legal",
                    tagsCsv = "travel,id",
                    originalDirectory = "/Legal",
                    directoryPath = "/Legal",
                    contentSha256 = "abc123def456"
                )
            ),
            vaultDirectories = listOf(
                BackupDirectoryRecord(
                    fullPath = "/Legal",
                    name = "Legal",
                    parentFullPath = "/",
                    isHidden = false,
                    isPinned = true,
                    isFavorite = true
                ),
                BackupDirectoryRecord(
                    fullPath = "/.hidden_docs",
                    name = ".hidden_docs",
                    parentFullPath = "/",
                    isHidden = true
                )
            ),
            albumMetadata = listOf(
                BackupAlbumMetadataRecord(
                    folderName = "Legal",
                    iconKey = "work",
                    accentHex = 0xFF38BDF8L,
                    isPinned = true,
                    description = "IDs and PDFs",
                    isHiddenInMainGallery = false,
                    sortOrder = 1
                )
            ),
            mediaAlbumRefs = listOf(
                BackupAlbumRefRecord(
                    mediaFileName = "passport.pdf",
                    mediaSizeBytes = 2048L,
                    albumFolderName = "Legal",
                    addedAt = 1_760_000_000_000L
                )
            ),
            farGalleryConnections = listOf(
                BackupFarGalleryConnectionRecord(
                    displayName = "Far Gallery",
                    connectionMethod = "SAF_FOLDER",
                    targetAlbumName = "Far Gallery",
                    targetDirectoryPath = "/Far Gallery",
                    status = "DISCONNECTED",
                    autoImportPhotos = true,
                    autoImportVideos = true,
                    skipDuplicates = true
                )
            ),
            farGallerySyncItems = listOf(
                BackupFarGallerySyncItemRecord(
                    remoteKey = "fg_001",
                    fileName = "IMG_001.jpg",
                    fileSizeBytes = 4096L,
                    sourceLastModified = 1_760_000_000_000L,
                    contentSha256 = "deadbeef01",
                    syncState = "IMPORTED",
                    syncedAt = 1_760_000_000_000L
                )
            ),
            pdfStates = listOf(
                BackupPdfStateRecord(
                    mediaFileName = "passport.pdf",
                    mediaSizeBytes = 2048L,
                    lastPdfPage = 2,
                    pdfPageCount = 5,
                    bookmarks = listOf(0, 2, 4),
                    pageNotes = mapOf(2 to "Expiry 2031")
                )
            )
        )

        val json = BackupJsonSerializer.serialize(original)
        val restored = BackupJsonSerializer.deserialize(json)

        assertEquals(3, restored.version)
        assertEquals("ur", restored.settings["appLanguage"])
        assertEquals(1, restored.mediaRecords.size)
        assertEquals("/Legal", restored.mediaRecords.first().directoryPath)
        assertEquals("abc123def456", restored.mediaRecords.first().contentSha256)

        assertEquals(2, restored.vaultDirectories.size)
        assertTrue(restored.vaultDirectories.first().isPinned)
        assertTrue(restored.vaultDirectories[1].isHidden)

        assertEquals(1, restored.albumMetadata.size)
        assertEquals("work", restored.albumMetadata.first().iconKey)
        assertEquals(1, restored.mediaAlbumRefs.size)
        assertEquals(1, restored.farGalleryConnections.size)
        assertEquals(1, restored.farGallerySyncItems.size)
        assertEquals(1, restored.pdfStates.size)
        assertEquals(listOf(0, 2, 4), restored.pdfStates.first().bookmarks)
        assertEquals("Expiry 2031", restored.pdfStates.first().pageNotes[2])
    }

    @Test
    fun `backup json serializer strips sensitive keys and handles v1 payloads`() {
        val withSecrets = BackupData(
            version = 2,
            settings = mapOf(
                "pinHash" to "should_not_appear",
                "decoySalt" to "should_not_appear",
                "masterSecret" to "should_not_appear",
                "appLanguage" to "en"
            )
        )
        val json = BackupJsonSerializer.serialize(withSecrets)
        assertFalse(json.contains("pinHash"))
        assertFalse(json.contains("decoySalt"))
        assertFalse(json.contains("masterSecret"))
        assertTrue(json.contains("appLanguage"))

        val minimalV1 = """{"version":1,"createdAt":1000,"favorites":[],"folders":["Default"],"playbackPositions":[],"settings":{}}"""
        val parsed = BackupJsonSerializer.deserialize(minimalV1)
        assertEquals(1, parsed.version)
        assertTrue(parsed.vaultDirectories.isEmpty())
        assertTrue(parsed.farGallerySyncItems.isEmpty())
        assertTrue(parsed.pdfStates.isEmpty())
    }

    @Test
    fun `dry run verifier reports extended directory far gallery and pdf annotation counts`() {
        val data = BackupData(
            version = 2,
            folders = listOf("Work"),
            vaultDirectories = listOf(
                BackupDirectoryRecord(fullPath = "/Work", name = "Work"),
                BackupDirectoryRecord(fullPath = "/Private", name = "Private")
            ),
            farGallerySyncItems = listOf(
                BackupFarGallerySyncItemRecord("k1", "a.jpg", 100L, 1L, "sha1", "IMPORTED", 1L),
                BackupFarGallerySyncItemRecord("k2", "b.mp4", 200L, 1L, "sha2", "IMPORTED", 1L)
            ),
            pdfStates = listOf(
                BackupPdfStateRecord(
                    mediaFileName = "doc.pdf",
                    mediaSizeBytes = 500L,
                    lastPdfPage = 1,
                    pdfPageCount = 3,
                    bookmarks = listOf(0, 1),
                    pageNotes = mapOf(1 to "Note A", 2 to "Note B")
                )
            )
        )
        val pass = "StrongPass#2026".toCharArray()
        val encryptedV2 = BackupManager.sealWithPassphrase(
            plainBytes = BackupJsonSerializer.serialize(data).encodeToByteArray(),
            passphrase = pass,
            iterations = 10_000
        )

        val report = BackupDryRunVerifier.verifyStreamDryRun(
            input = ByteArrayInputStream(encryptedV2),
            passphrase = "StrongPass#2026".toCharArray()
        )
        assertEquals(BackupFormat.V2_ENCRYPTED_METADATA, report.format)
        assertTrue(report.headerValid)
        assertEquals(2, report.directoryCount)
        assertEquals(2, report.farGallerySyncCount)
        assertEquals(4, report.pdfAnnotationCount)
    }

    @Test
    fun `all 12 settings categories exist and search filter targets every category accurately`() {
        assertEquals(12, SettingsHubCategory.entries.size)

        assertTrue(evaluateSettingsFilter("masonry", false).showGalleryHub)
        assertTrue(evaluateSettingsFilter("hidden", false).showFileManagerHub)
        assertTrue(evaluateSettingsFilter("far gallery", false).showFarGalleryHub)
        assertTrue(evaluateSettingsFilter("vaultpack", false).showBackupHub)
        assertTrue(evaluateSettingsFilter("adblock", false).showBrowserHub)
        assertTrue(evaluateSettingsFilter("urdu", false).showLanguageHub)
        assertTrue(evaluateSettingsFilter("version", false).showAboutHub)
        assertTrue(evaluateSettingsFilter("curtain", false).showPrivacyHub)
        assertTrue(evaluateSettingsFilter("shuffle", false).showSecurityHub)
        assertTrue(evaluateSettingsFilter("nomedia", false).showStorageHub)
        assertTrue(evaluateSettingsFilter("amoled", false).showAppearanceHub)
        assertTrue(evaluateSettingsFilter("headphone", false).showPlaybackHub)

        // Decoy mode hides sensitive categories
        val decoyFilter = evaluateSettingsFilter("", isDecoyActive = true)
        assertFalse(decoyFilter.showFarGalleryHub)
        assertFalse(decoyFilter.showBackupHub)
        assertFalse(decoyFilter.matchIntruder)
        assertFalse(decoyFilter.matchDecoyPin)
    }

    @Test
    fun `locale helper and security manager persist english ltr and urdu rtl configurations`() {
        val sec = PinSecurityManager(context)
        assertEquals(LocaleHelper.LANG_ENGLISH, sec.appLanguageCode)
        assertFalse(LocaleHelper.isRtl(sec.appLanguageCode))

        sec.appLanguageCode = LocaleHelper.LANG_URDU
        assertEquals(LocaleHelper.LANG_URDU, sec.appLanguageCode)
        assertTrue(LocaleHelper.isRtl(sec.appLanguageCode))

        val urduCtx = LocaleHelper.wrapContext(context, LocaleHelper.LANG_URDU)
        assertEquals("ur", urduCtx.resources.configuration.locales[0].language)
        assertEquals(View.LAYOUT_DIRECTION_RTL, urduCtx.resources.configuration.layoutDirection)
        assertEquals("زبان", urduCtx.getString(R.string.settings_cat_language))

        val enCtx = LocaleHelper.wrapContext(context, LocaleHelper.LANG_ENGLISH)
        assertEquals("en", enCtx.resources.configuration.locales[0].language)
        assertEquals(View.LAYOUT_DIRECTION_LTR, enCtx.resources.configuration.layoutDirection)
        assertEquals("Language", enCtx.getString(R.string.settings_cat_language))
    }
}
