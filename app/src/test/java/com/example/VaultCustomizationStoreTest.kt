package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.security.CornerProfile
import com.example.security.DensityProfile
import com.example.security.DisguiseMode
import com.example.security.PanicAction
import com.example.security.VaultCustomizationDefaults
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.contrastingOnColor
import com.example.ui.util.Haptics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VaultCustomizationStoreTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        VaultCustomizationStore.install(app)
        VaultCustomizationStore.resetAll()
    }

    @Test
    fun sanitizeBottomTabOrder_dedupesAndAppendsMissingDefaults() {
        val result = VaultCustomizationRules.sanitizeBottomTabOrder(
            listOf("FILES", "UNKNOWN", "FILES", "PHOTOS")
        )
        assertEquals(listOf("FILES", "PHOTOS", "ALL", "ALBUMS", "SETTINGS"), result)
    }

    @Test
    fun sanitizeHiddenBottomTabs_neverHidesProtectedTabs() {
        val hidden = VaultCustomizationRules.sanitizeHiddenBottomTabs(
            setOf("ALL", "SETTINGS", "ALBUMS", "BOGUS")
        )
        assertFalse(hidden.contains("ALL"))
        assertFalse(hidden.contains("SETTINGS"))
        assertFalse(hidden.contains("BOGUS"))
        assertTrue(hidden.contains("ALBUMS"))
    }

    @Test
    fun sanitizeLandingTab_fallsBackToAllWhenTargetHidden() {
        assertEquals("ALL", VaultCustomizationRules.sanitizeLandingTab("ALBUMS", setOf("ALBUMS")))
        assertEquals("ALL", VaultCustomizationRules.sanitizeLandingTab("UNKNOWN", emptySet()))
        assertEquals("FILES", VaultCustomizationRules.sanitizeLandingTab("FILES", setOf("ALBUMS")))
    }

    @Test
    fun sanitizeQuickActionOrder_preservesKnownAndCompletesDefaults() {
        val ordered = VaultCustomizationRules.sanitizeQuickActionOrder(
            listOf("qa_pdf_studio", "qa_wallet", "qa_pdf_studio", "qa_fake")
        )
        assertEquals("qa_pdf_studio", ordered.first())
        assertEquals("qa_wallet", ordered[1])
        assertEquals(VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS.size, ordered.size)
        assertEquals(VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS.toSet(), ordered.toSet())
    }

    @Test
    fun resolvePanicAction_fallsBackWhenDecoyPinUnset() {
        assertEquals(PanicAction.LOCK_COVER, VaultCustomizationRules.resolvePanicAction(PanicAction.OPEN_DECOY, hasDecoyPin = false))
        assertEquals(PanicAction.OPEN_DECOY, VaultCustomizationRules.resolvePanicAction(PanicAction.OPEN_DECOY, hasDecoyPin = true))
        assertEquals(PanicAction.PAUSE_AND_LOCK, VaultCustomizationRules.resolvePanicAction(PanicAction.PAUSE_AND_LOCK, hasDecoyPin = false))
    }

    @Test
    fun formatExportName_sanitizesPrefixAndDeduplicatesExtension() {
        assertEquals("MY_scan_01.pdf", VaultCustomizationRules.formatExportName("MY/", "scan_01", "pdf"))
        assertEquals("VAULT_report.pdf", VaultCustomizationRules.formatExportName("VAULT_", "VAULT_report.pdf", "pdf"))
        assertEquals("TAG_document.pdf", VaultCustomizationRules.formatExportName("TAG_", "   ", ".pdf"))
    }

    @Test
    fun customAccentColors_handlesWraparoundAndYieldsLegibleOnColor() {
        val (primaryNeg, secondaryNeg) = VaultCustomizationRules.customAccentColors(-30f, isDark = true)
        val (primaryPos, secondaryPos) = VaultCustomizationRules.customAccentColors(330f, isDark = true)
        assertEquals(primaryPos, primaryNeg)
        assertEquals(secondaryPos, secondaryNeg)
        assertNotEquals(primaryPos, contrastingOnColor(primaryPos))

        val (lightPrimary, _) = VaultCustomizationRules.customAccentColors(210f, isDark = false)
        assertNotEquals(lightPrimary, contrastingOnColor(lightPrimary))
    }

    @Test
    fun store_persistsClampsMapsAndResetsAll() {
        VaultCustomizationStore.update {
            it.copy(
                customAccentHueEnabled = true,
                customAccentHueDegrees = 999f,
                cornerProfile = CornerProfile.SOFT,
                densityProfile = DensityProfile.COMPACT,
                hiddenBottomTabs = setOf("ALL", "ALBUMS"),
                landingTabKey = "ALBUMS",
                galleryGridColumns = 9,
                clockUnlockTapCount = 12,
                coverLongPressMs = 200L,
                watermarkOpacity = 0.99f,
                watermarkAngleDeg = -90f,
                hapticLevel = Haptics.Level.STRONG
            )
        }
        VaultCustomizationStore.setFolderThumbOverride("Receipts", "BLUR")
        VaultCustomizationStore.setCoverTitleOverride(DisguiseMode.NOTES, "Field Notes")

        // Re-install from SharedPreferences to verify persistence round-trip
        VaultCustomizationStore.install(app)
        val s = VaultCustomizationStore.current
        assertTrue(s.customAccentHueEnabled)
        assertEquals(360f, s.customAccentHueDegrees, 0.01f)
        assertEquals(CornerProfile.SOFT, s.cornerProfile)
        assertEquals(DensityProfile.COMPACT, s.densityProfile)
        assertFalse(s.hiddenBottomTabs.contains("ALL"))
        assertTrue(s.hiddenBottomTabs.contains("ALBUMS"))
        assertEquals("ALL", s.landingTabKey)
        assertEquals(0, s.galleryGridColumns)
        assertEquals(6, s.clockUnlockTapCount)
        assertEquals(600L, s.coverLongPressMs)
        assertEquals(0.35f, s.watermarkOpacity, 0.001f)
        assertEquals(-45f, s.watermarkAngleDeg, 0.01f)
        assertEquals(Haptics.Level.STRONG, s.hapticLevel)
        assertEquals(Haptics.Level.STRONG, Haptics.level)
        assertEquals("BLUR", s.folderThumbOverrides["Receipts"])
        assertEquals("Field Notes", s.coverTitleOverrides[DisguiseMode.NOTES.name])

        VaultCustomizationStore.resetAll()
        assertEquals(CornerProfile.BALANCED, VaultCustomizationStore.current.cornerProfile)
        assertEquals(Haptics.Level.LIGHT, Haptics.level)
        assertTrue(VaultCustomizationStore.current.folderThumbOverrides.isEmpty())
    }
}
