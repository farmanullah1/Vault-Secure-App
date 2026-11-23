package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.WalletCategory
import com.example.security.BrowserAdBlocker
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel
import org.json.JSONObject

private data class BrowserTabState(
    val id: Long,
    val title: String,
    val url: String
)

private data class PendingBrowserDownload(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val contentLength: Long
)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateBrowserScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val miniAppStore = viewModel.miniAppStateStore
    val browserEpoch by viewModel.browserSessionEpoch.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val savedBookmarks by viewModel.browserBookmarks.collectAsState()
    val walletEntries by viewModel.walletEntries.collectAsState()
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val pendingUrl by viewModel.pendingBrowserUrl.collectAsState()
    val pendingCredential by viewModel.pendingBrowserCredential.collectAsState()
    val downloadState by viewModel.browserDownloadState.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val preferEncrypted by viewModel.preferEncryptedInternalVault.collectAsState()

    var tabs by remember {
        val restored = miniAppStore.getSavedBrowserTabs()
        val initial = if (restored.isNotEmpty()) {
            restored.mapIndexed { idx, (t, u) -> BrowserTabState(id = idx + 1L, title = t, url = u) }
        } else {
            listOf(BrowserTabState(id = 1L, title = "DuckDuckGo", url = "https://duckduckgo.com/"))
        }
        mutableStateOf(initial)
    }
    var activeTabId by remember { mutableLongStateOf(tabs.first().id) }
    val activeTab = remember(tabs, activeTabId) { tabs.find { it.id == activeTabId } ?: tabs.first() }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(activeTab.url) }
    var addressInput by remember { mutableStateOf(activeTab.url) }
    var pageTitle by remember { mutableStateOf(activeTab.title) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    var adBlockEnabled by remember { mutableStateOf(miniAppStore.isBrowserAdBlockEnabled) }
    var saveTabsEnabled by remember { mutableStateOf(miniAppStore.isBrowserSaveTabsEnabled) }
    var blockedCount by remember { mutableIntStateOf(0) }

    var showTabsSheet by remember { mutableStateOf(false) }
    var showAutofillSheet by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<PendingBrowserDownload?>(null) }

    fun persistTabs(list: List<BrowserTabState>) {
        tabs = list
        if (saveTabsEnabled) {
            miniAppStore.saveBrowserTabs(list.map { it.title to it.url })
        }
    }

    fun updateActiveTabMeta(newTitle: String? = null, newUrl: String? = null) {
        val updated = tabs.map { t ->
            if (t.id == activeTabId) {
                t.copy(
                    title = newTitle?.takeIf { it.isNotBlank() } ?: t.title,
                    url = newUrl?.takeIf { it.isNotBlank() } ?: t.url
                )
            } else t
        }
        persistTabs(updated)
    }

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

    fun navigateUrl(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("content:") || lower.startsWith("data:")) {
            DiagLog.w("PrivateBrowser", "Blocked unsupported URL scheme")
            viewModel.reportError(
                title = "Unsupported URL Scheme",
                message = "Only standard HTTP/HTTPS websites or search terms are permitted in Private Browser.",
                category = ErrorCategory.BROWSER
            )
            return
        }
        val target = when {
            lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
        }
        viewModel.dismissError()
        addressInput = target
        currentUrl = target
        updateActiveTabMeta(newUrl = target)
        webViewRef?.loadUrl(target)
    }

    fun switchToTab(tab: BrowserTabState) {
        activeTabId = tab.id
        currentUrl = tab.url
        addressInput = tab.url
        pageTitle = tab.title
        showTabsSheet = false
        webViewRef?.loadUrl(tab.url)
    }

    fun injectWalletCredential(username: String, password: String) {
        val qUser = JSONObject.quote(username)
        val qPass = JSONObject.quote(password)
        val js = """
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
        webViewRef?.evaluateJavascript(js) { res ->
            if (res?.contains("OK") == true) {
                viewModel.messenger.show("Credentials filled on page")
            } else {
                viewModel.messenger.show("No login fields detected on current page")
            }
        }
    }

    LaunchedEffect(pendingUrl) {
        val url = viewModel.consumePendingBrowserUrl()
        if (!url.isNullOrBlank()) {
            val newId = (tabs.maxOfOrNull { it.id } ?: 0L) + 1L
            val newTab = BrowserTabState(id = newId, title = url.removePrefix("https://").take(24), url = url)
            persistTabs(tabs + newTab)
            activeTabId = newId
            navigateUrl(url)
        }
    }

    LaunchedEffect(browserEpoch) {
        wipeIncognitoWebSession(webViewRef)
    }

    DisposableEffect(Unit) {
        onDispose {
            wipeIncognitoWebSession(webViewRef)
            webViewRef?.destroy()
        }
    }

    BackHandler {
        when {
            showTabsSheet -> showTabsSheet = false
            showAutofillSheet -> showAutofillSheet = false
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            else -> {
                wipeIncognitoWebSession(webViewRef)
                onBack()
            }
        }
    }

    val isBookmarked = remember(savedBookmarks, currentUrl) {
        savedBookmarks.any { it.url == currentUrl }
    }

    val loginEntries = remember(walletEntries, isDecoy) {
        if (isDecoy) emptyList()
        else walletEntries.filter { WalletCategory.fromId(it.category) == WalletCategory.LOGIN }
    }

    val defaultBookmarks = remember {
        listOf(
            "DuckDuckGo" to "https://duckduckgo.com/",
            "Wikipedia" to "https://en.wikipedia.org/",
            "OpenStreetMap" to "https://www.openstreetmap.org/"
        )
    }

    VaultAmbientBackground(tintColor = VColor.Audio, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VColor.Surface1)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                wipeIncognitoWebSession(webViewRef)
                                onBack()
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("browser_close_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Browser", tint = VColor.TextPrimary)
                        }
                        OutlinedTextField(
                            value = addressInput,
                            onValueChange = { addressInput = it },
                            singleLine = true,
                            placeholder = { Text("Search or enter HTTPS URL", color = VColor.TextTertiary) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateUrl(addressInput) }),
                            shape = RoundedCornerShape(14.dp),
                            colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                            modifier = Modifier.weight(1f).testTag("browser_url_input")
                        )
                        // Tabs Badge Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showTabsSheet = true }
                                .testTag("browser_tabs_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .border(1.8.dp, VColor.TextPrimary, RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = "${tabs.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VColor.TextPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                Haptics.tap()
                                wipeIncognitoWebSession(webViewRef)
                                blockedCount = 0
                                val homeTab = BrowserTabState(id = System.currentTimeMillis(), title = "DuckDuckGo", url = "https://duckduckgo.com/")
                                tabs = listOf(homeTab)
                                activeTabId = homeTab.id
                                miniAppStore.clearSavedBrowserTabs()
                                currentUrl = homeTab.url
                                addressInput = homeTab.url
                                webViewRef?.loadUrl(homeTab.url)
                                viewModel.messenger.show("Burned cookies, tabs & history")
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("browser_burn_button")
                        ) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Burn Session", tint = VColor.Danger)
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
                        // Ad & Tracker Shield Toggle
                        FilterChip(
                            selected = adBlockEnabled,
                            onClick = {
                                adBlockEnabled = !adBlockEnabled
                                miniAppStore.isBrowserAdBlockEnabled = adBlockEnabled
                                viewModel.messenger.show(if (adBlockEnabled) "Tracker Shield ON" else "Tracker Shield OFF")
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(if (adBlockEnabled) "Shield ($blockedCount)" else "Shield Off")
                            },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("browser_shield_toggle")
                        )

                        if (loginEntries.isNotEmpty()) {
                            FilterChip(
                                selected = false,
                                onClick = { showAutofillSheet = true },
                                leadingIcon = {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Fill Login") },
                                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("browser_autofill_chip")
                            )
                        }

                        savedBookmarks.forEach { bm ->
                            val isSelected = currentUrl == bm.url
                            FilterChip(
                                selected = isSelected,
                                onClick = { navigateUrl(bm.url) },
                                label = { Text(bm.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            )
                        }

                        defaultBookmarks.forEach { (label, url) ->
                            val isSelected = currentUrl.startsWith(url)
                            FilterChip(
                                selected = isSelected,
                                onClick = { navigateUrl(url) },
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
            },
            bottomBar = {
                Surface(
                    color = VColor.Surface1,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack,
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = if (canGoBack) VColor.TextPrimary else VColor.TextTertiary)
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward,
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = if (canGoForward) VColor.TextPrimary else VColor.TextTertiary)
                        }
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reload", tint = VColor.TextPrimary)
                        }
                        if (!isDecoy) {
                            IconButton(
                                onClick = { viewModel.toggleBrowserBookmark(pageTitle, currentUrl) },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("browser_bookmark_toggle")
                            ) {
                                Icon(
                                    if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Bookmark page",
                                    tint = if (isBookmarked) VColor.Warning else VColor.TextPrimary
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val titleSnap = pageTitle.ifBlank { "Web_Snapshot" }
                                try {
                                    webViewRef?.evaluateJavascript(
                                        "(function(){return document.documentElement.outerHTML;})();"
                                    ) { htmlJson ->
                                        val unescaped = runCatching {
                                            if (!htmlJson.isNullOrBlank() && htmlJson != "null") {
                                                org.json.JSONTokener(htmlJson).nextValue().toString()
                                            } else {
                                                "<html><body><p>Saved URL snapshot</p></body></html>"
                                            }
                                        }.getOrElse {
                                            "<html><body><p>Saved URL snapshot</p></body></html>"
                                        }
                                        viewModel.saveBrowserDownloadToVault(
                                            fileName = "${titleSnap.take(28)}_${System.currentTimeMillis() % 10000}.txt",
                                            mimeType = "text/plain",
                                            bytes = unescaped.toByteArray(Charsets.UTF_8)
                                        )
                                    }
                                } catch (e: Exception) {
                                    DiagLog.e("PrivateBrowser", "Page snapshot failed", e)
                                    viewModel.reportError(
                                        title = "Snapshot Failed",
                                        message = "Could not capture the current page text.",
                                        category = ErrorCategory.BROWSER
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("browser_save_snapshot")
                        ) {
                            Icon(Icons.Filled.DownloadForOffline, contentDescription = null, tint = VColor.AccentB)
                            Spacer(Modifier.width(4.dp))
                            Text("Save", color = VColor.AccentB)
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = { viewModel.retryLastError() },
                    onDismiss = { viewModel.dismissError() }
                )

                val activeDl = downloadState
                if (activeDl != null && activeDl.isActive) {
                    Surface(
                        color = VColor.Surface1,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("browser_download_progress_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Saving to vault: ${activeDl.fileName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VColor.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sizeLabel = if (activeDl.totalBytes > 0L) {
                                        "${formatFileSize(activeDl.downloadedBytes)} / ${formatFileSize(activeDl.totalBytes)}"
                                    } else {
                                        "${formatFileSize(activeDl.downloadedBytes)} downloaded"
                                    }
                                    Text(
                                        text = sizeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.cancelStreamingBrowserDownload() },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("browser_download_cancel_button")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel download", tint = VColor.Danger)
                                }
                            }
                            if (activeDl.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { (activeDl.downloadedBytes.toFloat() / activeDl.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = VColor.AccentSolid
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = VColor.AccentSolid
                                )
                            }
                        }
                    }
                }

                // Pending Credential Fill Strip (when launched from Secret Wallet)
                val cred = pendingCredential
                if (cred != null && !isDecoy) {
                    Surface(
                        color = VColor.AccentContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Ready to fill: ${cred.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = VColor.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val c = viewModel.consumePendingBrowserCredential()
                                    if (c != null) {
                                        injectWalletCredential(c.username, c.password)
                                    }
                                },
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            ) {
                                Text("Fill Now", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { viewModel.consumePendingBrowserCredential() },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss fill prompt", tint = VColor.TextSecondary)
                            }
                        }
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Dimens.RadiusChip)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    if (adBlockEnabled) {
                                        val reqUrl = request?.url?.toString()
                                        if (!reqUrl.isNullOrBlank() && BrowserAdBlocker.shouldBlock(reqUrl)) {
                                            view?.post { blockedCount++ }
                                            return BrowserAdBlocker.emptyBlockedResponse()
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        addressInput = url
                                        updateActiveTabMeta(newTitle = view?.title, newUrl = url)
                                    }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        val code = error?.errorCode ?: -1
                                        DiagLog.w("PrivateBrowser", "Page load error code=$code")
                                        viewModel.reportError(
                                            title = "Page Failed to Load",
                                            message = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                                ?: "Network connection unavailable or host unreachable.",
                                            category = ErrorCategory.BROWSER,
                                            retryAction = { webViewRef?.reload() }
                                        )
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    handler?.cancel()
                                    val code = error?.primaryError ?: -1
                                    DiagLog.w("PrivateBrowser", "Blocked invalid SSL certificate code=$code")
                                    viewModel.reportError(
                                        title = "Untrusted Connection Blocked",
                                        message = "This site failed HTTPS certificate validation and was blocked for your safety.",
                                        category = ErrorCategory.SECURITY,
                                        retryAction = { webViewRef?.reload() }
                                    )
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        pageTitle = title
                                        updateActiveTabMeta(newTitle = title)
                                    }
                                }
                            }
                            setDownloadListener { url, _, contentDisposition, mimeType, contentLength ->
                                if (url.isNullOrBlank()) return@setDownloadListener
                                val lower = url.lowercase()
                                if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                                    viewModel.reportError(
                                        title = "Download Blocked",
                                        message = "Only HTTP/HTTPS downloads can be saved directly to the vault.",
                                        category = ErrorCategory.BROWSER
                                    )
                                    return@setDownloadListener
                                }
                                val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                                val safeMime = mimeType ?: "application/octet-stream"
                                pendingDownload = PendingBrowserDownload(
                                    url = url,
                                    fileName = guessedName,
                                    mimeType = safeMime,
                                    contentLength = contentLength
                                )
                            }
                            loadUrl(currentUrl)
                            webViewRef = this
                        }
                    }
                )
            }
        }
    }

    if (showTabsSheet) {
        VaultModalBottomSheet(onDismissRequest = { showTabsSheet = false }) {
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
                    Text("Private Tabs (${tabs.size})", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                    Button(
                        onClick = {
                            val newId = (tabs.maxOfOrNull { it.id } ?: 0L) + 1L
                            val created = BrowserTabState(id = newId, title = "New Tab", url = "https://duckduckgo.com/")
                            persistTabs(tabs + created)
                            switchToTab(created)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("New Tab", color = Color.White)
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
                        onCheckedChange = { checked ->
                            saveTabsEnabled = checked
                            miniAppStore.isBrowserSaveTabsEnabled = checked
                            if (checked) miniAppStore.saveBrowserTabs(tabs.map { it.title to it.url })
                            else miniAppStore.clearSavedBrowserTabs()
                        },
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
                                .clickable { switchToTab(tab) }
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
                                        onClick = {
                                            val remaining = tabs.filterNot { it.id == tab.id }
                                            persistTabs(remaining)
                                            if (isCurrent && remaining.isNotEmpty()) {
                                                switchToTab(remaining.first())
                                            }
                                        },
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

    if (showAutofillSheet) {
        VaultModalBottomSheet(onDismissRequest = { showAutofillSheet = false }) {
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
                                    showAutofillSheet = false
                                    val payload = runCatching { entry.unsealPayload() }.getOrNull()
                                    if (payload != null) {
                                        injectWalletCredential(entry.usernameOrHint, payload.primarySecret)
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

    val dlReq = pendingDownload
    if (dlReq != null) {
        var dlFileName by remember(dlReq) { mutableStateOf(dlReq.fileName) }
        var dlFolder by remember(dlReq) { mutableStateOf("Browser") }
        var dlEncrypt by remember(dlReq) { mutableStateOf(preferEncrypted) }
        val isImage = dlReq.mimeType.startsWith("image/", ignoreCase = true)
        var dlScrubExif by remember(dlReq) { mutableStateOf(isImage) }
        val folderChoices = remember(allFolders) {
            (listOf("Browser", "Default") + allFolders).distinct()
        }

        AlertDialog(
            onDismissRequest = { pendingDownload = null },
            containerColor = VColor.Surface1,
            titleContentColor = VColor.TextPrimary,
            textContentColor = VColor.TextSecondary,
            title = {
                Text("Download to Vault", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (dlReq.contentLength > 0L) {
                        Text(
                            text = "Size: ${formatFileSize(dlReq.contentLength)} • ${dlReq.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary
                        )
                    }
                    OutlinedTextField(
                        value = dlFileName,
                        onValueChange = { dlFileName = it },
                        label = { Text("File name") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browser_download_filename_input")
                    )
                    Text("Destination Album", style = MaterialTheme.typography.labelMedium, color = VColor.TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        folderChoices.forEach { folder ->
                            FilterChip(
                                selected = dlFolder == folder,
                                onClick = { dlFolder = folder },
                                label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AES-256-GCM Encrypted Blob", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text("Stream straight into encrypted storage", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = dlEncrypt,
                            onCheckedChange = { dlEncrypt = it },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                    if (isImage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Strip EXIF Location", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                                Text("Remove camera & GPS metadata", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                            }
                            Switch(
                                checked = dlScrubExif,
                                onCheckedChange = { dlScrubExif = it },
                                colors = VaultThemeDefaults.switchColors()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = dlFileName.trim().ifBlank { dlReq.fileName }
                        pendingDownload = null
                        viewModel.startStreamingBrowserDownload(
                            url = dlReq.url,
                            fileName = finalName,
                            mimeType = dlReq.mimeType,
                            folderName = dlFolder,
                            encryptInternal = dlEncrypt,
                            stripExifIfImage = dlScrubExif
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("browser_download_confirm_button")
                ) {
                    Text("Download")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDownload = null },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }
}
