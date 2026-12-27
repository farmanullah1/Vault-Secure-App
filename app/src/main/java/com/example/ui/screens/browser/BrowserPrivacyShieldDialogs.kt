package com.example.ui.screens.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SecretWalletEntry
import com.example.data.prefs.MiniAppStateStore
import com.example.security.BrowserAdBlocker
import com.example.security.BrowserShieldTelemetry
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserTrackersSheet(
    adBlockEnabled: Boolean,
    telemetry: BrowserShieldTelemetry,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleHttpsOnly: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                .testTag("browser_trackers_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.browser_shield_title), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                    Text(stringResource(R.string.browser_shield_subtitle), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, VColor.Outline.copy(alpha = 0.6f)),
                color = VColor.Surface2,
                modifier = Modifier.fillMaxWidth()
            ) {
                com.example.ui.components.VaultArtworkImage(
                    resId = R.drawable.img_security_core_minimal_1798368356715,
                    contentDescription = stringResource(R.string.browser_shield_hero_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.Surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.browser_shield_adblock_title), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(stringResource(R.string.browser_shield_adblock_desc), color = VColor.TextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = adBlockEnabled,
                    onCheckedChange = onToggleAdBlock,
                    colors = VaultThemeDefaults.switchColors(),
                    modifier = Modifier.testTag("browser_shield_sheet_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.Surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.browser_shield_https_title), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(stringResource(R.string.browser_shield_https_desc), color = VColor.TextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = telemetry.httpsOnlyEnabled,
                    onCheckedChange = onToggleHttpsOnly,
                    colors = VaultThemeDefaults.switchColors(),
                    modifier = Modifier.testTag("browser_https_only_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${telemetry.blockedTotal}", color = VColor.AccentSolid, fontFamily = mono, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.browser_shield_blocked_label), color = VColor.TextSecondary, fontSize = 11.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${telemetry.upgradedCount}", color = VColor.Success, fontFamily = mono, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.browser_shield_upgraded_label), color = VColor.TextSecondary, fontSize = 11.sp)
                    }
                }
            }

            if (telemetry.blockedByHost.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.browser_shield_none_title), color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.size(4.dp))
                        Text(stringResource(R.string.browser_shield_none_desc), color = VColor.TextSecondary, fontSize = 12.sp)
                    }
                }
            } else {
                Text(stringResource(R.string.browser_shield_hosts_header), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(telemetry.blockedByHost, key = { it.host }) { hit ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(hit.host, color = VColor.TextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text("${hit.count}×", color = VColor.AccentB, fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserHttpProceedOnceDialog(
    httpUrl: String,
    onProceedOnceHttp: () -> Unit,
    onGoBackSafely: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onGoBackSafely,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = VColor.Warning)
                Text(stringResource(R.string.browser_shield_http_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("http_proceed_once_dialog")) {
                Text(
                    stringResource(R.string.browser_shield_http_body),
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
                Text(httpUrl, color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.browser_shield_http_warning), color = VColor.Warning, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onProceedOnceHttp,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = Color.White),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("http_proceed_once_button")
            ) {
                Icon(Icons.Filled.Https, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.browser_shield_http_proceed))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onGoBackSafely,
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("http_go_back_button")
            ) {
                Text(stringResource(R.string.browser_shield_http_back), color = VColor.AccentSolid)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
internal fun PrivateBrowserModalHost(
    viewModel: VaultViewModel,
    miniAppStore: MiniAppStateStore,
    showShieldSheet: Boolean,
    adBlockEnabled: Boolean,
    shieldTelemetry: BrowserShieldTelemetry,
    pendingHttpProceedUrl: String?,
    readerArticle: ReaderArticleState?,
    showDownloadsQueueSheet: Boolean,
    showTabsSheet: Boolean,
    tabs: List<BrowserTabState>,
    activeTabId: Long,
    saveTabsEnabled: Boolean,
    showAutofillSheet: Boolean,
    loginEntries: List<SecretWalletEntry>,
    pendingDownload: PendingBrowserDownload?,
    allFolders: List<String>,
    preferEncrypted: Boolean,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleHttpsOnly: (Boolean) -> Unit,
    onDismissShieldSheet: () -> Unit,
    onProceedOnceHttp: (host: String?, url: String) -> Unit,
    onDismissHttpProceed: () -> Unit,
    onDismissReader: () -> Unit,
    onDismissDownloadsQueue: () -> Unit,
    onToggleSaveTabs: (Boolean) -> Unit,
    onCreateTab: () -> Unit,
    onSwitchTab: (BrowserTabState) -> Unit,
    onCloseTab: (BrowserTabState) -> Unit,
    onDismissTabs: () -> Unit,
    onSelectCredential: (String, String) -> Unit,
    onDismissAutofill: () -> Unit,
    onDismissPendingDownload: () -> Unit
) {
    val downloadState by viewModel.browserDownloadState.collectAsState()
    val downloadHistory by viewModel.browserDownloadHistory.collectAsState()

    if (showShieldSheet) {
        BrowserTrackersSheet(
            adBlockEnabled = adBlockEnabled,
            telemetry = shieldTelemetry,
            onToggleAdBlock = onToggleAdBlock,
            onToggleHttpsOnly = onToggleHttpsOnly,
            onDismiss = onDismissShieldSheet
        )
    }

    pendingHttpProceedUrl?.let { httpUrl ->
        BrowserHttpProceedOnceDialog(
            httpUrl = httpUrl,
            onProceedOnceHttp = { onProceedOnceHttp(BrowserAdBlocker.extractHost(httpUrl), httpUrl) },
            onGoBackSafely = onDismissHttpProceed
        )
    }

    readerArticle?.let { article ->
        BrowserReaderModeDialog(
            article = article,
            onSaveArticle = {
                val safeTitle = article.title.ifBlank { "Reader_Article" }.take(28)
                val body = buildString {
                    appendLine(article.title)
                    appendLine(article.url)
                    appendLine()
                    article.paragraphs.forEach { appendLine(it); appendLine() }
                }
                viewModel.saveBrowserDownloadToVault(
                    fileName = "${safeTitle}_${System.currentTimeMillis() % 10000}.txt",
                    mimeType = "text/plain",
                    bytes = body.toByteArray(Charsets.UTF_8)
                )
            },
            onDismiss = onDismissReader
        )
    }

    if (showDownloadsQueueSheet) {
        BrowserDownloadsQueueSheet(
            activeDownload = downloadState,
            history = downloadHistory,
            onCancelActive = { viewModel.cancelStreamingBrowserDownload() },
            onClearCompleted = { viewModel.clearBrowserDownloadHistory() },
            onDismiss = onDismissDownloadsQueue
        )
    }

    if (showTabsSheet) {
        BrowserTabsSheet(
            tabs = tabs,
            activeTabId = activeTabId,
            saveTabsEnabled = saveTabsEnabled,
            onToggleSaveTabs = { checked ->
                miniAppStore.isBrowserSaveTabsEnabled = checked
                onToggleSaveTabs(checked)
            },
            onCreateTab = onCreateTab,
            onSwitchTab = onSwitchTab,
            onCloseTab = onCloseTab,
            onDismiss = onDismissTabs
        )
    }

    if (showAutofillSheet) {
        BrowserAutofillSheet(
            loginEntries = loginEntries,
            onSelectCredential = onSelectCredential,
            onDismiss = onDismissAutofill
        )
    }

    pendingDownload?.let { dlReq ->
        BrowserDownloadConfirmDialog(
            dlReq = dlReq,
            allFolders = allFolders,
            preferEncrypted = preferEncrypted,
            onConfirm = { finalName, dlFolder, dlEncrypt, dlScrubExif ->
                onDismissPendingDownload()
                viewModel.startStreamingBrowserDownload(dlReq.url, finalName, dlReq.mimeType, dlFolder, dlEncrypt, dlScrubExif)
            },
            onDismiss = onDismissPendingDownload
        )
    }
}
