package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.findActivity
import com.example.security.LocalVaultCustomization
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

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
    isDecoySession: Boolean = false,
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
    val customization by VaultCustomizationStore.state.collectAsState()
    val decoyOverlay = isDecoySession && !isCoverScreen && customization.wave2.decoyTheme.separateThemeEnabled
    val effectiveDark = if (decoyOverlay && customization.wave2.decoyTheme.decoyForceDark != null) {
        customization.wave2.decoyTheme.decoyForceDark == true
    } else resolvedDark
    val customHuePair = when {
        decoyOverlay -> VaultCustomizationRules.customAccentColors(
            hueDegrees = customization.wave2.decoyTheme.decoyAccentHueDegrees,
            isDark = effectiveDark,
            saturation = 0.58f
        )
        customization.customAccentHueEnabled -> VaultCustomizationRules.customAccentColors(
            hueDegrees = customization.customAccentHueDegrees,
            isDark = effectiveDark,
            saturation = customization.extras.accentSaturation
        )
        else -> null
    }
    val sysDynScheme = if (customHuePair == null && palette.isWallpaperDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    val activeOverrides = if (decoyOverlay) com.example.security.ColorOverridesConfig() else customization.wave2.colors

    val targetColors = remember(
        effectiveDark, palette, highContrastDaylight, darkSurfaceStyle, lightSurfaceStyle,
        sysDynScheme, customHuePair, customization.extras.glassIntensity, customization.extras.cardBorderStyle, activeOverrides
    ) {
        buildVaultColorScheme(
            isDark = effectiveDark,
            palette = palette,
            highContrastDaylight = highContrastDaylight,
            darkSurfaceStyle = darkSurfaceStyle,
            lightSurfaceStyle = lightSurfaceStyle,
            dynamicPrimaryAccent = customHuePair?.first ?: sysDynScheme?.primary,
            dynamicSecondaryAccent = customHuePair?.second ?: sysDynScheme?.tertiary,
            dynamicSolidAccent = customHuePair?.first ?: sysDynScheme?.primary,
            glassIntensity = customization.extras.glassIntensity,
            cardBorderStyle = customization.extras.cardBorderStyle,
            colorOverrides = activeOverrides
        )
    }

    val animMs = if (customization.extras.reduceMotionEnabled) 0 else 220
    val animBg by animateColorAsState(targetColors.bg, tween(animMs), label = "theme_bg")
    val animSurface1 by animateColorAsState(targetColors.surface1, tween(animMs), label = "theme_s1")
    val animSurface2 by animateColorAsState(targetColors.surface2, tween(animMs), label = "theme_s2")
    val animSurface3 by animateColorAsState(targetColors.surface3, tween(animMs), label = "theme_s3")
    val animTextPrimary by animateColorAsState(targetColors.textPrimary, tween(animMs), label = "theme_tp")
    val animTextSecondary by animateColorAsState(targetColors.textSecondary, tween(animMs), label = "theme_ts")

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

    val configLocale = LocalConfiguration.current.locales.let {
        if (!it.isEmpty) it[0] else Locale.getDefault()
    }
    val isUrduLocale = configLocale?.language.equals("ur", ignoreCase = true) ||
        Locale.getDefault().language.equals("ur", ignoreCase = true)
    val dynamicTypography = remember(typographyStyle, textScalePreset, isUrduLocale) {
        buildVaultTypography(typographyStyle, textScalePreset.scaleFactor, isUrduLocale)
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
                    isAppearanceLightStatusBars = !effectiveDark
                    isAppearanceLightNavigationBars = !effectiveDark
                }
            }
        }
    }

    val dynamicShapes = remember(customization.cornerProfile) {
        val cp = customization.cornerProfile
        Shapes(
            small = RoundedCornerShape(cp.chipRadius),
            medium = RoundedCornerShape(cp.buttonRadius),
            large = RoundedCornerShape(cp.cardRadius),
            extraLarge = RoundedCornerShape(cp.cardRadius)
        )
    }

    CompositionLocalProvider(
        LocalVaultColors provides resolvedColors,
        LocalVaultCustomization provides customization,
        LocalMonoFontFamily provides JetBrainsMonoFontFamily,
        androidx.compose.material3.LocalContentColor provides resolvedColors.textPrimary
    ) {
        MaterialTheme(
            colorScheme = dynamicMaterialScheme,
            typography = dynamicTypography,
            shapes = dynamicShapes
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
