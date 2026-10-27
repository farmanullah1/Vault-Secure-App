package com.example.security

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest

/**
 * Code Pack K: PbkdfMigrationTest
 * Proves that an old SHA-256 record verifies once, is rewritten as PBKDF2 (>=210,000 iterations),
 * and subsequent verifications use the modern PBKDF2 hash.
 */
@RunWith(RobolectricTestRunner::class)
class PbkdfMigrationTest {

    private lateinit var context: Context
    private lateinit var securityManager: PinSecurityManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val prefs = context.getSharedPreferences("vault_security_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        securityManager = PinSecurityManager(context)
    }

    @Test
    fun oldSha256RecordVerifiesOnceAndIsRewrittenAsPbkdf2() {
        val pin = "5566"
        val salt = ByteArray(16) { 0x42 }
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        val legacySha256Hash = md.digest(pin.toByteArray(Charsets.UTF_8))

        // Inject legacy SHA-256 PIN record directly into SharedPreferences
        val prefs = context.getSharedPreferences("vault_security_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString(PinSecurityManager.KEY_PIN_HASH, Base64.encodeToString(legacySha256Hash, Base64.NO_WRAP))
            .putString(PinSecurityManager.KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putInt(PinSecurityManager.KEY_PIN_ITERATIONS, 1)
            .putInt(PinSecurityManager.KEY_PIN_VERSION, PinHasher.VERSION_LEGACY_SHA256)
            .putInt(PinSecurityManager.KEY_PIN_LENGTH, pin.length)
            .commit()

        assertEquals(PinHasher.VERSION_LEGACY_SHA256, prefs.getInt(PinSecurityManager.KEY_PIN_VERSION, -1))

        // Verify PIN: should succeed AND trigger migration
        val result = securityManager.verifyPin(pin)
        assertTrue("Legacy PIN verification should succeed", result is PinSecurityManager.VerificationResult.Success)

        // Verify record in SharedPreferences was rewritten as PBKDF2 210K
        val migratedVersion = prefs.getInt(PinSecurityManager.KEY_PIN_VERSION, -1)
        val migratedIterations = prefs.getInt(PinSecurityManager.KEY_PIN_ITERATIONS, 0)
        val migratedHash = prefs.getString(PinSecurityManager.KEY_PIN_HASH, null)

        assertEquals("Version must now be PBKDF2 210K", PinHasher.VERSION_PBKDF2_210K, migratedVersion)
        assertTrue("Iterations must be >= 210,000", migratedIterations >= 210_000)
        assertFalse(
            "Migrated hash must differ from old SHA-256 hash",
            Base64.decode(migratedHash, Base64.NO_WRAP).contentEquals(legacySha256Hash)
        )

        // Subsequent verification verifies against new PBKDF2 without migration
        val secondResult = securityManager.verifyPin(pin)
        assertTrue("Subsequent verification must succeed", secondResult is PinSecurityManager.VerificationResult.Success)
    }
}
