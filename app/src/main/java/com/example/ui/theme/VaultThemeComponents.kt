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
            .background(if (enabled) colors.accent else SolidColor(colors.surface3))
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
