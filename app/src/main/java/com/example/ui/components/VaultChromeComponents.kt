package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.health.ErrorCategory
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultBannerError
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.tabular
import com.example.ui.util.formatFileSize

// =========================================================================
// 1. Unified Error Banner with 1-Tap Retry & Health Shortcut
// =========================================================================

@Composable
fun VaultErrorBanner(
    error: VaultBannerError?,
    onRetry: () -> Unit,
    onOpenHealth: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = error != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        if (error != null) {
            val dangerContainer = LocalVaultColors.current.dangerContainer
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusButton),
                color = dangerContainer,
                border = androidx.compose.foundation.BorderStroke(Dimens.Border, VColor.Danger.copy(alpha = 0.55f)),
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
                    .testTag("vault_error_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = when (error.category) {
                                ErrorCategory.STORAGE, ErrorCategory.BACKUP -> Icons.Default.WarningAmber
                                else -> Icons.Default.ErrorOutline
                            },
                            contentDescription = "Error notice",
                            tint = VColor.Danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = error.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = error.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("error_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss error",
                                tint = VColor.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (error.canRetry || (error.showHealthShortcut && onOpenHealth != null)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (error.canRetry) {
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VColor.Danger,
                                        contentColor = contrastingOnColor(VColor.Danger)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("error_retry_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (error.showHealthShortcut && onOpenHealth != null) {
                                OutlinedButton(
                                    onClick = onOpenHealth,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, VColor.OutlineStrong),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("error_health_button")
                                ) {
                                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = VColor.TextPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Health Check", style = MaterialTheme.typography.labelMedium, color = VColor.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Unified Minimal Top Bar & Consistent Screen Scaffold
// =========================================================================

@Composable
fun VaultMinimalTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    applyStatusBarPadding: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = VColor.Bg.copy(alpha = 0.94f),
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.TopBar)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("screen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = VColor.TextPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions
                )
            }
            HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
        }
    }
}

/**
 * Shared safe-area scaffold for all secondary vault screens.
 * Guarantees top notification/cutout clearance, bottom system nav bar clearance,
 * IME clearance, consistent horizontal alignment, and inline retryable error banner.
 */
@Composable
fun VaultScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    errorBanner: VaultBannerError? = null,
    onRetryError: () -> Unit = {},
    onOpenHealth: (() -> Unit)? = null,
    onDismissError: () -> Unit = {},
    topActions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    ambientTint: Color? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val resolvedTint = ambientTint ?: VColor.AccentSolid
    VaultAmbientBackground(tintColor = resolvedTint, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                VaultMinimalTopBar(
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    actions = topActions
                )
            },
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = onRetryError,
                    onOpenHealth = onOpenHealth,
                    onDismiss = onDismissError
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content(PaddingValues(0.dp))
                }
            }
        }
    }
}

// =========================================================================
// 3. Storage Analyzer Segmented Bar Card
// =========================================================================

@Composable
fun StorageAnalyzerCard(
    breakdown: StorageBreakdown,
    onOpenHealthClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    com.example.ui.theme.GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .testTag("storage_analyzer_card")
    ) {
        Column(modifier = Modifier.padding(Dimens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Vault Storage Analyzer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "${formatFileSize(breakdown.totalVaultBytes)} used • ${formatFileSize(breakdown.deviceFreeBytes)} free on device",
                            style = MaterialTheme.typography.bodySmall.tabular(LocalMonoFontFamily.current),
                            color = VColor.TextSecondary
                        )
                    }
                }
                if (onOpenHealthClick != null) {
                    TextButton(
                        onClick = onOpenHealthClick,
                        modifier = Modifier.testTag("storage_health_action")
                    ) {
                        Text("Health", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val photoColor = VColor.Photos
            val videoColor = VColor.Videos
            val audioColor = VColor.Audio
            val docsColor = VColor.Files
            val trashColor = VColor.Danger
            val trackBg = VColor.Surface3

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                val total = breakdown.totalVaultBytes.coerceAtLeast(1L).toFloat()
                if (breakdown.totalVaultBytes > 0L) {
                    val segments = listOf(
                        breakdown.photosBytes to photoColor,
                        breakdown.videosBytes to videoColor,
                        breakdown.audioBytes to audioColor,
                        breakdown.docsNotesBytes to docsColor,
                        breakdown.trashBytes to trashColor
                    ).filter { it.first > 0L }

                    var cursorX = 0f
                    segments.forEachIndexed { idx, (bytes, segColor) ->
                        val segW = (bytes / total) * size.width
                        val drawW = if (idx == segments.lastIndex) (size.width - cursorX).coerceAtLeast(0f) else segW
                        if (drawW > 0.5f) {
                            drawRect(
                                color = segColor,
                                topLeft = Offset(cursorX, 0f),
                                size = Size(drawW, size.height)
                            )
                            cursorX += drawW
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StorageLegendPill("Photos", breakdown.photosBytes, photoColor)
                StorageLegendPill("Videos", breakdown.videosBytes, videoColor)
                StorageLegendPill("Audio", breakdown.audioBytes, audioColor)
                StorageLegendPill("Docs", breakdown.docsNotesBytes, docsColor)
                StorageLegendPill("Trash", breakdown.trashBytes, trashColor)
            }
        }
    }
}

@Composable
private fun StorageLegendPill(label: String, bytes: Long, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary
            )
        }
        Text(
            text = formatFileSize(bytes),
            style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current),
            fontWeight = FontWeight.SemiBold,
            color = VColor.TextPrimary
        )
    }
}
