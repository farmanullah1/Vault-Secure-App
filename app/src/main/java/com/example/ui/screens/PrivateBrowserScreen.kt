package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.WalletCategory
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.browser.BrowserAutofillPromptBanner
import com.example.ui.screens.browser.BrowserAutofillSheet
import com.example.ui.screens.browser.BrowserBottomNavBar
import com.example.ui.screens.browser.BrowserDownloadConfirmDialog
import com.example.ui.screens.browser.BrowserDownloadProgressBanner
import com.example.ui.screens.browser.BrowserDownloadsQueueSheet
import com.example.ui.screens.browser.BrowserFindInPageBar
import com.example.ui.screens.browser.BrowserPageHelper
import com.example.ui.screens.browser.BrowserReaderModeDialog
import com.example.ui.screens.browser.BrowserTabState
import com.example.ui.screens.browser.BrowserTabsSheet
import com.example.ui.screens.browser.BrowserTopToolbar
import com.example.ui.screens.browser.BrowserWebHost
import com.example.ui.screens.browser.PendingBrowserDownload
import com.example.ui.screens.browser.ReaderArticleState
import com.example.ui.screens.browser.buildBrowserAutofillJs
import com.example.ui.screens.browser.wipeIncognitoWebSession
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PrivateBrowserScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val miniAppStore = viewModel.miniAppStateStore
    val browserEpoch by viewModel.browserSessionEpoch.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val savedBookmarks by viewModel.browserBookmarks.collectAsState()
    val walletEntries by viewModel.walletEntries.collectAsState()
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val pendingUrl by viewModel.pendingBrowserUrl.collectAsState()
    val pendingCredential by viewModel.pendingBrowserCredential.collectAsState()
    val downloadState by viewModel.browserDownloadState.collectAsState()
    val downloadHistory by viewModel.browserDownloadHistory.collectAsState()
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
    var isDarkPagesEnabled by remember { mutableStateOf(true) }
    var blockedCount by remember { mutableIntStateOf(0) }

    var showTabsSheet by remember { mutableStateOf(false) }
    var showAutofillSheet by remember { mutableStateOf(false) }
    var showDownloadsQueueSheet by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<PendingBrowserDownload?>(null) }

    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveOrdinal by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }
    var readerArticle by remember { mutableStateOf<ReaderArticleState?>(null) }

    fun persistTabs(list: List<BrowserTabState>) {
        tabs = list
        if (saveTabsEnabled) miniAppStore.saveBrowserTabs(list.map { it.title to it.url })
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

    fun navigateUrl(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("content:") || lower.startsWith("data:")) {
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
        val js = buildBrowserAutofillJs(username, password)
        webViewRef?.evaluateJavascript(js) { res ->
            viewModel.messenger.show(if (res?.contains("OK") == true) "Credentials filled on page" else "No login fields detected on current page")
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

    LaunchedEffect(browserEpoch) { wipeIncognitoWebSession(webViewRef) }
    DisposableEffect(Unit) {
        onDispose {
            wipeIncognitoWebSession(webViewRef)
            webViewRef?.destroy()
        }
    }

    BackHandler {
        when {
            readerArticle != null -> readerArticle = null
            showDownloadsQueueSheet -> showDownloadsQueueSheet = false
            showTabsSheet -> showTabsSheet = false
            showAutofillSheet -> showAutofillSheet = false
            showFindBar -> {
                showFindBar = false
                findQuery = ""
                webViewRef?.clearMatches()
            }
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            else -> {
                wipeIncognitoWebSession(webViewRef)
                onBack()
            }
        }
    }

    val isBookmarked = remember(savedBookmarks, currentUrl) { savedBookmarks.any { it.url == currentUrl } }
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
            modifier = Modifier.fillMaxSize().imePadding(),
            topBar = {
                BrowserTopToolbar(
                    addressInput = addressInput,
                    currentUrl = currentUrl,
                    tabCount = tabs.size,
                    progress = progress,
                    adBlockEnabled = adBlockEnabled,
                    blockedCount = blockedCount,
                    isDarkPagesEnabled = isDarkPagesEnabled,
                    isReaderActive = readerArticle != null,
                    showFindBar = showFindBar,
                    hasLoginEntries = loginEntries.isNotEmpty(),
                    savedBookmarks = savedBookmarks,
                    defaultBookmarks = defaultBookmarks,
                    onAddressChange = { addressInput = it },
                    onNavigateInput = ::navigateUrl,
                    onCloseBrowser = { wipeIncognitoWebSession(webViewRef); onBack() },
                    onOpenTabs = { showTabsSheet = true },
                    onBurnSession = {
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
                    onToggleAdBlock = {
                        adBlockEnabled = !adBlockEnabled
                        miniAppStore.isBrowserAdBlockEnabled = adBlockEnabled
                        viewModel.messenger.show(if (adBlockEnabled) "Tracker Shield ON" else "Tracker Shield OFF")
                    },
                    onToggleDarkPages = {
                        isDarkPagesEnabled = !isDarkPagesEnabled
                        BrowserPageHelper.applyDarkPagesStyle(webViewRef, isDarkPagesEnabled)
                    },
                    onOpenReader = {
                        BrowserPageHelper.extractReaderArticle(webViewRef, currentUrl) { extracted ->
                            readerArticle = extracted
                        }
                    },
                    onToggleFindBar = {
                        showFindBar = !showFindBar
                        if (!showFindBar) {
                            findQuery = ""
                            findTotalMatches = 0
                            webViewRef?.clearMatches()
                        }
                    },
                    onOpenAutofill = { showAutofillSheet = true },
                    onNavigateBookmark = ::navigateUrl
                )
            },
            bottomBar = {
                BrowserBottomNavBar(
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    isDecoy = isDecoy,
                    isBookmarked = isBookmarked,
                    downloadsBadgeCount = downloadHistory.size,
                    onBackClick = { webViewRef?.goBack() },
                    onForwardClick = { webViewRef?.goForward() },
                    onReloadClick = { webViewRef?.reload() },
                    onToggleBookmark = { viewModel.toggleBrowserBookmark(pageTitle, currentUrl) },
                    onOpenDownloadsQueue = { showDownloadsQueueSheet = true },
                    onSaveSnapshot = {
                        val titleSnap = pageTitle.ifBlank { "Web_Snapshot" }
                        runCatching {
                            webViewRef?.evaluateJavascript("(function(){return document.documentElement.outerHTML;})();") { htmlJson ->
                                val unescaped = runCatching {
                                    if (!htmlJson.isNullOrBlank() && htmlJson != "null") JSONTokener(htmlJson).nextValue().toString()
                                    else "<html><body><p>Saved URL snapshot</p></body></html>"
                                }.getOrElse { "<html><body><p>Saved URL snapshot</p></body></html>" }
                                viewModel.saveBrowserDownloadToVault(
                                    fileName = "${titleSnap.take(28)}_${System.currentTimeMillis() % 10000}.txt",
                                    mimeType = "text/plain",
                                    bytes = unescaped.toByteArray(Charsets.UTF_8)
                                )
                            }
                        }.onFailure { e ->
                            DiagLog.e("PrivateBrowser", "Page snapshot failed", e)
                            viewModel.reportError("Snapshot Failed", "Could not capture the current page text.", ErrorCategory.BROWSER)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                VaultErrorBanner(error = errorBanner, onRetry = { viewModel.retryLastError() }, onDismiss = { viewModel.dismissError() })

                if (showFindBar) {
                    BrowserFindInPageBar(
                        query = findQuery,
                        activeMatchOrdinal = findActiveOrdinal,
                        numberOfMatches = findTotalMatches,
                        onQueryChange = { q ->
                            findQuery = q
                            if (q.isBlank()) {
                                findTotalMatches = 0
                                webViewRef?.clearMatches()
                            } else {
                                webViewRef?.findAllAsync(q)
                            }
                        },
                        onFindPrev = { webViewRef?.findNext(false) },
                        onFindNext = { webViewRef?.findNext(true) },
                        onClose = {
                            showFindBar = false
                            findQuery = ""
                            findTotalMatches = 0
                            webViewRef?.clearMatches()
                        }
                    )
                }

                val activeDl = downloadState
                if (activeDl != null && activeDl.isActive) {
                    BrowserDownloadProgressBanner(
                        activeDl = activeDl,
                        onCancel = { viewModel.cancelStreamingBrowserDownload() }
                    )
                }

                val cred = pendingCredential
                if (cred != null && !isDecoy) {
                    BrowserAutofillPromptBanner(
                        credential = cred,
                        onFillNow = {
                            viewModel.consumePendingBrowserCredential()?.let { injectWalletCredential(it.username, it.password) }
                        },
                        onDismiss = { viewModel.consumePendingBrowserCredential() }
                    )
                }

                BrowserWebHost(
                    initialUrl = currentUrl,
                    adBlockEnabled = adBlockEnabled,
                    isDarkPagesEnabled = isDarkPagesEnabled,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    onWebViewReady = { webViewRef = it },
                    onBlockedTracker = { blockedCount++ },
                    onProgressChanged = { progress = it },
                    onTitleChanged = { title ->
                        pageTitle = title
                        updateActiveTabMeta(newTitle = title)
                    },
                    onPageFinished = { url, title, back, fwd ->
                        if (!url.isNullOrBlank()) {
                            currentUrl = url
                            addressInput = url
                            updateActiveTabMeta(newTitle = title, newUrl = url)
                        }
                        canGoBack = back
                        canGoForward = fwd
                        if (showFindBar && findQuery.isNotBlank()) {
                            webViewRef?.findAllAsync(findQuery)
                        }
                    },
                    onLoadError = { msg ->
                        viewModel.reportError("Page Failed to Load", msg, ErrorCategory.BROWSER) { webViewRef?.reload() }
                    },
                    onSslError = {
                        viewModel.reportError("Untrusted Connection Blocked", "This site failed HTTPS certificate validation and was blocked for your safety.", ErrorCategory.SECURITY) { webViewRef?.reload() }
                    },
                    onInvalidDownloadScheme = {
                        viewModel.reportError("Download Blocked", "Only HTTP/HTTPS downloads can be saved directly to the vault.", ErrorCategory.BROWSER)
                    },
                    onDownloadRequest = { pendingDownload = it },
                    onFindMatchesChanged = { activeOrd, total ->
                        findActiveOrdinal = activeOrd
                        findTotalMatches = total
                    }
                )
            }
        }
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
            onDismiss = { readerArticle = null }
        )
    }

    if (showDownloadsQueueSheet) {
        BrowserDownloadsQueueSheet(
            activeDownload = downloadState,
            history = downloadHistory,
            onCancelActive = { viewModel.cancelStreamingBrowserDownload() },
            onClearCompleted = { viewModel.clearBrowserDownloadHistory() },
            onDismiss = { showDownloadsQueueSheet = false }
        )
    }

    if (showTabsSheet) {
        BrowserTabsSheet(
            tabs = tabs,
            activeTabId = activeTabId,
            saveTabsEnabled = saveTabsEnabled,
            onToggleSaveTabs = { checked ->
                saveTabsEnabled = checked
                miniAppStore.isBrowserSaveTabsEnabled = checked
                if (checked) miniAppStore.saveBrowserTabs(tabs.map { it.title to it.url })
                else miniAppStore.clearSavedBrowserTabs()
            },
            onCreateTab = {
                val newId = (tabs.maxOfOrNull { it.id } ?: 0L) + 1L
                val created = BrowserTabState(id = newId, title = "New Tab", url = "https://duckduckgo.com/")
                persistTabs(tabs + created)
                switchToTab(created)
            },
            onSwitchTab = { switchToTab(it) },
            onCloseTab = { tab ->
                val remaining = tabs.filterNot { it.id == tab.id }
                persistTabs(remaining)
                if (tab.id == activeTabId && remaining.isNotEmpty()) switchToTab(remaining.first())
            },
            onDismiss = { showTabsSheet = false }
        )
    }

    if (showAutofillSheet) {
        BrowserAutofillSheet(
            loginEntries = loginEntries,
            onSelectCredential = { user, pass -> injectWalletCredential(user, pass) },
            onDismiss = { showAutofillSheet = false }
        )
    }

    pendingDownload?.let { dlReq ->
        BrowserDownloadConfirmDialog(
            dlReq = dlReq,
            allFolders = allFolders,
            preferEncrypted = preferEncrypted,
            onConfirm = { finalName, dlFolder, dlEncrypt, dlScrubExif ->
                pendingDownload = null
                viewModel.startStreamingBrowserDownload(dlReq.url, finalName, dlReq.mimeType, dlFolder, dlEncrypt, dlScrubExif)
            },
            onDismiss = { pendingDownload = null }
        )
    }
}
