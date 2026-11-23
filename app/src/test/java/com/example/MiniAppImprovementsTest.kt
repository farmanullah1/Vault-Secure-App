package com.example

import android.content.Context
import androidx.room.Room
import com.example.data.db.VaultDatabase
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.data.prefs.MiniAppStateStore
import com.example.data.prefs.SavedCalcHistoryEntry
import com.example.data.prefs.SavedClockAlarm
import com.example.data.prefs.SavedDecoyNote
import com.example.data.prefs.SavedWeatherCity
import com.example.security.BrowserAdBlocker
import com.example.security.PinSecurityManager
import com.example.security.TotpGenerator
import com.example.ui.util.CalculatorEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiniAppImprovementsTest {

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
    fun `totp generator matches rfc 6238 vector and parses otpauth uris`() {
        // RFC 6238 ASCII "12345678901234567890" -> Base32 "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        // At t = 59s, SHA1 8-digit TOTP is 94287082 => 6-digit is 287082
        val state = TotpGenerator.generate("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", timeMillis = 59_000L)
        assertNotNull(state)
        assertEquals("287082", state!!.code)
        assertEquals("287 082", state.formattedCode)
        assertEquals(1, state.remainingSeconds)

        val parsed = TotpGenerator.parseInput(
            "otpauth://totp/Vault:alice@example.com?secret=JBSWY3DPEHPK3PXP&issuer=GitHub&algorithm=SHA1&digits=6&period=30"
        )
        assertNotNull(parsed)
        assertEquals("JBSWY3DPEHPK3PXP", parsed!!.secretBase32)
        assertEquals("GitHub", parsed.issuer)
        assertEquals("alice@example.com", parsed.accountLabel)
        assertEquals(6, parsed.digits)
        assertEquals(30, parsed.periodSeconds)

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
    fun `mini app state store persists all mini apps and recovers from corrupt json`() {
        val ctx = RuntimeEnvironment.getApplication()
        val store = MiniAppStateStore(ctx)

        val customAlarms = listOf(SavedClockAlarm(10, 5, 45, "Gym", "Mon, Wed", true))
        store.saveClockAlarms(customAlarms)
        assertEquals(customAlarms, store.getClockAlarms())

        val notes = listOf(SavedDecoyNote(99L, "Checklist", "Buy milk", "Today", "Personal", isPinned = true))
        store.saveDecoyNotes(notes)
        assertEquals(notes, store.getDecoyNotes())

        val history = listOf(SavedCalcHistoryEntry(1L, "5×5", "25"))
        store.saveCalcHistory(history)
        assertEquals("25", store.getCalcHistory().first().result)

        val city = SavedWeatherCity("Zurich", "CH", 16, "Crisp", 18, 9, 50, 12, 18, "Low (2)")
        store.addCustomWeatherCity(city)
        assertTrue(store.getCustomWeatherCities().any { it.name == "Zurich" })

        store.saveAudioQueueIds(listOf(101L, 102L, 103L))
        assertEquals(listOf(101L, 102L, 103L), store.getAudioQueueIds())

        store.saveDocumentBookmarks(7L, setOf(1, 5, 12))
        assertEquals(setOf(1, 5, 12), store.getDocumentBookmarks(7L))

        store.savePdfPageNote(7L, 2, "Review signature line")
        assertEquals("Review signature line", store.getPdfPageNotes(7L)[2])

        store.isBrowserSaveTabsEnabled = true
        store.saveBrowserTabs(listOf("Wiki" to "https://en.wikipedia.org"))
        assertEquals(1, store.getSavedBrowserTabs().size)

        store.isBrowserSaveTabsEnabled = false
        assertTrue(store.getSavedBrowserTabs().isEmpty())

        // Corrupt JSON recovery
        ctx.getSharedPreferences("vault_miniapp_state_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("decoy_notes_v1", "{bad_json!!")
            .putString("clock_alarms_v1", "[corrupt")
            .apply()
        assertTrue(store.getDecoyNotes().isNotEmpty())
        assertTrue(store.getClockAlarms().isNotEmpty())
    }

    @Test
    fun `secret wallet payload seals totp secret and security prefs clamp ranges`() {
        val sealed = SecretWalletEntry.createSealed(
            title = "GitHub",
            category = WalletCategory.LOGIN,
            usernameOrHint = "alice",
            payload = SecretWalletPayload(
                primarySecret = "S3cur3P@ss!",
                websiteOrIssuer = "https://github.com",
                totpSecret = "JBSWY3DPEHPK3PXP"
            )
        )
        val unsealed = sealed.unsealPayload()
        assertEquals("S3cur3P@ss!", unsealed.primarySecret)
        assertEquals("https://github.com", unsealed.websiteOrIssuer)
        assertEquals("JBSWY3DPEHPK3PXP", unsealed.totpSecret)

        val sec = PinSecurityManager(RuntimeEnvironment.getApplication())
        sec.shakeSensitivityLevel = 99
        assertEquals(2, sec.shakeSensitivityLevel)
        sec.clipboardClearSeconds = 45
        assertEquals(45, sec.clipboardClearSeconds)
    }

    @Test
    fun `room browser bookmark dao supports insert query and deleteByUrl`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            VaultDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val dao = db.browserBookmarkDao()
            dao.insert(BrowserBookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com"))
            dao.insert(BrowserBookmarkEntity(title = "Wikipedia", url = "https://en.wikipedia.org"))

            val list = dao.getAllBookmarks().first()
            assertEquals(2, list.size)

            dao.deleteByUrl("https://duckduckgo.com")
            val after = dao.getAllBookmarks().first()
            assertEquals(1, after.size)
            assertEquals("Wikipedia", after.first().title)
        } finally {
            db.close()
        }
    }
}
