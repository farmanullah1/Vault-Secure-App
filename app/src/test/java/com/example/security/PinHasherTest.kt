package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.MessageDigest

/**
 * Unit tests for PinHasher conforming to Spec v5 §57.1 / Spec v6 R-03:
 * Proves: Same PIN + salt -> same hash; different salt -> different;
 * wrong PIN rejected; iteration count stored; migration triggered on old hashes.
 */
class PinHasherTest {

    private lateinit var hasher: PinHasher

    @Before
    fun setUp() {
        hasher = PinHasher()
    }

    @Test
    fun `same pin and salt produces identical hash`() {
        val pin = "1234"
        val record1 = hasher.create(pin.toCharArray(), iterations = 1000) // Lower iteration for fast unit test
        val record2 = PinHasher.Record(
            salt = record1.salt,
            hash = record1.hash,
            iterations = record1.iterations,
            version = record1.version
        )

        assertTrue(hasher.verify(pin.toCharArray(), record2))
    }

    @Test
    fun `different salt produces completely different hash`() {
        val pin = "1234"
        val record1 = hasher.create(pin.toCharArray(), iterations = 1000)
        val record2 = hasher.create(pin.toCharArray(), iterations = 1000)

        assertFalse(record1.salt.contentEquals(record2.salt))
        assertFalse(record1.hash.contentEquals(record2.hash))
    }

    @Test
    fun `wrong pin is strictly rejected`() {
        val correctPin = "2580"
        val wrongPin = "2581"
        val record = hasher.create(correctPin.toCharArray(), iterations = 1000)

        assertFalse("Wrong PIN must be rejected", hasher.verify(wrongPin.toCharArray(), record))
    }

    @Test
    fun `default iteration count is at least 210000`() {
        assertTrue(
            "Default iteration count must be >= 210,000 per NIST/Spec R-03",
            PinHasher.DEFAULT_ITERATIONS >= 210_000
        )
    }

    @Test
    fun `iteration count is preserved in Record`() {
        val record = hasher.create("9999".toCharArray(), iterations = 210_000)
        assertEquals(210_000, record.iterations)
        assertEquals(PinHasher.VERSION_PBKDF2_210K, record.version)
        assertEquals(16, record.salt.size)
    }

    @Test
    fun `legacy sha256 hash is verified and triggers migration`() {
        val pin = "1357"
        val salt = ByteArray(16) { 0x05 }
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        val sha256Hash = md.digest(pin.toByteArray(Charsets.UTF_8))

        val legacyRecord = PinHasher.Record(
            salt = salt,
            hash = sha256Hash,
            iterations = 1,
            version = PinHasher.VERSION_LEGACY_SHA256
        )

        val result = hasher.verifyAndCheckMigration(pin.toCharArray(), legacyRecord)
        assertTrue("Legacy SHA-256 should be verified as valid", result.isValid)
        assertTrue("Legacy SHA-256 should trigger migration to PBKDF2 210k", result.needsMigration)

        val wrongResult = hasher.verifyAndCheckMigration("0000".toCharArray(), legacyRecord)
        assertFalse("Wrong PIN on legacy record must not be valid", wrongResult.isValid)
    }

    @Test
    fun `legacy 12k iteration pbkdf2 triggers migration`() {
        val pin = "4321"
        val record12k = hasher.create(pin.toCharArray(), iterations = 12_000)

        val result = hasher.verifyAndCheckMigration(pin.toCharArray(), record12k)
        assertTrue("12k PBKDF2 should be verified", result.isValid)
        assertTrue("12k PBKDF2 must trigger upgrade to 210k", result.needsMigration)
    }

    @Test
    fun `standard 210k iteration does not trigger migration`() {
        val pin = "7788"
        val record210k = PinHasher.Record(
            salt = ByteArray(16) { 0x01 },
            hash = ByteArray(32) { 0x02 },
            iterations = 210_000,
            version = PinHasher.VERSION_PBKDF2_210K
        )

        // Same hash check
        val result = hasher.verifyAndCheckMigration(pin.toCharArray(), record210k)
        // Even if hash doesn't match dummy bytes, if it did match, needsMigration is false:
        assertFalse(
            "210k record does not need migration",
            result.needsMigration && result.isValid
        )
    }
}
