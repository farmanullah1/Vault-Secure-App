package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateBrowserScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val browserEpoch by viewModel.browserSessionEpoch.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf("https://duckduckgo.com/") }
    var addressInput by remember { mutableStateOf("https://duckduckgo.com/") }
    var pageTitle by remember { mutableStateOf("Incognito Browser") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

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
        webViewRef?.loadUrl(target)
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
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            wipeIncognitoWebSession(wv)
            onBack()
        }
    }

    val quickBookmarks = remember {
        listOf(
            "DuckDuckGo" to "https://duckduckgo.com/",
            "Wikipedia" to "https://en.wikipedia.org/",
            "OpenStreetMap" to "https://www.openstreetmap.org/",
            "News Minimal" to "https://lite.cnn.com/"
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
                        IconButton(
                            onClick = {
                                Haptics.tap()
                                wipeIncognitoWebSession(webViewRef)
                                viewModel.messenger.show("Burned cookies, cache & history")
                                webViewRef?.loadUrl("https://duckduckgo.com/")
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
                        Surface(
                            color = VColor.AccentB.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "Incognito • Vault Downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.AccentB,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        quickBookmarks.forEach { (label, url) ->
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
                            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                            DiagLog.w("PrivateBrowser", "Snapshot decode fallback")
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
                            Text("Save Page", color = VColor.AccentB)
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
                            settings.saveFormData = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        addressInput = url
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
                                    if (!title.isNullOrBlank()) pageTitle = title
                                }
                            }
                            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                                val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                                val safeMime = mimeType ?: "application/octet-stream"
                                scope.launch {
                                    try {
                                        val downloadedBytes = withContext(Dispatchers.IO) {
                                            val conn = URL(url).openConnection() as HttpURLConnection
                                            conn.connectTimeout = 10_000
                                            conn.readTimeout = 15_000
                                            conn.inputStream.use { it.readBytes() }
                                        }
                                        viewModel.saveBrowserDownloadToVault(guessedName, safeMime, downloadedBytes)
                                    } catch (e: Exception) {
                                        DiagLog.e("PrivateBrowser", "Download failed", e)
                                        viewModel.reportError(
                                            title = "Download Failed",
                                            message = e.message ?: "Unable to fetch file into encrypted vault.",
                                            category = ErrorCategory.BROWSER
                                        )
                                    }
                                }
                            }
                            loadUrl(currentUrl)
                            webViewRef = this
                        }
                    }
                )
            }
        }
    }
}
