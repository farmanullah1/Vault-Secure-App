package com.example.ui.screens.browser

import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DiagLog
import com.example.data.model.BrowserBookmarkEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize
import com.example.viewmodel.BrowserDownloadState
import com.example.viewmodel.VaultViewModel
import org.json.JSONObject

fun wipeIncognitoWebSession(wv: WebView?) {
    try {
        wv?.stopLoading()
        wv?.clearHistory()
        wv?.clearFormData()
        wv?.clearCache(true)
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
    } catch (e: Exception) {
        DiagLog.w("PrivateBrowser", "Session wipe partial: ${e.javaClass.simpleName}")
    }
}

fun buildBrowserAutofillJs(username: String, password: String): String {
    val qUser = JSONObject.quote(username)
    val qPass = JSONObject.quote(password)
    return """
        (function(){
          var u=$qUser, p=$qPass;
          var inputs=document.querySelectorAll('input');
          var filled=false;
          for(var i=0;i<inputs.length;i++){
            var el=inputs[i];
            var t=(el.type||'').toLowerCase();
            var n=((el.name||'')+' '+(el.id||'')+' '+(el.autocomplete||'')).toLowerCase();
            if(t==='password' && p){
              el.focus(); el.value=p;
              el.dispatchEvent(new Event('input',{bubbles:true}));
              el.dispatchEvent(new Event('change',{bubbles:true}));
              filled=true;
            } else if((t==='email'||t==='text') && u && (n.indexOf('user')>=0||n.indexOf('mail')>=0||n.indexOf('login')>=0)){
              el.focus(); el.value=u;
              el.dispatchEvent(new Event('input',{bubbles:true}));
              el.dispatchEvent(new Event('change',{bubbles:true}));
              filled=true;
            }
          }
          return filled ? 'OK' : 'NO_FIELDS';
        })();
    """.trimIndent()
}

