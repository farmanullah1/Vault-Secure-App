package com.example

import androidx.compose.ui.graphics.Color
import androidx.room.Room
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.security.DisguiseMode
import com.example.security.PasswordStrength
import com.example.security.PinSecurityManager
import com.example.security.SecretWalletCrypto
import com.example.ui.screens.ParsedNoteLine
import com.example.ui.screens.parseMarkdownLines
import com.example.ui.screens.toggleChecklistLine
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DARK_SCHEDULE_PRESETS
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.buildVaultColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class VaultSuiteUpgradesTest {

    @Test
    fun `secret wallet crypto seals unseals generates and rates passwords`() {
        val secret = "T0p\$ecretPassPhrase!2026"
        val sealed = SecretWalletCrypto.seal(secret)
        assertTrue(sealed.startsWith("v1:"))
        assertNotEquals(secret, sealed)
        assertEquals(secret, SecretWalletCrypto.unseal(sealed))
        assertEquals("", SecretWalletCrypto.seal(""))
        assertEquals("", SecretWalletCrypto.unseal(""))

        val generated = SecretWalletCrypto.generatePassword(
            length = 20,
            includeUppercase = true,
            includeDigits = true,
            includeSymbols = true
        )
        assertEquals(20, generated.length)
        assertTrue(generated.any { it.isLowerCase() })
        assertTrue(generated.any { it.isUpperCase() })
        assertTrue(generated.any { it.isDigit() })
        assertEquals(PasswordStrength.ULTRA, SecretWalletCrypto.evaluateStrength(generated))
        assertEquals(PasswordStrength.WEAK, SecretWalletCrypto.evaluateStrength("1234"))

        val entry = SecretWalletEntry.createSealed(
            title = "Proton Mail",
            category = WalletCategory.LOGIN,
            usernameOrHint = "alice@proton.me",
            payload = SecretWalletPayload(
                primarySecret = "pass-123",
                websiteOrIssuer = "https://proton.me",
                notes = "Recovery codes saved"
            ),
            isFavorite = true
        )
        val restored = entry.unsealPayload()
        assertEquals("pass-123", restored.primarySecret)
        assertEquals("https://proton.me", restored.websiteOrIssuer)
        assertEquals("Recovery codes saved", restored.notes)
    }

    @Test
    fun `markdown parser handles headers checklists bullets dividers and toggling`() {
        val sample = """
            # Vault Plan
            ## Subheading
            - [ ] Verify backup
            - [x] Update passcode
            - Keep offline
            ---
            Plain paragraph
        """.trimIndent()

        val parsed = parseMarkdownLines(sample)
        assertEquals(7, parsed.size)
        assertEquals(ParsedNoteLine.Kind.H1, parsed[0].kind)
        assertEquals("Vault Plan", parsed[0].text)
        assertEquals(ParsedNoteLine.Kind.H2, parsed[1].kind)
        assertEquals("Subheading", parsed[1].text)
        assertEquals(ParsedNoteLine.Kind.CHECKBOX, parsed[2].kind)
        assertFalse(parsed[2].checked)
        assertEquals("Verify backup", parsed[2].text)
        assertEquals(ParsedNoteLine.Kind.CHECKBOX, parsed[3].kind)
        assertTrue(parsed[3].checked)
        assertEquals(ParsedNoteLine.Kind.BULLET, parsed[4].kind)
        assertEquals(ParsedNoteLine.Kind.DIVIDER, parsed[5].kind)
        assertEquals(ParsedNoteLine.Kind.BODY, parsed[6].kind)

        val checked = toggleChecklistLine(sample, 2)
        val parsedAfter = parseMarkdownLines(checked)
        assertTrue(parsedAfter[2].checked)

        val unchecked = toggleChecklistLine(checked, 2)
        val parsedRestored = parseMarkdownLines(unchecked)
        assertFalse(parsedRestored[2].checked)
    }

    @Test
    fun `room v10 supports custom albums secret wallet and user tags filtering`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            db.albumDao().upsert(
                VaultAlbumEntity(
                    folderName = "Passports",
                    iconKey = "wallet",
                    accentHex = 0xFF6366F1L,
                    isPinned = true
                )
            )
            val album = db.albumDao().getAlbum("Passports")
            assertEquals("wallet", album?.iconKey)
            assertTrue(album?.isPinned == true)

            val sealed = SecretWalletEntry.createSealed(
                title = "Corporate Card",
                category = WalletCategory.CARD,
                usernameOrHint = "•••• 9012",
                payload = SecretWalletPayload(primarySecret = "4111222233339012", secondarySecret = "999")
            )
            db.secretWalletDao().upsert(sealed)
            val walletList = db.secretWalletDao().getAllEntries().first()
            assertEquals(1, walletList.size)
            assertEquals("4111222233339012", walletList.first().unsealPayload().primarySecret)

            val itemId = db.mediaDao().insert(
                VaultMediaItem(
                    fileName = "invoice_march.pdf",
                    uriString = "file:///vault/invoice.pdf",
                    mediaType = MediaType.DOCUMENT.name,
                    mimeType = "application/pdf",
                    fileSizeBytes = 2048L,
                    folderName = "Passports",
                    tagsCsv = "taxes, urgent"
                )
            )
            val loaded = db.mediaDao().getMediaById(itemId)!!
            assertEquals(listOf("taxes", "urgent"), loaded.parsedUserTags())
            assertTrue(SmartTagEngine.extractSmartTags(loaded).contains("taxes"))
            assertTrue(SmartTagEngine.matchesFilter(loaded, "urgent"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `pin security manager persists cycle 3 preferences and extra dim clamps cleanly`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = PinSecurityManager(context)

        manager.oledExtraDimPercent = 0.90f
        assertEquals(0.65f, manager.oledExtraDimPercent, 0.001f)

        manager.oledExtraDimPercent = -0.25f
        assertEquals(0f, manager.oledExtraDimPercent, 0.001f)

        manager.oledExtraDimPercent = 0.42f
        manager.setPerCoverThemePolicyId(DisguiseMode.CALCULATOR, CoverThemePolicy.ALWAYS_LIGHT.id)
        manager.disguiseIconStyleId = DisguiseMode.WEATHER.name
        manager.dashboardGreeting = "Midnight Bunker"
        manager.trashRetentionDays = 14
        manager.dismissCoachTip("tip_wallet")

        val reloaded = PinSecurityManager(context)
        assertEquals(0.42f, reloaded.oledExtraDimPercent, 0.001f)
        assertEquals(CoverThemePolicy.ALWAYS_LIGHT.id, reloaded.getPerCoverThemePolicyId(DisguiseMode.CALCULATOR))
        assertEquals(DisguiseMode.WEATHER.name, reloaded.disguiseIconStyleId)
        assertEquals("Midnight Bunker", reloaded.dashboardGreeting)
        assertEquals(14, reloaded.trashRetentionDays)
        assertTrue(reloaded.dismissedCoachTips.contains("tip_wallet"))

        reloaded.resetCoachTips()
        assertFalse(reloaded.dismissedCoachTips.contains("tip_wallet"))
    }

    @Test
    fun `cycle 3 theme extensions support wallpaper dynamic palette always light and presets`() {
        assertTrue(VaultPalette.WALLPAPER_DYNAMIC.isWallpaperDynamic)
        assertEquals(CoverThemePolicy.ALWAYS_LIGHT, CoverThemePolicy.fromId("always_light"))
        assertTrue(DARK_SCHEDULE_PRESETS.size >= 4)

        val customAccent = Color(0xFFAB47BC)
        val scheme = buildVaultColorScheme(
            isDark = true,
            palette = VaultPalette.WALLPAPER_DYNAMIC,
            dynamicPrimaryAccent = customAccent,
            dynamicSecondaryAccent = customAccent
        )
        assertEquals(customAccent, scheme.accentA)
    }
}
