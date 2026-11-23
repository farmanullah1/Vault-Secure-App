package com.example.security

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Locale

/**
 * Built-in offline host & tracker shield for PrivateBrowserScreen.
 * Zero network updates or remote rulesets; matches known ad/telemetry hosts cleanly.
 */
object BrowserAdBlocker {

    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "an.facebook.com",
        "ads.twitter.com",
        "analytics.twitter.com",
        "ads-api.twitter.com",
        "analytics.tiktok.com",
        "ads.tiktok.com",
        "adnxs.com",
        "criteo.com",
        "criteo.net",
        "outbrain.com",
        "taboola.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "smartadserver.com",
        "scorecardresearch.com",
        "quantserve.com",
        "mixpanel.com",
        "api.mixpanel.com",
        "amplitude.com",
        "api.amplitude.com",
        "hotjar.com",
        "static.hotjar.com",
        "sentry.io",
        "appsflyer.com",
        "adjust.com",
        "branch.io",
        "moatads.com",
        "amazon-adsystem.com",
        "media.net",
        "chartbeat.com",
        "segment.io",
        "api.segment.io",
        "newrelic.com",
        "bam.nr-data.net",
        "demdex.net",
        "omtrdc.net",
        "krxd.net",
        "rlcdn.com",
        "adsrvr.org",
        "liadm.com",
        "tapad.com",
        "yandex.ru"
    )

    fun extractHost(url: String): String? {
        if (url.isBlank()) return null
        val jvmHost = runCatching { URI(url).host }.getOrNull()
        val rawHost = jvmHost ?: runCatching { Uri.parse(url).host }.getOrNull() ?: return null
        return rawHost.lowercase(Locale.US).trim().trimEnd('.')
    }

    fun shouldBlock(url: String): Boolean {
        val host = extractHost(url) ?: return false
        if (host.isBlank()) return false
        if (host in blockedHosts) return true
        var dotIdx = host.indexOf('.')
        while (dotIdx >= 0 && dotIdx + 1 < host.length) {
            val parent = host.substring(dotIdx + 1)
            if (parent in blockedHosts) return true
            dotIdx = host.indexOf('.', dotIdx + 1)
        }
        return false
    }

    fun emptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }
}
