package com.example.security

import java.net.URLDecoder
import java.util.Base64

/**
 * Pure-Kotlin zero-dependency protobuf wire-format decoder for Google Authenticator
 * batch export URIs:
 *   otpauth-migration://offline?data=<base64-protobuf>
 *
 * Schema:
 *   message MigrationPayload {
 *     repeated OtpParameters otp_parameters = 1;
 *   }
 *   message OtpParameters {
 *     bytes secret = 1;
 *     string name = 2;
 *     string issuer = 3;
 *     int32 algorithm = 4; // 1=SHA1, 2=SHA256, 3=SHA512, 4=MD5
 *     int32 digits = 5;    // 1=6 digits, 2=8 digits
 *     int32 type = 6;      // 1=HOTP, 2=TOTP
 *     int64 counter = 7;
 *   }
 */
object OtpMigrationParser {

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun isMigrationUri(raw: String?): Boolean {
        return raw?.trim()?.startsWith("otpauth-migration://", ignoreCase = true) == true
    }

    fun parseUri(rawUri: String): List<TotpConfig> {
        val trimmed = rawUri.trim()
        if (!isMigrationUri(trimmed)) return emptyList()
        val query = trimmed.substringAfter('?', "")
        if (query.isBlank()) return emptyList()
        val dataParam = query.split('&')
            .mapNotNull { part ->
                val eq = part.indexOf('=')
                if (eq <= 0) null else part.substring(0, eq) to part.substring(eq + 1)
            }
            .firstOrNull { it.first.equals("data", ignoreCase = true) }
            ?.second
            ?: return emptyList()

        val decodedStr = runCatching { URLDecoder.decode(dataParam, "UTF-8") }
            .getOrDefault(dataParam)
            .replace(' ', '+')
            .replace('-', '+')
            .replace('_', '/')
            .trim()
        val padded = when (decodedStr.length % 4) {
            2 -> "$decodedStr=="
            3 -> "$decodedStr="
            else -> decodedStr
        }
        val bytes = runCatching { Base64.getDecoder().decode(padded) }.getOrNull() ?: return emptyList()
        return decodePayloadBytes(bytes)
    }

    fun decodePayloadBytes(bytes: ByteArray): List<TotpConfig> {
        val configs = mutableListOf<TotpConfig>()
        var pos = 0
        while (pos < bytes.size) {
            val (tag, nextPos) = readVarint(bytes, pos) ?: break
            pos = nextPos
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x07).toInt()
            if (fieldNum == 1 && wireType == 2) {
                val (len, afterLen) = readVarint(bytes, pos) ?: break
                val msgLen = len.toInt().coerceAtLeast(0)
                if (afterLen + msgLen > bytes.size) break
                val entryBytes = bytes.copyOfRange(afterLen, afterLen + msgLen)
                pos = afterLen + msgLen
                decodeOtpParameters(entryBytes)?.let { configs.add(it) }
            } else {
                pos = skipField(bytes, pos, wireType) ?: break
            }
        }
        return configs
    }

    private fun decodeOtpParameters(bytes: ByteArray): TotpConfig? {
        var secretBytes = ByteArray(0)
        var name = ""
        var issuer = ""
        var algorithmCode = 1
        var digitsCode = 1
        var typeCode = 2 // Default TOTP

        var pos = 0
        while (pos < bytes.size) {
            val (tag, nextPos) = readVarint(bytes, pos) ?: break
            pos = nextPos
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x07).toInt()
            when {
                fieldNum == 1 && wireType == 2 -> {
                    val (len, afterLen) = readVarint(bytes, pos) ?: break
                    val size = len.toInt().coerceAtLeast(0)
                    if (afterLen + size > bytes.size) break
                    secretBytes = bytes.copyOfRange(afterLen, afterLen + size)
                    pos = afterLen + size
                }
                fieldNum == 2 && wireType == 2 -> {
                    val (len, afterLen) = readVarint(bytes, pos) ?: break
                    val size = len.toInt().coerceAtLeast(0)
                    if (afterLen + size > bytes.size) break
                    name = String(bytes, afterLen, size, Charsets.UTF_8)
                    pos = afterLen + size
                }
                fieldNum == 3 && wireType == 2 -> {
                    val (len, afterLen) = readVarint(bytes, pos) ?: break
                    val size = len.toInt().coerceAtLeast(0)
                    if (afterLen + size > bytes.size) break
                    issuer = String(bytes, afterLen, size, Charsets.UTF_8)
                    pos = afterLen + size
                }
                fieldNum == 4 && wireType == 0 -> {
                    val (v, afterVal) = readVarint(bytes, pos) ?: break
                    algorithmCode = v.toInt()
                    pos = afterVal
                }
                fieldNum == 5 && wireType == 0 -> {
                    val (v, afterVal) = readVarint(bytes, pos) ?: break
                    digitsCode = v.toInt()
                    pos = afterVal
                }
                fieldNum == 6 && wireType == 0 -> {
                    val (v, afterVal) = readVarint(bytes, pos) ?: break
                    typeCode = v.toInt()
                    pos = afterVal
                }
                else -> pos = skipField(bytes, pos, wireType) ?: break
            }
        }

        // Only import TOTP (type == 2 or unspecified 0); skip HOTP counter tokens if secret is empty
        if (secretBytes.isEmpty()) return null
        if (typeCode == 1) return null

        val cleanIssuer = issuer.trim().ifBlank {
            name.substringBefore(':', "").trim()
        }
        val cleanAccount = name.substringAfter(':', name).trim()
        val algorithm = when (algorithmCode) {
            2 -> "SHA256"
            3 -> "SHA512"
            else -> "SHA1"
        }
        val digits = if (digitsCode == 2) 8 else 6
        return TotpConfig(
            secretBase32 = encodeBase32(secretBytes),
            issuer = cleanIssuer,
            accountLabel = cleanAccount,
            algorithm = algorithm,
            digits = digits,
            periodSeconds = 30
        )
    }

    fun encodeBase32(data: ByteArray): String {
        if (data.isEmpty()) return ""
        val sb = StringBuilder((data.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                bitsLeft -= 5
                sb.append(BASE32_ALPHABET[(buffer ushr bitsLeft) and 0x1F])
            }
        }
        if (bitsLeft > 0) {
            sb.append(BASE32_ALPHABET[(buffer shl (5 - bitsLeft)) and 0x1F])
        }
        return sb.toString()
    }

    private fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var idx = start
        while (idx < bytes.size && shift < 64) {
            val b = bytes[idx].toInt() and 0xFF
            idx++
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to idx
            shift += 7
        }
        return null
    }

    private fun skipField(bytes: ByteArray, pos: Int, wireType: Int): Int? {
        return when (wireType) {
            0 -> readVarint(bytes, pos)?.second
            1 -> (pos + 8).takeIf { it <= bytes.size }
            2 -> {
                val (len, afterLen) = readVarint(bytes, pos) ?: return null
                val end = afterLen + len.toInt()
                if (end <= bytes.size && end >= afterLen) end else null
            }
            5 -> (pos + 4).takeIf { it <= bytes.size }
            else -> null
        }
    }
}
