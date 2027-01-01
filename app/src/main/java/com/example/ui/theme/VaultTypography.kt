package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val NotoNaskhArabicFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val PlayfairFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val LocalMonoFontFamily = compositionLocalOf { JetBrainsMonoFontFamily }

fun buildVaultTypography(
    style: TypographyStyle,
    scaleFactor: Float = 1.0f,
    isUrduLocale: Boolean = false
): Typography {
    val displayFamily = if (isUrduLocale) {
        NotoNaskhArabicFontFamily
    } else {
        when (style) {
            TypographyStyle.MODERN_GEOMETRIC -> PlusJakartaFontFamily
            TypographyStyle.EDITORIAL_CLASSIC -> PlayfairFontFamily
            TypographyStyle.COMPACT_UTILITY -> SpaceGroteskFontFamily
            TypographyStyle.MONO_TECH -> JetBrainsMonoFontFamily
            TypographyStyle.CLASSIC_NASKH -> NotoNaskhArabicFontFamily
        }
    }
    val bodyFamily = if (isUrduLocale) NotoNaskhArabicFontFamily else InterFontFamily
    val compactDelta = if (!isUrduLocale && style == TypographyStyle.COMPACT_UTILITY) -1f else 0f
    val urduLineBump = if (isUrduLocale) 4f else 0f
    val clampedScale = scaleFactor.coerceIn(0.85f, 1.35f)
    fun scaledSp(base: Float) = ((base + compactDelta) * clampedScale).sp
    fun scaledLineSp(base: Float) = ((base + compactDelta + urduLineBump) * clampedScale).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(32f),
            lineHeight = scaledLineSp(40f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(28f),
            lineHeight = scaledLineSp(35f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.35).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(24f),
            lineHeight = scaledLineSp(31f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.25).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(28f),
            lineHeight = scaledLineSp(36f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(23f),
            lineHeight = scaledLineSp(30f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.15).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(21f),
            lineHeight = scaledLineSp(28f),
            letterSpacing = if (isUrduLocale) 0.sp else (-0.1).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(20f),
            lineHeight = scaledLineSp(27f)
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(17f),
            lineHeight = scaledLineSp(24f)
        ),
        titleSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(14f),
            lineHeight = scaledLineSp(20f)
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaledSp(16f),
            lineHeight = scaledLineSp(24f)
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaledSp(14f),
            lineHeight = scaledLineSp(21f)
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * clampedScale).sp,
            lineHeight = ((17f + urduLineBump) * clampedScale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * clampedScale).sp,
            lineHeight = ((20f + urduLineBump) * clampedScale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * clampedScale).sp,
            lineHeight = ((16f + urduLineBump) * clampedScale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * clampedScale.coerceAtMost(1.12f)).sp,
            lineHeight = ((15f + urduLineBump) * clampedScale.coerceAtMost(1.12f)).sp
        )
    )
}

val VaultType = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC)
