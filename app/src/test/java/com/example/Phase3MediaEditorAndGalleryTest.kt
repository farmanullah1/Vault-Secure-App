package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultDirectoryRepository
import com.example.data.repository.VaultRepository
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.screens.markup.FreehandStroke
import com.example.ui.screens.markup.FreehandTool
import com.example.ui.screens.markup.PhotoAdjustments
import com.example.ui.screens.markup.PhotoFilter
import com.example.ui.screens.markup.RedactionArea
import com.example.ui.screens.markup.RedactionTool
import com.example.ui.screens.markup.ResizePreset
import com.example.ui.screens.markup.buildCombinedColorMatrixValues
import com.example.ui.screens.markup.computeTargetDimensions
import com.example.ui.screens.markup.flipRedactionAreasHorizontal
import com.example.ui.screens.markup.flipRedactionAreasVertical
import com.example.ui.screens.markup.flipStrokesHorizontal
import com.example.ui.screens.markup.flipStrokesVertical
import com.example.ui.screens.markup.remapRedactionAreasForCrop
import com.example.ui.screens.markup.remapStrokesForCrop
import com.example.ui.screens.markup.rotateRedactionAreas90Ccw
import com.example.ui.screens.markup.rotateRedactionAreas90Cw
import com.example.ui.screens.markup.rotateStrokes90Ccw
import com.example.ui.screens.markup.rotateStrokes90Cw
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.viewmodel.GallerySubView
import com.example.viewmodel.SortOption
import com.example.viewmodel.VaultTab
import com.example.viewmodel.filterAndSortVaultMedia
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
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
class Phase3MediaEditorAndGalleryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    @Test
    fun photoMarkupTransforms_rotateFlipCropAndResizePreserveGeometry() {
        val redaction = RedactionArea(0.1f, 0.2f, 0.4f, 0.5f, RedactionTool.BLACKOUT)
        val stroke = FreehandStroke(
            points = listOf(0.2f to 0.3f, 0.35f to 0.45f),
            tool = FreehandTool.PEN
        )

        val roundTripRedaction = rotateRedactionAreas90Ccw(rotateRedactionAreas90Cw(listOf(redaction))).single()
        assertEquals(redaction.normalizedLeft, roundTripRedaction.normalizedLeft, 0.001f)
        assertEquals(redaction.normalizedTop, roundTripRedaction.normalizedTop, 0.001f)
        assertEquals(redaction.normalizedRight, roundTripRedaction.normalizedRight, 0.001f)
        assertEquals(redaction.normalizedBottom, roundTripRedaction.normalizedBottom, 0.001f)

        val flippedRedaction = flipRedactionAreasVertical(
            flipRedactionAreasVertical(flipRedactionAreasHorizontal(flipRedactionAreasHorizontal(listOf(redaction))))
        ).single()
        assertEquals(redaction.normalizedLeft, flippedRedaction.normalizedLeft, 0.001f)
        assertEquals(redaction.normalizedTop, flippedRedaction.normalizedTop, 0.001f)

        val roundTripStroke = rotateStrokes90Ccw(rotateStrokes90Cw(listOf(stroke))).single()
        assertEquals(stroke.points[0].first, roundTripStroke.points[0].first, 0.001f)
        assertEquals(stroke.points[0].second, roundTripStroke.points[0].second, 0.001f)

        val flippedStroke = flipStrokesVertical(flipStrokesHorizontal(listOf(stroke))).single()
        assertEquals(0.8f, flippedStroke.points[0].first, 0.001f)
        assertEquals(0.7f, flippedStroke.points[0].second, 0.001f)

        // Crop window enclosing 0..0.5 x 0..0.5 doubles normalized positions and drops outside marks
        val cropRect = Rect(0f, 0f, 0.5f, 0.5f)
        val outsideRedaction = RedactionArea(0.7f, 0.7f, 0.9f, 0.9f, RedactionTool.PIXEL_BLUR)
        val croppedRedactions = remapRedactionAreasForCrop(listOf(redaction, outsideRedaction), cropRect)
        assertEquals(1, croppedRedactions.size)
        assertEquals(0.2f, croppedRedactions[0].normalizedLeft, 0.001f)
        assertEquals(0.8f, croppedRedactions[0].normalizedRight, 0.001f)

        val croppedStrokes = remapStrokesForCrop(listOf(stroke), cropRect)
        assertEquals(1, croppedStrokes.size)
        assertEquals(0.4f, croppedStrokes[0].points[0].first, 0.001f)

        assertEquals(1500 to 750, computeTargetDimensions(2000, 1000, ResizePreset.SCALE_75))
        assertEquals(1000 to 500, computeTargetDimensions(2000, 1000, ResizePreset.SCALE_50))
        assertEquals(1080 to 540, computeTargetDimensions(2160, 1080, ResizePreset.MAX_1080))

        val identityMatrix = buildCombinedColorMatrixValues(PhotoFilter.ORIGINAL, PhotoAdjustments())
        val sepiaAdjusted = buildCombinedColorMatrixValues(
            PhotoFilter.SEPIA,
            PhotoAdjustments(brightness = 0.1f, contrast = 1.2f, saturation = 1.3f, warmth = 0.2f)
        )
        assertFalse(identityMatrix.contentEquals(sepiaAdjusted))
    }

    @Test
    fun saveEditedPhoto_supportsSaveCopyAndSafeReplaceOriginal() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val secMgr = PinSecurityManager(context).apply { preferEncryptedInternalVault = true }
            val repo = VaultRepository(
                context = context,
                mediaDao = db.mediaDao(),
                operationJournalDao = db.operationJournalDao(),
                sourceDao = db.sourceDao(),
                securityManager = secMgr,
                thumbnailGenerator = ThumbnailGenerator(context),
                playbackMemoryDao = db.playbackMemoryDao(),
                mediaBookmarkDao = db.mediaBookmarkDao(),
                directoryDao = db.directoryDao(),
                albumDao = db.albumDao(),
                mediaAlbumRefDao = db.mediaAlbumRefDao(),
                transferHistoryDao = db.transferHistoryDao()
            )

            // Seed original encrypted JPEG
            val srcBitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            val baos = ByteArrayOutputStream().apply { srcBitmap.compress(Bitmap.CompressFormat.JPEG, 90, this) }
            val origFile = VaultBlobUri.createNewBlobFile(context, "jpg")
            val origLen = MasterVaultCipher.encryptBytes(baos.toByteArray(), origFile)
            val origUri = VaultBlobUri.toUriString(origFile.name)
            val origId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = origUri,
                    fileName = "portrait.jpg",
                    mimeType = "image/jpeg",
                    mediaType = MediaType.PHOTO.name,
                    fileSizeBytes = origLen,
                    width = 120,
                    height = 80,
                    folderName = "Portraits",
                    isEncryptedInternal = true
                )
            )
            val origItem = db.mediaDao().getMediaById(origId)!!

            // Save as copy -> keeps original intact, inserts tagged edited copy
            val editedBitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            val copyId = repo.saveEditedPhoto(origItem, editedBitmap, replaceOriginal = false)
            assertNotEquals(origId, copyId)
            val copyItem = db.mediaDao().getMediaById(copyId)!!
            assertTrue(copyItem.isEncryptedInternal)
            assertTrue(copyItem.tagsCsv.contains("edited"))
            assertEquals(200, copyItem.width)
            assertEquals(100, copyItem.height)
            assertTrue(origFile.exists())

            // Replace original -> writes verified new blob, updates original row, shreds old blob
            val replaceBitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
            val returnedId = repo.saveEditedPhoto(origItem, replaceBitmap, replaceOriginal = true)
            assertEquals(origId, returnedId)
            val updatedOrig = db.mediaDao().getMediaById(origId)!!
            assertNotEquals(origUri, updatedOrig.uriString)
            assertEquals(160, updatedOrig.width)
            assertEquals(160, updatedOrig.height)
            assertFalse("Original encrypted blob must be shredded after verified replacement", origFile.exists())
            assertNotNull(VaultBlobUri.resolveFile(context, updatedOrig.uriString))
        } finally {
            db.close()
        }
    }

    @Test
    fun gallerySubViews_hiddenAlbums_andAlbumRenameDeleteOperateSafely() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dirRepo = VaultDirectoryRepository(
                directoryDao = db.directoryDao(),
                mediaDao = db.mediaDao(),
                albumDao = db.albumDao(),
                mediaAlbumRefDao = db.mediaAlbumRefDao()
            )
            dirRepo.ensureRootAndStandardDirectories()

            val pPublic = VaultMediaItem(id = 1L, uriString = "vblob://p1", fileName = "beach.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1000L, folderName = "Trips", isFavorite = true, lastViewedAt = 5000L)
            val pHiddenOnly = VaultMediaItem(id = 2L, uriString = "vblob://p2", fileName = "secret.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1200L, folderName = "PrivateVault")
            val pFar = VaultMediaItem(id = 3L, uriString = "vblob://p3", fileName = "far.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1400L, folderName = "Default", sourceId = "far_gallery")
            val vContinue = VaultMediaItem(id = 4L, uriString = "vblob://v1", fileName = "clip.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 5000L, durationMs = 60_000L, folderName = "Trips", lastPlayedPositionMs = 15_000L, lastPlayedAt = 9000L)

            val allItems = listOf(pPublic, pHiddenOnly, pFar, vContinue)
            val albumMeta = mapOf(
                "PrivateVault" to VaultAlbumEntity(folderName = "PrivateVault", isHiddenInMainGallery = true, description = "Hidden stuff")
            )
            val crossRefs = listOf(
                VaultMediaAlbumCrossRef(mediaId = 1L, albumFolderName = "FavoritesArchive", addedAt = 100L),
                VaultMediaAlbumCrossRef(mediaId = 3L, albumFolderName = "Far Gallery", addedAt = 200L)
            )

            // Hidden-only album items suppressed in main gallery, visible in HIDDEN_ALBUMS sub-view
            val mainPhotos = filterAndSortVaultMedia(
                allList = allItems, trashList = emptyList(), ftsMatched = null,
                tab = VaultTab.PHOTOS, query = "", sort = SortOption.DATE_DESC, favsOnly = false,
                folder = null, filterChip = "ALL", sourceId = null, durationBucket = DurationBucket.ALL,
                subView = GallerySubView.ALL, noteCache = emptyMap(), albumMetadata = albumMeta, albumRefs = crossRefs
            )
            assertEquals(setOf(1L, 3L), mainPhotos.map { it.id }.toSet())

            val hiddenPhotos = filterAndSortVaultMedia(
                allList = allItems, trashList = emptyList(), ftsMatched = null,
                tab = VaultTab.PHOTOS, query = "", sort = SortOption.DATE_DESC, favsOnly = false,
                folder = null, filterChip = "ALL", sourceId = null, durationBucket = DurationBucket.ALL,
                subView = GallerySubView.HIDDEN_ALBUMS, noteCache = emptyMap(), albumMetadata = albumMeta, albumRefs = crossRefs
            )
            assertEquals(listOf(2L), hiddenPhotos.map { it.id })

            val farPhotos = filterAndSortVaultMedia(
                allList = allItems, trashList = emptyList(), ftsMatched = null,
                tab = VaultTab.PHOTOS, query = "", sort = SortOption.DATE_DESC, favsOnly = false,
                folder = null, filterChip = "ALL", sourceId = null, durationBucket = DurationBucket.ALL,
                subView = GallerySubView.FAR_GALLERY, noteCache = emptyMap(), albumMetadata = albumMeta, albumRefs = crossRefs
            )
            assertEquals(listOf(3L), farPhotos.map { it.id })

            val continueVideos = filterAndSortVaultMedia(
                allList = allItems, trashList = emptyList(), ftsMatched = null,
                tab = VaultTab.VIDEOS, query = "", sort = SortOption.DATE_DESC, favsOnly = false,
                folder = null, filterChip = "ALL", sourceId = null, durationBucket = DurationBucket.ALL,
                subView = GallerySubView.CONTINUE_PLAYING, noteCache = emptyMap(), albumMetadata = albumMeta, albumRefs = crossRefs
            )
            assertEquals(listOf(4L), continueVideos.map { it.id })

            // Album metadata, rename, and safe delete in DB
            dirRepo.updateAlbumDetails("Trips", "travel", 0xFF3B82F6L, true, "Summer 2026", false, "vblob://p1")
            db.mediaDao().insert(VaultMediaItem(id = 11L, uriString = "vblob://t1", fileName = "t1.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 500L, folderName = "Trips"))
            val renamed = dirRepo.renameAlbum("Trips", "Holidays")
            assertEquals("Holidays", renamed)
            assertNull(db.albumDao().getAlbum("Trips"))
            val holidayMeta = db.albumDao().getAlbum("Holidays")!!
            assertEquals("Summer 2026", holidayMeta.description)
            assertEquals("Holidays", db.mediaDao().getMediaById(11L)!!.folderName)

            assertTrue(dirRepo.deleteAlbum("Holidays", moveItemsToDefault = true))
            assertNull(db.albumDao().getAlbum("Holidays"))
            assertEquals("Default", db.mediaDao().getMediaById(11L)!!.folderName)
        } finally {
            db.close()
        }
    }
}
