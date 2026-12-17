package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import com.example.data.health.ErrorCategory
import com.example.security.PinSecurityManager
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.Typography
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.VaultType
import com.example.ui.theme.buildVaultColorScheme
import com.example.ui.theme.buildVaultTypography
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.tabular
import com.example.ui.util.countWords
import com.example.ui.util.formatClockMinutes
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.VaultViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndAppearanceTest {

    @Test
    fun `theme mode enum parses ids including scheduled and falls back to SYSTEM`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("system"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromId("DARK"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromId("light"))
        assertEquals(ThemeMode.SCHEDULED, ThemeMode.fromId("scheduled"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("unknown"))
    }

    @Test
    fun `scheduled dark window handles overnight and daytime spans accurately`() {
        val start = 20 * 60 // 20:00
        val end = 7 * 60    // 07:00
        assertTrue(ThemeMode.isMinuteInDarkWindow(20 * 60, start, end))
        assertTrue(ThemeMode.isMinuteInDarkWindow(23 * 60 + 30, start, end))
        assertTrue(ThemeMode.isMinuteInDarkWindow(5 * 60 + 15, start, end))
        assertFalse(ThemeMode.isMinuteInDarkWindow(7 * 60, start, end))
        assertFalse(ThemeMode.isMinuteInDarkWindow(13 * 60, start, end))

        assertTrue(
            ThemeMode.resolveIsDark(
                mode = ThemeMode.SCHEDULED,
                systemDark = false,
                scheduleStartMinutes = start,
                scheduleEndMinutes = end,
                nowMinutesOfDay = 22 * 60
            )
        )
        assertFalse(
            ThemeMode.resolveIsDark(
                mode = ThemeMode.SCHEDULED,
                systemDark = true,
                scheduleStartMinutes = start,
                scheduleEndMinutes = end,
                nowMinutesOfDay = 12 * 60
            )
        )
    }

    @Test
    fun `cover theme policy enum parses ids and falls back to MATCH_SYSTEM`() {
        assertEquals(CoverThemePolicy.MATCH_SYSTEM, CoverThemePolicy.fromId("match_system"))
        assertEquals(CoverThemePolicy.SYNC_VAULT, CoverThemePolicy.fromId("SYNC_VAULT"))
        assertEquals(CoverThemePolicy.ALWAYS_DARK, CoverThemePolicy.fromId("always_dark"))
        assertEquals(CoverThemePolicy.MATCH_SYSTEM, CoverThemePolicy.fromId(null))
        assertEquals(CoverThemePolicy.MATCH_SYSTEM, CoverThemePolicy.fromId("other"))
    }

    @Test
    fun `typography style and text scale preset scale font sizes accurately`() {
        assertEquals(TypographyStyle.MODERN_GEOMETRIC, TypographyStyle.fromId("modern_geometric"))
        assertEquals(TypographyStyle.EDITORIAL_CLASSIC, TypographyStyle.fromId("editorial_classic"))
        assertEquals(TypographyStyle.COMPACT_UTILITY, TypographyStyle.fromId("compact_utility"))
        assertEquals(TypographyStyle.MODERN_GEOMETRIC, TypographyStyle.fromId("invalid"))

        assertEquals(TextScalePreset.COMPACT, TextScalePreset.fromId("compact"))
        assertEquals(TextScalePreset.STANDARD, TextScalePreset.fromId("standard"))
        assertEquals(TextScalePreset.COMFORTABLE, TextScalePreset.fromId("comfortable"))
        assertEquals(TextScalePreset.LARGE, TextScalePreset.fromId("large"))
        assertEquals(TextScalePreset.STANDARD, TextScalePreset.fromId("other"))

        val modern = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC, TextScalePreset.STANDARD.scaleFactor)
        val largeModern = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC, TextScalePreset.LARGE.scaleFactor)
        val editorial = buildVaultTypography(TypographyStyle.EDITORIAL_CLASSIC)
        val compact = buildVaultTypography(TypographyStyle.COMPACT_UTILITY)

        assertNotEquals(modern.displayLarge.fontFamily, editorial.displayLarge.fontFamily)
        assertTrue(compact.bodyLarge.fontSize < modern.bodyLarge.fontSize)
        assertTrue(largeModern.bodyMedium.fontSize > modern.bodyMedium.fontSize)
    }

    @Test
    fun `buildVaultColorScheme switches surfaces including Midnight Dusk and Warm Sepia`() {
        val amoledScheme = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.EMERALD_MINT,
            darkSurfaceStyle = DarkSurfaceStyle.AMOLED
        )
        assertTrue(amoledScheme.isDark)
        assertEquals(Color(0xFF000000), amoledScheme.bg)
        assertEquals(Color(0xFF000000), amoledScheme.coverBackground)

        val duskScheme = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.EMERALD_MINT,
            darkSurfaceStyle = DarkSurfaceStyle.MIDNIGHT_DUSK
        )
        assertTrue(duskScheme.isDark)
        assertEquals(Color(0xFF0B101B), duskScheme.bg)
        assertEquals(Color(0xFF131A29), duskScheme.surface1)

        val lightScheme = buildVaultColorScheme(
            isDark = false,
            palette = VaultPalette.EMERALD_MINT,
            highContrastDaylight = false,
            lightSurfaceStyle = LightSurfaceStyle.DAYLIGHT
        )
        assertFalse(lightScheme.isDark)
        assertEquals(Color(0xFFF4F7FB), lightScheme.bg)
        assertEquals(Color(0xFF0F172A), lightScheme.textPrimary)

        val sepiaScheme = buildVaultColorScheme(
            isDark = false,
            palette = VaultPalette.EMERALD_MINT,
            lightSurfaceStyle = LightSurfaceStyle.WARM_SEPIA
        )
        assertFalse(sepiaScheme.isDark)
        assertEquals(Color(0xFFFBF5E8), sepiaScheme.bg)
        assertEquals(Color(0xFF332619), sepiaScheme.textPrimary)

        val highContrastLight = buildVaultColorScheme(
            isDark = false,
            palette = VaultPalette.EMERALD_MINT,
            highContrastDaylight = true
        )
        assertEquals(Color(0xFFFFFFFF), highContrastLight.bg)
        assertEquals(Color(0xFF020617), highContrastLight.textPrimary)
    }

    @Test
    fun `format utils produce readable relative timestamps clock minutes and word counts`() {
        val now = 1_750_000_000_000L
        assertEquals("Just now", formatRelativeTime(now - 25_000L, now))
        assertEquals("12m ago", formatRelativeTime(now - 12 * 60_000L, now))
        assertEquals("3h ago", formatRelativeTime(now - 3 * 3_600_000L, now))
        assertEquals("Yesterday", formatRelativeTime(now - 26 * 3_600_000L, now))
        assertEquals("5d ago", formatRelativeTime(now - 5 * 86_400_000L, now))

        assertEquals("8:00 PM", formatClockMinutes(20 * 60))
        assertEquals("7:00 AM", formatClockMinutes(7 * 60))
        assertEquals("12:05 AM", formatClockMinutes(5))

        assertEquals(0, countWords("   \n\t "))
        assertEquals(4, countWords("Keep this private note"))
    }

    @Test
    fun `pin security manager persists all cycle 1 and cycle 2 appearance preferences`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = PinSecurityManager(context)

        manager.themeModeId = ThemeMode.SCHEDULED.id
        manager.coverThemePolicyId = CoverThemePolicy.ALWAYS_DARK.id
        manager.typographyStyleId = TypographyStyle.EDITORIAL_CLASSIC.id
        manager.isHighContrastDaylightEnabled = true
        manager.darkSurfaceStyleId = DarkSurfaceStyle.MIDNIGHT_DUSK.id
        manager.lightSurfaceStyleId = LightSurfaceStyle.WARM_SEPIA.id
        manager.textScalePresetId = TextScalePreset.COMFORTABLE.id
        manager.scheduleStartMinutes = 21 * 60 + 30
        manager.scheduleEndMinutes = 6 * 60 + 45
        manager.isAmbientTintEnabled = false

        val reloaded = PinSecurityManager(context)
        assertEquals(ThemeMode.SCHEDULED.id, reloaded.themeModeId)
        assertEquals(CoverThemePolicy.ALWAYS_DARK.id, reloaded.coverThemePolicyId)
        assertEquals(TypographyStyle.EDITORIAL_CLASSIC.id, reloaded.typographyStyleId)
        assertTrue(reloaded.isHighContrastDaylightEnabled)
        assertEquals(DarkSurfaceStyle.MIDNIGHT_DUSK.id, reloaded.darkSurfaceStyleId)
        assertEquals(LightSurfaceStyle.WARM_SEPIA.id, reloaded.lightSurfaceStyleId)
        assertEquals(TextScalePreset.COMFORTABLE.id, reloaded.textScalePresetId)
        assertEquals(21 * 60 + 30, reloaded.scheduleStartMinutes)
        assertEquals(6 * 60 + 45, reloaded.scheduleEndMinutes)
        assertFalse(reloaded.isAmbientTintEnabled)
    }

    @Test
    fun `all dark and light color schemes maintain high text and outline contrast`() {
        DarkSurfaceStyle.entries.forEach { darkStyle ->
            val scheme = buildVaultColorScheme(
                isDark = true,
                palette = VaultPalette.EMERALD_MINT,
                darkSurfaceStyle = darkStyle
            )
            assertTrue("Expected dark bg luminance for $darkStyle", scheme.bg.luminance() < 0.08f)
            assertTrue("Expected bright textPrimary on $darkStyle", scheme.textPrimary.luminance() > 0.70f)
            assertTrue("Expected readable textSecondary on $darkStyle", scheme.textSecondary.luminance() > 0.25f)
            assertNotEquals(scheme.surface1, scheme.textPrimary)
            assertTrue("OutlineStrong must be visible on dark surface", scheme.outlineStrong.luminance() > scheme.surface1.luminance())
        }

        LightSurfaceStyle.entries.forEach { lightStyle ->
            val scheme = buildVaultColorScheme(
                isDark = false,
                palette = VaultPalette.EMERALD_MINT,
                lightSurfaceStyle = lightStyle
            )
            assertTrue("Expected bright bg luminance for $lightStyle", scheme.bg.luminance() > 0.75f)
            assertTrue("Expected dark textPrimary on $lightStyle", scheme.textPrimary.luminance() < 0.10f)
            assertTrue("Expected readable textSecondary on $lightStyle", scheme.textSecondary.luminance() < 0.30f)
            assertNotEquals(scheme.surface1, scheme.textPrimary)
            assertTrue("OutlineStrong must be darker than light surface", scheme.outlineStrong.luminance() < scheme.surface1.luminance())
        }
    }

    @Test
    fun `vault viewmodel error banner supports reporting retry and clearing on dismiss or lock`() {
        val app = RuntimeEnvironment.getApplication()
        val vm = VaultViewModel(app)
        var retriedCount = 0

        vm.reportError(
            title = "Sync warning",
            message = "Could not read folder",
            category = ErrorCategory.STORAGE,
            showHealthShortcut = true
        ) {
            retriedCount++
        }

        val banner = vm.errorBanner.value
        assertNotNull(banner)
        assertEquals("Sync warning", banner?.title)
        assertTrue(banner?.canRetry == true)
        assertTrue(banner?.showHealthShortcut == true)

        vm.retryLastError()
        assertEquals(1, retriedCount)
        assertNull(vm.errorBanner.value)

        vm.reportError(title = "Transient", message = "Minor issue")
        assertNotNull(vm.errorBanner.value)
        vm.dismissError()
        assertNull(vm.errorBanner.value)

        vm.reportError(title = "Before lock", message = "Should clear on lock")
        assertNotNull(vm.errorBanner.value)
        vm.lockVault()
        assertNull(vm.errorBanner.value)
    }

    @Test
    fun `all 15 typography slots use bundled fonts and support tabular numerals`() {
        assertEquals(VaultType.displayLarge, Typography.displayLarge)
        TypographyStyle.entries.forEach { style ->
            val t = buildVaultTypography(style)
            val slots = listOf(
                t.displayLarge, t.displayMedium, t.displaySmall,
                t.headlineLarge, t.headlineMedium, t.headlineSmall,
                t.titleLarge, t.titleMedium, t.titleSmall,
                t.bodyLarge, t.bodyMedium, t.bodySmall,
                t.labelLarge, t.labelMedium, t.labelSmall
            )
            slots.forEach { textStyle ->
                assertNotNull("Expected bundled fontFamily on $style", textStyle.fontFamily)
                assertNotEquals(FontFamily.Default, textStyle.fontFamily)
            }
            val tabularNumeric = t.displayMedium.tabular(JetBrainsMonoFontFamily)
            assertEquals("tnum", tabularNumeric.fontFeatureSettings)
            assertEquals(JetBrainsMonoFontFamily, tabularNumeric.fontFamily)
        }
    }

    @Test
    fun `contrastingOnColor maintains WCAG readability across every VaultPalette`() {
        fun contrastRatio(a: Color, b: Color): Float {
            val l1 = max(a.luminance(), b.luminance()) + 0.05f
            val l2 = min(a.luminance(), b.luminance()) + 0.05f
            return l1 / l2
        }

        VaultPalette.entries.forEach { palette ->
            listOf(true, false).forEach { isDark ->
                val scheme = buildVaultColorScheme(isDark = isDark, palette = palette)
                val fgOnSolid = contrastingOnColor(scheme.accentSolid)
                val ratio = contrastRatio(scheme.accentSolid, fgOnSolid)
                assertTrue(
                    "Expected >= 3.0 contrast on ${palette.name} (dark=$isDark), got $ratio",
                    ratio >= 3.0f
                )
            }
        }
    }
}
