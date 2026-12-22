package com.example.security

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.MainActivity
import com.example.VaultApplication
import com.example.core.PreUnlockCrashSpool
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.KeyStoreException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeystoreStrictSecurityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        SecurityTestHooks.resetForTest()
        PreUnlockCrashSpool.clearInMemoryQueue()
        VaultDatabase.resetInstance()
    }

    @After
    fun tearDown() {
        SecurityTestHooks.resetForTest()
        PreUnlockCrashSpool.clearInMemoryQueue()
        VaultDatabase.resetInstance()
    }

    @Test
    fun `release mode throwing keystore throws VaultCryptoException without fallback key`() {
        val sealedValidText = MasterVaultCipher.sealText("sensitive note payload")
        val sealedValidWallet = SecretWalletCrypto.seal("wallet-secret-123")
        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("Simulated AndroidKeyStore failure in Release")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = true,
            provider = failingProvider
        ) {
            assertFalse(SecurityTestHooks.isKeystoreFallbackAllowed())

            val masterEx = assertThrows(VaultCryptoException::class.java) {
                MasterVaultCipher.sealText("secret")
            }
            assertEquals(VaultCryptoException.DEFAULT_MESSAGE, masterEx.message)

            assertThrows(VaultCryptoException::class.java) {
                MasterVaultCipher.unsealText(sealedValidText)
            }
            assertThrows(VaultCryptoException::class.java) {
                MasterVaultCipher.ensureKeyAvailable()
            }

            val ctx = ApplicationProvider.getApplicationContext<VaultApplication>()
            val blob = File(ctx.cacheDir, "release_fail_blob.vblob")
            assertThrows(VaultCryptoException::class.java) {
                MasterVaultCipher.encryptBytes(byteArrayOf(1, 2, 3), blob)
            }
            blob.delete()

            val walletEx = assertThrows(VaultCryptoException::class.java) {
                SecretWalletCrypto.seal("secret")
            }
            assertEquals(VaultCryptoException.DEFAULT_MESSAGE, walletEx.message)

            assertThrows(VaultCryptoException::class.java) {
                SecretWalletCrypto.unseal(sealedValidWallet)
            }
            assertThrows(VaultCryptoException::class.java) {
                SecretWalletCrypto.ensureKeyAvailable()
            }
        }
    }

    @Test
    fun `debug test mode explicitly allows deterministic fallback when keystore throws`() {
        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("No AndroidKeyStore in unit test")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = false,
            provider = failingProvider
        ) {
            assertTrue(SecurityTestHooks.isKeystoreFallbackAllowed())
            val sealed = MasterVaultCipher.sealText("debug test secret")
            assertTrue(MasterVaultCipher.isSealedText(sealed))
            assertEquals("debug test secret", MasterVaultCipher.unsealText(sealed))

            val walletSealed = SecretWalletCrypto.seal("wallet test")
            assertEquals("wallet test", SecretWalletCrypto.unseal(walletSealed))
        }
    }

    @Test
    fun `release keystore failure blocks unlockVault displays retry banner and unlocks on retry`() {
        val activity = composeRule.activity
        val vm = ViewModelProvider(activity)[VaultViewModel::class.java]
        composeRule.runOnUiThread {
            vm.securityManager.isFirstTimeSetupDone = true
            vm.navigateTo(Screen.PinEntry)
        }
        composeRule.waitForIdle()

        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("Hardware Keystore locked")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = true,
            provider = failingProvider
        ) {
            composeRule.runOnUiThread { vm.unlockVault(isDecoy = false) }
            composeRule.waitForIdle()

            assertFalse(vm.isUnlocked.value)
            assertEquals(Screen.PinEntry, vm.currentScreen.value)
            val banner = vm.errorBanner.value
            assertNotNull(banner)
            assertEquals("Keystore Unavailable", banner?.title)
            assertEquals(ErrorCategory.SECURITY, banner?.category)
            assertTrue(banner?.canRetry == true)

            composeRule.onNodeWithTag("vault_error_banner").assertExists()
            composeRule.onNodeWithText("Keystore Unavailable").assertExists()
            composeRule.onNodeWithTag("error_retry_button").assertExists()
        }

        // Now keystore recovers in normal mode -> clicking Retry completes unlock
        composeRule.onNodeWithTag("error_retry_button").performClick()
        composeRule.waitForIdle()

        assertTrue(vm.isUnlocked.value)
        assertEquals(Screen.VaultMain, vm.currentScreen.value)
        assertNull(vm.errorBanner.value)
    }
}
