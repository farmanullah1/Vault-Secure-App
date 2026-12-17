package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.core.findActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

val PlusJakartaFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val InterFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val PlayfairFontFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val SpaceGroteskFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

val LocalMonoFontFamily = compositionLocalOf { JetBrainsMonoFontFamily }

fun buildVaultTypography(
    style: TypographyStyle,
    scaleFactor: Float = 1.0f
): Typography {
    val displayFamily = when (style) {
        TypographyStyle.MODERN_GEOMETRIC -> PlusJakartaFontFamily
        TypographyStyle.EDITORIAL_CLASSIC -> PlayfairFontFamily
        TypographyStyle.COMPACT_UTILITY -> SpaceGroteskFontFamily
    }
    val bodyFamily = InterFontFamily
    val compactDelta = if (style == TypographyStyle.COMPACT_UTILITY) -1f else 0f
    val clampedScale = scaleFactor.coerceIn(0.85f, 1.35f)
    fun scaledSp(base: Float) = ((base + compactDelta) * clampedScale).sp
    fun scaledLineSp(base: Float) = ((base + compactDelta) * clampedScale).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(32f),
            lineHeight = scaledLineSp(40f),
            letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(28f),
            lineHeight = scaledLineSp(35f),
            letterSpacing = (-0.35).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(24f),
            lineHeight = scaledLineSp(31f),
            letterSpacing = (-0.25).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(28f),
            lineHeight = scaledLineSp(36f),
            letterSpacing = (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(23f),
            lineHeight = scaledLineSp(30f),
            letterSpacing = (-0.15).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(21f),
            lineHeight = scaledLineSp(28f),
            letterSpacing = (-0.1).sp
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
            lineHeight = (17f * clampedScale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * clampedScale).sp,
            lineHeight = (20f * clampedScale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * clampedScale).sp,
            lineHeight = (16f * clampedScale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * clampedScale.coerceAtMost(1.12f)).sp,
            lineHeight = (15f * clampedScale.coerceAtMost(1.12f)).sp
        )
    )
}

val VaultType = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC)

