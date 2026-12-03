package com.example.core

/**
 * Strict offline privacy sanitizer for Error Log entries, breadcrumbs, and exports.
 * Strips URIs, storage paths, URLs, emails, IP addresses, cryptographic/PIN secrets,
 * sealed note tokens, filenames, and long hex/token strings.
 */
object LogPrivacyScrubber {

    private val uriRegex = Regex("""(?:content|file|vblob|note|saf)://\S+""", RegexOption.IGNORE_CASE)
    private val httpUrlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val sealedEnvelopeRegex = Regex("""v1n:[A-Za-z0-9+/=_-]+""")
    private val storagePathRegex = Regex(
        """/(?:storage|sdcard|data/data|data/user/\d+|mnt|emulated/\d+|Android/data|Android/media)/\S+"""
    )
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val ipv4Regex = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private val keySecretRegex = Regex(
        """\b(pin|passphrase|password|secret|token|auth|bearer|salt|key|totp|otp|seed)\s*[:=]\s*(['"]?)[^\s,;'"}\]]+\2""",
        RegexOption.IGNORE_CASE
    )
    private val quotedFileRegex = Regex(
        """(['"])[^'"/\n\\]{1,120}\.(?:jpg|jpeg|png|webp|heic|mp4|mkv|mov|mp3|m4a|wav|pdf|zip|txt|json|apk|vbk2|vbk3|vaultpack)\1""",
        RegexOption.IGNORE_CASE
    )
    private val longTokenRegex = Regex("""\b(?:[0-9a-fA-F]{24,}|[A-Za-z0-9_-]{32,}=*)\b""")

    fun scrub(input: String, maxLength: Int = 4000): String {
        if (input.isEmpty()) return ""
        var out = input
        out = sealedEnvelopeRegex.replace(out, "<sealed>")
        out = uriRegex.replace(out, "<uri>")
        out = httpUrlRegex.replace(out, "<url>")
        out = storagePathRegex.replace(out, "<path>")
        out = emailRegex.replace(out, "<email>")
        out = ipv4Regex.replace(out, "<ip>")
        out = keySecretRegex.replace(out) { m -> "${m.groupValues[1]}=<redacted>" }
        out = quotedFileRegex.replace(out, "'<file>'")
        out = longTokenRegex.replace(out, "<token>")
        if (out.length > maxLength) {
            out = out.take((maxLength - 14).coerceAtLeast(1)) + "\n…[truncated]"
        }
        return out
    }

    fun scrubStackTrace(throwable: Throwable?, maxLength: Int = 12_000): String {
        if (throwable == null) return ""
        return scrub(throwable.stackTraceToString(), maxLength = maxLength)
    }

    fun scrubStackTraceText(rawTrace: String, maxLength: Int = 12_000): String {
        if (rawTrace.isBlank()) return ""
        return scrub(rawTrace, maxLength = maxLength)
    }

    /**
     * Verifies an export payload has zero obvious raw URIs, URLs, storage paths, emails, or sealed tokens.
     */
    fun isCleanForExport(payload: String): Boolean {
        if (uriRegex.containsMatchIn(payload)) return false
        if (httpUrlRegex.containsMatchIn(payload)) return false
        if (sealedEnvelopeRegex.containsMatchIn(payload)) return false
        if (storagePathRegex.containsMatchIn(payload)) return false
        if (emailRegex.containsMatchIn(payload)) return false
        return true
    }
}
