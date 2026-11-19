package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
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
            letterSpacing = (-0.4).sp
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
            lineHeight = scaledLineSp(30f)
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
        if (resolvedColors.isDark) {
            darkColorScheme(
                primary = resolvedColors.accentSolid,
                onPrimary = Color.White,
                primaryContainer = resolvedColors.accentContainer,
                onPrimaryContainer = resolvedColors.textPrimary,
                secondary = resolvedColors.accentB,
                onSecondary = Color.White,
                secondaryContainer = resolvedColors.surface3,
                onSecondaryContainer = resolvedColors.textPrimary,
                tertiary = resolvedColors.accentA,
                onTertiary = Color.White,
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
                onError = Color.White,
                errorContainer = resolvedColors.dangerContainer,
                onErrorContainer = resolvedColors.textPrimary,
                inverseSurface = resolvedColors.textPrimary,
                inverseOnSurface = resolvedColors.bg,
                inversePrimary = resolvedColors.accentB
            )
        } else {
            lightColorScheme(
                primary = resolvedColors.accentSolid,
                onPrimary = Color.White,
                primaryContainer = resolvedColors.accentContainer,
                onPrimaryContainer = resolvedColors.textPrimary,
                secondary = resolvedColors.accentB,
                onSecondary = Color.White,
                secondaryContainer = resolvedColors.surface3,
                onSecondaryContainer = resolvedColors.textPrimary,
                tertiary = resolvedColors.accentA,
                onTertiary = Color.White,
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
                onError = Color.White,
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
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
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
        selectedLabelColor: Color = Color.White,
        selectedIconColor: Color = Color.White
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
        checkmarkColor = Color.White,
        disabledCheckedColor = VColor.TextTertiary,
        disabledUncheckedColor = VColor.Outline
    )

    @Composable
    fun switchColors() = androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = Color.White,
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

// =========================================================================
// Shared Ambient Background & Unified Modal Bottom Sheet
// =========================================================================

@Composable
fun VaultAmbientBackground(
    tintColor: Color,
    enabled: Boolean = LocalAmbientTintEnabled.current,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animTint by animateColorAsState(tintColor, tween(300), label = "ambient_tint")
    val colors = LocalVaultColors.current
    val washAlpha = if (colors.isDark) 0.14f else 0.10f
    val gradientModifier = if (enabled) {
        Modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to animTint.copy(alpha = washAlpha),
                    0.32f to animTint.copy(alpha = washAlpha * 0.35f),
                    0.70f to Color.Transparent
                )
            )
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(colors.bg)
            .then(gradientModifier),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor: Color = VColor.Surface1,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = VColor.TextPrimary,
        shape = Dimens.shapeSheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(VColor.OutlineStrong.copy(alpha = 0.65f))
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            content = content
        )
    }
}

// =========================================================================
// Base Components (Code Pack A4)
// =========================================================================

/** Press-scale modifier used by every tappable surface (90 ms feel). */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, Motion.spring(), label = "press")
    return this.scale(s).clickable(
        interactionSource = src,
        indication = LocalIndication.current,
        enabled = enabled,
        role = role,
        onClick = onClick
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalVaultColors.current
    Box(
        modifier = modifier
            .heightIn(min = Dimens.ButtonPrimary)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .background(if (enabled) colors.accent else androidx.compose.ui.graphics.SolidColor(colors.surface3))
            .pressable(onClick, enabled)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) Color.White else colors.textTertiary,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
        )
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    Box(
        modifier = modifier
            .heightIn(min = Dimens.ButtonSecondary)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .border(Dimens.Border, colors.outlineStrong, RoundedCornerShape(Dimens.RadiusButton))
            .pressable(onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = Dimens.RadiusCard,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVaultColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(colors.glassFill)
            .border(Dimens.Border, colors.glassBorder, RoundedCornerShape(radius)),
        content = content
    )
}

@Composable
fun IconAction(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalVaultColors.current.textPrimary
) {
    Box(
        modifier = modifier
            .size(Dimens.Touch)
            .pressable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(24.dp))
    }
}

// =========================================================================
// Responsive & Safe Area Helpers (Code Pack B2 & B3)
// =========================================================================

@Composable
fun Modifier.screenSafe(): Modifier = this
    .windowInsetsPadding(WindowInsets.safeDrawing)
    .padding(horizontal = Dimens.EdgeMargin)

enum class WindowWidthSizeClass { Compact, Medium, Expanded }

@Composable
fun rememberWindowClass(): WindowWidthSizeClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when {
        w < 600 -> WindowWidthSizeClass.Compact
        w < 840 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }
}

/** Adaptive grid columns for tall phones: ~98 dp cells in portrait. */
fun photoColumns(widthDp: Int, zoomStep: Int): Int =
    (widthDp / (80 + zoomStep * 18)).coerceIn(3, 8)

/** Landscape cutout padding for player controls */
@Composable
fun Modifier.playerSafe(useCutoutForControls: Boolean = false): Modifier {
    val insets = if (useCutoutForControls) WindowInsets.systemBars
    else WindowInsets.systemBars.union(WindowInsets.displayCutout)
    return this.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical))
        .padding(horizontal = 24.dp)
}