@Composable
fun VaultTheme(
    themeMode: ThemeMode = LocalThemeMode.current,
    coverThemePolicy: CoverThemePolicy = LocalCoverThemePolicy.current,
    isCoverScreen: Boolean = false,
    highContrastDaylight: Boolean = false,
    typographyStyle: TypographyStyle = LocalTypographyStyle.current,
    darkSurfaceStyle: DarkSurfaceStyle = LocalDarkSurfaceStyle.current,
    lightSurfaceStyle: LightSurfaceStyle = LocalLightSurfaceStyle.current,
    textScalePreset: TextScalePreset = LocalTextScalePreset.current,
    scheduleStartMinutes: Int = 20 * 60,
    scheduleEndMinutes: Int = 7 * 60,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    var nowMinutes by remember { mutableIntStateOf(ThemeMode.currentMinutesOfDay()) }

    LaunchedEffect(themeMode) {
        if (themeMode == ThemeMode.SCHEDULED) {
            while (isActive) {
                nowMinutes = ThemeMode.currentMinutesOfDay()
                delay(30_000L)
            }
        }
    }

    val vaultDark = ThemeMode.resolveIsDark(
        mode = themeMode,
        systemDark = systemDark,
        scheduleStartMinutes = scheduleStartMinutes,
        scheduleEndMinutes = scheduleEndMinutes,
        nowMinutesOfDay = nowMinutes
    )
    val resolvedDark = if (isCoverScreen) {
        when (coverThemePolicy) {
            CoverThemePolicy.MATCH_SYSTEM -> systemDark
            CoverThemePolicy.SYNC_VAULT -> vaultDark
            CoverThemePolicy.ALWAYS_DARK -> true
            CoverThemePolicy.ALWAYS_LIGHT -> false
        }
    } else {
        vaultDark
    }

    val context = LocalContext.current
    val palette = LocalVaultPalette.current
    val sysDynScheme = if (palette.isWallpaperDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (resolvedDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val targetColors = remember(
        resolvedDark,
        palette,
        highContrastDaylight,
        darkSurfaceStyle,
        lightSurfaceStyle,
        sysDynScheme
    ) {
        buildVaultColorScheme(
            isDark = resolvedDark,
            palette = palette,
            highContrastDaylight = highContrastDaylight,
            darkSurfaceStyle = darkSurfaceStyle,
            lightSurfaceStyle = lightSurfaceStyle,
            dynamicPrimaryAccent = sysDynScheme?.primary,
            dynamicSecondaryAccent = sysDynScheme?.tertiary,
            dynamicSolidAccent = sysDynScheme?.primary
        )
    }

    val animBg by animateColorAsState(targetColors.bg, tween(220), label = "theme_bg")
    val animSurface1 by animateColorAsState(targetColors.surface1, tween(220), label = "theme_s1")
    val animSurface2 by animateColorAsState(targetColors.surface2, tween(220), label = "theme_s2")
    val animSurface3 by animateColorAsState(targetColors.surface3, tween(220), label = "theme_s3")
    val animTextPrimary by animateColorAsState(targetColors.textPrimary, tween(220), label = "theme_tp")
    val animTextSecondary by animateColorAsState(targetColors.textSecondary, tween(220), label = "theme_ts")

    val resolvedColors = remember(
        targetColors, animBg, animSurface1, animSurface2, animSurface3, animTextPrimary, animTextSecondary
    ) {
        targetColors.copy(
            bg = animBg,
            surface1 = animSurface1,
            surface2 = animSurface2,
            surface3 = animSurface3,
            textPrimary = animTextPrimary,
            textSecondary = animTextSecondary
        )
    }

    val dynamicMaterialScheme = remember(resolvedColors) {
        val onPrimaryColor = contrastingOnColor(resolvedColors.accentSolid)
        val onSecondaryColor = contrastingOnColor(resolvedColors.accentB)
        val onTertiaryColor = contrastingOnColor(resolvedColors.accentA)
        val onErrorColor = contrastingOnColor(resolvedColors.danger)
        if (resolvedColors.isDark) {
            darkColorScheme(
                primary = resolvedColors.accentSolid,
                onPrimary = onPrimaryColor,
                primaryContainer = resolvedColors.accentContainer,
                onPrimaryContainer = resolvedColors.textPrimary,
                secondary = resolvedColors.accentB,
                onSecondary = onSecondaryColor,
                secondaryContainer = resolvedColors.surface3,
                onSecondaryContainer = resolvedColors.textPrimary,
                tertiary = resolvedColors.accentA,
                onTertiary = onTertiaryColor,
                tertiaryContainer = resolvedColors.amberContainer,
                onTertiaryContainer = resolvedColors.textPrimary,
                background = resolvedColors.bg,
                onBackground = resolvedColors.textPrimary,
                surface = resolvedColors.surface1,
                onSurface = resolvedColors.textPrimary,
                surfaceVariant = resolvedColors.surface2,
                onSurfaceVariant = resolvedColors.textSecondary,
                surfaceTint = resolvedColors.accentSolid,
                surfaceContainerLowest = resolvedColors.bg,
                surfaceContainerLow = resolvedColors.surface1,
                surfaceContainer = resolvedColors.surface1,
                surfaceContainerHigh = resolvedColors.surface2,
                surfaceContainerHighest = resolvedColors.surface3,
                outline = resolvedColors.outline,
                outlineVariant = resolvedColors.outlineStrong,
                error = resolvedColors.danger,
                onError = onErrorColor,
                errorContainer = resolvedColors.dangerContainer,
                onErrorContainer = resolvedColors.textPrimary,
                inverseSurface = resolvedColors.textPrimary,
                inverseOnSurface = resolvedColors.bg,
                inversePrimary = resolvedColors.accentB
            )
        } else {
            lightColorScheme(
                primary = resolvedColors.accentSolid,
                onPrimary = onPrimaryColor,
                primaryContainer = resolvedColors.accentContainer,
                onPrimaryContainer = resolvedColors.textPrimary,
                secondary = resolvedColors.accentB,
                onSecondary = onSecondaryColor,
                secondaryContainer = resolvedColors.surface3,
                onSecondaryContainer = resolvedColors.textPrimary,
                tertiary = resolvedColors.accentA,
                onTertiary = onTertiaryColor,
                tertiaryContainer = resolvedColors.amberContainer,
                onTertiaryContainer = resolvedColors.textPrimary,
                background = resolvedColors.bg,
                onBackground = resolvedColors.textPrimary,
                surface = resolvedColors.surface1,
                onSurface = resolvedColors.textPrimary,
                surfaceVariant = resolvedColors.surface2,
                onSurfaceVariant = resolvedColors.textSecondary,
                surfaceTint = resolvedColors.accentSolid,
                surfaceContainerLowest = resolvedColors.surface1,
                surfaceContainerLow = resolvedColors.bg,
                surfaceContainer = resolvedColors.surface1,
                surfaceContainerHigh = resolvedColors.surface2,
                surfaceContainerHighest = resolvedColors.surface3,
                outline = resolvedColors.outline,
                outlineVariant = resolvedColors.outlineStrong,
                error = resolvedColors.danger,
                onError = onErrorColor,
                errorContainer = resolvedColors.dangerContainer,
                onErrorContainer = resolvedColors.textPrimary,
                inverseSurface = resolvedColors.textPrimary,
                inverseOnSurface = resolvedColors.surface1,
                inversePrimary = resolvedColors.accentB
            )
        }
    }

    val dynamicTypography = remember(typographyStyle, textScalePreset) {
        buildVaultTypography(typographyStyle, textScalePreset.scaleFactor)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                window.setBackgroundDrawable(
                    android.graphics.drawable.ColorDrawable(resolvedColors.bg.toArgb())
                )
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !resolvedDark
                    isAppearanceLightNavigationBars = !resolvedDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalVaultColors provides resolvedColors,
        LocalMonoFontFamily provides JetBrainsMonoFontFamily,
        androidx.compose.material3.LocalContentColor provides resolvedColors.textPrimary
    ) {
        MaterialTheme(
            colorScheme = dynamicMaterialScheme,
            typography = dynamicTypography
        ) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides resolvedColors.textPrimary,
                content = content
            )
        }
    }
}

