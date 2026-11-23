package com.example

import com.example.data.backup.BackupBookmarkRecord
import com.example.data.backup.BackupData
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupWalletRecord
import com.example.security.BrowserAdBlocker
import com.example.security.MasterVaultCipher
import com.example.security.PasswordStrength
import com.example.security.QrCodeDecoder
import com.example.security.SecretWalletCrypto
import com.example.security.TotpGenerator
import com.example.ui.util.CalculatorEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.RandomAccessFile
import javax.crypto.AEADBadTagException
import kotlin.math.abs

/**
 * Pure JVM unit tests for mini-app engines, ad blocker, RFC 6238 TOTP core,
 * chunked AES-256-GCM MasterVaultCipher, BackupManager v2 passphrase sealing,
 * and offline ISO/IEC 18004 QrCodeDecoder.
 */
class MiniAppLogicUnitTest {

    @Test
    fun `calculator engine evaluates bodmas parentheses trig and units`() {
        assertEquals("14", CalculatorEngine.evaluate("2+3×4"))
        assertEquals("20", CalculatorEngine.evaluate("(2+3)*4"))
        assertEquals("8", CalculatorEngine.evaluate("2(3+1)"))
        assertEquals("9", CalculatorEngine.evaluate("√(81)"))
        assertEquals("0.5", CalculatorEngine.evaluate("sin(30)", useRadians = false))
        assertEquals("1", CalculatorEngine.evaluate("sin(π÷2)", useRadians = true))
        assertEquals("Error", CalculatorEngine.evaluate("10÷0"))

        val km = CalculatorEngine.UnitCategory.LENGTH.units.first { it.symbol == "km" }
        val m = CalculatorEngine.UnitCategory.LENGTH.units.first { it.symbol == "m" }
        assertEquals("1000", CalculatorEngine.convertUnit(CalculatorEngine.UnitCategory.LENGTH, 1.0, km, m))

        val c = CalculatorEngine.UnitCategory.TEMPERATURE.units.first { it.symbol == "°C" }
        val f = CalculatorEngine.UnitCategory.TEMPERATURE.units.first { it.symbol == "°F" }
        assertEquals("212", CalculatorEngine.convertUnit(CalculatorEngine.UnitCategory.TEMPERATURE, 100.0, c, f))

        val gb = CalculatorEngine.UnitCategory.DATA.units.first { it.symbol == "GB" }
        val mb = CalculatorEngine.UnitCategory.DATA.units.first { it.symbol == "MB" }
        assertEquals("1024", CalculatorEngine.convertUnit(CalculatorEngine.UnitCategory.DATA, 1.0, gb, mb))
    }

    @Test
    fun `totp generator matches rfc 6238 vector and validates base32`() {
        // RFC 6238 ASCII "12345678901234567890" -> Base32 "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        // At t = 59s, SHA1 8-digit TOTP is 94287082 => 6-digit is 287082
        val state = TotpGenerator.generate("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", timeMillis = 59_000L)
        assertNotNull(state)
        assertEquals("287082", state!!.code)
        assertEquals("287 082", state.formattedCode)
        assertEquals(1, state.remainingSeconds)

        assertEquals("JBSWY3DPEHPK3PXP", TotpGenerator.normalizeBase32("jbsw y3dp ehpk 3pxp!"))
        assertNull(TotpGenerator.generate("0189!@#"))
    }

