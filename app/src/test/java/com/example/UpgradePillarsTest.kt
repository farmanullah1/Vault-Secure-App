package com.example

import com.example.data.backup.BackupData
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultMediaFts
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.security.MasterVaultCipher
import com.example.security.PasswordStrength
import com.example.security.QrCodeDecoder
import com.example.security.SecretWalletCrypto
import com.example.security.WalletHealthAnalyzer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.spec.SecretKeySpec

class UpgradePillarsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `master vault cipher seals and unseals notes with legacy passthrough`() {
        val secretNote = "Private recovery checklist:\n- Hardware key #1 in safe"
        val sealed = MasterVaultCipher.sealText(secretNote)
        assertTrue(MasterVaultCipher.isSealedText(sealed))
        assertTrue(sealed.startsWith("v1n:"))
        assertNotEquals(secretNote, sealed)
        assertFalse(sealed.contains("Hardware key"))
        assertEquals(secretNote, MasterVaultCipher.unsealText(sealed))

        // Idempotent when already sealed
        assertEquals(sealed, MasterVaultCipher.sealText(sealed))

        // Empty string preserves emptiness
        assertEquals("", MasterVaultCipher.sealText(""))
        assertEquals("", MasterVaultCipher.unsealText(""))

        // Legacy plaintext note passes through VaultMediaItem.unsealedNoteText()
        val legacyItem = VaultMediaItem(
            fileName = "legacy_note.txt",
            uriString = "note://1234",
            mimeType = "text/plain",
            mediaType = MediaType.NOTE.name,
            fileSizeBytes = 12L,
            noteContent = "Unmigrated plaintext"
        )
        assertEquals("Unmigrated plaintext", legacyItem.unsealedNoteText())
    }

    @Test
    fun `master vault cipher encrypts and decrypts multi-chunk blobs with random access`() {
        val rawPayload = ByteArray(140 * 1024) { idx -> (idx % 251).toByte() } // Spans 3 x 64 KB chunks
        val blobFile = tempFolder.newFile("test_blob.vblob")

        val written = MasterVaultCipher.encryptBytes(rawPayload, blobFile)
        assertEquals(rawPayload.size.toLong(), written)

        val header = MasterVaultCipher.readHeader(blobFile)
        assertEquals(rawPayload.size.toLong(), header?.plaintextLength)

        val fullDecrypted = MasterVaultCipher.decryptToBytes(blobFile)
        assertArrayEquals(rawPayload, fullDecrypted)

        // Verify cross-chunk random-access slice read
        val sliceOffset = 65_000L
        val sliceLen = 2_000
        val sliceBuf = ByteArray(sliceLen)
        val n = MasterVaultCipher.readSlice(blobFile, sliceOffset, sliceBuf, 0, sliceLen)
        assertEquals(sliceLen, n)
        assertArrayEquals(
            rawPayload.copyOfRange(sliceOffset.toInt(), sliceOffset.toInt() + sliceLen),
            sliceBuf
        )
    }

    @Test
    fun `vbk3 header wrap and chunked archive stream verify passphrase and detect tampering`() {
        val rawDek = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val dek = SecretKeySpec(rawDek, "AES")
        val aad = "VBK3".toByteArray(Charsets.UTF_8)

        // Build sample ZIP archive payload spanning >64 KB
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("""{"version":3,"notes":"sealed"}""".toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("blobs/sample.bin"))
                zos.write(ByteArray(85 * 1024) { (it % 199).toByte() })
                zos.closeEntry()
            }
            baos.toByteArray()
        }

        val archiveBytes = ByteArrayOutputStream().use { out ->
            BackupManager.sealV3Header("VaultPass#2026".toCharArray(), dek, out, iterations = 12_000)
            MasterVaultCipher.writeChunkedStream(ByteArrayInputStream(zipBytes), out, dek, aad)
            out.toByteArray()
        }

        assertEquals(BackupFormat.V3_PORTABLE_VAULTPACK, BackupManager.detectFormat(archiveBytes))
        assertTrue(BackupManager.isEncryptedArchiveHeader(archiveBytes))

        // Wrong passphrase throws AEADBadTagException
        try {
            BackupManager.unsealV3Header(ByteArrayInputStream(archiveBytes), "WrongPass!".toCharArray())
            fail("Expected AEADBadTagException for wrong passphrase")
        } catch (_: AEADBadTagException) {
            // expected
        }

        // Correct passphrase unlocks wrapped DEK and restores exact ZIP entries
        val restoredZipBytes = ByteArrayOutputStream().use { restoredZipOut ->
            ByteArrayInputStream(archiveBytes).use { input ->
                val unwrappedDek = BackupManager.unsealV3Header(input, "VaultPass#2026".toCharArray())
                assertArrayEquals(rawDek, unwrappedDek.encoded)
                MasterVaultCipher.readChunkedStream(input, restoredZipOut, unwrappedDek, aad)
            }
            restoredZipOut.toByteArray()
        }
        assertArrayEquals(zipBytes, restoredZipBytes)

        // Inspect restored ZIP entries
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(restoredZipBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                names.add(e.name)
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        assertEquals(listOf("manifest.json", "blobs/sample.bin"), names)

        // Also check VBK2 seal/unseal round-trip & V1 detection
        val v2 = BackupManager.sealWithPassphrase("hello vault".toByteArray(), "Pass!".toCharArray(), iterations = 12_000)
        assertEquals(BackupFormat.V2_ENCRYPTED_METADATA, BackupManager.detectFormat(v2))
        assertArrayEquals("hello vault".toByteArray(), BackupManager.unsealWithPassphrase(v2, "Pass!".toCharArray()))
        assertEquals(BackupFormat.V1_LEGACY_GZIP, BackupManager.detectFormat(byteArrayOf(0x1f, 0x8b.toByte(), 0x08, 0x00)))
    }

    @Test
    fun `secret wallet crypto and password health analyzer patterns validate cleanly`() {
        val secret = "T0p\$ecretPassPhrase!2026"
        val sealed = SecretWalletCrypto.seal(secret)
        assertTrue(sealed.startsWith("v1:"))
        assertEquals(secret, SecretWalletCrypto.unseal(sealed))

        val strong = SecretWalletCrypto.generatePassword(length = 20)
        assertEquals(20, strong.length)
        assertEquals(PasswordStrength.ULTRA, SecretWalletCrypto.evaluateStrength(strong))
        assertEquals(PasswordStrength.WEAK, SecretWalletCrypto.evaluateStrength("12345"))

        assertTrue(WalletHealthAnalyzer.isPredictablePattern("111111"))
        assertTrue(WalletHealthAnalyzer.isPredictablePattern("myPassword2026"))
        assertTrue(WalletHealthAnalyzer.isPredictablePattern("qwertyuiop"))
        assertFalse(WalletHealthAnalyzer.isPredictablePattern(strong))

        // Note: on raw JVM without Android org.json stubbing, SecretWalletPayload uses standard getters
        val rawPayload = SecretWalletPayload(primarySecret = "password123", totpSecret = "")
        assertEquals("password123", rawPayload.primarySecret)
        assertEquals(WalletCategory.LOGIN, WalletCategory.fromId("LOGIN"))
        assertEquals(0, WalletHealthAnalyzer.analyze(emptyList<SecretWalletEntry>()).totalChecked)
        assertEquals(100, WalletHealthAnalyzer.analyze(emptyList<SecretWalletEntry>()).scorePercent)
    }

    @Test
    fun `vault media fts metadata entity excludes sensitive note body field`() {
        val fieldNames = VaultMediaFts::class.java.declaredFields.map { it.name }.toSet()
        assertTrue(fieldNames.contains("fileName"))
        assertTrue(fieldNames.contains("folderName"))
        assertTrue(fieldNames.contains("tagsCsv"))
        assertFalse("FTS4 entity must exclude noteContent", fieldNames.contains("noteContent"))
    }

    @Test
    fun `qr decoder yuv plane handles blank and undersized frames gracefully`() {
        assertNull(QrCodeDecoder.decodeYuvPlane(ByteArray(0), 640, 480, 640))
        assertNull(QrCodeDecoder.decodeYuvPlane(ByteArray(100), 10, 10, 10))
        assertNull(QrCodeDecoder.decodeYuvPlane(ByteArray(320 * 240) { 0x7F }, 320, 240, 320))
    }
}