object VaultThemeDefaults {
    @Composable
    fun outlinedTextFieldColors(
        containerColor: Color = VColor.Surface2,
        focusedBorder: Color = VColor.AccentSolid,
        unfocusedBorder: Color = VColor.OutlineStrong
    ) = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedTextColor = VColor.TextPrimary,
        unfocusedTextColor = VColor.TextPrimary,
        disabledTextColor = VColor.TextTertiary,
        cursorColor = VColor.AccentSolid,
        focusedBorderColor = focusedBorder,
        unfocusedBorderColor = unfocusedBorder,
        disabledBorderColor = VColor.Outline,
        focusedLabelColor = VColor.AccentSolid,
        unfocusedLabelColor = VColor.TextSecondary,
        disabledLabelColor = VColor.TextTertiary,
        focusedPlaceholderColor = VColor.TextTertiary,
        unfocusedPlaceholderColor = VColor.TextTertiary,
        focusedLeadingIconColor = VColor.TextSecondary,
        unfocusedLeadingIconColor = VColor.TextTertiary,
        focusedTrailingIconColor = VColor.TextSecondary,
        unfocusedTrailingIconColor = VColor.TextSecondary,
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = VColor.Surface1
    )

    @Composable
    fun filterChipColors(
        containerColor: Color = VColor.Surface2,
        labelColor: Color = VColor.TextSecondary,
        iconColor: Color = VColor.TextSecondary,
        selectedContainerColor: Color = VColor.AccentSolid,
        selectedLabelColor: Color = contrastingOnColor(selectedContainerColor),
        selectedIconColor: Color = contrastingOnColor(selectedContainerColor)
    ) = androidx.compose.material3.FilterChipDefaults.filterChipColors(
        containerColor = containerColor,
        labelColor = labelColor,
        iconColor = iconColor,
        selectedContainerColor = selectedContainerColor,
        selectedLabelColor = selectedLabelColor,
        selectedLeadingIconColor = selectedIconColor,
        selectedTrailingIconColor = selectedIconColor,
        disabledContainerColor = VColor.Surface1,
        disabledLabelColor = VColor.TextTertiary,
        disabledLeadingIconColor = VColor.TextTertiary,
        disabledTrailingIconColor = VColor.TextTertiary
    )

    @Composable
    fun checkboxColors() = androidx.compose.material3.CheckboxDefaults.colors(
        checkedColor = VColor.AccentSolid,
        uncheckedColor = VColor.OutlineStrong,
        checkmarkColor = onAccentSolid(),
        disabledCheckedColor = VColor.TextTertiary,
        disabledUncheckedColor = VColor.Outline
    )

    @Composable
    fun switchColors() = androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = onAccentSolid(),
        checkedTrackColor = VColor.AccentSolid,
        checkedBorderColor = VColor.AccentSolid,
        uncheckedThumbColor = VColor.TextSecondary,
        uncheckedTrackColor = VColor.Surface3,
        uncheckedBorderColor = VColor.OutlineStrong
    )
}

/** Compatibility alias for existing screens */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    VaultTheme(content = content)
}
