package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.security.AlbumViewStyle
import com.example.security.CardBorderStyle
import com.example.security.CornerProfile
import com.example.security.DefaultVaultSort
import com.example.security.DensityProfile
import com.example.security.DisguiseMode
import com.example.security.ImageFitMode
import com.example.security.KeypadVisualStyle
import com.example.security.NavBarStyle
import com.example.security.PinDotMaskStyle
import com.example.security.SlideshowTransition
import com.example.security.ThumbnailAspectRatio
import com.example.security.VaultCustomizationDefaults
import com.example.security.VaultCustomizationExtras
import com.example.security.VaultCustomizationPresets
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationState
import com.example.security.VaultCustomizationStore
import com.example.security.VideoAspectMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.buildVaultColorScheme
import com.example.ui.theme.buildVaultTypography
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomizationSuiteTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun urduContext(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ur"))
        return base.createConfigurationContext(config)
    }

    @Before
    fun setUp() {
        VaultCustomizationStore.install(appContext())
        VaultCustomizationStore.resetAll()
    }

    @After
    fun tearDown() {
        VaultCustomizationStore.resetAll()
        VaultCustomizationStore.savedPresets.value.forEach { preset ->
            VaultCustomizationStore.deletePreset(preset.id)
        }
    }

    @Test
    fun exportAndImportPresetRoundTripsNonSensitiveFields() {
        val state = VaultCustomizationState(
            customAccentHueEnabled = true,
            customAccentHueDegrees = 142f,
            cornerProfile = CornerProfile.SOFT,
            densityProfile = DensityProfile.COMPACT,
            galleryGridColumns = 4,
            showGridCaptions = false,
            extras = VaultCustomizationExtras(
                accentSaturation = 0.88f,
                glassIntensity = 0.35f,
                cardBorderStyle = CardBorderStyle.SUBTLE_GLOW,
                gradientMeshHeaderEnabled = false,
                reduceMotionEnabled = true,
                navBarStyle = NavBarStyle.COMPACT_STRIP,
                showBottomBarLabels = false,
                showMediaBadges = false,
                showFileExtensions = false,
                compactHomeHero = true,
                thumbnailAspectRatio = ThumbnailAspectRatio.PORTRAIT_3_4,
                defaultSortOrder = DefaultVaultSort.LARGEST,
                defaultAlbumView = AlbumViewStyle.LIST,
                keypadStyle = KeypadVisualStyle.GLASS_TILES,
                pinDotMaskStyle = PinDotMaskStyle.RINGS,
                showKeypadHints = false,
                slideshowIntervalSec = 8,
                slideshowTransition = SlideshowTransition.SLIDE,
                defaultImageFit = ImageFitMode.FILL_CROP,
                viewerBarsAutoHideSec = 0,
                tapEdgeToNavigate = false,
                keepScreenAwakeViewer = false,
                defaultPlaybackSpeed = 1.5f,
                doubleTapSkipSec = 15,
                defaultVideoAspect = VideoAspectMode.ZOOM,
                swipeBrightnessVolumeEnabled = false,
                autoPlayNextItem = false,
                playerControlsHideSec = 5
            )
        )

        val json = VaultCustomizationPresets.exportPresetJson("Emerald Compact", state)
        val parsed = VaultCustomizationPresets.importPresetJson(json).getOrThrow()

        assertEquals("Emerald Compact", parsed.name)
        assertFalse(parsed.isBuiltIn)
        val s = parsed.snapshot
        assertTrue(s.customAccentHueEnabled)
        assertEquals(142f, s.customAccentHueDegrees, 0.01f)
        assertEquals(0.88f, s.accentSaturation, 0.01f)
        assertEquals(0.35f, s.glassIntensity, 0.01f)
        assertEquals(CardBorderStyle.SUBTLE_GLOW, s.cardBorderStyle)
        assertEquals(NavBarStyle.COMPACT_STRIP, s.navBarStyle)
        assertEquals(ThumbnailAspectRatio.PORTRAIT_3_4, s.thumbnailAspectRatio)
        assertEquals(DefaultVaultSort.LARGEST, s.defaultSortOrder)
        assertEquals(AlbumViewStyle.LIST, s.defaultAlbumView)
        assertEquals(KeypadVisualStyle.GLASS_TILES, s.keypadStyle)
        assertEquals(PinDotMaskStyle.RINGS, s.pinDotMaskStyle)
        assertEquals(8, s.slideshowIntervalSec)
        assertEquals(SlideshowTransition.SLIDE, s.slideshowTransition)
        assertEquals(ImageFitMode.FILL_CROP, s.defaultImageFit)
        assertEquals(1.5f, s.defaultPlaybackSpeed, 0.01f)
        assertEquals(15, s.doubleTapSkipSec)
        assertEquals(VideoAspectMode.ZOOM, s.defaultVideoAspect)
        assertEquals(5, s.playerControlsHideSec)
    }

    @Test
    fun exportExcludesSecretsAndApplyPreservesLocalSensitiveFields() {
        val sensitive = VaultCustomizationState(
            coverTitleOverrides = mapOf(DisguiseMode.CLOCK.name to "Secret Clock Title"),
            clockUnlockTapCount = 7,
            coverLongPressMs = 1500L,
            folderThumbOverrides = mapOf("Private" to "HIDE"),
            recentSearchQueries = listOf("passport", "bank"),
            extras = VaultCustomizationExtras(
                decoyWelcomeGreeting = "Fake Welcome Msg",
                customLockSubtitle = "Private Lock Note",
                pinAutoSubmit = false,
                wrongPinShakeLevel = 2
            )
        )

        val json = VaultCustomizationPresets.exportPresetJson("Public Share", sensitive)
        val forbiddenTokens = listOf(
            "decoyWelcomeGreeting",
            "customLockSubtitle",
            "coverTitleOverrides",
            "clockUnlockTapCount",
            "coverLongPressMs",
            "folderThumbOverrides",
            "recentSearchQueries",
            "pinAutoSubmit",
            "wrongPinShakeLevel",
            "Fake Welcome Msg",
            "Private Lock Note",
            "Secret Clock Title",
            "passport"
        )
        forbiddenTokens.forEach { token ->
            assertFalse("Exported JSON leaked $token", json.contains(token))
        }

        val neon = VaultCustomizationPresets.BUILT_IN.first { it.id == "builtin_cyber_neon" }
        val applied = VaultCustomizationPresets.applyTo(sensitive, neon.snapshot)

        assertEquals("Fake Welcome Msg", applied.extras.decoyWelcomeGreeting)
        assertEquals("Private Lock Note", applied.extras.customLockSubtitle)
        assertFalse(applied.extras.pinAutoSubmit)
        assertEquals(2, applied.extras.wrongPinShakeLevel)
        assertEquals("Secret Clock Title", applied.coverTitleOverrides[DisguiseMode.CLOCK.name])
        assertEquals(7, applied.clockUnlockTapCount)
        assertEquals(1500L, applied.coverLongPressMs)
        assertEquals("HIDE", applied.folderThumbOverrides["Private"])
        assertEquals(listOf("passport", "bank"), applied.recentSearchQueries)
        assertEquals(CardBorderStyle.SUBTLE_GLOW, applied.extras.cardBorderStyle)
    }

    @Test
    fun importRejectsMalformedOversizedAndUnsupportedVersions() {
        assertTrue(VaultCustomizationPresets.importPresetJson("").isFailure)
        assertTrue(VaultCustomizationPresets.importPresetJson("{not-json").isFailure)
        assertTrue(
            VaultCustomizationPresets.importPresetJson("""{"schemaVersion":99,"snapshot":{}}""").isFailure
        )
        assertTrue(
            VaultCustomizationPresets.importPresetJson("""{"schemaVersion":1}""").isFailure
        )
        val oversized = "a".repeat(VaultCustomizationPresets.MAX_JSON_BYTES + 10)
        assertTrue(VaultCustomizationPresets.importPresetJson(oversized).isFailure)
    }

    @Test
    fun extrasSanitizeClampsBoundsAndSnapsDisallowedValues() {
        val raw = VaultCustomizationExtras(
            accentSaturation = 9.0f,
            glassIntensity = -1.0f,
            wrongPinShakeLevel = 99,
            customLockSubtitle = "x".repeat(120),
            decoyWelcomeGreeting = "y".repeat(120),
            slideshowIntervalSec = 42,
            viewerBarsAutoHideSec = 99,
            defaultPlaybackSpeed = 4.5f,
            doubleTapSkipSec = 7,
            playerControlsHideSec = 77
        )
        val clean = raw.sanitized()
        assertEquals(1.0f, clean.accentSaturation, 0.001f)
        assertEquals(0.0f, clean.glassIntensity, 0.001f)
        assertEquals(2, clean.wrongPinShakeLevel)
        assertEquals(64, clean.customLockSubtitle.length)
        assertEquals(48, clean.decoyWelcomeGreeting.length)
        assertEquals(12, clean.slideshowIntervalSec)
        assertEquals(6, clean.viewerBarsAutoHideSec)
        assertEquals(2.0f, clean.defaultPlaybackSpeed, 0.001f)
        assertEquals(5, clean.doubleTapSkipSec)
        assertEquals(8, clean.playerControlsHideSec)
    }

    @Test
    fun pinnedTabsNeverHiddenAndResetAllPreservesSavedPresets() {
        val sanitized = VaultCustomizationRules.sanitizeHiddenBottomTabs(
            setOf("ALL", "SETTINGS", "ALBUMS", "UNKNOWN")
        )
        assertFalse(sanitized.contains("ALL"))
        assertFalse(sanitized.contains("SETTINGS"))
        assertTrue(sanitized.contains("ALBUMS"))
        assertFalse(sanitized.contains("UNKNOWN"))
        assertEquals(
            VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS.size,
            VaultCustomizationRules.sanitizeBottomTabOrder(listOf("ALBUMS", "ALL")).size
        )

        VaultCustomizationStore.updateExtras { it.copy(compactHomeHero = true) }
        val saved = requireNotNull(VaultCustomizationStore.saveCurrentPreset("My Keeper"))
        assertTrue(VaultCustomizationStore.savedPresets.value.any { it.id == saved.id })
        assertFalse(VaultCustomizationStore.renamePreset(saved.id, "   "))
        assertTrue(VaultCustomizationStore.renamePreset(saved.id, "Night Reader"))
        assertEquals("Night Reader", VaultCustomizationStore.savedPresets.value.first { it.id == saved.id }.name)

        VaultCustomizationStore.resetAll()
        assertFalse(VaultCustomizationStore.current.extras.compactHomeHero)
        assertTrue(VaultCustomizationStore.savedPresets.value.any { it.id == saved.id })

        VaultCustomizationStore.deletePreset(saved.id)
        assertFalse(VaultCustomizationStore.savedPresets.value.any { it.id == saved.id })
    }

    @Test
    fun themeSurfacesAndExpandedTypographyRespondToSettings() {
        val monoFont = buildVaultTypography(TypographyStyle.MONO_TECH).displayLarge.fontFamily
        val naskhFont = buildVaultTypography(TypographyStyle.CLASSIC_NASKH).displayLarge.fontFamily
        val modernFont = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC).displayLarge.fontFamily
        assertNotEquals(modernFont, monoFont)
        assertNotEquals(modernFont, naskhFont)

        val lowGlass = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.EMERALD_MINT,
            glassIntensity = 0.0f,
            cardBorderStyle = CardBorderStyle.BORDERLESS
        )
        val highGlass = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.EMERALD_MINT,
            glassIntensity = 1.0f,
            cardBorderStyle = CardBorderStyle.SUBTLE_GLOW
        )
        assertTrue(highGlass.glassFill.alpha < lowGlass.glassFill.alpha)
        assertEquals(Color.Transparent, lowGlass.outline)
        assertNotEquals(Color.Transparent, highGlass.outline)

        val hexScheme = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.EMERALD_MINT,
            colorOverrides = com.example.security.ColorOverridesConfig(
                primaryHex = "#FF5500",
                amoledPureBlackOverride = true
            )
        )
        assertEquals(Color(0xFF000000), hexScheme.bg)
        assertEquals(Color(0xFFFF5500), hexScheme.accentSolid)
    }

    @Test
    fun wave2HexContrastTabSanitizationAndDecoyThemeIsolation() {
        val hex = com.example.security.ColorHexUtils
        assertEquals("#10B981", hex.normalizeHexOrNull("10b981"))
        assertEquals(null, hex.normalizeHexOrNull("#12ZZ34"))
        assertEquals(
            com.example.security.WcagLevel.AAA,
            hex.wcagLevel(Color.White, Color.Black)
        )
        assertEquals(
            com.example.security.WcagLevel.LOW,
            hex.wcagLevel(Color(0xFF666666), Color(0xFF777777))
        )

        val state = VaultCustomizationState(
            wave2 = com.example.security.VaultCustomizationWave2(
                colors = com.example.security.ColorOverridesConfig(primaryHex = "#123456", amoledPureBlackOverride = true),
                tabs = com.example.security.TabAppearanceConfig(
                    customLabels = mapOf("ALL" to "VeryLongTabNameBeyondLimit", "BOGUS" to "Skip"),
                    customIcons = mapOf("PHOTOS" to "star", "FILES" to "invalid_icon"),
                    navBadgeStyle = com.example.security.NavBadgeStyle.DOT
                ),
                screens = com.example.security.ScreenLayoutsConfig(
                    homeHeroStyle = com.example.security.HomeHeroStyle.MINIMAL_GREETING,
                    noteEditorFont = com.example.security.NoteEditorFont.MONO,
                    noteLineSpacing = 9.0f,
                    notePaperStyle = com.example.security.NotePaperStyle.SEPIA,
                    audioStageStyle = com.example.security.AudioStageStyle.CLEAN_CARD
                ),
                disguise = com.example.security.DisguiseSkinsConfig(
                    calculatorSkin = com.example.security.CalculatorSkin.RETRO_LEDGER,
                    clockCoverSkin = com.example.security.ClockCoverSkin.DIGITAL_OLED
                ),
                decoyTheme = com.example.security.DecoyThemeConfig(
                    separateThemeEnabled = true,
                    decoyAccentHueDegrees = 42f,
                    decoyForceDark = false
                )
            )
        )
        val json = VaultCustomizationPresets.exportPresetJson("Wave 2 Profile", state)
        assertFalse("Exported JSON leaked decoyTheme", json.contains("decoyTheme"))
        assertFalse("Exported JSON leaked decoyAccentHueDegrees", json.contains("decoyAccentHueDegrees"))

        val parsed = VaultCustomizationPresets.importPresetJson(json).getOrThrow()
        assertEquals("#123456", parsed.snapshot.wave2.colors.primaryHex)
        assertEquals("VeryLongTabNam", parsed.snapshot.wave2.tabs.customLabels["ALL"])
        assertFalse(parsed.snapshot.wave2.tabs.customLabels.containsKey("BOGUS"))
        assertEquals("star", parsed.snapshot.wave2.tabs.customIcons["PHOTOS"])
        assertFalse(parsed.snapshot.wave2.tabs.customIcons.containsKey("FILES"))
        assertEquals(2.0f, parsed.snapshot.wave2.screens.noteLineSpacing, 0.001f)
        assertEquals(com.example.security.CalculatorSkin.RETRO_LEDGER, parsed.snapshot.wave2.disguise.calculatorSkin)

        val applied = VaultCustomizationPresets.applyTo(state, parsed.snapshot)
        assertTrue(applied.wave2.decoyTheme.separateThemeEnabled)
        assertEquals(42f, applied.wave2.decoyTheme.decoyAccentHueDegrees, 0.001f)
        assertEquals(false, applied.wave2.decoyTheme.decoyForceDark)
    }

    @Test
    fun customizationStringsResolveInEnglishAndUrduWithMatchingPlaceholders() {
        val en = appContext()
        val ur = urduContext(en)

        val plainKeys = listOf(
            R.string.cust_presets_title,
            R.string.cust_atmosphere_title,
            R.string.cust_home_layout_title,
            R.string.cust_lock_title,
            R.string.cust_photo_viewer_title,
            R.string.cust_font_pairing,
            R.string.cust_accent_saturation,
            R.string.cust_nav_style_title,
            R.string.cust_keypad_style_title,
            R.string.cust_pin_mask_title,
            R.string.cust_default_sort_title,
            R.string.cust_default_album_view_title,
            R.string.w2_color_studio_title,
            R.string.w2_tabs_icons_title,
            R.string.w2_screens_title,
            R.string.w2_disguise_title,
            R.string.w2_inplace_title
        )
        plainKeys.forEach { resId ->
            assertTrue("EN blank for $resId", en.getString(resId).isNotBlank())
            assertTrue("UR blank for $resId", ur.getString(resId).isNotBlank())
        }

        assertTrue(en.getString(R.string.cust_preset_saved_fmt, "Test").contains("Test"))
        assertTrue(ur.getString(R.string.cust_preset_saved_fmt, "ٹیسٹ").contains("ٹیسٹ"))
        assertTrue(en.getString(R.string.cust_preset_applied_fmt, "Neon").contains("Neon"))
        assertTrue(ur.getString(R.string.cust_preset_applied_fmt, "نیون").contains("نیون"))
        assertTrue(en.getString(R.string.cust_preset_import_ok_fmt, "Paper").contains("Paper"))
        assertTrue(ur.getString(R.string.cust_preset_import_ok_fmt, "پیپر").contains("پیپر"))
        assertTrue(en.getString(R.string.cust_custom_hue_on_fmt, 180).contains("180"))
        assertTrue(ur.getString(R.string.cust_custom_hue_on_fmt, 180).contains("180"))
        assertTrue(en.getString(R.string.cust_seconds_short_fmt, 5).contains("5"))
        assertTrue(ur.getString(R.string.cust_seconds_short_fmt, 5).contains("5"))
        assertTrue(en.getString(R.string.w2_wcag_aaa_fmt, 12.3f).contains("12.3"))
        assertTrue(ur.getString(R.string.w2_wcag_aaa_fmt, 12.3f).contains("12.3"))
        assertTrue(en.getString(R.string.w3_markup_strength_fmt, 85).contains("85"))
        assertTrue(ur.getString(R.string.w3_markup_strength_fmt, 85).contains("85"))
        assertTrue(en.getString(R.string.w3_home_focus_calm).isNotBlank())
        assertTrue(ur.getString(R.string.w3_home_focus_calm).isNotBlank())
    }

    @Test
    fun wave3FocusModeAndDecoyStarterPackStayIsolatedAndRoundTrip() {
        VaultCustomizationStore.updateWave2 { w ->
            w.copy(screens = w.screens.copy(homeFocusMode = true))
        }
        assertTrue(VaultCustomizationStore.current.wave2.screens.homeFocusMode)
        val json = VaultCustomizationPresets.exportPresetJson("Calm", VaultCustomizationStore.current)
        val parsed = VaultCustomizationPresets.importPresetJson(json).getOrThrow()
        assertTrue(parsed.snapshot.wave2.screens.homeFocusMode)

        val ctx = appContext()
        com.example.security.DecoyStarterVaultStore.install(ctx)
        com.example.security.DecoyStarterVaultStore.setEnabled(false)
        assertTrue(com.example.security.DecoyStarterVaultStore.items.value.isEmpty())
        com.example.security.DecoyStarterVaultStore.setEnabled(true)
        val decoyItems = com.example.security.DecoyStarterVaultStore.items.value
        assertEquals(7, decoyItems.size)
        assertTrue(decoyItems.all { it.id < 0L })
        com.example.security.DecoyStarterVaultStore.setEnabled(false)
    }
}
