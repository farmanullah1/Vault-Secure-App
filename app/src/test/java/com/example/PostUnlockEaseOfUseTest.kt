package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.security.VaultCustomizationRules
import com.example.security.VaultCustomizationState
import com.example.security.VaultCustomizationStore
import com.example.ui.components.Popup
import com.example.ui.components.TransientMessenger
import com.example.ui.screens.settings.SIMPLE_MODE_SETTINGS_CATEGORIES
import com.example.ui.screens.settings.SettingsHubCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PostUnlockEaseOfUseTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        VaultCustomizationStore.install(app)
        VaultCustomizationStore.resetAll()
    }

    @Test
    fun resolveUnlockTabKey_respectsResumeToggleAndDecoyIsolation() {
        val state = VaultCustomizationState(
            landingTabKey = "ALBUMS",
            resumeLastTabEnabled = true,
            lastPrimaryTabKey = "FILES"
        )
        assertEquals("FILES", VaultCustomizationRules.resolveUnlockTabKey(state, isDecoy = false))
        assertEquals("ALL", VaultCustomizationRules.resolveUnlockTabKey(state, isDecoy = true))

        val disabled = state.copy(resumeLastTabEnabled = false)
        assertEquals("ALBUMS", VaultCustomizationRules.resolveUnlockTabKey(disabled, isDecoy = false))
    }

    @Test
    fun sanitizePrimaryTabKey_normalizesVideosAndRejectsNonPrimaryOrHidden() {
        assertEquals("PHOTOS", VaultCustomizationRules.sanitizePrimaryTabKey("VIDEOS", emptySet()))
        assertEquals("ALL", VaultCustomizationRules.sanitizePrimaryTabKey("SETTINGS", emptySet()))
        assertEquals("ALL", VaultCustomizationRules.sanitizePrimaryTabKey("TRASH", emptySet()))
        assertEquals("ALL", VaultCustomizationRules.sanitizePrimaryTabKey("FILES", setOf("FILES")))
        assertEquals("ALBUMS", VaultCustomizationRules.sanitizePrimaryTabKey("ALBUMS", emptySet()))
    }

    @Test
    fun store_persistsSimpleModeAndResumeLastTab() {
        VaultCustomizationStore.update {
            it.copy(isSimpleMode = true, resumeLastTabEnabled = true)
        }
        VaultCustomizationStore.recordLastPrimaryTab("PHOTOS")

        // Re-install from SharedPreferences to verify durability
        VaultCustomizationStore.install(app)
        val reloaded = VaultCustomizationStore.current
        assertTrue(reloaded.isSimpleMode)
        assertTrue(reloaded.resumeLastTabEnabled)
        assertEquals("PHOTOS", reloaded.lastPrimaryTabKey)
    }

    @Test
    fun simpleModeCategories_keepEssentialsAndHidePowerSections() {
        assertTrue(SettingsHubCategory.SECURITY in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertTrue(SettingsHubCategory.BACKUP in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertTrue(SettingsHubCategory.APPEARANCE in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertTrue(SettingsHubCategory.LANGUAGE in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertTrue(SettingsHubCategory.ABOUT in SIMPLE_MODE_SETTINGS_CATEGORIES)

        assertFalse(SettingsHubCategory.FAR_GALLERY in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertFalse(SettingsHubCategory.BROWSER in SIMPLE_MODE_SETTINGS_CATEGORIES)
        assertFalse(SettingsHubCategory.PLAYBACK in SIMPLE_MODE_SETTINGS_CATEGORIES)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun transientMessenger_emitsUndoActionAndInvokesCallback() = runTest {
        val messenger = TransientMessenger()
        var received: Popup? = null
        var undone = false
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            received = messenger.events.first()
        }
        messenger.show(text = "Moved to Recycle Bin", actionLabel = "Undo") {
            undone = true
        }
        job.join()

        assertEquals("Moved to Recycle Bin", received?.text)
        assertEquals("Undo", received?.actionLabel)
        received?.onAction?.invoke()
        assertTrue(undone)
    }

    @Test
    fun stringResources_resolveNewEaseOfUseStrings() {
        assertTrue(app.getString(R.string.ux_mode_simple).isNotBlank())
        assertTrue(app.getString(R.string.ux_mode_advanced).isNotBlank())
        assertTrue(app.getString(R.string.home_storage_title).isNotBlank())
        assertTrue(app.getString(R.string.quick_add_title).isNotBlank())
        assertTrue(app.getString(R.string.pin_len_option_fmt, 6).contains("6"))
        assertTrue(app.getString(R.string.home_status_summary_fmt, "Dark", 4).contains("4"))
    }
}
