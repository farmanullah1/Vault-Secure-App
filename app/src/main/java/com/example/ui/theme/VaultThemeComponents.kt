package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VaultAmbientBackground(
    tintColor: Color,
    enabled: Boolean = LocalAmbientTintEnabled.current,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = com.example.ui.util.LocalReduceMotion.current
    val reduceBlur = LocalReduceBlur.current
    val animTint by animateColorAsState(
        targetValue = tintColor,
        animationSpec = tween(if (reduceMotion) 60 else 300),
        label = "ambient_tint"
    )
    val colors = LocalVaultColors.current
    val washAlpha = when {
        reduceBlur -> if (colors.isDark) 0.06f else 0.04f
        colors.isDark -> 0.16f
        else -> 0.10f
    }
    val secondaryWashAlpha = if (reduceBlur) 0.0f else if (colors.isDark) 0.10f else 0.05f
    val auroraOrbAlpha = if (reduceBlur) 0f else if (colors.isDark) 0.14f else 0.08f
    val lowerOrbAlpha = if (reduceBlur) 0f else if (colors.isDark) 0.09f else 0.05f
    val gradientModifier = if (enabled) {
        Modifier
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to animTint.copy(alpha = washAlpha),
                        0.32f to colors.accentB.copy(alpha = secondaryWashAlpha),
                        0.72f to Color.Transparent
                    )
                )
            )
            .then(
                if (auroraOrbAlpha > 0f) {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                animTint.copy(alpha = auroraOrbAlpha),
                                Color.Transparent
                            ),
                            center = androidx.compose.ui.geometry.Offset(80f, 60f),
                            radius = 950f
                        )
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (lowerOrbAlpha > 0f) {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.accentB.copy(alpha = lowerOrbAlpha),
                                Color.Transparent
                            ),
                            center = androidx.compose.ui.geometry.Offset(920f, 1400f),
                            radius = 1050f
                        )
                    )
                } else {
                    Modifier
                }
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
    val reduceBlur = LocalReduceBlur.current
    val resolvedContainer = if (reduceBlur) VColor.Surface1 else containerColor
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = resolvedContainer,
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
                .navigationBarsPadding()
                .imePadding(),
            content = content
        )
    }
}

/** Press-scale modifier used by every tappable surface (respects Reduce Motion). */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val reduceMotion = com.example.ui.util.LocalReduceMotion.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val targetScale = if (pressed && !reduceMotion) 0.97f else 1f
    val s by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = Motion.standard(reduceMotion),
        label = "press"
    )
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
    val onAccent = contrastingOnColor(colors.accentA)
    Box(
        modifier = modifier
            .heightIn(min = Dimens.ButtonPrimary)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .background(if (enabled) colors.accent else SolidColor(colors.surface3))
            .pressable(onClick, enabled)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) onAccent else colors.textTertiary,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
    glowTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVaultColors.current
    val reduceBlur = LocalReduceBlur.current
    val shape = RoundedCornerShape(radius)
    if (reduceBlur) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.surface1)
                .border(Dimens.Border, glowTint?.copy(alpha = 0.45f) ?: colors.outlineStrong, shape),
            content = content
        )
    } else {
        val specularTop = if (colors.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.52f)
        val innerSheen = (glowTint ?: colors.accentB).copy(alpha = if (colors.isDark) 0.08f else 0.05f)
        val topBorder = glowTint?.copy(alpha = if (colors.isDark) 0.48f else 0.36f)
            ?: if (colors.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)
        val bottomBorder = if (colors.isDark) {
            colors.accentB.copy(alpha = 0.12f)
        } else {
            colors.glassBorder.copy(alpha = 0.55f)
        }
        val borderBrush = Brush.linearGradient(
            colors = listOf(topBorder, colors.glassBorder.copy(alpha = 0.42f), bottomBorder)
        )
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.glassFill)
                .background(
                    Brush.verticalGradient(
                        0.0f to specularTop,
                        0.38f to Color.Transparent,
                        1.0f to innerSheen
                    )
                )
                .border(Dimens.Border, borderBrush, shape),
            content = content
        )
    }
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
