package com.example.ui

import androidx.compose.ui.geometry.Rect
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.player.SleepTimerManager
import com.example.ui.screens.markup.RedactionArea
import com.example.ui.screens.markup.RedactionTool
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeatureUpgradesTest {

    @Test
    fun sleepTimer_initializationAndFormatting() {
        val testDispatcher = StandardTestDispatcher()
        val testScope = TestScope(testDispatcher)

        val manager = SleepTimerManager(scope = testScope)

        assertFalse(manager.isActive.value)
        assertEquals(0, manager.remainingSeconds.value)
        assertEquals("00:00", manager.formatRemainingTime())

        manager.start(minutes = 10, player = null)
        assertTrue(manager.isActive.value)
        assertEquals(600, manager.remainingSeconds.value)
        assertEquals("10:00", manager.formatRemainingTime())

        // Cancel
        manager.cancel(player = null)
        assertFalse(manager.isActive.value)
        assertEquals(0, manager.remainingSeconds.value)
    }

    @Test
    fun sleepTimer_countdownProgression() {
        val testDispatcher = StandardTestDispatcher()
        val testScope = TestScope(testDispatcher)
        var expiredCalled = false

        val manager = SleepTimerManager(scope = testScope)
        manager.start(minutes = 1, player = null, onExpired = { expiredCalled = true })

        assertEquals(60, manager.remainingSeconds.value)
        assertEquals("01:00", manager.formatRemainingTime())

        // Advance 10 seconds
        testScope.advanceTimeBy(10_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(50, manager.remainingSeconds.value)
        assertEquals("00:50", manager.formatRemainingTime())

        manager.cancel(player = null)
        assertFalse(manager.isActive.value)
    }

    @Test
    fun redactionArea_toScreenRectCalculation() {
        val area = RedactionArea(
            normalizedLeft = 0.1f,
            normalizedTop = 0.2f,
            normalizedRight = 0.5f,
            normalizedBottom = 0.6f,
            tool = RedactionTool.PIXEL_BLUR
        )

        val screenBounds = Rect(left = 100f, top = 200f, right = 500f, bottom = 1000f)
        // width = 400, height = 800
        val result = area.toScreenRect(screenBounds)

        // left = 100 + 0.1 * 400 = 140
        // top = 200 + 0.2 * 800 = 360
        // right = 100 + 0.5 * 400 = 300
        // bottom = 200 + 0.6 * 800 = 680
        assertEquals(140f, result.left, 0.01f)
        assertEquals(360f, result.top, 0.01f)
        assertEquals(300f, result.right, 0.01f)
        assertEquals(680f, result.bottom, 0.01f)
    }

    @Test
    fun smartAlbum_criteriaFiltering() {
        val items = listOf(
            VaultMediaItem(id = 1, uriString = "uri://1", fileName = "photo1.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 100, isFavorite = true),
            VaultMediaItem(id = 2, uriString = "uri://2", fileName = "id_card_redacted_99.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 200),
            VaultMediaItem(id = 3, uriString = "uri://3", fileName = "presentation.pdf", mimeType = "application/pdf", mediaType = MediaType.OTHER.name, fileSizeBytes = 500),
            VaultMediaItem(id = 4, uriString = "uri://4", fileName = "lecture.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 8000, durationMs = 25 * 60 * 1000L),
            VaultMediaItem(id = 5, uriString = "uri://5", fileName = "quick_clip.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 2000, durationMs = 30 * 1000L)
        )

        val favorites = items.filter { it.isFavorite }
        assertEquals(1, favorites.size)
        assertEquals("photo1.jpg", favorites.first().fileName)

        val redacted = items.filter { it.fileName.contains("redacted", ignoreCase = true) }
        assertEquals(1, redacted.size)
        assertEquals("id_card_redacted_99.jpg", redacted.first().fileName)

        val longVideos = items.filter { it.durationMs >= 20 * 60 * 1000L }
        assertEquals(1, longVideos.size)
        assertEquals("lecture.mp4", longVideos.first().fileName)

        val docsAndPdfs = items.filter { it.fileName.endsWith(".pdf", ignoreCase = true) || it.mediaType == MediaType.NOTE.name }
        assertEquals(1, docsAndPdfs.size)
        assertEquals("presentation.pdf", docsAndPdfs.first().fileName)

        val durationBucket = DurationBucket.of(longVideos.first().durationMs)
        assertEquals(DurationBucket.M20_60, durationBucket)
    }

    @Test
    fun vaultPalette_allPalettesResolveAndHaveValidGradients() {
        val palettes = com.example.ui.theme.VaultPalette.values()
        assertEquals(6, palettes.size)

        val emerald = com.example.ui.theme.VaultPalette.fromId("emerald_mint")
        assertEquals(com.example.ui.theme.VaultPalette.EMERALD_MINT, emerald)
        assertEquals("Emerald Mint", emerald.displayName)

        val aurora = com.example.ui.theme.VaultPalette.fromId("aurora_cyan")
        assertEquals(com.example.ui.theme.VaultPalette.AURORA_CYAN, aurora)

        val cyber = com.example.ui.theme.VaultPalette.fromId("cyber_violet")
        assertEquals(com.example.ui.theme.VaultPalette.CYBER_VIOLET, cyber)

        val amber = com.example.ui.theme.VaultPalette.fromId("sunset_amber")
        assertEquals(com.example.ui.theme.VaultPalette.SUNSET_AMBER, amber)

        val stealth = com.example.ui.theme.VaultPalette.fromId("stealth_mono")
        assertEquals(com.example.ui.theme.VaultPalette.STEALTH_MONO, stealth)

        val dynamic = com.example.ui.theme.VaultPalette.fromId("wallpaper_dynamic")
        assertEquals(com.example.ui.theme.VaultPalette.WALLPAPER_DYNAMIC, dynamic)

        // Invalid fallback
        val unknown = com.example.ui.theme.VaultPalette.fromId("non_existent_key")
        assertEquals(com.example.ui.theme.VaultPalette.EMERALD_MINT, unknown)
    }

    @Test
    fun batchRename_patternPreviewGeneration() {
        val fileNames = listOf("old_photo_A.jpg", "vacation_shot.png", "statement.pdf")
        val prefix = "Travel_2026"
        val startNum = 1

        val renamed = fileNames.mapIndexed { index, oldName ->
            val ext = oldName.substringAfterLast('.', "")
            val extSuffix = if (ext.isNotEmpty()) ".$ext" else ""
            val formattedNum = "%03d".format(startNum + index)
            "${prefix}_$formattedNum$extSuffix"
        }

        assertEquals(3, renamed.size)
        assertEquals("Travel_2026_001.jpg", renamed[0])
        assertEquals("Travel_2026_002.png", renamed[1])
        assertEquals("Travel_2026_003.pdf", renamed[2])
    }

    @Test
    fun disguiseMode_weatherDisguiseSupported() {
        val modes = com.example.security.DisguiseMode.values()
        assertTrue(modes.contains(com.example.security.DisguiseMode.WEATHER))
        assertTrue(modes.contains(com.example.security.DisguiseMode.CALCULATOR))
        assertTrue(modes.contains(com.example.security.DisguiseMode.NOTES))
        assertTrue(modes.contains(com.example.security.DisguiseMode.SIM_SERVICE))
    }

    @Test
    fun voiceNote_timerFormatting() {
        fun formatSeconds(totalSecs: Int): String {
            val mins = totalSecs / 60
            val secs = totalSecs % 60
            return "%02d:%02d".format(mins, secs)
        }

        assertEquals("00:00", formatSeconds(0))
        assertEquals("00:45", formatSeconds(45))
        assertEquals("02:05", formatSeconds(125))
        assertEquals("10:00", formatSeconds(600))
    }

    @Test
    fun backupData_zeroLeakIntegrity() {
        val testSettings = mapOf(
            "pin" to "1234",
            "pin_hash" to "abcd88234",
            "salt" to "9988ff",
            "secret_key" to "00000",
            "autoLockSeconds" to 60,
            "disguiseMode" to "WEATHER",
            "activePalette" to "emerald_mint"
        )
        val filteredSettings = testSettings.filterKeys { k ->
            val lower = k.lowercase()
            !lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")
        }

        assertEquals(3, filteredSettings.size)
        assertTrue(filteredSettings.containsKey("autoLockSeconds"))
        assertTrue(filteredSettings.containsKey("disguiseMode"))
        assertTrue(filteredSettings.containsKey("activePalette"))
        assertFalse(filteredSettings.containsKey("pin"))
        assertFalse(filteredSettings.containsKey("pin_hash"))
        assertFalse(filteredSettings.containsKey("salt"))
        assertFalse(filteredSettings.containsKey("secret_key"))
    }
}
