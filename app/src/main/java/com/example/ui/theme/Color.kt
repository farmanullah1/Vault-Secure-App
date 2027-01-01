package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Returns dark ink or crisp white depending on background perceptual luminance for WCAG legibility.
 */
fun contrastingOnColor(background: Color): Color {
    val bgLum = background.luminance()
    val darkInk = Color(0xFF0F172A)
    val darkLum = darkInk.luminance()
    val darkContrast = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    val whiteContrast = 1.05f / (bgLum + 0.05f)
    return if (darkContrast >= whiteContrast) darkInk else Color.White
}

@Composable
@ReadOnlyComposable
fun onAccentSolid(): Color = contrastingOnColor(VColor.AccentSolid)

/**
 * Semantic dual-polarity color scheme supporting AMOLED Black, Midnight Dusk,
 * Crisp Daylight, and Warm Sepia surface treatments.
 */
@Immutable
data class VaultColorScheme(
    val isDark: Boolean,
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val outline: Color,
    val outlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentA: Color,
    val accentB: Color,
    val accentSolid: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val photos: Color,
    val videos: Color,
    val audio: Color,
    val files: Color,
    val notes: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val coverBackground: Color,
    val coverTextPrimary: Color,
    val coverTextSecondary: Color,
    val coverChevron: Color,
    val coverRowPressed: Color,
    val coverHairline: Color,
    val postAuthSheetBackground: Color,
    val postAuthSheetSurface: Color,
    val postAuthTextMuted: Color,
    val accentContainer: Color,
    val amberContainer: Color,
    val dangerContainer: Color
) {
    val accent: Brush get() = Brush.linearGradient(listOf(accentA, accentB))
    val scrimTop: Brush get() = Brush.verticalGradient(listOf(Color(0xA6000000), Color.Transparent))
    val scrimBottom: Brush get() = Brush.verticalGradient(listOf(Color.Transparent, Color(0xBF000000)))
}

