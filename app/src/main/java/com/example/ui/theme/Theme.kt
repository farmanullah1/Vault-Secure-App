package com.example.ui.theme

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Obsidian Aurora Theme Definition (Code Pack A4 & Spec v6 §4).
 */
val Scheme = darkColorScheme(
    background = VColor.Bg,
    surface = VColor.Surface1,
    surfaceVariant = VColor.Surface2,
    primary = VColor.AccentSolid,
    onPrimary = Color.White,
    onBackground = VColor.TextPrimary,
    onSurface = VColor.TextPrimary,
    outline = VColor.Outline,
    error = VColor.Danger
)

val VaultType = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun VaultTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = VColor.Bg.toArgb()
                window.navigationBarColor = VColor.Bg.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = Scheme,
        typography = VaultType,
        content = content
    )
}

/** Compatibility alias for existing screens */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    VaultTheme(content = content)
}

// =========================================================================
// Base Components (Code Pack A4)
// =========================================================================

/** Press-scale modifier used by every tappable surface (90 ms feel). */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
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
    Box(
        modifier = modifier
            .heightIn(min = Dimens.ButtonPrimary)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .background(if (enabled) VColor.Accent else androidx.compose.ui.graphics.SolidColor(VColor.Surface3))
            .pressable(onClick, enabled)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = Dimens.ButtonSecondary)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .border(Dimens.Border, VColor.OutlineStrong, RoundedCornerShape(Dimens.RadiusButton))
            .pressable(onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = Dimens.RadiusCard,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(VColor.GlassFill)
            .border(Dimens.Border, VColor.GlassBorder, RoundedCornerShape(radius)),
        content = content
    )
}

@Composable
fun IconAction(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = VColor.TextPrimary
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
