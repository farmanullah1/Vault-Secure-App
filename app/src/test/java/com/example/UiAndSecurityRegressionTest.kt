package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.security.PinSecurityManager
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
}
