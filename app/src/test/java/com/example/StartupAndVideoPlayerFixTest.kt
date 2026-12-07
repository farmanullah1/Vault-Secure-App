package com.example

import com.example.ui.player.AspectMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pure-JVM regression tests covering startup Room migration consistency,
 * Android 14+ non-exported BroadcastReceiver registration, and Video Player UI fixes.
 */
class StartupAndVideoPlayerFixTest {

    @Test
    fun playbackMemoryEntityDeclaresUpdatedAtIndexMatchingMigration15To16() {
        val entityFile = File("src/main/java/com/example/data/model/PlaybackMemoryEntity.kt")
        val dbFile = File("src/main/java/com/example/data/db/VaultDatabase.kt")
        val migrationsFile = File("src/main/java/com/example/data/db/VaultDatabaseMigrations.kt")
        assertTrue(entityFile.exists())
        assertTrue(dbFile.exists())
        assertTrue(migrationsFile.exists())

        val entitySrc = entityFile.readText()
        val combinedDbSrc = dbFile.readText() + "\n" + migrationsFile.readText()

        assertTrue(
            "PlaybackMemoryEntity must declare index on updatedAt to match MIGRATION_15_16",
            entitySrc.contains("Index(value = [\"updatedAt\"])")
        )
        assertTrue(
            "VaultDatabase MIGRATION_15_16 must create index_playback_memory_updatedAt",
            combinedDbSrc.contains("index_playback_memory_updatedAt ON playback_memory(updatedAt)")
        )
    }

    @Test
    fun broadcastReceiversDeclareExportFlagsForAndroid14Plus() {
        val mainActivity = File("src/main/java/com/example/MainActivity.kt").readText()
        val playerGuards = File("src/main/java/com/example/ui/player/PlayerGuards.kt").readText()

        assertTrue(
            "MainActivity must register screenOffReceiver via ContextCompat with RECEIVER_NOT_EXPORTED",
            mainActivity.contains("ContextCompat.registerReceiver") &&
                mainActivity.contains("RECEIVER_NOT_EXPORTED")
        )
        assertFalse(
            "PlayerGuards must not call bare ctx.registerReceiver without RECEIVER_NOT_EXPORTED",
            playerGuards.contains("ctx.registerReceiver(")
        )
        assertTrue(
            "PlayerGuards must register receivers with RECEIVER_NOT_EXPORTED",
            playerGuards.contains("ContextCompat.RECEIVER_NOT_EXPORTED")
        )
    }

    @Test
    fun videoPlayerUiUsesAdaptiveScrollableControlsAndPreservesTestTags() {
        val overlaySrc = File("src/main/java/com/example/ui/player/VideoPlayerControlsOverlay.kt").readText()
        val topBarsSrc = File("src/main/java/com/example/ui/player/VideoPlayerControlBars.kt").readText()
        val bottomRailsSrc = File("src/main/java/com/example/ui/player/VideoPlayerBottomRails.kt").readText()
        val combined = "$overlaySrc\n$topBarsSrc\n$bottomRailsSrc"

        assertTrue(overlaySrc.contains("BoxWithConstraints"))
        assertTrue(overlaySrc.contains("Brush.verticalGradient"))
        assertTrue(bottomRailsSrc.contains("horizontalScroll(rememberScrollState())"))
        assertTrue(bottomRailsSrc.contains("softWrap = false"))
        assertTrue(AspectMode.FILL.shortLabel == "Fill")

        val requiredTags = listOf(
            "player_back_button",
            "video_pip_button",
            "video_bookmarks_button",
            "video_equalizer_button",
            "action_trim_video_button",
            "video_tracks_button"
        )
        requiredTags.forEach { tag ->
            assertTrue("Missing VideoPlayer testTag: $tag", combined.contains("\"$tag\""))
        }
    }
}
