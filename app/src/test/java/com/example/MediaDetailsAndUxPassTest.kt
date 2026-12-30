package com.example

import com.example.data.health.MediaRowBadgeFormatter
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MediaDetailsAndUxPassTest {

    @Test
    fun formatBadges_combinesDurationBitrateAndDeduplicatedTags() {
        val badges = MediaRowBadgeFormatter.formatBadges(
            fileSizeBytes = 2_000_000L,
            durationMs = 10_000L,
            tags = listOf(" travel ", "Travel", "family", "", "extra"),
            includeDuration = true,
            maxTags = 2
        )
        assertEquals(listOf("0:10", "1.6 Mbps", "#travel", "#family"), badges)
    }

    @Test
    fun formatBadges_respectsIncludeDurationFalseAndZeroMaxTags() {
        val badges = MediaRowBadgeFormatter.formatBadges(
            fileSizeBytes = 500_000L,
            durationMs = 20_000L,
            tags = listOf("receipt", "tax"),
            includeDuration = false,
            maxTags = 0
        )
        assertEquals(listOf("200 kbps"), badges)
    }

    @Test
    fun formatBadges_handlesZeroSizeAndShortDurationSafely() {
        val badges = MediaRowBadgeFormatter.formatBadges(
            fileSizeBytes = 0L,
            durationMs = 500L,
            tags = listOf("note"),
            includeDuration = true,
            maxTags = 2
        )
        assertEquals(listOf("0:00", "#note"), badges)
    }

    @Test
    fun selectionTotalBytes_sumsOnlySelectedAndClampsNegative() {
        val items = listOf(
            VaultMediaItem(id = 1L, uriString = "vblob://1", fileName = "a.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1024L),
            VaultMediaItem(id = 2L, uriString = "vblob://2", fileName = "b.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 4096L),
            VaultMediaItem(id = 3L, uriString = "vblob://3", fileName = "c.bin", mimeType = "application/octet-stream", mediaType = MediaType.DOCUMENT.name, fileSizeBytes = -50L)
        )
        assertEquals(0L, MediaRowBadgeFormatter.selectionTotalBytes(items, emptySet()))
        assertEquals(5120L, MediaRowBadgeFormatter.selectionTotalBytes(items, setOf(1L, 2L)))
        assertEquals(1024L, MediaRowBadgeFormatter.selectionTotalBytes(items, setOf(1L, 3L, 999L)))
    }

    @Test
    fun newMinimalArtworkDrawables_existAndResolve() {
        val ctx = RuntimeEnvironment.getApplication()
        val ids = listOf(
            R.drawable.img_empty_trash_minimal_1798557784731,
            R.drawable.img_empty_duplicates_minimal_1798557785328,
            R.drawable.img_empty_videos_minimal_1798557785532,
            R.drawable.img_empty_search_minimal_1798557785282
        )
        ids.forEach { resId ->
            assertTrue("Expected drawable $resId to be non-zero", resId != 0)
            assertTrue(
                "Expected drawable resource name for $resId",
                ctx.resources.getResourceEntryName(resId).startsWith("img_empty_")
            )
        }
    }

    @Test
    fun localizedStringsAndFormatters_formatCleanlyInEnglish() {
        val ctx = RuntimeEnvironment.getApplication()
        assertEquals("3 selected • 1.2 MB", ctx.getString(R.string.batch_selected_summary_fmt, 3, "1.2 MB"))
        assertEquals("Remove preset Receipts", ctx.getString(R.string.cd_delete_preset_fmt, "Receipts"))
        assertEquals("Link 2 Item(s) to Album", ctx.getString(R.string.vault_link_items_title_fmt, 2))
        assertEquals("Move 4 Item(s) to Album", ctx.getString(R.string.vault_move_items_title_fmt, 4))
        assertEquals("2 issue(s) flagged for review", ctx.getString(R.string.diag_hero_issues_fmt, 2))
        assertEquals("512 B (512 bytes)", ctx.getString(R.string.fm_prop_size_bytes_fmt, "512 B", 512L))
        assertEquals("4/5 items • 2.0 MB • 1m ago", ctx.getString(R.string.fm_transfer_row_meta_fmt, 4, 5, "2.0 MB", "1m ago"))
        assertEquals("Recent", ctx.getString(R.string.sort_chip_recent))
        assertEquals("Largest", ctx.getString(R.string.sort_chip_largest))
        assertEquals("Name", ctx.getString(R.string.sort_chip_name))
        assertFalse(ctx.getString(R.string.media_rename_dialog_title).isBlank())
        assertFalse(ctx.getString(R.string.notes_cover_create_note).isBlank())
        assertFalse(ctx.getString(R.string.photo_action_retry).isBlank())
        assertFalse(ctx.getString(R.string.backup_dlg_decrypt_restore).isBlank())
    }
}