    @Test
    fun `browser ad blocker filters ad trackers and preserves clean domains`() {
        assertTrue(BrowserAdBlocker.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(BrowserAdBlocker.shouldBlock("https://pixel.facebook.com/tr?id=123"))
        assertTrue(BrowserAdBlocker.shouldBlock("https://cdn.sub.doubleclick.net/pixel"))
        assertTrue(BrowserAdBlocker.shouldBlock("https://analytics.tiktok.com/api/v2/collect"))

        assertFalse(BrowserAdBlocker.shouldBlock("https://duckduckgo.com/?q=privacy"))
        assertFalse(BrowserAdBlocker.shouldBlock("https://en.wikipedia.org/wiki/Cryptography"))
        assertFalse(BrowserAdBlocker.shouldBlock("about:blank"))
    }

    @Test
    fun `password strength evaluator and generator produce valid strong passwords`() {
        assertEquals(PasswordStrength.WEAK, SecretWalletCrypto.evaluateStrength("1234"))
        assertEquals(PasswordStrength.ULTRA, SecretWalletCrypto.evaluateStrength("C0rrect!Horse#Battery9"))

        val generated = SecretWalletCrypto.generatePassword(length = 20)
        assertEquals(20, generated.length)
        assertEquals(PasswordStrength.ULTRA, SecretWalletCrypto.evaluateStrength(generated))
    }

    @Test
    fun `master vault cipher encrypts streams slices across chunks and rejects tampered ciphertext`() {
        val tempFile = File.createTempFile("vblob_test_", ".enc")
        try {
            // 150 KB (> 2 x 64 KB chunks)
            val payload = ByteArray(150_000) { i -> ((i * 31 + 7) and 0xFF).toByte() }
            val written = MasterVaultCipher.encryptStream(ByteArrayInputStream(payload), tempFile, payload.size.toLong())
            assertEquals(payload.size.toLong(), written)

            val header = MasterVaultCipher.readHeader(tempFile)
            assertNotNull(header)
            assertEquals(payload.size.toLong(), header!!.plaintextLength)

            // Random-access read spanning chunk 0 -> chunk 1 boundary (65536)
            val sliceStart = 65_500
            val sliceLen = 256
            val sliceBuf = ByteArray(sliceLen)
            val readCount = MasterVaultCipher.readSlice(tempFile, sliceStart.toLong(), sliceBuf, 0, sliceLen)
            assertEquals(sliceLen, readCount)
            assertArrayEquals(payload.copyOfRange(sliceStart, sliceStart + sliceLen), sliceBuf)

            // Full decrypt matches original bytes
            assertArrayEquals(payload, MasterVaultCipher.decryptToBytes(tempFile))

            // Tamper 1 byte inside chunk 0 ciphertext (header is 28 bytes)
            RandomAccessFile(tempFile, "rw").use { raf ->
                raf.seek(40L)
                val b = raf.readByte().toInt()
                raf.seek(40L)
                raf.writeByte(b xor 0xFF)
            }
            assertThrows(AEADBadTagException::class.java) {
                MasterVaultCipher.decryptToBytes(tempFile)
            }
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `backup manager v2 seals wallet totp bookmarks and rejects wrong passphrase`() {
        val sampleJson = """
            {
              "version": 2,
              "favorites": ["passport.jpg", "key_recovery.txt"],
              "folders": ["Travel", "Travel/2025"],
              "walletRecords": [
                {
                  "title": "GitHub 2FA",
                  "category": "LOGIN",
                  "totpSecret": "JBSWY3DPEHPK3PXP"
                }
              ],
              "browserBookmarks": [
                {
                  "title": "Privacy Docs",
                  "url": "https://example.org/privacy"
                }
              ]
            }
        """.trimIndent()

        val jsonBytes = sampleJson.toByteArray(Charsets.UTF_8)
        val sealed = BackupManager.sealWithPassphrase(jsonBytes, "Correct-Horse-99!".toCharArray(), iterations = 12_000)
        assertTrue(BackupManager.isEncryptedArchiveHeader(sealed))

        // Wrong passphrase must fail GCM authentication
        assertThrows(AEADBadTagException::class.java) {
            BackupManager.unsealWithPassphrase(sealed, "Wrong-Pass-00".toCharArray())
        }

        // Right passphrase restores full payload cleanly
        val unsealedText = BackupManager.unsealWithPassphrase(sealed, "Correct-Horse-99!".toCharArray()).decodeToString()
        assertEquals(sampleJson, unsealedText)
    }

    @Test
    fun `offline qr code decoder decodes otpauth uri from module matrix and luma image`() {
        val expectedUri = "otpauth://totp/Vault:alice@example.com?secret=JBSWY3DPEHPK3PXP&issuer=Vault"
        val matrix = encodeTestQrVersion4LevelL(expectedUri)

        // Direct module-matrix decoding
        assertEquals(expectedUri, QrCodeDecoder.decodeModuleMatrix(matrix))

        // Render 33x33 matrix with 4-module quiet zone at 6 px/module into grayscale luma image
        val quiet = 4
        val scale = 6
        val imgSize = (matrix.size + quiet * 2) * scale
        val luma = IntArray(imgSize * imgSize) { 245 }
        for (r in matrix.indices) {
            for (c in matrix[r].indices) {
                if (matrix[r][c]) {
                    val baseY = (r + quiet) * scale
                    val baseX = (c + quiet) * scale
                    for (dy in 0 until scale) {
                        for (dx in 0 until scale) {
                            luma[(baseY + dy) * imgSize + (baseX + dx)] = 15
                        }
                    }
                }
            }
        }
        assertEquals(expectedUri, QrCodeDecoder.decodeLuma(luma, imgSize, imgSize))

        // Also test inverted dark-mode QR screenshot
        val invertedLuma = IntArray(luma.size) { 255 - luma[it] }
        assertEquals(expectedUri, QrCodeDecoder.decodeLuma(invertedLuma, imgSize, imgSize))
    }

    /**
     * Minimal Version 4 (33x33), EC Level L (80 data codewords, 20 RS parity codewords),
     * Mask Pattern 0 encoder used strictly for testing offline QrCodeDecoder.
     */
    private fun encodeTestQrVersion4LevelL(text: String): Array<BooleanArray> {
        val dim = 33
        val dataBytesCapacity = 80
        val ecBytesCount = 20

        // Build bitstream: Mode Byte(0100) + 8-bit length + UTF-8 bytes + terminator + pad 0xEC/0x11
        val payload = text.toByteArray(Charsets.UTF_8)
        require(payload.size <= dataBytesCapacity - 3)
        val bits = ArrayList<Int>(dataBytesCapacity * 8)
        fun pushBits(value: Int, count: Int) {
            for (b in count - 1 downTo 0) bits.add((value ushr b) and 1)
        }
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        for (byte in payload) pushBits(byte.toInt() and 0xFF, 8)
        val remToCapacity = dataBytesCapacity * 8 - bits.size
        repeat(minOf(4, remToCapacity)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        val dataCw = IntArray(dataBytesCapacity)
        var cwIdx = 0
        var bitPos = 0
        while (bitPos < bits.size) {
            var v = 0
            repeat(8) { v = (v shl 1) or bits[bitPos++] }
            dataCw[cwIdx++] = v
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (cwIdx < dataBytesCapacity) {
            dataCw[cwIdx++] = padBytes[padIdx % 2]
            padIdx++
        }

        // Compute GF(256) RS parity with primitive poly 0x11D
        val exp = IntArray(512)
        val log = IntArray(256)
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x; exp[i + 255] = x; log[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        fun gfMul(a: Int, b: Int) = if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]
        var gen = intArrayOf(1)
        for (i in 0 until ecBytesCount) {
            val factor = intArrayOf(1, exp[i])
            val next = IntArray(gen.size + 1)
            for (gi in gen.indices) for (fi in factor.indices) {
                next[gi + fi] = next[gi + fi] xor gfMul(gen[gi], factor[fi])
            }
            gen = next
        }
        val dividend = IntArray(dataBytesCapacity + ecBytesCount)
        System.arraycopy(dataCw, 0, dividend, 0, dataBytesCapacity)
        for (i in 0 until dataBytesCapacity) {
            val coef = dividend[i]
            if (coef != 0) {
                for (j in 1 until gen.size) {
                    dividend[i + j] = dividend[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        val allCodewords = ByteArray(dataBytesCapacity + ecBytesCount) { idx ->
            if (idx < dataBytesCapacity) dataCw[idx].toByte() else dividend[idx].toByte()
        }

        val m = Array(dim) { BooleanArray(dim) }
        val reserved = Array(dim) { BooleanArray(dim) }
        fun setMod(r: Int, c: Int, dark: Boolean) {
            m[r][c] = dark
            reserved[r][c] = true
        }
        fun drawFinder(topR: Int, leftC: Int) {
            for (r in -1..7) for (c in -1..7) {
                val rr = topR + r
                val cc = leftC + c
                if (rr !in 0 until dim || cc !in 0 until dim) continue
                val dark = r in 0..6 && c in 0..6 && (
                    r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                )
                setMod(rr, cc, dark)
            }
        }
        drawFinder(0, 0)
        drawFinder(0, dim - 7)
        drawFinder(dim - 7, 0)

        // Timing patterns
        for (i in 8 until dim - 8) {
            setMod(6, i, i % 2 == 0)
            setMod(i, 6, i % 2 == 0)
        }
        // Dark module
        setMod(dim - 8, 8, true)
        // Alignment pattern at (26, 26) for Version 4
        for (dr in -2..2) for (dc in -2..2) {
            val dark = abs(dr) == 2 || abs(dc) == 2 || (dr == 0 && dc == 0)
            setMod(26 + dr, 26 + dc, dark)
        }

        // Format info for EC Level L (01) + Mask 0 (000) => 0x77C4
        val fmt = 0x77C4
        val fmtCoords1 = listOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8
        )
        for (idx in 0 until 15) {
            val bit = ((fmt ushr (14 - idx)) and 1) == 1
            val (r1, c1) = fmtCoords1[idx]
            setMod(r1, c1, bit)
            if (idx < 7) setMod(dim - 1 - idx, 8, bit)
            else setMod(8, dim - 15 + idx, bit)
        }

        // Place data + EC bits using Mask 0: (r + c) % 2 == 0
        var totalBitIdx = 0
        val totalBitsCount = allCodewords.size * 8
        var up = true
        var col = dim - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until dim) {
                val r = if (up) dim - 1 - step else step
                for (off in 0..1) {
                    val c = col - off
                    if (!reserved[r][c]) {
                        val rawBit = if (totalBitIdx < totalBitsCount) {
                            ((allCodewords[totalBitIdx shr 3].toInt() ushr (7 - (totalBitIdx and 7))) and 1) == 1
                        } else false
                        totalBitIdx++
                        val maskedBit = rawBit xor ((r + c) % 2 == 0)
                        m[r][c] = maskedBit
                    }
                }
            }
            up = !up
            col -= 2
        }
        return m
    }
}
