package com.example.ui.screens.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SecretWalletEntry
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize
import com.example.viewmodel.BrowserDownloadHistoryItem
import com.example.viewmodel.BrowserDownloadState
import com.example.viewmodel.BrowserDownloadStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserDownloadsQueueSheet(
    activeDownload: BrowserDownloadState?,
    history: List<BrowserDownloadHistoryItem>,
    onCancelActive: () -> Unit,
    onClearCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.browser_downloads_title), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                    Text(
                        "Session-scoped downloads streamed straight into your vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                if (history.any { it.status != BrowserDownloadStatus.DOWNLOADING }) {
                    TextButton(
                        onClick = onClearCompleted,
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.settings_dlg_clear), color = VColor.TextSecondary)
                    }
                }
            }

            if (activeDownload != null && activeDownload.isActive) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.AccentContainer,
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeDownload.fileName, fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val label = if (activeDownload.totalBytes > 0L) {
                                    "${formatFileSize(activeDownload.downloadedBytes)} / ${formatFileSize(activeDownload.totalBytes)}"
                                } else {
                                    "${formatFileSize(activeDownload.downloadedBytes)} downloading..."
                                }
                                Text(label, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                            }
                            IconButton(onClick = onCancelActive, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel download", tint = VColor.Danger)
                            }
                        }
                        if (activeDownload.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { (activeDownload.downloadedBytes.toFloat() / activeDownload.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = VColor.AccentSolid
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = VColor.AccentSolid)
                        }
                    }
                }
            }

            if (history.isEmpty() && activeDownload?.isActive != true) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(32.dp))
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.browser_downloads_empty_title), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.browser_downloads_empty_sub), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when (item.status) {
                                        BrowserDownloadStatus.SAVED -> Icons.Filled.CheckCircle
                                        BrowserDownloadStatus.FAILED, BrowserDownloadStatus.CANCELLED -> Icons.Filled.ErrorOutline
                                        BrowserDownloadStatus.DOWNLOADING -> Icons.Filled.Download
                                    },
                                    contentDescription = item.status.name,
                                    tint = when (item.status) {
                                        BrowserDownloadStatus.SAVED -> VColor.AccentSolid
                                        BrowserDownloadStatus.FAILED -> VColor.Danger
                                        BrowserDownloadStatus.CANCELLED -> VColor.Warning
                                        BrowserDownloadStatus.DOWNLOADING -> VColor.AccentB
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.fileName, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sizePart = if (item.bytes > 0L) formatFileSize(item.bytes) else item.mimeType
                                    val statusLabel = when (item.status) {
                                        BrowserDownloadStatus.DOWNLOADING -> "Streaming to ${item.folderName}..."
                                        BrowserDownloadStatus.SAVED -> "Saved to ${item.folderName} • $sizePart • ${timeFmt.format(Date(item.timestamp))}"
                                        BrowserDownloadStatus.CANCELLED -> "Cancelled"
                                        BrowserDownloadStatus.FAILED -> item.errorDetail.ifBlank { "Failed" }
                                    }
                                    Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (item.encrypted) {
                                    Icon(Icons.Filled.Lock, contentDescription = "AES-256 Encrypted", tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserTabsSheet(
    tabs: List<BrowserTabState>,
    activeTabId: Long,
    saveTabsEnabled: Boolean,
    onToggleSaveTabs: (Boolean) -> Unit,
    onCreateTab: () -> Unit,
    onSwitchTab: (BrowserTabState) -> Unit,
    onCloseTab: (BrowserTabState) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.browser_tabs_count_fmt, tabs.size), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                Button(
                    onClick = onCreateTab,
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.browser_new_tab), color = Color.White)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VColor.Surface2)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Remember open tabs between sessions", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                Switch(
                    checked = saveTabsEnabled,
                    onCheckedChange = onToggleSaveTabs,
                    colors = VaultThemeDefaults.switchColors()
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isCurrent = tab.id == activeTabId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) VColor.AccentContainer else VColor.Surface2,
                        border = BorderStroke(1.dp, if (isCurrent) VColor.AccentSolid else VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSwitchTab(tab) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tab.title, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tab.url, fontSize = 11.sp, color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (tabs.size > 1) {
                                IconButton(
                                    onClick = { onCloseTab(tab) },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close tab", tint = VColor.TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserAutofillSheet(
    loginEntries: List<SecretWalletEntry>,
    onSelectCredential: (username: String, password: String) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Wallet Login Quick-Fill", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
            Text(
                "Select a credential to paste directly into the active form without using the system clipboard.",
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(loginEntries, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VColor.Surface2,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                val payload = runCatching { entry.unsealPayload() }.getOrNull()
                                if (payload != null) {
                                    onSelectCredential(entry.usernameOrHint, payload.primarySecret)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                                Text(entry.usernameOrHint.ifBlank { "Saved Login" }, fontSize = 12.sp, color = VColor.TextSecondary)
                            }
                            Icon(Icons.Filled.Key, contentDescription = null, tint = VColor.AccentSolid)
                        }
                    }
                }
            }
        }
    }
}
