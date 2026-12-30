package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.VaultMediaItem
import com.example.viewmodel.VaultUndoSnapshots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizationArtworkAndUndoTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun urduContext(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ur"))
        return base.createConfigurationContext(config)
    }

    private fun sampleItem(
        id: Long,
        folderName: String = "Default",
        tagsCsv: String = ""
    ) = VaultMediaItem(
        id = id,
        uriString = "vblob://item-$id",
        fileName = "item_$id.jpg",
        mimeType = "image/jpeg",
        mediaType = "PHOTO",
        fileSizeBytes = 1024L,
        folderName = folderName,
        tagsCsv = tagsCsv
    )

    @Test
    fun allSixteenMinimalDrawablesResolveAndHaveBounds() {
        val ctx = appContext()
        val expectedDrawables = listOf(
            "img_empty_audio_minimal_1798368355935",
            "img_empty_trash_minimal_1798557784731",
            "img_empty_albums_minimal_1798368355363",
            "img_empty_notes_minimal_1798368356351",
            "img_vault_hero_minimal_1798279075930",
            "img_empty_vault_minimal_1798279077223",
            "img_security_core_minimal_1798368356715",
            "img_onboarding_shield_minimal_1798279076694",
            "img_storage_radar_minimal_1798368356675",
            "img_empty_duplicates_minimal_1798557785328",
            "img_empty_videos_minimal_1798557785532",
            "img_empty_search_minimal_1798557785282",
            "img_empty_wallet_minimal_1798633858200",
            "img_empty_pdf_studio_minimal_1798633857770",
            "img_empty_scanner_minimal_1798633857746",
            "img_far_gallery_bridge_minimal_1798633858016"
        )
        assertEquals(16, expectedDrawables.size)
        for (name in expectedDrawables) {
            val resId = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            assertTrue("Missing drawable resource: $name", resId != 0)
            val drawable = ContextCompat.getDrawable(ctx, resId)
            assertNotNull("Drawable failed to decode: $name", drawable)
            assertTrue("Drawable width <= 0: $name", (drawable?.intrinsicWidth ?: 0) > 0)
            assertTrue("Drawable height <= 0: $name", (drawable?.intrinsicHeight ?: 0) > 0)
        }
    }

    @Test
    fun newStringsResolveNonBlankInEnglishAndUrdu() {
        val en = appContext()
        val ur = urduContext(en)

        val keys = listOf(
            R.string.action_undo,
            R.string.action_save,
            R.string.video_audio_subtitles,
            R.string.video_long_press_unlock,
            R.string.audio_ab_loop_enter,
            R.string.photo_move_or_link_album,
            R.string.note_outline_bookmarks_title,
            R.string.markup_photo_studio,
            R.string.filter_sheet_title,
            R.string.album_hide_main_gallery,
            R.string.selection_strip_exif_location,
            R.string.fm_far_gallery_sync_title,
            R.string.browser_shield_off,
            R.string.settings_cust_panic_title,
            R.string.settings_modal_no_match_title
        )

        for (id in keys) {
            val enText = en.getString(id)
            val urText = ur.getString(id)
            assertTrue("EN blank for $id", enText.isNotBlank())
            assertTrue("UR blank for $id", urText.isNotBlank())
        }
        assertFalse(
            "Unsaved suffix should retain leading whitespace",
            en.getString(R.string.note_status_unsaved_suffix) == en.getString(R.string.note_status_unsaved_suffix).trimStart()
        )
    }

    @Test
    fun formattedStringsRenderCleanlyInEnglishAndUrdu() {
        val contexts = listOf("EN" to appContext(), "UR" to urduContext(appContext()))
        for ((lang, ctx) in contexts) {
            val samples = listOf(
                ctx.getString(R.string.vault_video_resume_fmt, "01:25"),
                ctx.getString(R.string.vault_videos_count_fmt, 7),
                ctx.getString(R.string.album_customize_title_fmt, "Travel"),
                ctx.getString(R.string.filter_col_count_fmt, 3),
                ctx.getString(R.string.audio_pill_marks_fmt, 4),
                ctx.getString(R.string.video_audio_track_fmt, 1, "EN"),
                ctx.getString(R.string.video_subtitle_track_fmt, 2, "UR"),
                ctx.getString(R.string.video_volume_boost_fmt, ctx.getString(R.string.video_boost_on)),
                ctx.getString(R.string.fm_archive_op_fmt, 2, 10),
                ctx.getString(R.string.fm_dir_stats_fmt, 12, "4.2 MB"),
                ctx.getString(R.string.fm_ext_perm_lost_desc_fmt, "SD Card"),
                ctx.getString(R.string.fm_files_count_fmt, 9),
                ctx.getString(R.string.browser_shield_count_fmt, 15),
                ctx.getString(R.string.browser_saving_to_vault_fmt, "doc.pdf"),
                ctx.getString(R.string.browser_downloaded_fmt, "1.5 MB"),
                ctx.getString(R.string.browser_ready_to_fill_fmt, "Bank"),
                ctx.getString(R.string.markup_status_mask_fmt, 3),
                ctx.getString(R.string.markup_status_ink_fmt, 2),
                ctx.getString(R.string.markup_status_crop_fmt, 1),
                ctx.getString(R.string.note_stats_fmt, 42, 230),
                ctx.getString(R.string.note_bookmark_added_fmt, 5),
                ctx.getString(R.string.settings_cust_opacity_fmt, 45),
                ctx.getString(R.string.settings_cust_angle_fmt, -30),
                ctx.getString(R.string.settings_cust_long_press_fmt, 800L),
                ctx.getString(R.string.settings_cust_secret_tap_fmt, 5),
                ctx.getString(R.string.settings_cust_taps_chip_fmt, 4),
                ctx.getString(R.string.settings_cust_cover_title_fmt, "SIM Service"),
                ctx.getString(R.string.settings_cust_example_fmt, "IMG_001.jpg")
            )
            for (rendered in samples) {
                assertTrue("Blank formatted string in $lang", rendered.isNotBlank())
                assertFalse("Unresolved placeholder in $lang: $rendered", rendered.contains("%1\$"))
                assertFalse("Unresolved placeholder in $lang: $rendered", rendered.contains("%2\$"))
            }
            assertTrue(
                "Opacity should contain literal % sign in $lang",
                ctx.getString(R.string.settings_cust_opacity_fmt, 45).contains("45%")
            )
        }
    }

    @Test
    fun undoSnapshotsParseTrimDeduplicateAndGroupCorrectly() {
        assertEquals(
            listOf("receipt", "tax", "2026"),
            VaultUndoSnapshots.parseTagsCsv(" receipt, tax , , receipt, 2026 ")
        )
        assertEquals(emptyList<String>(), VaultUndoSnapshots.parseTagsCsv("  ,  , "))

        val items = listOf(
            sampleItem(1L, folderName = "Work", tagsCsv = "a, b"),
            sampleItem(2L, folderName = "Travel", tagsCsv = "c"),
            sampleItem(3L, folderName = "Work", tagsCsv = "b, a"),
            sampleItem(4L, folderName = "Personal", tagsCsv = "a, b")
        )

        assertEquals(emptyMap<Long, String>(), VaultUndoSnapshots.captureFolders(items, emptyList()))
        assertEquals(emptyMap<Long, List<String>>(), VaultUndoSnapshots.captureTags(items, emptyList()))

        val folders = VaultUndoSnapshots.captureFolders(items, listOf(1L, 2L, 3L, 999L))
        assertEquals(mapOf(1L to "Work", 2L to "Travel", 3L to "Work"), folders)
        val byFolder = VaultUndoSnapshots.groupByFolder(folders)
        assertEquals(listOf(1L, 3L), byFolder["Work"])
        assertEquals(listOf(2L), byFolder["Travel"])

        val tags = VaultUndoSnapshots.captureTags(items, listOf(1L, 2L, 4L))
        assertEquals(listOf("a", "b"), tags[1L])
        assertEquals(listOf("c"), tags[2L])
        assertEquals(listOf("a", "b"), tags[4L])
        val byTags = VaultUndoSnapshots.groupByTags(tags)
        assertEquals(listOf(1L, 4L), byTags[listOf("a", "b")])
        assertEquals(listOf(2L), byTags[listOf("c")])
    }
}
