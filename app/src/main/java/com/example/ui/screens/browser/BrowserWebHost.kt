package com.example.ui.screens.browser

import android.annotation.SuppressLint
import android.net.http.SslError
import android.os.Build
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.DiagLog
import com.example.security.BrowserAdBlocker
import com.example.ui.theme.Dimens
import org.json.JSONObject
import org.json.JSONTokener

object BrowserPageHelper {
    fun applyDarkPagesStyle(webView: WebView?, enabled: Boolean) {
        if (webView == null) return
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { webView.settings.isAlgorithmicDarkeningAllowed = enabled }
        }
        val js = if (enabled) {
            """
            (function(){
              var id='__vault_dark_css';
              if(!document.getElementById(id)){
                var s=document.createElement('style');
                s.id=id;
                s.textContent='html{filter:invert(0.92) hue-rotate(180deg);background:#111!important;}img,video,picture,canvas,svg,iframe{filter:invert(1) hue-rotate(180deg)!important;}';
                (document.head||document.documentElement).appendChild(s);
              }
            })();
            """.trimIndent()
        } else {
            "(function(){var el=document.getElementById('__vault_dark_css');if(el&&el.parentNode)el.parentNode.removeChild(el);})();"
        }
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun extractReaderArticle(webView: WebView?, fallbackUrl: String, onResult: (ReaderArticleState) -> Unit) {
        if (webView == null) return
        val js = """
            (function(){
              var root = document.querySelector('article') || document.querySelector('main') || document.body;
              var title = (document.querySelector('h1') && document.querySelector('h1').innerText) || document.title || '';
              var paras = [];
              var nodes = root ? root.querySelectorAll('p, h2, h3, li, blockquote') : [];
              for(var i=0; i<nodes.length && paras.length<120; i++){
                var t = (nodes[i].innerText || '').trim();
                if(t.length >= 28){ paras.push(t); }
              }
              if(paras.length === 0 && root && root.innerText){
                var split = root.innerText.split(/\n+/);
                for(var j=0; j<split.length && paras.length<80; j++){
                  var line = split[j].trim();
                  if(line.length >= 20) paras.push(line);
                }
              }
              return JSON.stringify({title: title.trim(), paragraphs: paras});
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            val parsed = runCatching {
                val jsonText = if (!raw.isNullOrBlank() && raw != "null") {
                    JSONTokener(raw).nextValue().toString()
                } else "{}"
                val obj = JSONObject(jsonText)
                val title = obj.optString("title", "").trim()
                val arr = obj.optJSONArray("paragraphs")
                val list = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val p = arr.optString(i).trim()
                            if (p.isNotEmpty()) add(p)
                        }
                    }
                }
                ReaderArticleState(title = title, url = webView.url ?: fallbackUrl, paragraphs = list)
            }.getOrElse {
                ReaderArticleState(title = webView.title ?: "Reader", url = webView.url ?: fallbackUrl, paragraphs = emptyList())
            }
            onResult(parsed)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserWebHost(
    initialUrl: String,
    adBlockEnabled: Boolean,
    httpsOnlyEnabled: Boolean,
    allowOnceHosts: Set<String>,
    isDarkPagesEnabled: Boolean,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView) -> Unit,
    onBlockedTracker: (hostOrUrl: String) -> Unit,
    onHttpsUpgradeAttempted: (originalHttpUrl: String, upgradedHttpsUrl: String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPageFinished: (url: String?, title: String?, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onLoadError: (failingUrl: String?, description: String) -> Unit,
    onSslError: (failingUrl: String?) -> Unit,
    onInvalidDownloadScheme: () -> Unit,
    onDownloadRequest: (PendingBrowserDownload) -> Unit,
    onFindMatchesChanged: (activeOrdinal: Int, count: Int) -> Unit
) {
    val latestAdBlock by rememberUpdatedState(adBlockEnabled)
    val latestHttpsOnly by rememberUpdatedState(httpsOnlyEnabled)
    val latestAllowOnce by rememberUpdatedState(allowOnceHosts)
    val latestDarkPages by rememberUpdatedState(isDarkPagesEnabled)

    AndroidView<android.view.View>(
        modifier = modifier.clip(RoundedCornerShape(Dimens.RadiusChip)),
        update = { view ->
            (view as? WebView)?.let { wv ->
                BrowserPageHelper.applyDarkPagesStyle(wv, latestDarkPages)
            }
        },
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    if (Build.VERSION.SDK_INT >= 33) {
                        runCatching { settings.isAlgorithmicDarkeningAllowed = latestDarkPages }
                    }
                    setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
                        if (isDoneCounting) {
                            onFindMatchesChanged(activeMatchOrdinal, numberOfMatches)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            if (request?.isForMainFrame != true) return false
                            val target = request.url?.toString().orEmpty()
                            val lower = target.lowercase()
                            if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                                return true
                            }
                            val (upgraded, didUpgrade) = BrowserAdBlocker.upgradeToHttpsIfNeeded(
                                url = target,
                                httpsOnlyEnabled = latestHttpsOnly,
                                allowOnceHosts = latestAllowOnce
                            )
                            if (didUpgrade) {
                                onHttpsUpgradeAttempted(target, upgraded)
                                view?.loadUrl(upgraded)
                                return true
                            }
                            return false
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            if (latestAdBlock) {
                                val reqUrl = request?.url?.toString()
                                if (!reqUrl.isNullOrBlank() && BrowserAdBlocker.shouldBlock(reqUrl)) {
                                    val host = BrowserAdBlocker.extractHost(reqUrl) ?: reqUrl
                                    view?.post { onBlockedTracker(host) }
                                    return BrowserAdBlocker.emptyBlockedResponse()
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            BrowserPageHelper.applyDarkPagesStyle(view, latestDarkPages)
                            onPageFinished(
                                url,
                                view?.title,
                                view?.canGoBack() == true,
                                view?.canGoForward() == true
                            )
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                val code = error?.errorCode ?: -1
                                DiagLog.w("PrivateBrowser", "Page load error code=$code")
                                val msg = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                    ?: "Network connection unavailable or host unreachable."
                                onLoadError(request.url?.toString() ?: view?.url, msg)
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
                            onSslError(error?.url ?: view?.url)
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            onProgressChanged(newProgress)
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) {
                                onTitleChanged(title)
                            }
                        }
                    }
                    setDownloadListener { url, _, contentDisposition, mimeType, contentLength ->
                        if (url.isNullOrBlank()) return@setDownloadListener
                        val lower = url.lowercase()
                        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                            onInvalidDownloadScheme()
                            return@setDownloadListener
                        }
                        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        val safeMime = mimeType ?: "application/octet-stream"
                        onDownloadRequest(
                            PendingBrowserDownload(
                                url = url,
                                fileName = guessedName,
                                mimeType = safeMime,
                                contentLength = contentLength
                            )
                        )
                    }
                    loadUrl(initialUrl)
                    onWebViewReady(this)
                }
            }.getOrElse { err ->
                DiagLog.e("PrivateBrowser", "Android WebView unavailable", err)
                onLoadError(initialUrl, "System WebView is currently unavailable on this device.")
                android.widget.TextView(ctx).apply {
                    text = "System WebView is updating or disabled on this device. Please retry once Android System WebView is active."
                    setTextColor(android.graphics.Color.LTGRAY)
                    setPadding(48, 64, 48, 64)
                    gravity = android.view.Gravity.CENTER
                }
            }
        }
    )
}
