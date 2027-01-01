package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.SmartCollectionsStore
import com.example.security.VaultNotePinsStore
import com.example.ui.screens.notes.NoteChecklistHelper
import com.example.ui.screens.settings.BackupBlobCheckResult
import com.example.ui.screens.settings.BackupHealthEvaluator
import com.example.ui.screens.settings.BackupHealthStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Wave4FeaturesTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun urduContext(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ur"))
        return base.createConfigurationContext(config)
    }

    @Before
    fun setUp() {
        val ctx = appContext()
        SmartCollectionsStore.install(ctx)
        VaultNotePinsStore.install(ctx)
        SmartCollectionsStore.clearAll(isDecoy = false)
        SmartCollectionsStore.clearAll(isDecoy = true)
        VaultNotePinsStore.clearAll(isDecoy = false)
        VaultNotePinsStore.clearAll(isDecoy = true)
    }

    @After
    fun tearDown() {
        SmartCollectionsStore.clearAll(isDecoy = false)
        SmartCollectionsStore.clearAll(isDecoy = true)
        VaultNotePinsStore.clearAll(isDecoy = false)
        VaultNotePinsStore.clearAll(isDecoy = true)
    }

    @Test
    fun smartCollectionsKeepRealAndDecoyFiltersStrictlyIsolated() {
        val realSaved = SmartCollectionsStore.saveFilter("Big Videos", "type:video large:true", isDecoy = false)
        val decoySaved = SmartCollectionsStore.saveFilter("Groceries", "type:note", isDecoy = true)
        assertNotNull(realSaved)
        assertNotNull(decoySaved)

        assertEquals(1, SmartCollectionsStore.filtersFlow(isDecoy = false).value.size)
        assertEquals("Big Videos", SmartCollectionsStore.filtersFlow(isDecoy = false).value.first().name)
        assertEquals(1, SmartCollectionsStore.filtersFlow(isDecoy = true).value.size)
        assertEquals("Groceries", SmartCollectionsStore.filtersFlow(isDecoy = true).value.first().name)

        SmartCollectionsStore.removeFilter(realSaved!!.id, isDecoy = true)
        assertEquals(1, SmartCollectionsStore.filtersFlow(isDecoy = false).value.size)

        SmartCollectionsStore.removeFilter(realSaved.id, isDecoy = false)
        assertTrue(SmartCollectionsStore.filtersFlow(isDecoy = false).value.isEmpty())
    }

    @Test
    fun notePinsAndChecklistProgressWorkCorrectly() {
        assertFalse(VaultNotePinsStore.isPinned(101L))
        assertTrue(VaultNotePinsStore.togglePin(101L))
        assertTrue(VaultNotePinsStore.isPinned(101L))
        assertFalse(VaultNotePinsStore.isPinned(-9001L))
        assertTrue(VaultNotePinsStore.togglePin(-9001L))
        assertTrue(VaultNotePinsStore.pinnedRealIds.value.contains(101L))
        assertFalse(VaultNotePinsStore.pinnedRealIds.value.contains(-9001L))
        assertTrue(VaultNotePinsStore.pinnedDecoyIds.value.contains(-9001L))

        val md = """
            ## Packing
            - [x] Passport
            - [X] Charger
            - [ ] Toothbrush
            * Regular bullet
        """.trimIndent()
        assertEquals(2 to 3, NoteChecklistHelper.countProgress(md))
    }

    @Test
    fun backupHealthEvaluatorComputesStatusesAccurately() {
        val now = System.currentTimeMillis()
        val sampleItem = VaultMediaItem(
            id = 1L,
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            uriString = "vaultblob://1",
            fileSizeBytes = 1024L,
            dateAdded = now - 60_000L
        )
        val decoyItem = sampleItem.copy(id = -9001L, dateAdded = now + 60_000L)

        val noBackup = BackupHealthEvaluator.evaluate(
            lastBackupTs = 0L,
            lastVerifiedTs = 0L,
            reminderIntervalDays = 7,
            allMedia = listOf(sampleItem, decoyItem)
        )
        assertEquals(BackupHealthStatus.ACTION_REQUIRED, noBackup.status)
        assertEquals(1, noBackup.unbackedCount) // excludes decoy item

        val needsVerify = BackupHealthEvaluator.evaluate(
            lastBackupTs = now,
            lastVerifiedTs = 0L,
            reminderIntervalDays = 7,
            allMedia = listOf(sampleItem, decoyItem)
        )
        assertEquals(BackupHealthStatus.NEEDS_ATTENTION, needsVerify.status)
        assertEquals(0, needsVerify.unbackedCount)

        val healthy = BackupHealthEvaluator.evaluate(
            lastBackupTs = now,
            lastVerifiedTs = now,
            reminderIntervalDays = 7,
            allMedia = listOf(sampleItem, decoyItem),
            blobCheck = BackupBlobCheckResult(totalBlobs = 1, missingBlobs = 0)
        )
        assertEquals(BackupHealthStatus.HEALTHY, healthy.status)

        val missingBlob = BackupHealthEvaluator.evaluate(
            lastBackupTs = now,
            lastVerifiedTs = now,
            reminderIntervalDays = 7,
            allMedia = listOf(sampleItem),
            blobCheck = BackupBlobCheckResult(totalBlobs = 1, missingBlobs = 1)
        )
        assertEquals(BackupHealthStatus.ACTION_REQUIRED, missingBlob.status)
    }

    @Test
    fun wave4StringsResolveInEnglishAndUrdu() {
        val en = appContext()
        val ur = urduContext(en)
        listOf(
            R.string.w4_smart_collections_title,
            R.string.w4_saved_filters_title,
            R.string.w4_note_templates_title,
            R.string.w4_voice_title,
            R.string.w4_backup_health_title
        ).forEach { resId ->
            assertTrue(en.getString(resId).isNotBlank())
            assertTrue(ur.getString(resId).isNotBlank())
        }
        assertTrue(en.getString(R.string.w4_note_checklist_fmt, 2, 5).contains("2/5"))
        assertTrue(ur.getString(R.string.w4_note_checklist_fmt, 2, 5).contains("2/5"))
        assertTrue(en.getString(R.string.w4_backup_health_blobs_ok_fmt, 12).contains("12"))
        assertTrue(ur.getString(R.string.w4_backup_health_blobs_ok_fmt, 12).contains("12"))
    }
}
