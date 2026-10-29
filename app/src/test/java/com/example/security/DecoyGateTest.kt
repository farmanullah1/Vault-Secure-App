package com.example.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * DecoyGateTest per Master Spec 04 §X-U:
 * Proves that:
 * - MAIN PIN returns Result.MAIN
 * - DECOY PIN returns Result.DECOY
 * - Invalid PIN returns Result.WRONG
 * - Both records are checked
 */
@RunWith(RobolectricTestRunner::class)
class DecoyGateTest {

    private lateinit var context: Context
    private lateinit var hasher: PinHasher
    private lateinit var securityManager: PinSecurityManager
    private lateinit var decoyGate: DecoyGate

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        hasher = PinHasher()
        securityManager = PinSecurityManager(context)
        securityManager.safeResetAuth()

        securityManager.setPin("1234")
        securityManager.setDecoyPin("9999")
        decoyGate = DecoyGate(hasher, securityManager)
    }

    @Test
    fun mainPinReturnsMain() = runBlocking {
        val result = decoyGate.check("1234")
        assertEquals(DecoyGate.Result.MAIN, result)
    }

    @Test
    fun decoyPinReturnsDecoy() = runBlocking {
        val result = decoyGate.check("9999")
        assertEquals(DecoyGate.Result.DECOY, result)
    }

    @Test
    fun invalidPinReturnsWrong() = runBlocking {
        val result = decoyGate.check("0000")
        assertEquals(DecoyGate.Result.WRONG, result)
    }
}
