package com.example

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.security.PinSecurityManager
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiAndSecurityRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetDbBefore() {
        VaultDatabase.resetInstance()
    }

    @After
    fun resetDbAfter() {
        VaultDatabase.resetInstance()
    }

    @Test
    fun firstRunOnboardingCompletesAndUnlocksRealOrDecoySessionCleanly() {
        val activity = composeRule.activity
        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]
        vm.securityManager.isFirstTimeSetupDone = false

        // Test decoy session through onboarding
        composeRule.runOnUiThread { vm.unlockVault(isDecoy = true) }
        composeRule.waitForIdle()
        assertEquals(Screen.FirstTimePermissions, vm.currentScreen.value)
        assertTrue(vm.isUnlocked.value)
        assertTrue(vm.isDecoyActive.value)

        composeRule.runOnUiThread { vm.completeFirstTimeOnboarding() }
        composeRule.waitForIdle()
        assertEquals(Screen.VaultMain, vm.currentScreen.value)
        assertTrue(vm.isUnlocked.value)
        assertTrue(vm.isDecoyActive.value)
        assertTrue(vm.securityManager.isFirstTimeSetupDone)

        // Lock and reset, then test real session through onboarding
        composeRule.runOnUiThread {
            vm.lockVault()
            vm.securityManager.isFirstTimeSetupDone = false
            vm.unlockVault(isDecoy = false)
        }
        composeRule.waitForIdle()
        assertEquals(Screen.FirstTimePermissions, vm.currentScreen.value)

        composeRule.runOnUiThread { vm.completeFirstTimeOnboarding() }
        composeRule.waitForIdle()
        assertEquals(Screen.VaultMain, vm.currentScreen.value)
        assertTrue(vm.isUnlocked.value)
        assertFalse(vm.isDecoyActive.value)
        // Backstack should have been cleared on unlock/onboarding completion
        assertFalse(vm.popBackStack())
    }

    @Test
    fun utilityCoverReadOnlyPinVerificationNeverTriggersLockoutOrIntruderLogs() {
        val ctx = ApplicationProvider.getApplicationContext<VaultApplication>()
        val sec = PinSecurityManager(ctx)
        sec.safeResetAuth()
        assertTrue(sec.setPin("2580"))
        assertTrue(sec.setDecoyPin("9999"))

        // Repeated 4..8 digit numbers entered in CalculatorCover must NOT trigger lockout or intruder logs
        val nonPins = listOf("1234", "5678", "1000", "2026", "123456", "98765432", "4242", "1111")
        nonPins.forEach { num ->
            val result = sec.verifyPinForUtilityCover(num)
            assertTrue(result is PinSecurityManager.VerificationResult.Failed)
        }
        assertEquals(0L, sec.getLockoutRemainingMs())
        assertTrue(sec.getIntruderLogs().isEmpty())

        // Valid real & decoy pins still succeed on utility cover
        assertTrue(sec.verifyPinForUtilityCover("2580") is PinSecurityManager.VerificationResult.Success)
        assertTrue(sec.verifyPinForUtilityCover("9999") is PinSecurityManager.VerificationResult.DecoySuccess)
    }

    @Test
    fun missingMediaRoutesDoNotCrashDuringComposition() {
        val activity = composeRule.activity
        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]
        composeRule.runOnUiThread {
            vm.securityManager.isFirstTimeSetupDone = true
            vm.unlockVault(isDecoy = false)
        }
        composeRule.waitForIdle()

        val missingRoutes = listOf(
            Screen.VideoPlayer(888888L),
            Screen.NoteViewer(888888L),
            Screen.PhotoSlideshow(888888L),
            Screen.PdfViewer(888888L),
            Screen.PhotoMarkup(888888L),
            Screen.TextFileEditor(888888L),
            Screen.ZipArchiveViewer(888888L)
        )
        for (route in missingRoutes) {
            composeRule.runOnUiThread { vm.navigateTo(route) }
            composeRule.waitForIdle()
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h560dp", fontScale = 1.5f)
    fun compactPhoneWithLargeFontScaleComposesCoreScreensWithoutException() {
        val activity = composeRule.activity
        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]
        val screensToCheck = listOf(
            Screen.SimCover,
            Screen.CalculatorCover,
            Screen.NotesCover,
            Screen.WeatherCover,
            Screen.ClockCover,
            Screen.PinEntry
        )
        for (screen in screensToCheck) {
            composeRule.runOnUiThread { vm.navigateTo(screen) }
            composeRule.waitForIdle()
        }

        composeRule.runOnUiThread {
            vm.securityManager.isFirstTimeSetupDone = true
            vm.unlockVault(isDecoy = false)
        }
        composeRule.waitForIdle()

        listOf(
            Screen.SecretWallet,
            Screen.AudioPlayer(1L),
            Screen.Diagnostics,
            Screen.FileManager
        ).forEach { screen ->
            composeRule.runOnUiThread { vm.navigateTo(screen) }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun notificationAndTileResourcesDoNotUseAdaptiveLauncherMipmap() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val jobService = File("src/main/java/com/example/data/background/VaultMaintenanceJobService.kt").readText()
        val syncHelper = File("src/main/java/com/example/data/fargallery/FarGallerySyncHelpers.kt").readText()
        val statIcon = File("src/main/res/drawable/ic_stat_sim_service.xml")

        assertTrue("Monochrome notification/tile vector ic_stat_sim_service.xml must exist", statIcon.exists())
        val tileBlock = manifest.substringAfter(".security.VaultLockTileService").substringBefore("</service>")
        assertTrue(
            "VaultLockTileService must use monochrome @drawable/ic_stat_sim_service",
            tileBlock.contains("android:icon=\"@drawable/ic_stat_sim_service\"")
        )
        assertFalse("VaultMaintenanceJobService must not use R.mipmap.ic_launcher", jobService.contains("R.mipmap.ic_launcher"))
        assertFalse("FarGallerySyncHelpers must not use R.mipmap.ic_launcher", syncHelper.contains("R.mipmap.ic_launcher"))
    }

    @Test
    fun sourceFilesStayModularUnder500LinesAndLocaleSafe() {
        val javaRoot = File("src/main/java")
        val oversized = mutableListOf<String>()
        val unsafeFormat = mutableListOf<String>()

        javaRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val lines = file.readLines()
                if (lines.size >= 500) {
                    oversized.add("${file.path} (${lines.size} lines)")
                }
                lines.forEachIndexed { idx, line ->
                    if (line.contains("String.format(") && !line.contains("Locale")) {
                        unsafeFormat.add("${file.path}:${idx + 1}")
                    }
                }
            }

        assertTrue("Files >= 500 lines found: $oversized", oversized.isEmpty())
        assertTrue("Locale-unsafe String.format calls found: $unsafeFormat", unsafeFormat.isEmpty())
    }

    @Test
    fun obsidianAuroraEmptyStateArtworkAndSecondaryScreensRenderCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<VaultApplication>()
        val drawables = listOf(
            R.drawable.img_empty_audio_minimal_1798368355935,
            R.drawable.img_empty_trash_minimal_1798557784731,
            R.drawable.img_empty_albums_minimal_1798368355363,
            R.drawable.img_empty_notes_minimal_1798368356351,
            R.drawable.img_vault_hero_minimal_1798279075930,
            R.drawable.img_empty_vault_minimal_1798279077223,
            R.drawable.img_security_core_minimal_1798368356715,
            R.drawable.img_onboarding_shield_minimal_1798279076694,
            R.drawable.img_storage_radar_minimal_1798368356675,
            R.drawable.img_empty_duplicates_minimal_1798557785328,
            R.drawable.img_empty_videos_minimal_1798557785532,
            R.drawable.img_empty_search_minimal_1798557785282,
            R.drawable.img_empty_wallet_minimal_1798633858200,
            R.drawable.img_empty_pdf_studio_minimal_1798633857770,
            R.drawable.img_empty_scanner_minimal_1798633857746,
            R.drawable.img_far_gallery_bridge_minimal_1798633858016
        )
        drawables.forEach { resId ->
            assertTrue("Missing drawable resource $resId", ctx.resources.getDrawable(resId, ctx.theme) != null)
        }

        val activity = composeRule.activity
        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]
        composeRule.runOnUiThread {
            vm.securityManager.isFirstTimeSetupDone = true
            vm.unlockVault(isDecoy = false)
            vm.navigateTo(Screen.IntruderLogs)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No Intrusion Attempts").assertExists()

        composeRule.runOnUiThread { vm.navigateTo(Screen.Duplicates) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Find Duplicate Files").assertExists()

        composeRule.runOnUiThread { vm.navigateTo(Screen.ErrorLog) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("error_log_summary_card").assertExists()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("error_log_empty_state"))
        composeRule.onNodeWithText("No errors or crashes logged").assertExists()

        composeRule.runOnUiThread { vm.navigateTo(Screen.FirstTimePermissions) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Set Up Private Safe").assertExists()
    }
}
