package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.health.AuditSeverityLevel
import com.example.data.health.VaultActivityHeatmap
import com.example.data.health.VaultPrivacyAuditCalculator
import com.example.data.health.VaultYearMonth
import com.example.data.media.BatchStudioEngine
import com.example.data.media.GridPdfPreset
import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.ExpiryPreset
import com.example.security.VaultExpiryFormatter
import com.example.security.VaultExpiryStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesAndSettingsParityTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun urduContext(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ur"))
        return base.createConfigurationContext(config)
    }

    private fun epochUtc(year: Int, monthOneBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
        }.timeInMillis

    private fun sampleItem(
        id: Long,
        mediaType: String = MediaType.PHOTO.name,
        dateAdded: Long = epochUtc(2026, 5, 10),
        isTrash: Boolean = false,
        isEncryptedInternal: Boolean = true
    ) = VaultMediaItem(
        id = id,
        uriString = "vblob://item-$id",
        fileName = "item_$id.jpg",
        mimeType = if (mediaType == MediaType.NOTE.name) "text/plain" else "image/jpeg",
        mediaType = mediaType,
        fileSizeBytes = 2048L,
        dateAdded = dateAdded,
        isTrash = isTrash,
        isEncryptedInternal = isEncryptedInternal
    )

    @Before
    fun setUp() {
        VaultExpiryStore.install(appContext())
        VaultExpiryStore.resetForTests()
    }

    @After
    fun tearDown() {
        VaultExpiryStore.resetForTests()
    }

    @Test
    fun expiryFormatterRoundTripsAndDetectsUrgentAndExpired() {
        val now = 1_000_000_000L
        val rawMap = mapOf(
            1L to (now - 500L),
            2L to (now + 30L * 60_000L),
            3L to (now + 5L * 3_600_000L),
            4L to (now + 3L * 86_400_000L)
        )
        val encoded = VaultExpiryFormatter.encode(rawMap)
        val decoded = VaultExpiryFormatter.decode(encoded)
        assertEquals(rawMap, decoded)

        assertTrue(VaultExpiryFormatter.isExpired(rawMap.getValue(1L), now))
        assertFalse(VaultExpiryFormatter.isExpired(rawMap.getValue(2L), now))
        assertTrue(VaultExpiryFormatter.isUrgent(rawMap.getValue(2L), now))
        assertTrue(VaultExpiryFormatter.isUrgent(rawMap.getValue(3L), now))
        assertFalse(VaultExpiryFormatter.isUrgent(rawMap.getValue(4L), now))

        assertEquals("Expired", VaultExpiryFormatter.remainingCompactLabel(rawMap.getValue(1L), now))
        assertEquals("30m", VaultExpiryFormatter.remainingCompactLabel(rawMap.getValue(2L), now))
        assertEquals("5h", VaultExpiryFormatter.remainingCompactLabel(rawMap.getValue(3L), now))
        assertEquals("3d", VaultExpiryFormatter.remainingCompactLabel(rawMap.getValue(4L), now))
        assertEquals(listOf(1L), VaultExpiryFormatter.findExpiredIds(rawMap, now))
    }

    @Test
    fun expiryStoreIsolatesRealAndDecoySessions() {
        val now = System.currentTimeMillis()
        VaultExpiryStore.setExpiry(10L, now + ExpiryPreset.ONE_DAY.durationMs, isDecoy = false)
        VaultExpiryStore.setExpiry(10L, now + ExpiryPreset.THIRTY_DAYS.durationMs, isDecoy = true)
        VaultExpiryStore.setExpiryBatch(listOf(20L, 30L), now - 100L, isDecoy = false)

        assertTrue(VaultExpiryStore.currentMap(isDecoy = false).containsKey(20L))
        assertFalse(VaultExpiryStore.currentMap(isDecoy = true).containsKey(20L))
        assertEquals(listOf(20L, 30L), VaultExpiryStore.findExpiredIds(now, isDecoy = false))
        assertTrue(VaultExpiryStore.findExpiredIds(now, isDecoy = true).isEmpty())

        val realTs = VaultExpiryStore.schedulesFor(isDecoy = false).value.getValue(10L)
        val decoyTs = VaultExpiryStore.schedulesFor(isDecoy = true).value.getValue(10L)
        assertTrue(decoyTs > realTs)

        VaultExpiryStore.clearExpiry(10L, isDecoy = false)
        assertFalse(VaultExpiryStore.currentMap(isDecoy = false).containsKey(10L))
        assertTrue(VaultExpiryStore.currentMap(isDecoy = true).containsKey(10L))
    }

    @Test
    fun activityHeatmapAggregatesMonthAndHidesIntruderEventsInDecoy() {
        val ym = VaultYearMonth(2026, 2)
        assertEquals(28, ym.daysInMonth(utc))
        assertEquals(0, ym.firstDayOfWeekOffset(utc)) // Feb 1, 2026 is Sunday
        assertEquals(VaultYearMonth(2026, 1), ym.plusMonths(-1))
        assertEquals(VaultYearMonth(2027, 2), ym.plusMonths(12))

        val day1 = epochUtc(2026, 2, 1)
        val day2 = epochUtc(2026, 2, 2)
        val items = listOf(
            sampleItem(1L, MediaType.PHOTO.name, day1),
            sampleItem(2L, MediaType.NOTE.name, day2),
            sampleItem(3L, MediaType.PHOTO.name, day2),
            sampleItem(4L, MediaType.PHOTO.name, day2),
            sampleItem(5L, MediaType.PHOTO.name, day2),
            sampleItem(6L, MediaType.PHOTO.name, day2),
            sampleItem(7L, MediaType.PHOTO.name, day2),
            sampleItem(8L, MediaType.PHOTO.name, day2),
            sampleItem(9L, MediaType.PHOTO.name, day1, isTrash = true)
        )
        val events = listOf(IntruderEventEntity(id = 1L, timestamp = day1, attemptNumber = 3))

        val realSummary = VaultActivityHeatmap.summarizeMonth(ym, items, events, isDecoy = false, timeZone = utc)
        assertEquals(2, realSummary.activeDays)
        assertEquals(1, realSummary.totalSecurityEvents)
        assertEquals(7, realSummary.totalMedia)
        assertEquals(1, realSummary.totalNotes)
        assertEquals(2, realSummary.days.getValue(1).intensityTier) // 1 media + 1 event
        assertEquals(4, realSummary.days.getValue(2).intensityTier) // 7 items -> tier 4

        val decoySummary = VaultActivityHeatmap.summarizeMonth(ym, items, events, isDecoy = true, timeZone = utc)
        assertEquals(0, decoySummary.totalSecurityEvents)
        assertEquals(1, decoySummary.days.getValue(1).intensityTier)
        assertTrue(VaultActivityHeatmap.securityEventsForDay(ym, 1, events, isDecoy = true, timeZone = utc).isEmpty())
        assertEquals(1, VaultActivityHeatmap.mediaForDay(ym, 1, items, timeZone = utc).size)
    }

    @Test
    fun privacyAuditCalculatorScoresAndLevelsAccurately() {
        val now = 2_000_000_000L
        val allItems = listOf(
            sampleItem(1L, isEncryptedInternal = true),
            sampleItem(2L, isEncryptedInternal = false),
            sampleItem(3L, mediaType = MediaType.NOTE.name, isEncryptedInternal = false),
            sampleItem(4L, isTrash = true, isEncryptedInternal = false)
        )
        assertEquals(listOf(2L), VaultPrivacyAuditCalculator.unencryptedCandidates(allItems).map { it.id })

        val clean = VaultPrivacyAuditCalculator.evaluate(
            allMedia = listOf(sampleItem(1L, isEncryptedInternal = true)),
            scannedPhotosCount = 1,
            gpsExposedIds = emptyList(),
            exifExposedIds = emptyList(),
            expiryMap = emptyMap(),
            nowMs = now
        )
        assertEquals(100, clean.scorePercent)
        assertEquals(AuditSeverityLevel.GOOD, clean.gpsLevel)
        assertEquals(AuditSeverityLevel.GOOD, clean.encryptionLevel)
        assertEquals(AuditSeverityLevel.GOOD, clean.expiryLevel)
        assertEquals(0, clean.totalActionableIssues)

        val flagged = VaultPrivacyAuditCalculator.evaluate(
            allMedia = allItems,
            scannedPhotosCount = 2,
            gpsExposedIds = listOf(1L, 4L),
            exifExposedIds = listOf(1L, 2L),
            expiryMap = mapOf(1L to (now + 3_600_000L)),
            nowMs = now
        )
        assertEquals(listOf(1L), flagged.gpsExposedIds)
        assertEquals(listOf(2L), flagged.unencryptedIds)
        assertEquals(listOf(1L), flagged.urgentExpiringIds)
        assertEquals(AuditSeverityLevel.WARN, flagged.gpsLevel)
        assertEquals(AuditSeverityLevel.WARN, flagged.encryptionLevel)
        assertEquals(AuditSeverityLevel.WARN, flagged.expiryLevel)
        assertTrue(flagged.scorePercent < 70)
    }

    @Test
    fun batchStudioEngineLayoutAndFitPreserveBoundsAndAspect() {
        val w = BatchStudioEngine.A4_WIDTH_PT.toFloat()
        val h = BatchStudioEngine.A4_HEIGHT_PT.toFloat()
        assertEquals(0, BatchStudioEngine.pageCount(0, GridPdfPreset.GRID_2X2))
        assertEquals(5, BatchStudioEngine.pageCount(5, GridPdfPreset.GRID_1X1))
        assertEquals(2, BatchStudioEngine.pageCount(5, GridPdfPreset.GRID_2X2))
        assertEquals(2, BatchStudioEngine.pageCount(7, GridPdfPreset.GRID_2X3))
        assertEquals(2, BatchStudioEngine.pageCount(10, GridPdfPreset.GRID_3X3))

        for (preset in GridPdfPreset.entries) {
            val cells = BatchStudioEngine.computeGridCells(w, h, preset)
            assertEquals(preset.cellsPerPage, cells.size)
            for (c in cells) {
                assertTrue(c.left >= 0f && c.right <= w)
                assertTrue(c.top >= 0f && c.bottom <= h)
                assertTrue(c.width > 10f && c.height > 10f)
            }
        }

        val wideFit = BatchStudioEngine.computeFitRect(2000, 1000, 10f, 20f, 100f, 100f)
        assertEquals(2f, wideFit.width() / wideFit.height(), 0.01f)
        assertTrue(wideFit.left >= 10f && wideFit.right <= 110f)
        assertTrue(wideFit.top >= 20f && wideFit.bottom <= 120f)
    }

    @Test
    fun newFeatureAndSettingsStringsResolveAndFormatInEnglishAndUrdu() {
        val en = appContext()
        val ur = urduContext(en)

        val plainKeys = listOf(
            R.string.audit_sheet_title,
            R.string.cal_sheet_title,
            R.string.compare_sheet_title,
            R.string.expiry_sheet_title,
            R.string.studio_tab_watermark,
            R.string.studio_tab_grid_pdf,
            R.string.home_qa_calendar,
            R.string.home_qa_audit,
            R.string.batch_action_studio,
            R.string.batch_action_timer,
            R.string.fg_title,
            R.string.fg_sync_privacy_rules,
            R.string.fg_disconnect_title,
            R.string.settings_brw_adblock_title,
            R.string.settings_disg_style_title,
            R.string.settings_intruder_title,
            R.string.settings_play_headphone_title,
            R.string.settings_priv_curtain_title,
            R.string.settings_stor_aes_title,
            R.string.settings_dlg_disguise_sim_title
        )
        for (id in plainKeys) {
            assertTrue("EN blank for $id", en.getString(id).isNotBlank())
            assertTrue("UR blank for $id", ur.getString(id).isNotBlank())
        }

        for ((label, ctx) in listOf("EN" to en, "UR" to ur)) {
            val formatted = listOf(
                ctx.getString(R.string.audit_score_fmt, 88, 14),
                ctx.getString(R.string.audit_gps_found_fmt, 2),
                ctx.getString(R.string.audit_enc_found_fmt, 3),
                ctx.getString(R.string.audit_expiry_found_fmt, 4, 1),
                ctx.getString(R.string.cal_summary_fmt, 5, 12),
                ctx.getString(R.string.cal_selected_day_fmt, 18, "May 2026"),
                ctx.getString(R.string.expiry_sheet_sub_fmt, 3),
                ctx.getString(R.string.expiry_current_fmt, "6h"),
                ctx.getString(R.string.studio_sheet_title_fmt, 4),
                ctx.getString(R.string.studio_wm_opacity_fmt, 35),
                ctx.getString(R.string.studio_wm_angle_fmt, -25),
                ctx.getString(R.string.studio_pdf_pages_fmt, 2, 7),
                ctx.getString(R.string.fg_sync_history_fmt, 9),
                ctx.getString(R.string.settings_brw_summary_fmt, "HTTPS-Only", "AdBlock On", 5),
                ctx.getString(R.string.settings_disg_helplines_fmt, "111", "310"),
                ctx.getString(R.string.settings_intruder_logs_new_fmt, 2),
                ctx.getString(R.string.settings_extra_gallery_sum_fmt, 3, "Masonry", "DAY"),
                ctx.getString(R.string.settings_extra_fm_sum_fmt, "Grid", 6, "Hidden Masked"),
                ctx.getString(R.string.settings_extra_fg_sum_fmt, "Paused", 4),
                ctx.getString(R.string.settings_stor_encrypting_fmt, 2, 10),
                ctx.getString(R.string.settings_stor_trash_sub_fmt, 30),
                ctx.getString(R.string.settings_priv_timeline_sub_fmt, 7),
                ctx.getString(R.string.settings_about_summary_fmt, "SIM Service", "1.0")
            )
            for (s in formatted) {
                assertTrue("$label empty formatted string", s.isNotBlank())
                assertFalse("$label unresolved placeholder in '$s'", s.contains("%1\$") || s.contains("%2\$"))
            }
        }
    }

    @Test
    fun markupAlbumsPlayerChecklistAnalyzerAndSettingsHubStringsResolveInEnAndUr() {
        val en = appContext()
        val ur = urduContext(en)

        val plainKeys = listOf(
            R.string.albums_all_chip,
            R.string.albums_new_subfolder,
            R.string.albums_smart_favorites,
            R.string.albums_vault_folders,
            R.string.analyzer_title,
            R.string.analyzer_advisory_header,
            R.string.analyzer_health_title,
            R.string.analyzer_dupes_title,
            R.string.checklist_title,
            R.string.checklist_step1_cta,
            R.string.home_check_card_title,
            R.string.home_suite_title,
            R.string.home_suite_wallet,
            R.string.markup_rotate_ccw,
            R.string.markup_crop_btn,
            R.string.markup_save_edited_title,
            R.string.player_eq_title,
            R.string.player_bm_title,
            R.string.player_ab_set_a,
            R.string.rename_batch_confirm,
            R.string.settings_hub_aes_active,
            R.string.settings_hub_tips_restored,
            R.string.settings_modal_autowipe_title,
            R.string.settings_modal_clip_title,
            R.string.settings_modal_shake_title,
            R.string.settings_modal_trash_title,
            R.string.trim_dialog_title,
            R.string.trim_save_clip
        )
        for (id in plainKeys) {
            assertTrue("EN blank for $id", en.getString(id).isNotBlank())
            assertTrue("UR blank for $id", ur.getString(id).isNotBlank())
        }

        for ((label, ctx) in listOf("EN" to en, "UR" to ur)) {
            val decoySuffix = ctx.getString(R.string.settings_hub_decoy_armed_suffix)
            assertTrue("$label decoy suffix missing leading space: '$decoySuffix'", decoySuffix.startsWith(" "))
            assertFalse("$label decoy suffix leaked escape sequence: '$decoySuffix'", decoySuffix.contains("\\u0020"))

            val brightness = ctx.getString(R.string.markup_adj_bright_fmt, 50)
            assertTrue("$label brightness missing 50%: '$brightness'", brightness.contains("50%"))

            val formatted = listOf(
                ctx.getString(R.string.albums_direct_items_fmt, 4),
                ctx.getString(R.string.albums_no_subfolders_fmt, "Receipts"),
                ctx.getString(R.string.albums_subfolders_in_fmt, "DOCS"),
                ctx.getString(R.string.analyzer_active_trash_fmt, 12, 3),
                ctx.getString(R.string.analyzer_bin_sub_fmt, "4.2 MB"),
                ctx.getString(R.string.analyzer_bin_title_fmt, 3),
                ctx.getString(R.string.analyzer_cat_fg_fmt, 6),
                ctx.getString(R.string.analyzer_cat_trash_fmt, 2),
                ctx.getString(R.string.analyzer_dupes_found_fmt, 5, 2),
                ctx.getString(R.string.analyzer_empty_dirs_fmt, 1),
                ctx.getString(R.string.analyzer_folder_items_fmt, "/Docs", 9),
                ctx.getString(R.string.analyzer_free_fmt, "12 GB"),
                ctx.getString(R.string.analyzer_health_summary_fmt, 2, "1.1 MB", 0),
                ctx.getString(R.string.analyzer_largest_files_fmt, 8),
                ctx.getString(R.string.analyzer_total_fmt, "64 GB"),
                ctx.getString(R.string.home_check_progress_fmt, 3),
                ctx.getString(R.string.home_suite_sealed_fmt, 7),
                ctx.getString(R.string.markup_adj_contrast_fmt, 10),
                ctx.getString(R.string.markup_adj_sat_fmt, 20),
                ctx.getString(R.string.markup_adj_sharpen_fmt, 15),
                ctx.getString(R.string.markup_adj_warmth_fmt, -5),
                ctx.getString(R.string.player_bm_default_fmt, "01:23"),
                ctx.getString(R.string.rename_batch_more_fmt, 4),
                ctx.getString(R.string.rename_batch_title_fmt, 7),
                ctx.getString(R.string.settings_hub_greeting_sub_fmt, "Alex"),
                ctx.getString(R.string.settings_hub_play_sum_fmt, "Repeat all", "Pause on unplug"),
                ctx.getString(R.string.settings_hub_sec_sum_fmt, "30s", "SIM Service", decoySuffix),
                ctx.getString(R.string.settings_hub_stor_sum_fmt, "AES Vault Active", ".nomedia active"),
                ctx.getString(R.string.settings_modal_autolock_updated_fmt, "30s"),
                ctx.getString(R.string.settings_modal_autowipe_set_fmt, 60),
                ctx.getString(R.string.settings_modal_clip_set_fmt, 30),
                ctx.getString(R.string.settings_modal_disguise_set_fmt, "Calculator"),
                ctx.getString(R.string.settings_modal_trash_set_fmt, 14),
                ctx.getString(R.string.trim_duration_fmt, "00:15"),
                ctx.getString(R.string.trim_end_fmt, "00:30"),
                ctx.getString(R.string.trim_est_size_fmt, "2.4 MB"),
                ctx.getString(R.string.trim_start_fmt, "00:15")
            )
            for (s in formatted) {
                assertTrue("$label empty formatted string", s.isNotBlank())
                assertFalse("$label unresolved placeholder in '$s'", s.contains("%1\$") || s.contains("%2\$") || s.contains("%3\$"))
            }
        }
    }
}
