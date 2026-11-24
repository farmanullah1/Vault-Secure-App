package com.example.security

import android.net.Uri
import java.nio.ByteBuffer
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

data class TotpConfig(
    val secretBase32: String,
    val issuer: String = "",
    val accountLabel: String = "",
    val algorithm: String = "SHA1",
    val digits: Int = 6,
    val periodSeconds: Int = 30
) {
    fun toOtpAuthUri(): String {
        val labelPart = when {
            issuer.isNotBlank() && accountLabel.isNotBlank() -> "$issuer:$accountLabel"
            issuer.isNotBlank() -> issuer
            accountLabel.isNotBlank() -> accountLabel
            else -> "Account"
        }
        val encLabel = java.net.URLEncoder.encode(labelPart, "UTF-8").replace("+", "%20")
        val sb = StringBuilder("otpauth://totp/")
            .append(encLabel)
            .append("?secret=").append(secretBase32)
        if (issuer.isNotBlank()) {
            sb.append("&issuer=").append(java.net.URLEncoder.encode(issuer, "UTF-8").replace("+", "%20"))
        }
        if (algorithm != "SHA1") {
            sb.append("&algorithm=").append(algorithm)
        }
        if (digits != 6) {
            sb.append("&digits=").append(digits)
        }
        if (periodSeconds != 30) {
            sb.append("&period=").append(periodSeconds)
        }
        return sb.toString()
    }
}

data class TotpCodeState(
    val code: String,
    val formattedCode: String,
    val remainingSeconds: Int,
    val periodSeconds: Int,
    val progress: Float
)

/**
 * Pure Kotlin RFC 6238 TOTP & Base32 generator + otpauth:// URI parser.
 * Works offline with zero external dependencies.
 */
object TotpGenerator {

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun parseInput(rawInput: String): TotpConfig? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("otpauth://", ignoreCase = true)) {
            return runCatching {
                val uri = Uri.parse(trimmed)
                val secret = uri.getQueryParameter("secret")?.trim().orEmpty()
                if (decodeBase32(secret).isEmpty()) return null
                val rawPath = uri.path?.trim('/') ?: ""
                val pathLabel = Uri.decode(rawPath)
                val issuer = uri.getQueryParameter("issuer")?.trim().orEmpty().ifBlank {
                    pathLabel.substringBefore(':', "").takeIf { pathLabel.contains(':') } ?: ""
                }
                val algo = when (uri.getQueryParameter("algorithm")?.uppercase(Locale.US)) {
                    "SHA256" -> "SHA256"
                    "SHA512" -> "SHA512"
                    else -> "SHA1"
                }
                val digits = uri.getQueryParameter("digits")?.toIntOrNull()?.coerceIn(6, 8) ?: 6
                val period = uri.getQueryParameter("period")?.toIntOrNull()?.coerceIn(10, 120) ?: 30
                TotpConfig(
                    secretBase32 = normalizeBase32(secret),
                    issuer = issuer,
                    accountLabel = pathLabel.substringAfter(':', pathLabel).trim(),
                    algorithm = algo,
                    digits = digits,
                    periodSeconds = period
                )
            }.getOrNull()
        }

        val normalized = normalizeBase32(trimmed)
        if (decodeBase32(normalized).isEmpty()) return null
        return TotpConfig(secretBase32 = normalized)
    }

    fun normalizeBase32(secret: String): String {
        return secret.uppercase(Locale.US)
            .filter { it in BASE32_ALPHABET }
    }

    fun decodeBase32(input: String): ByteArray {
        val clean = normalizeBase32(input)
        if (clean.isEmpty()) return ByteArray(0)

        val out = ArrayList<Byte>((clean.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val value = BASE32_ALPHABET.indexOf(ch)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    fun generate(
        rawSecretOrUri: String,
        timeMillis: Long = System.currentTimeMillis()
    ): TotpCodeState? {
        val config = parseInput(rawSecretOrUri) ?: return null
        return generate(config, timeMillis)
    }

    fun generate(
        config: TotpConfig,
        timeMillis: Long = System.currentTimeMillis()
    ): TotpCodeState? {
        val keyBytes = decodeBase32(config.secretBase32)
        if (keyBytes.isEmpty()) return null

        val periodMs = config.periodSeconds * 1000L
        val counter = Math.floorDiv(timeMillis, periodMs)
        val elapsedInStepMs = Math.floorMod(timeMillis, periodMs)
        val remainingSeconds = ((periodMs - elapsedInStepMs + 999L) / 1000L)
            .toInt()
            .coerceIn(1, config.periodSeconds)
        val progress = ((periodMs - elapsedInStepMs).toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)

        val jcaAlgo = when (config.algorithm.uppercase(Locale.US)) {
            "SHA256" -> "HmacSHA256"
            "SHA512" -> "HmacSHA512"
            else -> "HmacSHA1"
        }

        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance(jcaAlgo)
        mac.init(SecretKeySpec(keyBytes, jcaAlgo))
        val hash = mac.doFinal(counterBytes)

        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val mod = 10.0.pow(config.digits.toDouble()).toInt()
        val otp = (binary % mod).toString().padStart(config.digits, '0')
        val formatted = if (otp.length == 6) {
            "${otp.substring(0, 3)} ${otp.substring(3)}"
        } else if (otp.length == 8) {
            "${otp.substring(0, 4)} ${otp.substring(4)}"
        } else {
            otp
        }

        return TotpCodeState(
            code = otp,
            formattedCode = formatted,
            remainingSeconds = remainingSeconds,
            periodSeconds = config.periodSeconds,
            progress = progress
        )
    }
}