fun buildVaultColorScheme(
    isDark: Boolean,
    palette: VaultPalette = VaultPalette.EMERALD_MINT,
    highContrastDaylight: Boolean = false,
    darkSurfaceStyle: DarkSurfaceStyle = DarkSurfaceStyle.AMOLED,
    lightSurfaceStyle: LightSurfaceStyle = LightSurfaceStyle.DAYLIGHT,
    dynamicPrimaryAccent: Color? = null,
    dynamicSecondaryAccent: Color? = null,
    dynamicSolidAccent: Color? = null,
    glassIntensity: Float = 0.65f,
    cardBorderStyle: com.example.security.CardBorderStyle = com.example.security.CardBorderStyle.HAIRLINE,
    colorOverrides: com.example.security.ColorOverridesConfig = com.example.security.ColorOverridesConfig()
): VaultColorScheme {
    val baseAccents = palette.resolveAccents(isDark, highContrastDaylight)
    val accentPrimary = dynamicPrimaryAccent ?: baseAccents.first
    val accentSecondary = dynamicSecondaryAccent ?: baseAccents.second
    val accentSolid = dynamicSolidAccent ?: baseAccents.third
    val baseScheme = if (isDark) {
        when (darkSurfaceStyle) {
            DarkSurfaceStyle.AMOLED -> VaultColorScheme(
                isDark = true,
                bg = Color(0xFF000000),
                surface1 = Color(0xFF0A0C12),
                surface2 = Color(0xFF11151E),
                surface3 = Color(0xFF1A2030),
                outline = if (highContrastDaylight) Color(0xFF64748B) else Color(0xFF242C3D),
                outlineStrong = if (highContrastDaylight) Color(0xFFCBD5E1) else Color(0xFF3A4560),
                textPrimary = if (highContrastDaylight) Color(0xFFFFFFFF) else Color(0xFFF3F6FB),
                textSecondary = if (highContrastDaylight) Color(0xFFCBD5E1) else Color(0xFFA3AEC2),
                textTertiary = if (highContrastDaylight) Color(0xFF94A3B8) else Color(0xFF6F7B91),
                accentA = accentPrimary,
                accentB = accentSecondary,
                accentSolid = accentSolid,
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                danger = Color(0xFFF87171),
                photos = Color(0xFFF59E0B),
                videos = Color(0xFF8B7BFF),
                audio = Color(0xFF2DD4F0),
                files = Color(0xFF34D399),
                notes = Color(0xFFF472B6),
                glassFill = Color(0xC711151E),
                glassBorder = if (highContrastDaylight) Color(0xCC64748B) else Color(0x99242C3D),
                coverBackground = Color(0xFF000000),
                coverTextPrimary = if (highContrastDaylight) Color(0xFFFFFFFF) else Color(0xFFFFFFFF),
                coverTextSecondary = if (highContrastDaylight) Color(0xFFD1D5DB) else Color(0xFF8E8E93),
                coverChevron = Color(0xFFC7C7CC),
                coverRowPressed = Color(0xFF141416),
                coverHairline = if (highContrastDaylight) Color(0xFF3F3F46) else Color(0xFF1C1C1E),
                postAuthSheetBackground = Color(0xFF101012),
                postAuthSheetSurface = Color(0xFF1C1C1E),
                postAuthTextMuted = Color(0xFFA1A1AA),
                accentContainer = accentPrimary.copy(alpha = 0.18f),
                amberContainer = Color(0xFF78350F),
                dangerContainer = Color(0xFF450A0A)
            )
            DarkSurfaceStyle.MIDNIGHT_DUSK -> VaultColorScheme(
                isDark = true,
                bg = Color(0xFF0B101B),
                surface1 = Color(0xFF131A29),
                surface2 = Color(0xFF1C2538),
                surface3 = Color(0xFF253149),
                outline = if (highContrastDaylight) Color(0xFF64748B) else Color(0xFF2D3A54),
                outlineStrong = if (highContrastDaylight) Color(0xFFE2E8F0) else Color(0xFF445578),
                textPrimary = if (highContrastDaylight) Color(0xFFFFFFFF) else Color(0xFFE2E8F0),
                textSecondary = if (highContrastDaylight) Color(0xFFCBD5E1) else Color(0xFF94A3B8),
                textTertiary = if (highContrastDaylight) Color(0xFF94A3B8) else Color(0xFF64748B),
                accentA = accentPrimary,
                accentB = accentSecondary,
                accentSolid = accentSolid,
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                danger = Color(0xFFF87171),
                photos = Color(0xFFF59E0B),
                videos = Color(0xFF8B7BFF),
                audio = Color(0xFF2DD4F0),
                files = Color(0xFF34D399),
                notes = Color(0xFFF472B6),
                glassFill = Color(0xCC131A29),
                glassBorder = if (highContrastDaylight) Color(0xCC64748B) else Color(0x992D3A54),
                coverBackground = Color(0xFF0B101B),
                coverTextPrimary = Color(0xFFE2E8F0),
                coverTextSecondary = Color(0xFF94A3B8),
                coverChevron = Color(0xFFCBD5E1),
                coverRowPressed = Color(0xFF1C2538),
                coverHairline = if (highContrastDaylight) Color(0xFF475569) else Color(0xFF253149),
                postAuthSheetBackground = Color(0xFF131A29),
                postAuthSheetSurface = Color(0xFF1C2538),
                postAuthTextMuted = Color(0xFF94A3B8),
                accentContainer = accentPrimary.copy(alpha = 0.20f),
                amberContainer = Color(0xFF78350F),
                dangerContainer = Color(0xFF450A0A)
            )
        }
    } else {
        when (lightSurfaceStyle) {
            LightSurfaceStyle.DAYLIGHT -> VaultColorScheme(
                isDark = false,
                bg = if (highContrastDaylight) Color(0xFFFFFFFF) else Color(0xFFF4F7FB),
                surface1 = Color(0xFFFFFFFF),
                surface2 = if (highContrastDaylight) Color(0xFFE6ECF5) else Color(0xFFEDF2F7),
                surface3 = if (highContrastDaylight) Color(0xFFD5DEE9) else Color(0xFFE2E8F0),
                outline = if (highContrastDaylight) Color(0xFF94A3B8) else Color(0xFFD5DEE9),
                outlineStrong = if (highContrastDaylight) Color(0xFF475569) else Color(0xFF94A3B8),
                textPrimary = if (highContrastDaylight) Color(0xFF020617) else Color(0xFF0F172A),
                textSecondary = if (highContrastDaylight) Color(0xFF334155) else Color(0xFF475569),
                textTertiary = if (highContrastDaylight) Color(0xFF475569) else Color(0xFF64748B),
                accentA = accentPrimary,
                accentB = accentSecondary,
                accentSolid = accentSolid,
                success = Color(0xFF059669),
                warning = Color(0xFFD97706),
                danger = Color(0xFFDC2626),
                photos = Color(0xFFD97706),
                videos = Color(0xFF4F46E5),
                audio = Color(0xFF0284C7),
                files = Color(0xFF059669),
                notes = Color(0xFFDB2777),
                glassFill = Color(0xE8FFFFFF),
                glassBorder = if (highContrastDaylight) Color(0xFF94A3B8) else Color(0xCCD5DEE9),
                coverBackground = Color(0xFFF8FAFC),
                coverTextPrimary = Color(0xFF0F172A),
                coverTextSecondary = Color(0xFF64748B),
                coverChevron = Color(0xFF94A3B8),
                coverRowPressed = Color(0xFFE2E8F0),
                coverHairline = Color(0xFFE2E8F0),
                postAuthSheetBackground = Color(0xFFFFFFFF),
                postAuthSheetSurface = Color(0xFFF1F5F9),
                postAuthTextMuted = Color(0xFF475569),
                accentContainer = accentPrimary.copy(alpha = 0.14f),
                amberContainer = Color(0xFFFEF3C7),
                dangerContainer = Color(0xFFFEE2E2)
            )
            LightSurfaceStyle.WARM_SEPIA -> VaultColorScheme(
                isDark = false,
                bg = if (highContrastDaylight) Color(0xFFFFFBF2) else Color(0xFFFBF5E8),
                surface1 = Color(0xFFFFFDF8),
                surface2 = if (highContrastDaylight) Color(0xFFEDE1CA) else Color(0xFFF3E9D6),
                surface3 = if (highContrastDaylight) Color(0xFFE2D2B5) else Color(0xFFE9DBC1),
                outline = if (highContrastDaylight) Color(0xFF9E8A6E) else Color(0xFFDDCDB2),
                outlineStrong = if (highContrastDaylight) Color(0xFF6E5B42) else Color(0xFF8C775C),
                textPrimary = if (highContrastDaylight) Color(0xFF21170E) else Color(0xFF332619),
                textSecondary = if (highContrastDaylight) Color(0xFF4E3E2E) else Color(0xFF64513D),
                textTertiary = if (highContrastDaylight) Color(0xFF6E5B47) else Color(0xFF85715B),
                accentA = accentPrimary,
                accentB = accentSecondary,
                accentSolid = accentSolid,
                success = Color(0xFF047857),
                warning = Color(0xFFB45309),
                danger = Color(0xFFB91C1C),
                photos = Color(0xFFB45309),
                videos = Color(0xFF4338CA),
                audio = Color(0xFF0369A1),
                files = Color(0xFF047857),
                notes = Color(0xFFBE185D),
                glassFill = Color(0xEBFFFDF8),
                glassBorder = if (highContrastDaylight) Color(0xFF9E8A6E) else Color(0xCCDDCDB2),
                coverBackground = Color(0xFFFBF5E8),
                coverTextPrimary = Color(0xFF332619),
                coverTextSecondary = Color(0xFF64513D),
                coverChevron = Color(0xFF8C775C),
                coverRowPressed = Color(0xFFE9DBC1),
                coverHairline = Color(0xFFE6D7BE),
                postAuthSheetBackground = Color(0xFFFFFDF8),
                postAuthSheetSurface = Color(0xFFF3E9D6),
                postAuthTextMuted = Color(0xFF64513D),
                accentContainer = accentPrimary.copy(alpha = 0.14f),
                amberContainer = Color(0xFFFDE68A),
                dangerContainer = Color(0xFFFECACA)
            )
        }
    }
    val clampedGlass = glassIntensity.coerceIn(0f, 1f)
    val glassAlpha = if (isDark) (0.98f - clampedGlass * 0.42f) else (0.99f - clampedGlass * 0.24f)
    val adjustedOutline = when (cardBorderStyle) {
        com.example.security.CardBorderStyle.HAIRLINE -> baseScheme.outline
        com.example.security.CardBorderStyle.SUBTLE_GLOW -> baseScheme.accentA.copy(alpha = if (isDark) 0.42f else 0.34f)
        com.example.security.CardBorderStyle.BORDERLESS -> Color.Transparent
    }
    val adjustedGlassBorder = when (cardBorderStyle) {
        com.example.security.CardBorderStyle.HAIRLINE -> baseScheme.glassBorder
        com.example.security.CardBorderStyle.SUBTLE_GLOW -> baseScheme.accentB.copy(alpha = if (isDark) 0.50f else 0.40f)
        com.example.security.CardBorderStyle.BORDERLESS -> Color.Transparent
    }
    val hex = com.example.security.ColorHexUtils
    val ovPrimary = hex.parseHexColorOrNull(colorOverrides.primaryHex)
    val ovSecondary = hex.parseHexColorOrNull(colorOverrides.secondaryHex)
    val ovBg = hex.parseHexColorOrNull(colorOverrides.bgHex)
        ?: if (isDark && colorOverrides.amoledPureBlackOverride) Color(0xFF000000) else null
    val ovSurface = hex.parseHexColorOrNull(colorOverrides.surfaceHex)
    val ovText = hex.parseHexColorOrNull(colorOverrides.textHex)
    return baseScheme.copy(
        bg = ovBg ?: baseScheme.bg,
        surface1 = ovSurface ?: baseScheme.surface1,
        textPrimary = ovText ?: baseScheme.textPrimary,
        accentA = ovPrimary ?: baseScheme.accentA,
        accentSolid = ovPrimary ?: baseScheme.accentSolid,
        accentB = ovSecondary ?: baseScheme.accentB,
        accentContainer = (ovPrimary ?: baseScheme.accentA).copy(alpha = if (isDark) 0.18f else 0.14f),
        photos = hex.parseHexColorOrNull(colorOverrides.photosHex) ?: baseScheme.photos,
        videos = hex.parseHexColorOrNull(colorOverrides.videosHex) ?: baseScheme.videos,
        audio = hex.parseHexColorOrNull(colorOverrides.audioHex) ?: baseScheme.audio,
        files = hex.parseHexColorOrNull(colorOverrides.filesHex) ?: baseScheme.files,
        notes = hex.parseHexColorOrNull(colorOverrides.notesHex) ?: baseScheme.notes,
        outline = adjustedOutline,
        glassFill = baseScheme.glassFill.copy(alpha = glassAlpha.coerceIn(0.48f, 1.0f)),
        glassBorder = adjustedGlassBorder
    )
}

