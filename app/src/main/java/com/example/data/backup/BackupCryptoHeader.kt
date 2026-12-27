package com.example.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Self-contained VBK2 (AES-256-GCM encrypted metadata) and VBK3 (.vaultpack wrapped-DEK header)
 * cryptographic envelope utilities.
 */
object BackupCryptoHeader {
    val MAGIC_V2 = byteArrayOf(0x56, 0x42, 0x4B, 0x32) // "VBK2"
    val MAGIC_V3 = byteArrayOf(0x56, 0x42, 0x4B, 0x33) // "VBK3"
    const val HEADER_BYTES = 36
    const val V3_FIXED_HEADER_BYTES = 40
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    const val PBKDF2_ITERATIONS = 210_000

    fun isEncryptedArchiveHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val magic = bytes.copyOfRange(0, 4)
        return (bytes.size >= HEADER_BYTES && magic.contentEquals(MAGIC_V2)) ||
            (bytes.size >= V3_FIXED_HEADER_BYTES && magic.contentEquals(MAGIC_V3))
    }

    fun detectFormat(headerBytes: ByteArray): BackupFormat {
        if (headerBytes.size >= 4) {
            val m = headerBytes.copyOfRange(0, 4)
            if (m.contentEquals(MAGIC_V3)) return BackupFormat.V3_PORTABLE_VAULTPACK
            if (m.contentEquals(MAGIC_V2)) return BackupFormat.V2_ENCRYPTED_METADATA
        }
        return BackupFormat.V1_LEGACY_GZIP
    }

    fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, 256)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun sealWithPassphrase(
        plainBytes: ByteArray,
        passphrase: CharArray,
        iterations: Int = PBKDF2_ITERATIONS
    ): ByteArray {
        require(passphrase.isNotEmpty()) { "Backup passphrase cannot be blank" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt, iterations)

        val gzStream = ByteArrayOutputStream()
        GZIPOutputStream(gzStream).use { it.write(plainBytes) }
        val compressed = gzStream.toByteArray()

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(MAGIC_V2)
        val encrypted = cipher.doFinal(compressed)

        return ByteBuffer.allocate(HEADER_BYTES + encrypted.size).apply {
            put(MAGIC_V2)
            putInt(iterations)
            put(salt)
            put(iv)
            put(encrypted)
        }.array()
    }

    fun unsealWithPassphrase(archiveBytes: ByteArray, passphrase: CharArray): ByteArray {
        require(archiveBytes.size >= HEADER_BYTES && archiveBytes.copyOfRange(0, 4).contentEquals(MAGIC_V2)) {
            "Invalid encrypted v2 backup header"
        }
        require(passphrase.isNotEmpty()) { "Passphrase required to unlock encrypted backup" }
        val bb = ByteBuffer.wrap(archiveBytes)
        val magic = ByteArray(4).also { bb.get(it) }
        val iterations = bb.int.coerceIn(10_000, 1_000_000)
        val salt = ByteArray(SALT_LEN).also { bb.get(it) }
        val iv = ByteArray(IV_LEN).also { bb.get(it) }
        val encrypted = ByteArray(bb.remaining()).also { bb.get(it) }

        val key = deriveKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(magic)
        val compressed = cipher.doFinal(encrypted)
        return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }

    fun sealV3Header(
        passphrase: CharArray,
        dek: SecretKeySpec,
        out: OutputStream,
        iterations: Int = PBKDF2_ITERATIONS
    ) {
        require(passphrase.isNotEmpty()) { "Backup passphrase cannot be blank" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val wrapIv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val kek = deriveKey(passphrase, salt, iterations)

        val wrapCipher = Cipher.getInstance("AES/GCM/NoPadding")
        wrapCipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(TAG_BITS, wrapIv))
        wrapCipher.updateAAD(MAGIC_V3)
        val wrappedDek = wrapCipher.doFinal(dek.encoded)

        out.write(
            ByteBuffer.allocate(V3_FIXED_HEADER_BYTES + wrappedDek.size).apply {
                put(MAGIC_V3)
                putInt(iterations)
                put(salt)
                put(wrapIv)
                putInt(wrappedDek.size)
                put(wrappedDek)
            }.array()
        )
    }

    fun unsealV3Header(input: InputStream, passphrase: CharArray): SecretKeySpec {
        require(passphrase.isNotEmpty()) { "Passphrase required to unlock .vaultpack archive" }
        val fixed = ByteArray(V3_FIXED_HEADER_BYTES)
        var off = 0
        while (off < fixed.size) {
            val n = input.read(fixed, off, fixed.size - off)
            if (n <= 0) break
            off += n
        }
        require(off == fixed.size) { "Truncated .vaultpack header" }
        val bb = ByteBuffer.wrap(fixed)
        val magic = ByteArray(4).also { bb.get(it) }
        require(magic.contentEquals(MAGIC_V3)) { "Not a VBK3 portable archive" }
        val iterations = bb.int.coerceIn(10_000, 1_000_000)
        val salt = ByteArray(SALT_LEN).also { bb.get(it) }
        val wrapIv = ByteArray(IV_LEN).also { bb.get(it) }
        val wrappedLen = bb.int
        require(wrappedLen in 32..128) { "Corrupted wrapped key length" }
        val wrappedDek = ByteArray(wrappedLen)
        var wOff = 0
        while (wOff < wrappedLen) {
            val n = input.read(wrappedDek, wOff, wrappedLen - wOff)
            if (n <= 0) break
            wOff += n
        }
        require(wOff == wrappedLen) { "Truncated wrapped DEK" }

        val kek = deriveKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(TAG_BITS, wrapIv))
        cipher.updateAAD(MAGIC_V3)
        val rawDek = cipher.doFinal(wrappedDek)
        return SecretKeySpec(rawDek, "AES")
    }
}
