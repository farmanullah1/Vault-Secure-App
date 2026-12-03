package com.example.core

import com.example.data.health.ErrorCategory

enum class ErrorSeverity(val label: String, val sortRank: Int) {
    FATAL("Fatal", 4),
    ERROR("Error", 3),
    WARNING("Warning", 2),
    INFO("Info", 1);

    companion object {
        fun fromName(raw: String?): ErrorSeverity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ERROR
    }
}

enum class ErrorCause(val label: String) {
    APP("App"),
    DEVICE("Device"),
    NETWORK("Network"),
    THIRD_PARTY("Third-Party Service"),
    UNKNOWN("Unknown");

    companion object {
        fun fromName(raw: String?): ErrorCause =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class ErrorStatus(val label: String) {
    OPEN("Open"),
    ACKNOWLEDGED("Acknowledged"),
    RESOLVED("Resolved");

    companion object {
        fun fromName(raw: String?): ErrorStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

/**
 * Deterministic offline classifier assigning likely root cause across:
 * App, Device, Network, Third-Party Service, or Unknown.
 */
object ErrorCauseClassifier {

    fun classify(
        category: ErrorCategory? = null,
        title: String = "",
        message: String = "",
        throwableClass: String = "",
        stackTrace: String = "",
        contextSummary: String = ""
    ): ErrorCause {
        val combined = buildString {
            append(title).append(' ')
            append(message).append(' ')
            append(throwableClass).append(' ')
            append(contextSummary)
        }.lowercase()
        val traceLower = stackTrace.lowercase()

        // 1. Network indicators (SSL/DNS/Socket/Timeout/WebView network errors)
        if (hasAny(
                combined,
                "unknownhostexception", "sockettimeoutexception", "connectexception",
                "sslexception", "sslhandshakeexception", "certpathvalidatorexception",
                "protocolexception", "err_name_not_resolved", "err_connection",
                "err_internet_disconnected", "net::err_", "timeout", "unreachable",
                "dns", "certificate", "tls", "https", "network"
            ) || (category == ErrorCategory.BROWSER && hasAny(combined, "load", "connection", "blocked", "http"))
        ) {
            return ErrorCause.NETWORK
        }

        // 2. Third-party service / external SDK / SAF document provider / vendor codec/auth HAL
        if (hasAny(
                combined,
                "biometric", "gms", "mlkit", "zxing", "exoplayer", "media3",
                "webview", "chromium", "documentsprovider", "far gallery",
                "activitynotfoundexception", "third-party", "external provider"
            ) || hasAny(
                traceLower,
                "com.google.android.gms", "com.google.mlkit", "com.google.zxing",
                "androidx.biometric", "androidx.media3", "org.chromium", "android.webkit"
            )
        ) {
            return ErrorCause.THIRD_PARTY
        }

        // 3. Device hardware / OS / storage quota / OOM / runtime permissions / Keystore
        if (hasAny(
                combined,
                "outofmemoryerror", "enospc", "no space left", "sqlitefullexception",
                "disk full", "usable space", "cameraaccessexception", "mediacodec",
                "keystoreexception", "aeadbadtagexception", "permission denied",
                "securityexception", "read-only file system", "eio"
            ) || hasAny(
                traceLower,
                "java.lang.outofmemoryerror", "android.hardware.camera2",
                "android.media.mediacodec", "android.security.keystore"
            )
        ) {
            return ErrorCause.DEVICE
        }

        // 4. Application logic / internal state / database schema or vault code frame
        val hasAppFrame = traceLower.contains("com.example.")
        if (hasAppFrame || hasAny(
                combined,
                "nullpointerexception", "illegalstateexception", "illegalargumentexception",
                "indexoutofboundsexception", "classcastexception", "sqliteexception",
                "vault", "backup", "migration", "decrypt", "encrypt", "checksum"
            ) || category in listOf(
                ErrorCategory.STORAGE, ErrorCategory.MEDIA, ErrorCategory.SECURITY,
                ErrorCategory.CAMERA, ErrorCategory.BACKUP
            )
        ) {
            return ErrorCause.APP
        }

        return ErrorCause.UNKNOWN
    }

    private fun hasAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
