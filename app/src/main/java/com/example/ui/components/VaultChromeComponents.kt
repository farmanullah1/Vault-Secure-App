package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.health.ErrorCategory
import com.example.data.health.StorageBreakdown
import com.example.data.health.VaultBannerError
import com.example.data.model.DurationBucket
import com.example.data.model.SmartTagEngine
import com.example.data.model.SourceEntity
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.formatFileSize
import com.example.viewmodel.SortOption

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
                                        contentColor = Color.White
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
// 3. Tucked-Away Privacy Tools Drawer Sheet + Quick Privacy Lock Timer
// =========================================================================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PrivacyToolsDrawerSheet(
    isDecoyActive: Boolean,
    isIncognito: Boolean = false,
    onToggleIncognito: () -> Unit = {},
    trashCount: Int,
    autoLockSeconds: Int,
    onSelectAutoLockSeconds: (Int) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenIntruderLogs: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp)
                .testTag("privacy_tools_drawer_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privacy Tools",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "Secondary utilities & quick security controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Privacy Tools", tint = VColor.TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Privacy Lock Timer Section
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = androidx.compose.foundation.BorderStroke(Dimens.Border, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LockClock, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Quick Privacy Lock Timer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val presets = listOf(
                        PinSecurityManager.AUTO_LOCK_IMMEDIATE to "Immediate",
                        15 to "15s",
                        PinSecurityManager.AUTO_LOCK_1_MIN to "1m",
                        PinSecurityManager.AUTO_LOCK_5_MIN to "5m",
                        PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE to "On Close"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (secs, label) ->
                            val selected = autoLockSeconds == secs
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAutoLockSeconds(secs) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = Color.White,
                                    selectedIconColor = Color.White
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = VColor.Outline,
                                    selectedBorderColor = VColor.AccentSolid
                                ),
                                modifier = Modifier.testTag("quick_lock_preset_$secs")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Session Incognito Toggle
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = androidx.compose.foundation.BorderStroke(Dimens.Border, if (isIncognito) VColor.AccentA else VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Dimens.RadiusCard))
                    .pressable(onToggleIncognito)
                    .testTag("drawer_incognito_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isIncognito) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = if (isIncognito) VColor.AccentA else VColor.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Incognito Session",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "Skip recent searches and playback history until lock",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                    Switch(
                        checked = isIncognito,
                        onCheckedChange = { onToggleIncognito() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Vault Spaces & Capture",
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextTertiary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            PrivacyToolActionGrid(
                items = buildList {
                    if (!isDecoyActive) {
                        add(ToolActionItem("Secret Wallet", "Passwords & IDs", Icons.Default.Key, VColor.AccentSolid, "tool_wallet") {
                            onDismiss(); onOpenWallet()
                        })
                    }
                    add(ToolActionItem("Audio & Voice", "Clips & recordings", Icons.Default.Audiotrack, VColor.Audio, "tool_audio") {
                        onDismiss(); onOpenAudio()
                    })
                    add(ToolActionItem("Docs & Notes", "PDFs & checklists", Icons.Default.Description, VColor.Files, "tool_docs") {
                        onDismiss(); onOpenDocs()
                    })
                    if (!isDecoyActive) {
                        add(ToolActionItem("Private Camera", "Shot & scan to PDF", Icons.Default.CameraAlt, VColor.Photos, "tool_camera") {
                            onDismiss(); onOpenCamera()
                        })
                        add(ToolActionItem("Private Browser", "Incognito downloads", Icons.Default.Public, VColor.Videos, "tool_browser") {
                            onDismiss(); onOpenBrowser()
                        })
                    }
                    add(
                        ToolActionItem(
                            title = if (trashCount > 0) "Recycle Bin ($trashCount)" else "Recycle Bin",
                            subtitle = "Restore or shred",
                            icon = Icons.Default.DeleteOutline,
                            tint = VColor.Warning,
                            testTag = "tool_trash"
                        ) { onDismiss(); onOpenTrash() }
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Security & Maintenance",
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextTertiary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            PrivacyToolActionGrid(
                items = buildList {
                    add(ToolActionItem("Health & Storage", "Repair & inspect", Icons.Default.HealthAndSafety, VColor.Success, "tool_health") {
                        onDismiss(); onOpenHealth()
                    })
                    if (!isDecoyActive) {
                        add(ToolActionItem("Intruder Logs", "Failed PIN snapshots", Icons.Default.Shield, VColor.Danger, "tool_intruders") {
                            onDismiss(); onOpenIntruderLogs()
                        })
                        add(ToolActionItem("Find Duplicates", "Recover extra space", Icons.Default.FindInPage, VColor.AccentB, "tool_duplicates") {
                            onDismiss(); onOpenDuplicates()
                        })
                    }
                }
            )
        }
    }
}

private data class ToolActionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun PrivacyToolActionGrid(items: List<ToolActionItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusButton),
                        color = VColor.Surface2,
                        border = androidx.compose.foundation.BorderStroke(Dimens.Border, VColor.Outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 68.dp)
                            .clip(RoundedCornerShape(Dimens.RadiusButton))
                            .pressable(item.onClick)
                            .testTag(item.testTag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(item.tint.copy(alpha = 0.16f))
                            ) {
                                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// =========================================================================
// 4. Unified Compact Filter & Saved View Modal Sheet
// =========================================================================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun UnifiedFilterSheet(
    sortOption: SortOption,
    onSelectSort: (SortOption) -> Unit,
    favoritesOnly: Boolean,
    onToggleFavorites: () -> Unit,
    sources: List<SourceEntity>,
    selectedSourceId: String?,
    onSelectSource: (String?) -> Unit,
    folders: List<String>,
    selectedFolder: String?,
    onSelectFolder: (String?) -> Unit,
    activeFilterChip: String,
    userTags: List<String>,
    onSelectFilterChip: (String) -> Unit,
    showVideoLengthControls: Boolean,
    selectedDurationBucket: DurationBucket,
    onSelectDurationBucket: (DurationBucket) -> Unit,
    isGroupByLength: Boolean,
    onToggleGroupByLength: () -> Unit,
    showLayoutControls: Boolean,
    gridColumns: Int,
    onSetGridColumns: (Int) -> Unit,
    isMasonryGrid: Boolean,
    onToggleMasonryGrid: () -> Unit,
    showTimelineHeaders: Boolean,
    onToggleTimelineHeaders: () -> Unit,
    onResetAll: () -> Unit,
    onSaveFilterView: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var saveViewName by remember { mutableStateOf("") }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp)
                .testTag("unified_filter_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = VColor.AccentSolid)
                    Text(
                        text = "Filters, Sort & Layout",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                TextButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("filter_sheet_reset_all")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", color = VColor.AccentSolid)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sort Options
            Text("Sort Order", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val sorts = listOf(
                    SortOption.DATE_DESC to "Newest",
                    SortOption.DATE_ASC to "Oldest",
                    SortOption.NAME_ASC to "Name A-Z",
                    SortOption.SIZE_DESC to "Largest",
                    SortOption.DURATION_DESC to "Longest",
                    SortOption.DURATION_ASC to "Shortest"
                )
                sorts.forEach { (option, label) ->
                    val selected = sortOption == option
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSort(option) },
                        label = { Text(label) },
                        colors = unifiedFilterChipColors(),
                        modifier = Modifier.testTag("filter_sort_${option.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Flags & Sources
            Text("Quick Filters & Sources", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavorites,
                    label = { Text("Favorites Only") },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = unifiedFilterChipColors(),
                    modifier = Modifier.testTag("filter_favorites_toggle")
                )
                FilterChip(
                    selected = activeFilterChip == "LARGE",
                    onClick = { onSelectFilterChip(if (activeFilterChip == "LARGE") "ALL" else "LARGE") },
                    label = { Text("Large >50 MB") },
                    colors = unifiedFilterChipColors(),
                    modifier = Modifier.testTag("filter_large_toggle")
                )
                if (sources.isNotEmpty()) {
                    FilterChip(
                        selected = selectedSourceId == null,
                        onClick = { onSelectSource(null) },
                        label = { Text("All Sources") },
                        colors = unifiedFilterChipColors()
                    )
                    sources.forEach { src ->
                        FilterChip(
                            selected = selectedSourceId == src.label,
                            onClick = { onSelectSource(if (selectedSourceId == src.label) null else src.label) },
                            label = { Text(src.label) },
                            colors = unifiedFilterChipColors(),
                            modifier = Modifier.testTag("filter_source_${src.label}")
                        )
                    }
                }
            }

            // Albums
            if (folders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Album", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { onSelectFolder(null) },
                        label = { Text("All Albums") },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = unifiedFilterChipColors()
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = { onSelectFolder(if (selectedFolder.equals(folder, ignoreCase = true)) null else folder) },
                            label = { Text(folder) },
                            colors = unifiedFilterChipColors()
                        )
                    }
                }
            }

            // Smart & User Tags
            val smartTags = remember { SmartTagEngine.getAllAvailableFilters() }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Tags & Smart Categories", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (userTags + smartTags).distinct().forEach { tag ->
                    val token = "TAG:$tag"
                    val selected = activeFilterChip.equals(token, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilterChip(if (selected) "ALL" else token) },
                        label = { Text("#$tag") },
                        colors = unifiedFilterChipColors()
                    )
                }
            }

            // Video Duration Buckets
            if (showVideoLengthControls) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Video Duration", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DurationBucket.entries.forEach { bucket ->
                        FilterChip(
                            selected = selectedDurationBucket == bucket,
                            onClick = { onSelectDurationBucket(bucket) },
                            label = { Text(bucket.label) },
                            colors = unifiedFilterChipColors()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Group videos by duration", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = isGroupByLength,
                        onCheckedChange = { onToggleGroupByLength() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }

            // Grid Density & Layout Toggles
            if (showLayoutControls) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Grid Density & View", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cols ->
                        FilterChip(
                            selected = gridColumns == cols,
                            onClick = { onSetGridColumns(cols) },
                            label = { Text("${cols}-Col") },
                            colors = unifiedFilterChipColors(),
                            modifier = Modifier.testTag("filter_cols_$cols")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Masonry staggered grid", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = isMasonryGrid,
                        onCheckedChange = { onToggleMasonryGrid() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Group by month & date", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = showTimelineHeaders,
                        onCheckedChange = { onToggleTimelineHeaders() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = VColor.Outline)
            Spacer(modifier = Modifier.height(14.dp))

            // Save Current Filter View
            Text("Save Current Filter Preset", style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = saveViewName,
                    onValueChange = { saveViewName = it },
                    placeholder = { Text("e.g. Favorite Scans") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_filter_view_input")
                )
                Button(
                    onClick = {
                        if (saveViewName.isNotBlank()) {
                            onSaveFilterView(saveViewName)
                            saveViewName = ""
                            onDismiss()
                        }
                    },
                    enabled = saveViewName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White,
                        disabledContainerColor = VColor.Surface3,
                        disabledContentColor = VColor.TextTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("save_filter_view_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun unifiedFilterChipColors() = VaultThemeDefaults.filterChipColors(
    containerColor = VColor.Surface2,
    selectedContainerColor = VColor.AccentSolid,
    selectedLabelColor = Color.White,
    selectedIconColor = Color.White
)

// =========================================================================
// 5. Storage Analyzer Segmented Bar Card
// =========================================================================

@Composable
fun StorageAnalyzerCard(
    breakdown: StorageBreakdown,
    onOpenHealthClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(Dimens.RadiusCard),
        color = VColor.Surface1,
        border = androidx.compose.foundation.BorderStroke(Dimens.Border, VColor.Outline),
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
                            style = MaterialTheme.typography.bodySmall,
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
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = VColor.TextPrimary
        )
    }
}