val LocalVaultColors = compositionLocalOf {
    buildVaultColorScheme(isDark = true, palette = VaultPalette.EMERALD_MINT)
}

/**
 * Reactive Obsidian Aurora / Daylight Design System Color Tokens.
 * Automatically resolves to Light, Sepia, Midnight Dusk, or AMOLED Dark polarity from LocalVaultColors.
 */
object VColor {
    val Bg: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.bg
    val Surface1: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface1
    val Surface2: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface2
    val Surface3: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface3
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.outline
    val OutlineStrong: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.outlineStrong
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textSecondary
    val TextTertiary: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textTertiary
    val AccentA: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentA
    val AccentB: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentB
    val AccentSolid: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentSolid
    val AccentContainer: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentContainer
    val Success: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.success
    val Warning: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.warning
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.danger
    val Photos: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.photos
    val Videos: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.videos
    val Audio: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.audio
    val Files: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.files
    val Notes: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.notes
    val GlassFill: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.glassFill
    val GlassBorder: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.glassBorder
    val Accent: Brush @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accent
    val ScrimTop: Brush @Composable @ReadOnlyComposable get() = LocalVaultColors.current.scrimTop
    val ScrimBottom: Brush @Composable @ReadOnlyComposable get() = LocalVaultColors.current.scrimBottom
}

