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

    fun isCleartextHttp(url: String): Boolean {
        return url.trim().lowercase(Locale.US).startsWith("http://")
    }

    fun upgradeToHttpsIfNeeded(
        url: String,
        httpsOnlyEnabled: Boolean,
        allowOnceHosts: Set<String> = emptySet()
    ): Pair<String, Boolean> {
        val trimmed = url.trim()
        if (!httpsOnlyEnabled || !isCleartextHttp(trimmed)) return trimmed to false
        val host = extractHost(trimmed)
        if (host != null && host in allowOnceHosts) return trimmed to false
        val upgraded = "https://" + trimmed.substring(7)
        return upgraded to true
    }

    fun emptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }
}

data class BlockedHostHit(
    val host: String,
    val count: Int
)

data class BrowserShieldTelemetry(
    val httpsOnlyEnabled: Boolean = true,
    val upgradedCount: Int = 0,
    val blockedTotal: Int = 0,
    val blockedByHost: List<BlockedHostHit> = emptyList()
)

class BrowserSessionTracker {
    private val hostCounts = LinkedHashMap<String, Int>()
    private val upgradedUrlMap = LinkedHashMap<String, String>()
    private var totalBlocked = 0
    private var upgradedCount = 0

    @Synchronized
    fun recordBlockedUrl(urlOrHost: String) {
        val host = BrowserAdBlocker.extractHost(urlOrHost)
            ?: urlOrHost.lowercase(Locale.US).trim().ifBlank { "unknown" }
        totalBlocked++
        hostCounts[host] = (hostCounts[host] ?: 0) + 1
    }

    @Synchronized
    fun recordHttpsUpgrade(originalHttpUrl: String, upgradedHttpsUrl: String) {
        upgradedCount++
        upgradedUrlMap[upgradedHttpsUrl] = originalHttpUrl
        BrowserAdBlocker.extractHost(upgradedHttpsUrl)?.let { host ->
            upgradedUrlMap["host:$host"] = originalHttpUrl
        }
    }

    @Synchronized
    fun findUpgradedOriginHttp(failingUrl: String?): String? {
        if (failingUrl.isNullOrBlank()) return null
        upgradedUrlMap[failingUrl]?.let { return it }
        val host = BrowserAdBlocker.extractHost(failingUrl) ?: return null
        return upgradedUrlMap["host:$host"]
    }

    @Synchronized
    fun snapshot(httpsOnlyEnabled: Boolean): BrowserShieldTelemetry {
        val sortedHosts = hostCounts.entries
            .sortedByDescending { it.value }
            .map { BlockedHostHit(it.key, it.value) }
        return BrowserShieldTelemetry(
            httpsOnlyEnabled = httpsOnlyEnabled,
            upgradedCount = upgradedCount,
            blockedTotal = totalBlocked,
            blockedByHost = sortedHosts
        )
    }

    @Synchronized
    fun reset() {
        hostCounts.clear()
        upgradedUrlMap.clear()
        totalBlocked = 0
        upgradedCount = 0
    }
}

