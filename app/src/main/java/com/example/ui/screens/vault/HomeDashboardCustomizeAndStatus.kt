package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.TransferHistoryEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

object DashboardSectionKeys {
    const val SECURITY_STATUS = "security_status"
    const val QUICK_ACTIONS = "quick_actions"
    const val FAR_GALLERY = "far_gallery"
    const val STORAGE_HERO = "storage_hero"
    const val PINNED_ALBUMS = "pinned_albums"
    const val CONTINUE_WATCHING = "continue_watching"
    const val RECENT_ACTIVITY = "recent_activity"
    const val FAVORITES = "favorites"
    const val CATEGORIES = "categories"
    const val RECENT_MEDIA = "recent_media"

    val ALL = listOf(
        SECURITY_STATUS to "Security Status",
        QUICK_ACTIONS to "Quick Actions Bar",
        FAR_GALLERY to "Far Gallery Sync Card",
        STORAGE_HERO to "Storage Summary & Duplicates",
        PINNED_ALBUMS to "Pinned Albums",
        CONTINUE_WATCHING to "Continue Watching & Reading",
        RECENT_ACTIVITY to "Recent Activity",
        FAVORITES to "Favorites Strip",
        CATEGORIES to "Media Categories",
        RECENT_MEDIA to "Recently Added Carousel"
    )
}

@Composable
fun HomeSecurityStatusBar(
    isDecoy: Boolean,
    unseenIntruders: Int,
    isBackupOverdue: Boolean,
    onOpenIntruders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = 18.dp,
        modifier = modifier.fillMaxWidth().testTag("home_security_status_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isDecoy) Icons.Default.Shield else Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = if (isDecoy) VColor.Warning else VColor.Success,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDecoy) "Decoy Session Active" else "AES-256-GCM Encrypted",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBackupOverdue) "Backup overdue • Tap to export" else "Vault integrity & Keystore active",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBackupOverdue) VColor.Warning else VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = if (isBackupOverdue) onOpenSettings else onOpenDiagnostics)
                )
            }
            if (unseenIntruders > 0 && !isDecoy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(999.dp))
                        .background(VColor.Danger.copy(alpha = 0.16f))
                        .border(1.dp, VColor.Danger.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .clickable { Haptics.tick(); onOpenIntruders() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("home_intruder_alert_pill")
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(15.dp))
                    Text(
                        text = "$unseenIntruders Alert",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.Danger
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { Haptics.tick(); onOpenDiagnostics() }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Inspect",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.AccentSolid
                    )
                }
            }
        }
    }
}

