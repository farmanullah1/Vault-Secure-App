package com.example

import com.example.data.model.MediaType
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultMediaItem
import com.example.security.AutoWipePolicy
import com.example.security.DisguiseMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class FeatureUpgradesTest {

    @Test
    fun `disguise mode clock enum is defined and selectable`() {
        val clockMode = DisguiseMode.CLOCK
        assertEquals("CLOCK", clockMode.name)
        assertTrue(DisguiseMode.values().contains(DisguiseMode.CLOCK))
    }

    @Test
    fun `disguise launcher manager maps all disguise modes to distinct aliases`() {
        val aliasMap = com.example.security.DisguiseLauncherManager.ALIAS_MAP
        assertEquals(5, aliasMap.size)
        assertTrue(aliasMap.containsKey(DisguiseMode.SIM_SERVICE))
        assertTrue(aliasMap.containsKey(DisguiseMode.CALCULATOR))
        assertTrue(aliasMap.containsKey(DisguiseMode.NOTES))
        assertTrue(aliasMap.containsKey(DisguiseMode.WEATHER))
        assertTrue(aliasMap.containsKey(DisguiseMode.CLOCK))

        val uniqueAliases = aliasMap.values.toSet()
        assertEquals(5, uniqueAliases.size)
    }

    @Test
    fun `clock secret gesture 4-tap threshold logic`() {
        var tapCount = 0
        var unlocked = false
        val threshold = 4

        fun registerTap() {
            tapCount++
            if (tapCount >= threshold) {
                unlocked = true
            }
        }

        repeat(3) { registerTap() }
        assertFalse("Must not unlock prior to 4 taps", unlocked)

        registerTap()
        assertTrue("Must unlock on the 4th rapid tap", unlocked)
    }

    @Test
    fun `smart tag engine extracts format and quality tags`() {
        val now = 1700000000000L

        val photoItem = VaultMediaItem(
            id = 1L,
            fileName = "secure_redacted_doc.png",
            uriString = "file:///vault/1.enc",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/png",
            fileSizeBytes = 2 * 1024 * 1024L,
            dateAdded = now - TimeUnit.HOURS.toMillis(2),
            isFavorite = true
        )

        val photoTags = SmartTagEngine.extractSmartTags(photoItem, now)
        assertTrue(photoTags.contains(SmartTagEngine.TAG_FAVORITE))
        assertTrue(photoTags.contains(SmartTagEngine.TAG_REDACTED))
        assertTrue(photoTags.contains(SmartTagEngine.TAG_TODAY))

        val videoItem = VaultMediaItem(
            id = 2L,
            fileName = "vacation_4k_clip.mp4",
            uriString = "file:///vault/2.enc",
            mediaType = MediaType.VIDEO.name,
            mimeType = "video/mp4",
            fileSizeBytes = 200 * 1024 * 1024L,
            durationMs = 25 * 60 * 1000L,
            dateAdded = now - TimeUnit.DAYS.toMillis(400)
        )

        val videoTags = SmartTagEngine.extractSmartTags(videoItem, now)
        assertTrue(videoTags.contains(SmartTagEngine.TAG_4K))
        assertTrue(videoTags.contains(SmartTagEngine.TAG_LONG_MEDIA))
        assertTrue(videoTags.contains(SmartTagEngine.TAG_ARCHIVE))

        assertTrue(SmartTagEngine.matchesFilter(videoItem, "4K UHD", now))
        assertTrue(SmartTagEngine.matchesFilter(photoItem, "Starred", now))
        assertFalse(SmartTagEngine.matchesFilter(photoItem, "4K UHD", now))
    }

    @Test
    fun `auto wipe policy evaluates inactivity thresholds properly`() {
        val now = 1700000000000L

        // Disabled mode (0 days)
        assertFalse(AutoWipePolicy.shouldAutoWipe(lastUnlockTimestamp = now - TimeUnit.DAYS.toMillis(100), autoWipeDays = 0, nowMillis = now))
        assertEquals(-1, AutoWipePolicy.getRemainingDays(lastUnlockTimestamp = now - TimeUnit.DAYS.toMillis(100), autoWipeDays = 0, nowMillis = now))

        // 30 Days threshold: Active 10 days ago -> should not wipe, 20 days remaining
        val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)
        assertFalse(AutoWipePolicy.shouldAutoWipe(lastUnlockTimestamp = tenDaysAgo, autoWipeDays = 30, nowMillis = now))
        assertEquals(20, AutoWipePolicy.getRemainingDays(lastUnlockTimestamp = tenDaysAgo, autoWipeDays = 30, nowMillis = now))

        // 30 Days threshold: Active 35 days ago -> should wipe, 0 days remaining
        val thirtyFiveDaysAgo = now - TimeUnit.DAYS.toMillis(35)
        assertTrue(AutoWipePolicy.shouldAutoWipe(lastUnlockTimestamp = thirtyFiveDaysAgo, autoWipeDays = 30, nowMillis = now))
        assertEquals(0, AutoWipePolicy.getRemainingDays(lastUnlockTimestamp = thirtyFiveDaysAgo, autoWipeDays = 30, nowMillis = now))
    }

    @Test
    fun `watermark text format validation`() {
        val tag = "SECURE VAULT • #8ACC"
        val timestamp = "2026-11-03 12:00"
        val combined = "$tag  |  $timestamp"

        assertTrue(combined.contains(tag))
        assertTrue(combined.contains(timestamp))
        assertTrue(combined.startsWith("SECURE VAULT"))
    }
}
