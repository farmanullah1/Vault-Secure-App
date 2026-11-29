package com.example

import com.example.data.backup.BackupData
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import com.example.data.model.SecurityAuditEventEntity
import com.example.security.OtpMigrationParser
import com.example.security.QrReedSolomon
import com.example.ui.player.EqPreset
import com.example.ui.player.PlayerEqualizerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.Base64

class Cycle2UpgradesTest {

    @Test
    fun `otp migration parser decodes protobuf batch totp entries and skips hotp`() {
        fun varint(value: Long): ByteArray {
            val out = ByteArrayOutputStream()
            var v = value
            while (true) {
                if ((v and 0x7FL.inv()) == 0L) {
                    out.write(v.toInt())
                    return out.toByteArray()
                } else {
                    out.write(((v.toInt() and 0x7F) or 0x80))
                    v = v ushr 7
                }
            }
        }

        fun lengthDelimited(fieldNum: Int, bytes: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(varint(((fieldNum shl 3) or 2).toLong()))
            out.write(varint(bytes.size.toLong()))
            out.write(bytes)
            return out.toByteArray()
        }

        fun varintField(fieldNum: Int, value: Long): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(varint((fieldNum shl 3).toLong()))
            out.write(varint(value))
            return out.toByteArray()
        }

        // Entry 1: TOTP SHA256 8 digits
        val secret1 = byteArrayOf(0x48, 0x65, 0x6c, 0x6c, 0x6f, 0x21, 0x3a, 0x7f, 0x10, 0x20)
        val entry1 = ByteArrayOutputStream().apply {
            write(lengthDelimited(1, secret1))
            write(lengthDelimited(2, "Proton:alice@proton.me".toByteArray()))
            write(lengthDelimited(3, "Proton".toByteArray()))
            write(varintField(4, 2L)) // SHA256
            write(varintField(5, 2L)) // 8 digits
            write(varintField(6, 2L)) // TOTP
        }.toByteArray()

        // Entry 2: HOTP (type == 1) -> should be skipped
        val entry2 = ByteArrayOutputStream().apply {
            write(lengthDelimited(1, secret1))
            write(lengthDelimited(2, "LegacyToken".toByteArray()))
            write(varintField(6, 1L)) // HOTP
        }.toByteArray()

        val payload = ByteArrayOutputStream().apply {
            write(lengthDelimited(1, entry1))
            write(lengthDelimited(1, entry2))
        }.toByteArray()

        val b64 = Base64.getEncoder().encodeToString(payload)
        val uri = "otpauth-migration://offline?data=${URLEncoder.encode(b64, "UTF-8")}"

        assertTrue(OtpMigrationParser.isMigrationUri(uri))
        assertFalse(OtpMigrationParser.isMigrationUri("otpauth://totp/Test?secret=JBSWY3DPEHPK3PXP"))

        val parsed = OtpMigrationParser.parseUri(uri)
        assertEquals(1, parsed.size)
        val first = parsed.first()
        assertEquals("Proton", first.issuer)
        assertEquals("alice@proton.me", first.accountLabel)
        assertEquals("SHA256", first.algorithm)
        assertEquals(8, first.digits)
        assertEquals(OtpMigrationParser.encodeBase32(secret1), first.secretBase32)
    }

    @Test
    fun `player equalizer manager presets and band levels update state deterministically`() {
        val eq = PlayerEqualizerManager()
        assertEquals(EqPreset.FLAT, eq.currentState.preset)
        assertFalse(eq.currentState.loudnessBoostEnabled)

        val bassState = eq.selectPreset(EqPreset.BASS_BOOST)
        assertEquals(EqPreset.BASS_BOOST, bassState.preset)
        assertTrue(bassState.loudnessBoostEnabled)
        assertEquals(0.85f, bassState.bandNormalized[0], 0.001f)

        val clamped = eq.setBandLevel(2, 4.5f)
        assertEquals(1.0f, clamped.bandNormalized[2], 0.001f)

        val disconnected = eq.disableBoostOnDisconnect()
        assertFalse(disconnected.loudnessBoostEnabled)
    }

    @Test
    fun `qr reed solomon zero syndrome codeword validates cleanly`() {
        val data = IntArray(19) { 0 }
        assertTrue(QrReedSolomon.correct(data, ecCount = 4))
    }

    @Test
    fun `playback memory speed range and media bookmark entity defaults hold`() {
        val mem = PlaybackMemoryEntity(
            mediaId = 42L,
            positionMs = 15_000L,
            durationMs = 120_000L,
            finished = false,
            speed = 1.5f,
            aspectMode = 1,
            loopMode = 2
        )
        assertEquals(15_000L, ResumePolicy.resumePosition(mem, 120_000L))
        assertEquals(1.5f, mem.speed, 0.001f)

        val bm = MediaBookmarkEntity(mediaId = 42L, positionMs = 15_000L, label = "Chorus")
        assertEquals(42L, bm.mediaId)
        assertEquals("Chorus", bm.label)

        val audit = SecurityAuditEventEntity(
            category = AuditCategory.BACKUP.id,
            severity = AuditSeverity.WARNING.id,
            title = "Exported archive"
        )
        assertEquals(AuditCategory.BACKUP.id, audit.category)
    }

    @Test
    fun `backup data models and invalid migration uri fail safe cleanly`() {
        val data = BackupData(
            version = 3,
            createdAt = 1700000000L,
            favorites = listOf("a.jpg"),
            folders = listOf("Private")
        )
        assertEquals(3, data.version)
        assertEquals(1, data.favorites.size)
        assertNull(OtpMigrationParser.parseUri("invalid://url").firstOrNull())
    }
}