@Composable
fun BrowserTopToolbar(
    addressInput: String,
    currentUrl: String,
    tabCount: Int,
    progress: Int,
    adBlockEnabled: Boolean,
    httpsOnlyEnabled: Boolean,
    blockedCount: Int,
    isDarkPagesEnabled: Boolean,
    isReaderActive: Boolean,
    showFindBar: Boolean,
    hasLoginEntries: Boolean,
    savedBookmarks: List<BrowserBookmarkEntity>,
    defaultBookmarks: List<Pair<String, String>>,
    onAddressChange: (String) -> Unit,
    onNavigateInput: (String) -> Unit,
    onCloseBrowser: () -> Unit,
    onOpenTabs: () -> Unit,
    onBurnSession: () -> Unit,
    onOpenShieldSheet: () -> Unit,
    onToggleDarkPages: () -> Unit,
    onOpenReader: () -> Unit,
    onToggleFindBar: () -> Unit,
    onOpenAutofill: () -> Unit,
    onNavigateBookmark: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VColor.Surface1)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onCloseBrowser,
                modifier = Modifier.size(Dimens.Touch).testTag("browser_close_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.browser_close_cd), tint = VColor.TextPrimary)
            }
            OutlinedTextField(
                value = addressInput,
                onValueChange = onAddressChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.browser_url_placeholder), color = VColor.TextTertiary) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onNavigateInput(addressInput) }),
                shape = RoundedCornerShape(14.dp),
                colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                modifier = Modifier.weight(1f).testTag("browser_url_input")
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenTabs)
                    .testTag("browser_tabs_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(26.dp).border(1.8.dp, VColor.TextPrimary, RoundedCornerShape(6.dp))
                ) {
                    Text("$tabCount", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                }
            }
            IconButton(
                onClick = onBurnSession,
                modifier = Modifier.size(Dimens.Touch).testTag("browser_burn_button")
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = stringResource(R.string.browser_burn_session_cd), tint = VColor.Danger)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = adBlockEnabled || httpsOnlyEnabled,
                onClick = onOpenShieldSheet,
                leadingIcon = { Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    val httpsPrefix = if (httpsOnlyEnabled) "HTTPS · " else ""
                    val shieldText = if (adBlockEnabled) {
                        stringResource(R.string.browser_shield_count_fmt, blockedCount)
                    } else {
                        stringResource(R.string.browser_shield_off)
                    }
                    Text("$httpsPrefix$shieldText")
                },
                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_shield_toggle")
            )
            FilterChip(
                selected = isDarkPagesEnabled,
                onClick = onToggleDarkPages,
                leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.browser_dark_page)) },
                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_dark_pages_toggle")
            )
            FilterChip(
                selected = isReaderActive,
                onClick = onOpenReader,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.browser_reader)) },
                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_reader_toggle")
            )
            FilterChip(
                selected = showFindBar,
                onClick = onToggleFindBar,
                leadingIcon = { Icon(Icons.Filled.FindInPage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(stringResource(R.string.browser_find)) },
                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_find_toggle")
            )
            if (hasLoginEntries) {
                FilterChip(
                    selected = false,
                    onClick = onOpenAutofill,
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.browser_fill_login)) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_autofill_chip")
                )
            }
            savedBookmarks.forEach { bm ->
                FilterChip(
                    selected = currentUrl == bm.url,
                    onClick = { onNavigateBookmark(bm.url) },
                    label = { Text(bm.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
            defaultBookmarks.forEach { (label, url) ->
                val isSelected = currentUrl.startsWith(url)
                FilterChip(
                    selected = isSelected,
                    onClick = { onNavigateBookmark(url) },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = VColor.Outline,
                        selectedBorderColor = VColor.AccentSolid
                    ),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = VColor.AccentB
            )
        }
    }
}

@Composable
fun BrowserBottomNavBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    isDecoy: Boolean,
    isBookmarked: Boolean,
    downloadsBadgeCount: Int,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onReloadClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenDownloadsQueue: () -> Unit,
    onSaveSnapshot: () -> Unit
) {
    Surface(
        color = VColor.Surface1,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick, enabled = canGoBack, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = if (canGoBack) VColor.TextPrimary else VColor.TextTertiary)
            }
            IconButton(onClick = onForwardClick, enabled = canGoForward, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.browser_forward_cd), tint = if (canGoForward) VColor.TextPrimary else VColor.TextTertiary)
            }
            IconButton(onClick = onReloadClick, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.browser_reload_cd), tint = VColor.TextPrimary)
            }
            if (!isDecoy) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(Dimens.Touch).testTag("browser_bookmark_toggle")
                ) {
                    Icon(
                        if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = stringResource(R.string.browser_bookmark_cd),
                        tint = if (isBookmarked) VColor.Warning else VColor.TextPrimary
                    )
                }
            }
            IconButton(
                onClick = onOpenDownloadsQueue,
                modifier = Modifier.size(Dimens.Touch).testTag("browser_downloads_queue_button")
            ) {
                BadgedBox(
                    badge = {
                        if (downloadsBadgeCount > 0) {
                            Badge(containerColor = VColor.AccentSolid, contentColor = com.example.ui.theme.onAccentSolid()) {
                                Text("$downloadsBadgeCount")
                            }
                        }
                    }
                ) {
                    Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.browser_downloads_queue_cd), tint = VColor.TextPrimary)
                }
            }
            TextButton(
                onClick = onSaveSnapshot,
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("browser_save_snapshot")
            ) {
                Icon(Icons.Filled.DownloadForOffline, contentDescription = null, tint = VColor.AccentB)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_save), color = VColor.AccentB)
            }
        }
    }
}

@Composable
fun BrowserDownloadProgressBanner(
    activeDl: BrowserDownloadState,
    onCancel: () -> Unit
) {
    Surface(
        color = VColor.Surface1,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("browser_download_progress_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.browser_saving_to_vault_fmt, activeDl.fileName), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sizeLabel = if (activeDl.totalBytes > 0L) {
                        "${formatFileSize(activeDl.downloadedBytes)} / ${formatFileSize(activeDl.totalBytes)}"
                    } else {
                        stringResource(R.string.browser_downloaded_fmt, formatFileSize(activeDl.downloadedBytes))
                    }
                    Text(sizeLabel, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                }
                IconButton(onClick = onCancel, modifier = Modifier.size(Dimens.Touch).testTag("browser_download_cancel_button")) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.browser_cancel_download_cd), tint = VColor.Danger)
                }
            }
            if (activeDl.totalBytes > 0L) {
                LinearProgressIndicator(progress = { (activeDl.downloadedBytes.toFloat() / activeDl.totalBytes.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = VColor.AccentSolid)
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = VColor.AccentSolid)
            }
        }
    }
}

@Composable
fun BrowserAutofillPromptBanner(
    credential: VaultViewModel.BrowserCredentialFill,
    onFillNow: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = VColor.AccentContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.browser_ready_to_fill_fmt, credential.title), style = MaterialTheme.typography.labelMedium, color = VColor.TextPrimary, modifier = Modifier.weight(1f))
            TextButton(onClick = onFillNow, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.browser_fill_now), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.browser_dismiss_fill_cd), tint = VColor.TextSecondary)
            }
        }
    }
}
