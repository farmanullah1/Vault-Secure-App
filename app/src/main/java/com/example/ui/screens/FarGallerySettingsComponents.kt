package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FarGalleryConnectionEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

@Composable
internal fun FarGalleryStatusCard(
    conn: FarGalleryConnectionEntity?,
    isSyncing: Boolean,
    importedCount: Int,
    importedBytes: Long,
    pendingCount: Int,
    failedCount: Int,
    lastSummaryMessage: String?,
    onChooseSafFolder: () -> Unit,
    onUseShareMode: () -> Unit,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit,
    onTogglePause: () -> Unit,
    onRequestDisconnect: () -> Unit
) {
    val status = conn?.status ?: FarGalleryConnectionEntity.STATUS_DISCONNECTED
    val statusColor = when {
        isSyncing || status == FarGalleryConnectionEntity.STATUS_SYNCING -> VColor.AccentSolid
        status == FarGalleryConnectionEntity.STATUS_CONNECTED -> VColor.Success
        status == FarGalleryConnectionEntity.STATUS_PAUSED -> VColor.Warning
        status == FarGalleryConnectionEntity.STATUS_PERMISSION_LOST ||
            status == FarGalleryConnectionEntity.STATUS_ERROR -> VColor.Danger
        else -> VColor.TextSecondary
    }
    val statusLabel = when {
        isSyncing -> "SYNCING"
        else -> status.replace('_', ' ')
    }

    Surface(
        shape = RoundedCornerShape(Dimens.RadiusCard),
        color = VColor.Surface1,
        border = BorderStroke(Dimens.Border, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            color = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when (status) {
                                FarGalleryConnectionEntity.STATUS_CONNECTED -> Icons.Default.CheckCircle
                                FarGalleryConnectionEntity.STATUS_PERMISSION_LOST -> Icons.Default.WarningAmber
                                FarGalleryConnectionEntity.STATUS_ERROR -> Icons.Default.ErrorOutline
                                else -> Icons.Default.FolderSpecial
                            },
                            contentDescription = null,
                            tint = statusColor
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conn?.displayName?.ifBlank { "Far-Gallery" } ?: "Not Connected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = when (conn?.connectionMethod) {
                            FarGalleryConnectionEntity.METHOD_ANDROID_SHARE -> "Method: Android Share Import Fallback"
                            FarGalleryConnectionEntity.METHOD_SAF_FOLDER -> "Method: SAF Folder Sync (Copy & Encrypt)"
                            else -> "Choose a Far-Gallery export folder or use Android Share"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (conn != null && conn.treeUri.isNotBlank()) {
                Text(
                    text = "Folder URI: ${conn.treeUri}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip("Imported", "$importedCount", Modifier.weight(1f))
                MetricChip("Vault Used", formatFileSize(importedBytes), Modifier.weight(1f))
                val lastSync = conn?.lastSyncAt ?: 0L
                MetricChip(
                    "Last Sync",
                    if (lastSync > 0L) formatRelativeTime(lastSync) else "Never",
                    Modifier.weight(1f)
                )
            }

            if (pendingCount > 0 || failedCount > 0) {
                Text(
                    text = "Pending: $pendingCount • Failed: $failedCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (failedCount > 0) VColor.Danger else VColor.TextSecondary
                )
            }

            val errText = conn?.lastError.orEmpty()
            if (errText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VColor.Danger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.Danger,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (!lastSummaryMessage.isNullOrBlank()) {
                Text(
                    text = lastSummaryMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.AccentSolid
                )
            }

            Text(
                text = "Files are copied and sealed with AES-256-GCM into /Far-Gallery and the Far-Gallery album. Original Far-Gallery files remain untouched.",
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onChooseSafFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .testTag("far_gallery_choose_saf_btn")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (status == FarGalleryConnectionEntity.STATUS_PERMISSION_LOST) "Reauthorize"
                        else if (conn?.treeUri?.isNotBlank() == true) "Change Folder"
                        else "Authorize Folder",
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onUseShareMode,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .testTag("far_gallery_share_mode_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Mode", maxLines = 1)
                }
            }

            if (conn != null && status != FarGalleryConnectionEntity.STATUS_DISCONNECTED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (conn.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3, contentColor = VColor.TextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("far_gallery_sync_now_btn")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSyncing) "Syncing..." else "Sync Now")
                        }
                    }

                    OutlinedButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("far_gallery_pause_btn")
                    ) {
                        val isPaused = status == FarGalleryConnectionEntity.STATUS_PAUSED
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPaused) "Resume" else "Pause")
                    }

                    OutlinedButton(
                        onClick = onRequestDisconnect,
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("far_gallery_disconnect_btn")
                    ) {
                        Icon(Icons.Default.LinkOff, contentDescription = "Disconnect", tint = VColor.Danger, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (failedCount > 0 && conn?.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER) {
                OutlinedButton(
                    onClick = onRetryFailed,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .testTag("far_gallery_retry_failed_btn")
                ) {
                    Text("Retry Failed ($failedCount)", color = VColor.Danger, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, VColor.Outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun FarGalleryToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = VColor.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = VaultThemeDefaults.switchColors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}