private data class HomeQuickActionSpec(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeQuickActionsRow(
    isDecoy: Boolean,
    onImport: () -> Unit,
    onCamera: () -> Unit,
    onScanner: () -> Unit,
    onGallery: () -> Unit,
    onFiles: () -> Unit,
    onWallet: () -> Unit,
    onBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = buildList {
        add(HomeQuickActionSpec("Import", Icons.Default.AddPhotoAlternate, VColor.AccentSolid, "qa_import", onImport))
        add(HomeQuickActionSpec("Camera", Icons.Default.CameraAlt, VColor.Photos, "qa_camera", onCamera))
        add(HomeQuickActionSpec("Scanner", Icons.Default.DocumentScanner, VColor.Files, "qa_scanner", onScanner))
        add(HomeQuickActionSpec("Gallery", Icons.Default.PhotoLibrary, VColor.Videos, "qa_gallery", onGallery))
        add(HomeQuickActionSpec("Files", Icons.Default.FolderOpen, VColor.AccentB, "qa_files", onFiles))
        if (!isDecoy) {
            add(HomeQuickActionSpec("Wallet", Icons.Default.Key, VColor.Warning, "qa_wallet", onWallet))
            add(HomeQuickActionSpec("Browser", Icons.Default.Public, VColor.Audio, "qa_browser", onBrowser))
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Quick Actions",
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.testTag("home_quick_actions_row")
        ) {
            items(items, key = { it.tag }) { action ->
                GlassPanel(
                    radius = 16.dp,
                    modifier = Modifier
                        .width(86.dp)
                        .heightIn(min = 84.dp)
                        .pressable(onClick = {
                            Haptics.tick()
                            action.onClick()
                        })
                        .testTag(action.tag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(action.tint.copy(alpha = 0.16f))
                        ) {
                            Icon(action.icon, contentDescription = action.title, tint = action.tint, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = action.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FarGalleryHomeCard(
    connection: FarGalleryConnectionEntity?,
    isSyncing: Boolean,
    onOpenFarGallery: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .clickable { Haptics.tick(); onOpenFarGallery() }
            .testTag("home_far_gallery_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val hasSaf = connection != null && connection.treeUri.isNotBlank()
            val isPaused = connection?.status == FarGalleryConnectionEntity.STATUS_PAUSED
            val isConnected = connection?.status == FarGalleryConnectionEntity.STATUS_CONNECTED ||
                connection?.status == FarGalleryConnectionEntity.STATUS_SYNCING
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VColor.AccentA.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = if (hasSaf) Icons.Default.CloudDone else Icons.Default.FolderSpecial,
                    contentDescription = null,
                    tint = VColor.AccentA,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Far Gallery Integration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                val statusSummary = when {
                    connection == null || connection.status == FarGalleryConnectionEntity.STATUS_DISCONNECTED ->
                        "Connect SAF folder or share from Far Gallery"
                    isPaused -> "Sync paused • ${connection.lastSyncedCount} synced"
                    connection.status == FarGalleryConnectionEntity.STATUS_PERMISSION_LOST ->
                        "Permission lost • Tap to reauthorize"
                    hasSaf -> {
                        val last = if (connection.lastSyncAt > 0L) formatRelativeTime(connection.lastSyncAt) else "ready"
                        "${connection.displayName.ifBlank { "SAF Folder" }} • ${connection.lastSyncedCount} synced ($last)"
                    }
                    else -> "Share fallback • ${connection.lastSyncedCount} synced"
                }
                Text(
                    text = statusSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = VColor.AccentSolid)
            } else if (hasSaf && isConnected && !connection!!.manualOnly) {
                OutlinedButton(
                    onClick = { Haptics.tick(); onSyncNow() },
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("home_far_gallery_sync_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync", fontSize = 12.sp)
                }
            } else {
                TextButton(
                    onClick = { Haptics.tick(); onOpenFarGallery() },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(if (connection == null) "Setup" else "Manage", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun HomeRecentActivityCard(
    transfers: List<TransferHistoryEntity>,
    audits: List<SecurityAuditEventEntity>,
    onOpenFiles: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (transfers.isEmpty() && audits.isEmpty()) return

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.fillMaxWidth().testTag("home_recent_activity_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.History, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                TextButton(
                    onClick = { Haptics.tick(); if (transfers.isNotEmpty()) onOpenFiles() else onOpenDiagnostics() },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("View", color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            transfers.take(2).forEach { tx ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${tx.processedItems}/${tx.totalItems} • ${formatFileSize(tx.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
            }
            audits.take(2).forEach { ev ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ev.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(ev.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextTertiary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardCustomizeSheet(
    hiddenSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("home_customize_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Customize Home", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                    Text("Choose which dashboard sections appear", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                }
                TextButton(
                    onClick = { Haptics.tick(); onResetAll() },
                    colors = ButtonDefaults.textButtonColors(contentColor = VColor.AccentSolid),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("home_customize_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
            DashboardSectionKeys.ALL.forEach { (key, label) ->
                val isVisible = key !in hiddenSections
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.Surface2)
                        .clickable { Haptics.tick(); onToggleSection(key) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("home_section_toggle_$key"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = isVisible,
                        onCheckedChange = { Haptics.tick(); onToggleSection(key) },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
