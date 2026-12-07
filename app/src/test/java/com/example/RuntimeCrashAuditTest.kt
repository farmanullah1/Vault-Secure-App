package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.DisguiseMode
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RuntimeCrashAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivityBootsAndNavigatesAllCoreScreensWithoutCrash() {
        val activity = composeRule.activity
        composeRule.waitForIdle()

        val app = ApplicationProvider.getApplicationContext<VaultApplication>()
        val db = VaultDatabase.getInstance(app)
        db.openHelper.writableDatabase
        assertTrue(db.openHelper.readableDatabase.isOpen)

        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]

        // Seed representative items so viewers render with real entities too
        val dummyFile = File(app.filesDir, "audit_sample.txt").apply {
            writeText("Audit sample text content")
        }
        val seededIds = runBlocking {
            val photoId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "file://${dummyFile.absolutePath}",
                    originalPathOrUri = "file://${dummyFile.absolutePath}",
                    fileName = "sample_photo.jpg",
                    mimeType = "image/jpeg",
                    mediaType = MediaType.PHOTO.name,
                    fileSizeBytes = 1024L
                )
            )
            val videoId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "file://${dummyFile.absolutePath}",
                    originalPathOrUri = "file://${dummyFile.absolutePath}",
                    fileName = "sample_video.mp4",
                    mimeType = "video/mp4",
                    mediaType = MediaType.VIDEO.name,
                    fileSizeBytes = 2048L
                )
            )
            val audioId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "file://${dummyFile.absolutePath}",
                    originalPathOrUri = "file://${dummyFile.absolutePath}",
                    fileName = "sample_audio.mp3",
                    mimeType = "audio/mpeg",
                    mediaType = MediaType.AUDIO.name,
                    fileSizeBytes = 1024L
                )
            )
            val noteId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "vault_note://audit_1",
                    originalPathOrUri = "vault_note://audit_1",
                    fileName = "Audit Note.txt",
                    mimeType = "text/plain",
                    mediaType = MediaType.NOTE.name,
                    noteContent = MasterVaultCipher.sealText("# Audit\n- [ ] Check"),
                    fileSizeBytes = 24L
                )
            )
            val pdfId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "file://${dummyFile.absolutePath}",
                    originalPathOrUri = "file://${dummyFile.absolutePath}",
                    fileName = "sample.pdf",
                    mimeType = "application/pdf",
                    mediaType = MediaType.DOCUMENT.name,
                    fileSizeBytes = 1024L
                )
            )
            val zipId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = "file://${dummyFile.absolutePath}",
                    originalPathOrUri = "file://${dummyFile.absolutePath}",
                    fileName = "sample.zip",
                    mimeType = "application/zip",
                    mediaType = MediaType.DOCUMENT.name,
                    fileSizeBytes = 1024L
                )
            )
            listOf(photoId, videoId, audioId, noteId, pdfId, zipId)
        }

        val photoId = seededIds[0]
        val videoId = seededIds[1]
        val audioId = seededIds[2]
        val noteId = seededIds[3]
        val pdfId = seededIds[4]
        val zipId = seededIds[5]

        // Test cover screens & onboarding
        val preAuthScreens = listOf(
            Screen.SimCover,
            Screen.CalculatorCover,
            Screen.NotesCover,
            Screen.WeatherCover,
            Screen.ClockCover,
            Screen.PinEntry,
            Screen.FirstTimePermissions
        )
        for (screen in preAuthScreens) {
            composeRule.runOnUiThread { vm.navigateTo(screen) }
            composeRule.waitForIdle()
        }

        // Unlock and exercise all VaultMain tabs
        composeRule.runOnUiThread {
            vm.securityManager.isFirstTimeSetupDone = true
            vm.unlockVault(isDecoy = false)
        }
        composeRule.waitForIdle()

        for (tab in VaultTab.entries) {
            composeRule.runOnUiThread { vm.selectTab(tab) }
            composeRule.waitForIdle()
        }

        // Exercise every secondary destination + missing-ID viewers
        val secondaryScreens = listOf(
            Screen.PhotoViewer(photoId),
            Screen.PhotoViewer(999999L),
            Screen.PhotoSlideshow(photoId),
            Screen.VideoPlayer(videoId),
            Screen.VideoPlayer(999999L),
            Screen.AudioPlayer(audioId),
            Screen.NoteViewer(noteId),
            Screen.NoteViewer(999999L),
            Screen.PdfViewer(pdfId),
            Screen.PhotoMarkup(photoId),
            Screen.GalleryChecklist,
            Screen.IntruderLogs,
            Screen.Duplicates,
            Screen.Diagnostics,
            Screen.SecretWallet,
            Screen.PrivateCamera(),
            Screen.PrivateBrowser,
            Screen.FileManager,
            Screen.TextFileEditor(pdfId),
            Screen.ZipArchiveViewer(zipId),
            Screen.StorageAnalyzer,
            Screen.FarGallery,
            Screen.ErrorLog
        )
        for (screen in secondaryScreens) {
            composeRule.runOnUiThread { vm.navigateTo(screen) }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun mainActivityColdStartWithAllDisguisesDoesNotThrow() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val sec = PinSecurityManager(ctx)
        sec.isExperimentalCoversEnabled = true
        for (mode in DisguiseMode.entries) {
            sec.disguiseMode = mode
            val controller = Robolectric.buildActivity(MainActivity::class.java, Intent(ctx, MainActivity::class.java))
            val act = controller.setup().get()
            assertFalse(act.isFinishing)
            controller.pause().stop().destroy()
        }
    }
}
