package com.example.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.PinSecurityManager
import com.example.viewmodel.VaultViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtrasFeatureTest {

    private lateinit var context: Context
    private lateinit var securityManager: PinSecurityManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        securityManager = PinSecurityManager(context)
        securityManager.safeResetAuth()
        securityManager.isChecklistDismissed = false
    }

    @Test
    fun checklistTracksRealStateAndDismissal() {
        // Initially, PIN not set and checklist not dismissed
        assertFalse(securityManager.isPinSetup)
        assertFalse(securityManager.isChecklistDismissed)

        // Set PIN
        assertTrue(securityManager.setPin("4321"))
        assertTrue(securityManager.isPinSetup)

        // Dismiss checklist
        securityManager.isChecklistDismissed = true
        assertTrue(securityManager.isChecklistDismissed)
    }

    @Test
    fun incognitoModeResetsOnLock() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = VaultViewModel(app)

        assertFalse(viewModel.isIncognito.value)

        // Enable incognito
        viewModel.toggleIncognito()
        assertTrue(viewModel.isIncognito.value)

        // Lock vault resets incognito
        viewModel.lockVault()
        assertFalse("Incognito must reset on lock", viewModel.isIncognito.value)
    }

    @Test
    fun recentSearchesCappedAtEightAndSuppressedInIncognito() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = VaultViewModel(app)
        viewModel.clearRecentSearches()

        // Add 10 searches
        for (i in 1..10) {
            viewModel.addRecentSearch("query $i")
        }

        // Must be capped at 8 and ordered newest first
        val recents = viewModel.recentSearches.value
        assertEquals(8, recents.size)
        assertEquals("query 10", recents.first())
        assertEquals("query 3", recents.last())

        // Clear recents
        viewModel.clearRecentSearches()
        assertTrue(viewModel.recentSearches.value.isEmpty())

        // When Incognito is active, new searches must NOT be recorded
        viewModel.setIncognito(true)
        viewModel.addRecentSearch("secret search")
        assertTrue("Recent searches must not be recorded in Incognito", viewModel.recentSearches.value.isEmpty())
    }
}
