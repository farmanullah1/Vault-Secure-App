package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Obsidian Aurora Design System Color Tokens (Code Pack A1 & Spec v6 §4.1).
 * Dark-first, AMOLED black, gradient accent used sparingly, calm glass panels.
 */
object VColor {
    val Bg = Color(0xFF000000)
    val Surface1 = Color(0xFF0A0C12)
    val Surface2 = Color(0xFF11151E)
    val Surface3 = Color(0xFF1A2030)
    val Outline = Color(0xFF242C3D)
    val OutlineStrong = Color(0xFF3A4560)
    val TextPrimary = Color(0xFFF3F6FB)
    val TextSecondary = Color(0xFFA3AEC2)
    val TextTertiary = Color(0xFF6F7B91)
    val AccentA = Color(0xFF8B7BFF)
    val AccentB = Color(0xFF2DD4F0)
    val AccentSolid = Color(0xFF6E8BFF)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)
    val Photos = Color(0xFFF59E0B)
    val Videos = Color(0xFF8B7BFF)
    val Audio = Color(0xFF2DD4F0)
    val Files = Color(0xFF34D399)
    val GlassFill = Color(0xC711151E)      // Surface2 at ~78 %
    val GlassBorder = Color(0x99242C3D)
    val Accent = Brush.linearGradient(listOf(AccentA, AccentB))
    val ScrimTop = Brush.verticalGradient(listOf(Color(0xA6000000), Color.Transparent))
    val ScrimBottom = Brush.verticalGradient(listOf(Color.Transparent, Color(0xBF000000)))
}

// =========================================================================
// Backward-Compatibility Aliases
// =========================================================================
val CoverBackground = VColor.Bg
val CoverSurface = VColor.Bg
val CoverTopBar = VColor.Bg
val CoverTextPrimary = Color(0xFFFFFFFF)
val CoverTextSecondary = Color(0xFF8E8E93)
val CoverChevron = Color(0xFFC7C7CC)
val CoverRowPressed = Color(0xFF141416)
val CoverHairline = Color(0xFF1C1C1E)

// Post-Auth Panel Sheet (Spec 31.1: #101012 with 28dp top corners)
val PostAuthSheetBackground = Color(0xFF101012)
val PostAuthSheetSurface = Color(0xFF1C1C1E)
val PostAuthTextMuted = Color(0xFFA1A1AA)

// Vault Personality
val VaultDarkBackground = VColor.Surface1
val VaultSurfaceElevated = VColor.Surface2
val VaultSurfaceHigh = VColor.Surface3
val VaultOutline = VColor.Outline

val VaultViolet = VColor.AccentA
val VaultCyan = VColor.AccentB
val VaultAccentBrush = VColor.Accent

val DarkCarbon = VColor.Surface1
val SurfaceElevated = VColor.Surface2
val SurfaceCard = VColor.Surface3
val SurfaceBorder = VColor.Outline
val VaultEmerald = VColor.AccentA
val VaultEmeraldContainer = Color(0xFF2E1065)
val VaultEmeraldLight = VColor.AccentB
val ZongAmber = Color(0xFFF59E0B)
val ZongAmberContainer = Color(0xFF78350F)

val TextWhite = VColor.TextPrimary
val TextMuted = VColor.TextSecondary
val TextDim = VColor.TextTertiary

val DangerRed = VColor.Danger
val DangerRedContainer = Color(0xFF450A0A)
val SuccessGreen = VColor.Success
