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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.TransferHistoryEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val healthScore = when {
                isDecoy -> 0.55f
                unseenIntruders > 0 -> 0.62f
                isBackupOverdue -> 0.80f
                else -> 1.0f
            }
            val healthColor = when {
                isDecoy -> VColor.Warning
                unseenIntruders > 0 -> VColor.Danger
                isBackupOverdue -> VColor.Warning
                else -> VColor.Success
            }
            com.example.ui.components.VaultHealthGaugeRing(
                scoreFraction = healthScore,
                accentColor = healthColor,
                centerLabel = "${(healthScore * 100).toInt()}%",
                sizeDp = 42.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDecoy) stringResource(R.string.home_status_decoy) else stringResource(R.string.home_status_encrypted),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBackupOverdue) stringResource(R.string.home_status_backup_overdue) else stringResource(R.string.home_status_integrity_active),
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
                        text = stringResource(R.string.home_status_alerts_count, unseenIntruders),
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
                        text = stringResource(R.string.home_status_inspect),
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
    onPdfStudio: (() -> Unit)? = null,
    onCalendar: (() -> Unit)? = null,
    onPrivacyAudit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val customization = com.example.security.LocalVaultCustomization.current
    val orderIndex = customization.quickActionOrder.withIndex().associate { (i, k) -> k to i }
    val items = listOfNotNull(
        HomeQuickActionSpec(stringResource(R.string.home_qa_import), Icons.Default.AddPhotoAlternate, VColor.AccentSolid, "qa_import", onImport),
        HomeQuickActionSpec(stringResource(R.string.home_qa_camera), Icons.Default.CameraAlt, VColor.Photos, "qa_camera", onCamera),
        HomeQuickActionSpec(stringResource(R.string.home_qa_scanner), Icons.Default.DocumentScanner, VColor.Files, "qa_scanner", onScanner),
        if (onPdfStudio != null) HomeQuickActionSpec(stringResource(R.string.pdf_studio_short_label), Icons.Default.PictureAsPdf, VColor.AccentSolid, "qa_pdf_studio", onPdfStudio) else null,
        if (onCalendar != null) HomeQuickActionSpec(stringResource(R.string.home_qa_calendar), Icons.Default.CalendarMonth, VColor.AccentB, "qa_calendar", onCalendar) else null,
        if (onPrivacyAudit != null) HomeQuickActionSpec(stringResource(R.string.home_qa_audit), Icons.Default.Security, VColor.Warning, "qa_privacy_audit", onPrivacyAudit) else null,
        HomeQuickActionSpec(stringResource(R.string.home_qa_gallery), Icons.Default.PhotoLibrary, VColor.Videos, "qa_gallery", onGallery),
        HomeQuickActionSpec(stringResource(R.string.home_qa_files), Icons.Default.FolderOpen, VColor.AccentB, "qa_files", onFiles),
        if (!isDecoy) HomeQuickActionSpec(stringResource(R.string.home_qa_wallet), Icons.Default.Key, VColor.Warning, "qa_wallet", onWallet) else null,
        if (!isDecoy) HomeQuickActionSpec(stringResource(R.string.home_qa_browser), Icons.Default.Public, VColor.Audio, "qa_browser", onBrowser) else null
    )
        .filter { it.tag !in customization.hiddenQuickActions }
        .sortedBy { orderIndex[it.tag] ?: Int.MAX_VALUE }
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.home_quick_actions_title),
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
                    text = "Far-Gallery Integration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                val statusSummary = when {
                    connection == null || connection.status == FarGalleryConnectionEntity.STATUS_DISCONNECTED ->
                        "Connect SAF folder or share from Far-Gallery"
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
            } else if (hasSaf && isConnected && connection?.manualOnly == false) {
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
                        text = stringResource(R.string.home_recent_activity),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                TextButton(
                    onClick = { Haptics.tick(); if (transfers.isNotEmpty()) onOpenFiles() else onOpenDiagnostics() },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.home_action_view), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
