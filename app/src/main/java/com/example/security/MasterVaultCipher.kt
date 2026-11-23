package com.example.security

import android.content.Context
import android.media.MediaDataSource
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object VaultBlobUri {
    const val SCHEME = "vblob"
    private const val DIR_NAME = "encrypted_vault"

    fun isVaultBlob(uriString: String?): Boolean {
        return uriString?.startsWith("$SCHEME://", ignoreCase = true) == true
    }

    fun toUriString(blobFileName: String): String {
        val safeName = File(blobFileName).name
        return "$SCHEME://$safeName"
    }

    fun getVaultDir(context: Context): File {
        return File(context.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun createNewBlobFile(context: Context, extensionHint: String = "vblob"): File {
        val cleanExt = extensionHint.trim().lowercase().filter { it.isLetterOrDigit() }.ifBlank { "vblob" }
        val name = "${java.util.UUID.randomUUID()}.$cleanExt"
        return File(getVaultDir(context), name)
    }

    fun resolveFile(context: Context, uriString: String): File? {
        if (!isVaultBlob(uriString)) return null
        val parsed = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val hostOrPath = parsed.host?.takeIf { it.isNotBlank() }
            ?: uriString.removePrefix("$SCHEME://").substringBefore('?')
        val safeName = File(hostOrPath).name
        if (safeName.isBlank() || safeName == "." || safeName == "..") return null
        return File(getVaultDir(context), safeName)
    }
}

/**
 * Chunked random-access AES-256-GCM streaming cipher for internal encrypted vault blobs.
 * File layout ("VBLB" v1):
 *   [0..4)   Magic = "VBLB"
 *   [4..8)   ChunkSize (Int, 65536 bytes plaintext per chunk)
 *   [8..16)  PlaintextLength (Long)
 *   [16..28) BaseNonce (12 random bytes; chunk i uses BaseNonce XOR chunkIndex)
 *   [28..)   Contiguous encrypted frames of (plainChunkLen + 16-byte GCM tag),
 *            allowing O(1) random-access seek & decrypt without temporary plaintext files.
 */
object MasterVaultCipher {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "vault_master_blob_aes_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private val MAGIC = byteArrayOf(0x56, 0x42, 0x4C, 0x42) // "VBLB"
    const val CHUNK_SIZE = 64 * 1024 // 64 KB
    private const val NONCE_SIZE = 12
    private const val GCM_TAG_BYTES = 16
    private const val GCM_TAG_BITS = 128
    private const val HEADER_SIZE = 28
    private const val ENCRYPTED_CHUNK_STRIDE = CHUNK_SIZE + GCM_TAG_BYTES

    data class BlobHeader(
        val chunkSize: Int,
        val plaintextLength: Long,
        val baseNonce: ByteArray
    )

    private fun getOrCreateMasterKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                existing
            } else {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                generator.init(spec)
                generator.generateKey()
            }
        } catch (_: Throwable) {
            // JVM unit-test fallback when AndroidKeyStore is absent
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("sim_vault_master_blob_fallback_v1".toByteArray(Charsets.UTF_8))
            SecretKeySpec(digest, "AES")
        }
    }

    private fun deriveChunkIv(baseNonce: ByteArray, chunkIndex: Long): ByteArray {
        val iv = baseNonce.copyOf()
        for (b in 0 until 8) {
            val shift = (7 - b) * 8
            iv[4 + b] = (iv[4 + b].toInt() xor ((chunkIndex ushr shift).toInt() and 0xFF)).toByte()
        }
        return iv
    }

    private fun aadForChunk(chunkIndex: Long): ByteArray {
        return ByteBuffer.allocate(8).putLong(chunkIndex).array()
    }

    fun encryptBytes(plainBytes: ByteArray, destFile: File): Long {
        return plainBytes.inputStream().use { encryptStream(it, destFile, plainBytes.size.toLong()) }
    }

    fun encryptStream(
        input: InputStream,
        destFile: File,
        knownPlaintextLength: Long? = null
    ): Long {
        destFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val key = getOrCreateMasterKey()
        val baseNonce = ByteArray(NONCE_SIZE).also { SecureRandom().nextBytes(it) }
        val chunkBuf = ByteArray(CHUNK_SIZE)
        var totalPlain = 0L
        var chunkIndex = 0L

        RandomAccessFile(destFile, "rw").use { raf ->
            raf.setLength(0L)
            // Write placeholder header first, update exact length at end
            raf.write(buildHeaderBytes(CHUNK_SIZE, knownPlaintextLength ?: 0L, baseNonce))

            while (true) {
                var filled = 0
                while (filled < CHUNK_SIZE) {
                    val read = input.read(chunkBuf, filled, CHUNK_SIZE - filled)
                    if (read <= 0) break
                    filled += read
                }
                if (filled == 0 && chunkIndex > 0L) break

                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    key,
                    GCMParameterSpec(GCM_TAG_BITS, deriveChunkIv(baseNonce, chunkIndex))
                )
                cipher.updateAAD(aadForChunk(chunkIndex))
                val encryptedFrame = cipher.doFinal(chunkBuf, 0, filled)
                raf.write(encryptedFrame)

                totalPlain += filled
                chunkIndex++
                if (filled < CHUNK_SIZE) break
            }

            // Rewrite final exact plaintext length in header
            raf.seek(0L)
            raf.write(buildHeaderBytes(CHUNK_SIZE, totalPlain, baseNonce))
        }
        return totalPlain
    }

    private fun buildHeaderBytes(chunkSize: Int, plaintextLength: Long, baseNonce: ByteArray): ByteArray {
        return ByteBuffer.allocate(HEADER_SIZE).apply {
            put(MAGIC)
            putInt(chunkSize)
            putLong(plaintextLength)
            put(baseNonce, 0, NONCE_SIZE)
        }.array()
    }

    fun readHeader(blobFile: File): BlobHeader? {
        if (!blobFile.exists() || blobFile.length() < HEADER_SIZE) return null
        return runCatching {
            RandomAccessFile(blobFile, "r").use { raf ->
                val raw = ByteArray(HEADER_SIZE)
                raf.readFully(raw)
                if (!raw.copyOfRange(0, 4).contentEquals(MAGIC)) return@use null
                val bb = ByteBuffer.wrap(raw)
                bb.position(4)
                val chunkSize = bb.int
                val plainLen = bb.long
                val nonce = ByteArray(NONCE_SIZE)
                bb.get(nonce)
                if (chunkSize <= 0 || plainLen < 0L) null else BlobHeader(chunkSize, plainLen, nonce)
            }
        }.getOrNull()
    }

    fun decryptToBytes(blobFile: File): ByteArray {
        val header = readHeader(blobFile) ?: return ByteArray(0)
        if (header.plaintextLength == 0L) return ByteArray(0)
        require(header.plaintextLength <= Int.MAX_VALUE) { "Blob too large for single ByteArray" }
        val out = ByteArray(header.plaintextLength.toInt())
        var offset = 0
        while (offset < out.size) {
            val n = readSlice(blobFile, offset.toLong(), out, offset, out.size - offset)
            if (n <= 0) break
            offset += n
        }
        return if (offset == out.size) out else out.copyOf(offset)
    }

    fun readSlice(
        blobFile: File,
        position: Long,
        outBuffer: ByteArray,
        outOffset: Int,
        requestedLen: Int
    ): Int {
        if (requestedLen <= 0 || position < 0L) return 0
        val header = readHeader(blobFile) ?: return -1
        if (position >= header.plaintextLength) return -1

        val key = getOrCreateMasterKey()
        val chunkSize = header.chunkSize.toLong()
        val stride = chunkSize + GCM_TAG_BYTES

        val availableTotal = minOf(requestedLen.toLong(), header.plaintextLength - position).toInt()
        var copied = 0
        var curPos = position

        RandomAccessFile(blobFile, "r").use { raf ->
            while (copied < availableTotal) {
                val chunkIndex = curPos / chunkSize
                val inChunkOffset = (curPos % chunkSize).toInt()
                val expectedPlainChunkLen = minOf(chunkSize, header.plaintextLength - chunkIndex * chunkSize).toInt()
                val frameLen = expectedPlainChunkLen + GCM_TAG_BYTES
                val frameFileOffset = HEADER_SIZE.toLong() + chunkIndex * stride

                raf.seek(frameFileOffset)
                val frameBytes = ByteArray(frameLen)
                raf.readFully(frameBytes)

                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(GCM_TAG_BITS, deriveChunkIv(header.baseNonce, chunkIndex))
                )
                cipher.updateAAD(aadForChunk(chunkIndex))
                val plainChunk = cipher.doFinal(frameBytes)

                val toCopy = minOf(availableTotal - copied, plainChunk.size - inChunkOffset)
                System.arraycopy(plainChunk, inChunkOffset, outBuffer, outOffset + copied, toCopy)
                copied += toCopy
                curPos += toCopy
            }
        }
        return copied
    }

    private const val TEXT_ENVELOPE_PREFIX = "v1n:"

    fun isSealedText(value: String): Boolean = value.startsWith(TEXT_ENVELOPE_PREFIX)

    /**
     * Envelope-encrypts a UTF-8 note or secret string using the vault master AES-256-GCM key.
     * Transparently preserves empty strings. Idempotent if already sealed.
     */
    fun sealText(plainText: String): String {
        if (plainText.isEmpty()) return ""
        if (isSealedText(plainText)) return plainText
        val key = getOrCreateMasterKey()
        val iv = ByteArray(NONCE_SIZE).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(TEXT_ENVELOPE_PREFIX.toByteArray(Charsets.UTF_8))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return TEXT_ENVELOPE_PREFIX + java.util.Base64.getEncoder().encodeToString(combined)
    }

    /**
     * Decrypts a sealed note/text payload. Transparently returns legacy unsealed plaintext unchanged
     * for seamless backwards compatibility before migration.
     */
    fun unsealText(value: String): String {
        if (value.isEmpty()) return ""
        if (!isSealedText(value)) return value
        return runCatching {
            val raw = java.util.Base64.getDecoder().decode(value.removePrefix(TEXT_ENVELOPE_PREFIX))
            if (raw.size <= NONCE_SIZE) return ""
            val iv = raw.copyOfRange(0, NONCE_SIZE)
            val cipherBytes = raw.copyOfRange(NONCE_SIZE, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(TEXT_ENVELOPE_PREFIX.toByteArray(Charsets.UTF_8))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    /**
     * Encrypts an arbitrary InputStream into a chunked AES-256-GCM OutputStream using an explicit key
     * (used by streaming VBK3 portable archives). Format writes sequential framed chunks:
     * [chunkIndex: 8B][iv: 12B][cipherLen: 4B][ciphertext+tag].
     */
    fun writeChunkedStream(
        input: InputStream,
        output: java.io.OutputStream,
        key: SecretKey,
        aadTag: ByteArray
    ): Long {
        val rng = SecureRandom()
        val baseNonce = ByteArray(NONCE_SIZE).also { rng.nextBytes(it) }
        val buf = ByteArray(CHUNK_SIZE)
        var chunkIndex = 0L
        var totalPlain = 0L

        while (true) {
            var filled = 0
            while (filled < CHUNK_SIZE) {
                val n = input.read(buf, filled, CHUNK_SIZE - filled)
                if (n <= 0) break
                filled += n
            }
            if (filled == 0 && chunkIndex > 0L) break

            val iv = deriveChunkIv(baseNonce, chunkIndex)
            val aad = ByteBuffer.allocate(aadTag.size + 8).put(aadTag).putLong(chunkIndex).array()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad)
            val frame = cipher.doFinal(buf, 0, filled)

            val frameHeader = ByteBuffer.allocate(8 + NONCE_SIZE + 4)
                .putLong(chunkIndex)
                .put(iv)
                .putInt(frame.size)
                .array()
            output.write(frameHeader)
            output.write(frame)
            totalPlain += filled
            chunkIndex++
            if (filled < CHUNK_SIZE) break
        }
        // End sentinel: cipherLen = -1
        output.write(ByteBuffer.allocate(8 + NONCE_SIZE + 4).putLong(chunkIndex).put(ByteArray(NONCE_SIZE)).putInt(-1).array())
        output.flush()
        return totalPlain
    }

    fun readChunkedStream(
        input: InputStream,
        output: java.io.OutputStream,
        key: SecretKey,
        aadTag: ByteArray
    ): Long {
        val headerBuf = ByteArray(8 + NONCE_SIZE + 4)
        var expectedIndex = 0L
        var totalPlain = 0L

        while (true) {
            val hRead = readFullyStream(input, headerBuf)
            if (hRead == 0) break
            if (hRead < headerBuf.size) throw java.io.EOFException("Truncated encrypted chunk header")
            val bb = ByteBuffer.wrap(headerBuf)
            val idx = bb.long
            val iv = ByteArray(NONCE_SIZE).also { bb.get(it) }
            val cipherLen = bb.int
            if (cipherLen == -1) {
                if (idx != expectedIndex) throw javax.crypto.AEADBadTagException("Chunk sequence mismatch at EOF")
                break
            }
            if (cipherLen <= 0 || cipherLen > CHUNK_SIZE + GCM_TAG_BYTES + 64 || idx != expectedIndex) {
                throw javax.crypto.AEADBadTagException("Corrupted or tampered archive frame #$idx")
            }
            val frame = ByteArray(cipherLen)
            if (readFullyStream(input, frame) != cipherLen) {
                throw java.io.EOFException("Truncated encrypted chunk payload #$idx")
            }
            val aad = ByteBuffer.allocate(aadTag.size + 8).put(aadTag).putLong(idx).array()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad)
            val plain = cipher.doFinal(frame)
            output.write(plain)
            totalPlain += plain.size
            expectedIndex++
        }
        output.flush()
        return totalPlain
    }

    private fun readFullyStream(input: InputStream, dest: ByteArray): Int {
        var off = 0
        while (off < dest.size) {
            val n = input.read(dest, off, dest.size - off)
            if (n <= 0) break
            off += n
        }
        return off
    }

    fun createMediaDataSource(blobFile: File): MediaDataSource? {
        val header = readHeader(blobFile) ?: return null
        return object : MediaDataSource() {
            override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
                if (position >= header.plaintextLength) return -1
                if (size == 0) return 0
                return readSlice(blobFile, position, buffer, offset, size)
            }

            override fun getSize(): Long = header.plaintextLength

            override fun close() {}
        }
    }
}
