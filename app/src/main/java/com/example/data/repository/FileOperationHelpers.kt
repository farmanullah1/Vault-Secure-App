package com.example.data.repository

import com.example.security.MasterVaultCipher
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale

internal fun sha256BytesHex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
}

internal fun MessageDigest.toHexString(): String =
    digest().joinToString("") { String.format(Locale.US, "%02x", it) }

internal class VaultBlobSliceInputStream(
    private val blobFile: File,
    private val plaintextLength: Long
) : InputStream() {
    private var position = 0L
    private val singleByte = ByteArray(1)

    override fun read(): Int {
        val n = read(singleByte, 0, 1)
        return if (n <= 0) -1 else (singleByte[0].toInt() and 0xFF)
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (position >= plaintextLength || len == 0) return -1
        val read = MasterVaultCipher.readSlice(blobFile, position, b, off, len)
        if (read <= 0) return -1
        position += read
        return read
    }
}

internal class DigestInputStreamWrapper(
    private val delegate: InputStream,
    private val digest: MessageDigest
) : InputStream() {
    override fun read(): Int {
        val b = delegate.read()
        if (b >= 0) digest.update(b.toByte())
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = delegate.read(b, off, len)
        if (n > 0) digest.update(b, off, n)
        return n
    }

    override fun close() {
        delegate.close()
    }
}
