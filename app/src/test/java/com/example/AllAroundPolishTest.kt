package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.health.MediaDetailFormatter
import com.example.data.health.RecentSearchRules
import com.example.data.health.StorageBreakdown
import com.example.security.VaultCustomizationStore
import com.example.ui.screens.diagnostics.DiagnosticsSummaryExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllAroundPolishTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        VaultCustomizationStore.install(context)
        VaultCustomizationStore.resetAll()
    }

    @Test
    fun mediaDetailFormatter_formatsDurationAndBitrate() {
        assertNull(MediaDetailFormatter.formatDurationMs(0L))
        assertNull(MediaDetailFormatter.formatDurationMs(-500L))
        assertEquals("0:45", MediaDetailFormatter.formatDurationMs(45_000L))
        assertEquals("3:05", MediaDetailFormatter.formatDurationMs(185_000L))
        assertEquals("1:02:03", MediaDetailFormatter.formatDurationMs(3_723_000L))

        assertNull(MediaDetailFormatter.estimateBitrateLabel(1024L, 500L))
        assertNull(MediaDetailFormatter.estimateBitrateLabel(0L, 10_000L))
        assertEquals("128 kbps", MediaDetailFormatter.estimateBitrateLabel(160_000L, 10_000L))
        assertEquals("2.0 Mbps", MediaDetailFormatter.estimateBitrateLabel(2_500_000L, 10_000L))
    }

    @Test
    fun recentSearchRules_dedupesCapsAndIsolatesDecoy() {
        val base = listOf("passport", "receipts")
        // Decoy session must never modify recents
        assertEquals(base, RecentSearchRules.record(base, "secret", isDecoy = true))
        // Too-short queries are ignored
        assertEquals(base, RecentSearchRules.record(base, " a ", isDecoy = false))
        // Deduping moves query to front case-insensitively
        assertEquals(
            listOf("PASSPORT", "receipts"),
            RecentSearchRules.record(base, "  PASSPORT  ", isDecoy = false)
        )
        // Hard cap at MAX_RECENTS
        var list = emptyList<String>()
        repeat(10) { i -> list = RecentSearchRules.record(list, "query_$i", isDecoy = false) }
        assertEquals(RecentSearchRules.MAX_RECENTS, list.size)
        assertEquals("query_9", list.first())

        val sanitized = RecentSearchRules.sanitizeStored("a\n  Tax  \ntax\nNotes\n   \nBank")
        assertEquals(listOf("Tax", "Notes", "Bank"), sanitized)
    }

    @Test
    fun diagnosticsSummaryExporter_isPrivacySafeAndDecoyIsolated() {
        val breakdown = StorageBreakdown(
            photosBytes = 10_000L,
            videosBytes = 20_000L,
            audioBytes = 5_000L,
            docsNotesBytes = 2_000L,
            trashBytes = 1_000L,
            deviceFreeBytes = 1_000_000L
        )
        val standard = DiagnosticsSummaryExporter.buildSummaryReport(
            appVersion = "1.0.0",
            pinLength = 6,
            autoLockSeconds = 60,
            isBackupOverdue = true,
            safeModeActive = false,
            healthIssueCount = 0,
            openErrorCount = 2,
            indexedItemCount = 42,
            breakdown = breakdown,
            isDecoy = false,
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(standard.contains("Session Mode: Standard"))
        assertTrue(standard.contains("Open Diagnostic Errors: 2"))
        assertTrue(standard.contains("Backup Overdue: Yes"))
        assertTrue(standard.contains("No filenames, paths, PINs, or private contents"))
        assertFalse(standard.contains("/data/"))

        val decoy = DiagnosticsSummaryExporter.buildSummaryReport(
            appVersion = "1.0.0",
            pinLength = 4,
            autoLockSeconds = 60,
            isBackupOverdue = true,
            safeModeActive = false,
            healthIssueCount = 0,
            openErrorCount = 5,
            indexedItemCount = 3,
            breakdown = breakdown,
            isDecoy = true,
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(decoy.contains("Session Mode: Isolated"))
        assertFalse(decoy.contains("Open Diagnostic Errors"))
        assertFalse(decoy.contains("Backup Overdue"))
    }

    @Test
    fun customizationStore_persistsComfortTogglesAndRecentSearches() {
        assertTrue(VaultCustomizationStore.current.autoPromptBiometric)
        assertTrue(VaultCustomizationStore.current.confirmTrashPermanentDelete)
        assertTrue(VaultCustomizationStore.current.recentSearchQueries.isEmpty())

        VaultCustomizationStore.update {
            it.copy(autoPromptBiometric = false, confirmTrashPermanentDelete = false)
        }
        VaultCustomizationStore.recordRecentSearch("invoice", isDecoy = false)
        VaultCustomizationStore.recordRecentSearch("hidden_decoy", isDecoy = true)

        VaultCustomizationStore.install(context)
        assertFalse(VaultCustomizationStore.current.autoPromptBiometric)
        assertFalse(VaultCustomizationStore.current.confirmTrashPermanentDelete)
        assertEquals(listOf("invoice"), VaultCustomizationStore.current.recentSearchQueries)

        VaultCustomizationStore.clearRecentSearches()
        assertTrue(VaultCustomizationStore.current.recentSearchQueries.isEmpty())
    }

    @Test
    fun newStringResources_resolveCleanly() {
        assertTrue(context.getString(R.string.diagnostics_export_summary_btn).isNotBlank())
        assertTrue(context.getString(R.string.ux_auto_bio_title).isNotBlank())
        assertTrue(context.getString(R.string.ux_confirm_trash_delete_title).isNotBlank())
        assertTrue(context.getString(R.string.search_recent_title).isNotBlank())
        assertTrue(context.getString(R.string.trash_confirm_delete_title).isNotBlank())
        assertTrue(context.getString(R.string.audio_empty_title).isNotBlank())
        assertTrue(context.getString(R.string.docs_empty_title).isNotBlank())
        assertEquals("3 identical copies", context.getString(R.string.duplicates_group_title_fmt, 3))
        assertEquals("7 file(s) inside", context.getString(R.string.album_preview_files_fmt, 7))
        assertEquals("12 pages", context.getString(R.string.media_pages_chip_fmt, 12))
    }
}