// =========================================================================
// Reactive Backward-Compatibility Aliases
// =========================================================================
val CoverBackground: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverBackground
val CoverSurface: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverBackground
val CoverTopBar: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverBackground
val CoverTextPrimary: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverTextPrimary
val CoverTextSecondary: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverTextSecondary
val CoverChevron: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverChevron
val CoverRowPressed: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverRowPressed
val CoverHairline: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.coverHairline

val PostAuthSheetBackground: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.postAuthSheetBackground
val PostAuthSheetSurface: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.postAuthSheetSurface
val PostAuthTextMuted: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.postAuthTextMuted

val VaultDarkBackground: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface1
val VaultSurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface2
val VaultSurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface3
val VaultOutline: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.outline

val VaultViolet: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentA
val VaultCyan: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentB
val VaultAccentBrush: Brush @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accent

val DarkCarbon: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface1
val SurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface2
val SurfaceCard: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.surface3
val SurfaceBorder: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.outline
val VaultEmerald: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentB
val VaultEmeraldContainer: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentContainer
val VaultEmeraldLight: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.accentB
val ZongAmber: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.warning
val ZongAmberContainer: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.amberContainer

val TextWhite: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textPrimary
val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textSecondary
val TextDim: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.textTertiary

val DangerRed: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.danger
val DangerRedContainer: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.dangerContainer
val SuccessGreen: Color @Composable @ReadOnlyComposable get() = LocalVaultColors.current.success
