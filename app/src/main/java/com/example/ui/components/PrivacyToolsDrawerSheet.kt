package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable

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
    onOpenFileManager: () -> Unit,
    onOpenFarGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenIntruderLogs: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenErrorLog: () -> Unit = {},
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
                                    selectedLabelColor = onAccentSolid(),
                                    selectedIconColor = onAccentSolid()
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
                    add(ToolActionItem("File Manager", "Folders, ZIP & editor", Icons.Default.FolderOpen, VColor.AccentSolid, "tool_file_manager") {
                        onDismiss(); onOpenFileManager()
                    })
                    if (!isDecoyActive) {
                        add(ToolActionItem("Far-Gallery", "SAF sync & share", Icons.Default.FolderSpecial, VColor.AccentA, "tool_far_gallery") {
                            onDismiss(); onOpenFarGallery()
                        })
                    }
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
                    add(ToolActionItem("Storage Analyzer", "Usage & cleanup", Icons.Default.Storage, VColor.AccentSolid, "tool_storage_analyzer") {
                        onDismiss(); onOpenStorageAnalyzer()
                    })
                    add(ToolActionItem("Health & Diagnostics", "Repair & inspect", Icons.Default.HealthAndSafety, VColor.Success, "tool_health") {
                        onDismiss(); onOpenHealth()
                    })
                    if (!isDecoyActive) {
                        add(ToolActionItem("Error Log", "Crashes & scrubbed export", Icons.Default.BugReport, VColor.Danger, "tool_error_log") {
                            onDismiss(); onOpenErrorLog()
                        })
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
