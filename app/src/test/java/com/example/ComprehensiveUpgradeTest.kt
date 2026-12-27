package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupData
import com.example.data.backup.BackupJsonSerializer
import com.example.data.backup.BackupPersonalRecord
import com.example.data.backup.BackupPersonalRecordsSerializer
import com.example.data.db.VaultDatabase
import com.example.data.db.VaultDatabaseMajorMigrations
import com.example.data.model.ExpiryStatus
import com.example.data.model.IdCardKind
import com.example.data.model.JournalChecklistItem
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpiryEvaluator
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.security.EmulatorSecurityPolicy
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.buildVaultTypography
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComprehensiveUpgradeTest {

    @Test
    fun emulatorSecurityPolicy_protectsReleaseAndPhysicalDevices() {
        // Release builds always enforce FLAG_SECURE when user pref is enabled, even on emulators.
        assertTrue(
            EmulatorSecurityPolicy.shouldApplyFlagSecure(
                userPreferenceEnabled = true,
                isDebugBuild = false,
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:16/test-keys",
                model = "sdk_gphone64_x86_64",
                hardware = "ranchu",
                product = "sdk_gphone64_x86_64",
                manufacturer = "Google"
            )
        )
        // Debug builds on real physical devices keep FLAG_SECURE enabled.
        assertTrue(
            EmulatorSecurityPolicy.shouldApplyFlagSecure(
                userPreferenceEnabled = true,
                isDebugBuild = true,
                fingerprint = "google/husky/husky:16/BP2A/release-keys",
                model = "Pixel 8 Pro",
                hardware = "husky",
                product = "husky",
                manufacturer = "Google"
            )
        )
        // Debug builds inside an emulator/streaming VM bypass FLAG_SECURE to prevent black screen.
        assertFalse(
            EmulatorSecurityPolicy.shouldApplyFlagSecure(
                userPreferenceEnabled = true,
                isDebugBuild = true,
                fingerprint = "aosp/cf_x86_64_phone/vsoc_x86_64:16/test-keys",
                model = "Cuttlefish x86_64",
                hardware = "cutf_cvm",
                product = "aosp_cf_x86_64_phone",
                manufacturer = "Google"
            )
        )
        // Disabling the user preference always turns off FLAG_SECURE.
        assertFalse(
            EmulatorSecurityPolicy.shouldApplyFlagSecure(
                userPreferenceEnabled = false,
                isDebugBuild = false,
                fingerprint = "google/husky/husky:16/BP2A/release-keys",
                model = "Pixel 8 Pro",
                hardware = "husky",
                product = "husky",
                manufacturer = "Google"
            )
        )
    }

    @Test
    fun personalRecordEntity_sealsAndUnsealsPayloadWithoutPlaintextLeak() {
        val secretNumber = "PK-987654-XYZ"
        val payload = PersonalRecordPayload(
            notes = "Renewal receipt inside vault",
            journalBody = "Private reflection text",
            mood = "Focused",
            checklist = listOf(
                JournalChecklistItem(id = "c1", text = "Pack passport", isDone = true),
                JournalChecklistItem(id = "c2", text = "Copy visa", isDone = false)
            ),
            idKind = IdCardKind.PASSPORT.id,
            documentNumber = secretNumber,
            holderName = "Ayesha Khan",
            issuer = "Immigration Office",
            issueEpochDay = 19_000L,
            phones = listOf("+92 300 0000001"),
            emails = listOf("private@example.invalid"),
            address = "Block B, Offline City",
            organization = "Personal"
        )

        val sealed = PersonalRecordEntity.createSealed(
            recordType = PersonalRecordType.ID_CARD,
            title = "Main Passport",
            subtitleOrHint = "Travel",
            tagsCsv = "travel,id",
            expiryEpochDay = 22_000L,
            isPinned = true,
            payload = payload
        )

        assertTrue(sealed.sealedPayload.isNotBlank())
        assertFalse("Plaintext document number must never appear in sealedPayload", sealed.sealedPayload.contains(secretNumber))
        assertFalse("Plaintext phone must never appear in sealedPayload", sealed.sealedPayload.contains("+92 300 0000001"))

        val roundTripped = sealed.unsealPayload()
        assertEquals(secretNumber, roundTripped.documentNumber)
        assertEquals(IdCardKind.PASSPORT.id, roundTripped.idKind)
        assertEquals("Ayesha Khan", roundTripped.holderName)
        assertEquals(19_000L, roundTripped.issueEpochDay)
        assertEquals(2, roundTripped.checklist.size)
        assertTrue(roundTripped.checklist[0].isDone)
        assertFalse(roundTripped.checklist[1].isDone)
        assertEquals(listOf("+92 300 0000001"), roundTripped.phones)
        assertEquals(listOf("private@example.invalid"), roundTripped.emails)
    }

    @Test
    fun expiryEvaluator_classifiesAndSummarizesOnlyIdCards() {
        val today = 20_000L
        assertEquals(ExpiryStatus.NO_EXPIRY, PersonalRecordExpiryEvaluator.evaluate(null, today))
        assertEquals(ExpiryStatus.EXPIRED, PersonalRecordExpiryEvaluator.evaluate(today - 1, today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, PersonalRecordExpiryEvaluator.evaluate(today, today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, PersonalRecordExpiryEvaluator.evaluate(today + 60, today))
        assertEquals(ExpiryStatus.VALID, PersonalRecordExpiryEvaluator.evaluate(today + 61, today))
        assertEquals(-5L, PersonalRecordExpiryEvaluator.daysUntilExpiry(today - 5, today))
        assertNull(PersonalRecordExpiryEvaluator.daysUntilExpiry(null, today))

        val records = listOf(
            PersonalRecordEntity(id = 1, recordType = PersonalRecordType.ID_CARD.id, title = "Expired", expiryEpochDay = today - 3),
            PersonalRecordEntity(id = 2, recordType = PersonalRecordType.ID_CARD.id, title = "Soon", expiryEpochDay = today + 15),
            PersonalRecordEntity(id = 3, recordType = PersonalRecordType.ID_CARD.id, title = "Valid", expiryEpochDay = today + 120),
            PersonalRecordEntity(id = 4, recordType = PersonalRecordType.ID_CARD.id, title = "No expiry", expiryEpochDay = null),
            // Non-ID records with past dates must be ignored in expiry summary.
            PersonalRecordEntity(id = 5, recordType = PersonalRecordType.JOURNAL.id, title = "Journal", expiryEpochDay = today - 10),
            PersonalRecordEntity(id = 6, recordType = PersonalRecordType.CONTACT.id, title = "Contact", expiryEpochDay = today + 2)
        )
        val summary = PersonalRecordExpiryEvaluator.summarize(records, todayEpochDay = today)
        assertEquals(1, summary.expiredCount)
        assertEquals(1, summary.expiringSoonCount)
        assertEquals(1, summary.validCount)
        assertEquals(2, summary.attentionCount)
    }

    @Test
    fun backupSerializer_roundTripsPersonalRecordsAndHandlesLegacyBackups() {
        val records = listOf(
            BackupPersonalRecord(
                recordType = PersonalRecordType.ID_CARD.id,
                title = "License",
                subtitleOrHint = "Card",
                tagsCsv = "drive",
                expiryEpochDay = 21_500L,
                isPinned = true,
                isFavorite = false,
                payloadJson = """{"idKind":"DRIVERS_LICENSE","documentNumber":"DL-44"}""",
                createdAt = 100L,
                updatedAt = 200L
            ),
            BackupPersonalRecord(
                recordType = PersonalRecordType.CONTACT.id,
                title = "Emergency Contact",
                subtitleOrHint = "Family",
                tagsCsv = "",
                expiryEpochDay = null,
                isPinned = false,
                isFavorite = true,
                payloadJson = """{"phones":["555-0100"]}""",
                createdAt = 300L,
                updatedAt = 400L
            )
        )

        val encoded = BackupPersonalRecordsSerializer.encode(records)
        val decoded = BackupPersonalRecordsSerializer.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals(21_500L, decoded[0].expiryEpochDay)
        assertNull(decoded[1].expiryEpochDay)
        assertTrue(decoded[0].isPinned)
        assertTrue(decoded[1].isFavorite)

        val json = BackupJsonSerializer.serialize(BackupData(version = 3, personalRecords = records))
        val parsed = BackupJsonSerializer.deserialize(json)
        assertEquals(2, parsed.personalRecords.size)
        assertEquals("License", parsed.personalRecords[0].title)
        assertEquals("Emergency Contact", parsed.personalRecords[1].title)

        // Legacy backup JSON without personalRecords must decode cleanly with empty list.
        val legacy = BackupJsonSerializer.deserialize("""{"version":1,"createdAt":1234,"favorites":[],"folders":[]}""")
        assertTrue(legacy.personalRecords.isEmpty())
    }

    @Test
    fun roomMigration20To21_andPersonalRecordDaoWorkOffline() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Validate MIGRATION_20_21 SQL creates personal_records & indices cleanly.
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(20) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        VaultDatabaseMajorMigrations.MIGRATION_20_21.migrate(rawDb)
        rawDb.query("PRAGMA table_info(personal_records)").use { cursor ->
            val columns = mutableSetOf<String>()
            while (cursor.moveToNext()) columns.add(cursor.getString(1))
            assertTrue(columns.contains("recordType"))
            assertTrue(columns.contains("sealedPayload"))
            assertTrue(columns.contains("expiryEpochDay"))
        }
        helper.close()

        // 2. Verify DAO CRUD, getById, and expiring ID count in Room v21.
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.personalRecordDao()
            val today = PersonalRecordExpiryEvaluator.todayEpochDay()
            val id1 = dao.insert(
                PersonalRecordEntity.createSealed(
                    recordType = PersonalRecordType.ID_CARD,
                    title = "Expiring Soon ID",
                    expiryEpochDay = today + 20,
                    payload = PersonalRecordPayload(documentNumber = "ID-1"),
                    createdAt = 1_000L,
                    updatedAt = 1_000L
                )
            )
            dao.insert(
                PersonalRecordEntity.createSealed(
                    recordType = PersonalRecordType.ID_CARD,
                    title = "Long Valid ID",
                    expiryEpochDay = today + 300,
                    payload = PersonalRecordPayload(documentNumber = "ID-2")
                )
            )
            dao.insert(
                PersonalRecordEntity.createSealed(
                    recordType = PersonalRecordType.JOURNAL,
                    title = "Old Journal",
                    expiryEpochDay = today - 5,
                    payload = PersonalRecordPayload(journalBody = "Entry")
                )
            )

            val loaded = dao.getById(id1)
            assertNotNull(loaded)
            assertEquals(1_000L, loaded?.createdAt)
            assertEquals(1, dao.countIdCardsExpiringOnOrBefore(today + 60))
            assertEquals(3, dao.getAllRecords().first().size)

            dao.deleteById(id1)
            assertNull(dao.getById(id1))
        } finally {
            db.close()
        }
    }

    @Test
    fun englishAndUrduStrings_haveFullKeyParityAndNoBlankValues() {
        val enMap = parseStringXml(File("src/main/res/values/strings.xml"))
        val urMap = parseStringXml(File("src/main/res/values-ur/strings.xml"))

        val missingInUrdu = enMap.keys - urMap.keys
        val extraInUrdu = urMap.keys - enMap.keys
        assertTrue("Missing Urdu translations: $missingInUrdu", missingInUrdu.isEmpty())
        assertTrue("Extra Urdu translations: $extraInUrdu", extraInUrdu.isEmpty())

        val blankUrdu = urMap.filterValues { it.isBlank() }.keys
        assertTrue("Blank Urdu values: $blankUrdu", blankUrdu.isEmpty())
        assertTrue("Expected comprehensive localization (>300 keys)", enMap.size > 300)
    }

    @Test
    fun vaultTypography_buildsAllStylesAndUrduLocaleCleanly() {
        TypographyStyle.entries.forEach { style ->
            val enType = buildVaultTypography(style = style, scaleFactor = 1.0f, isUrduLocale = false)
            val urType = buildVaultTypography(style = style, scaleFactor = 1.0f, isUrduLocale = true)

            assertEquals(NotoNaskhArabicFontFamily, urType.displayLarge.fontFamily)
            assertEquals(NotoNaskhArabicFontFamily, urType.bodyMedium.fontFamily)
            assertNotEquals(NotoNaskhArabicFontFamily, enType.bodyMedium.fontFamily)
            assertTrue(
                "Urdu lineHeight should include vertical clearance bump",
                urType.bodyMedium.lineHeight.value > enType.bodyMedium.lineHeight.value
            )
        }
    }

    private fun parseStringXml(file: File): Map<String, String> {
        val resolved = if (file.exists()) file else File("app/${file.path}")
        assertTrue("Expected resource file at ${resolved.absolutePath}", resolved.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(resolved)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val name = node.attributes?.getNamedItem("name")?.nodeValue ?: continue
            map[name] = node.textContent.orEmpty()
        }
        return map
    }
}
