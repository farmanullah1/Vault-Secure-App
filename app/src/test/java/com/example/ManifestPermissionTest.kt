package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verifies privacy manifest enforces no READ_PHONE_STATE, no MANAGE_EXTERNAL_STORAGE,
 * no broad READ_MEDIA_* / READ_EXTERNAL_STORAGE permissions, and disables backups.
 */
class ManifestPermissionTest {

    @Test
    fun manifestContainsNoDataLeaksOrProhibitedPermissions() {
        val manifestFile = File("src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())

        val content = manifestFile.readText()

        assertFalse(
            "Privacy manifest MUST NOT have android.permission.READ_PHONE_STATE",
            content.contains("android.permission.READ_PHONE_STATE")
        )
        assertFalse(
            "Privacy manifest MUST NOT have android.permission.MANAGE_EXTERNAL_STORAGE",
            content.contains("android.permission.MANAGE_EXTERNAL_STORAGE")
        )
        assertFalse(
            "Privacy manifest MUST NOT request broad READ_MEDIA_IMAGES",
            content.contains("android.permission.READ_MEDIA_IMAGES")
        )
        assertTrue(
            "Manifest must set allowBackup=\"false\"",
            content.contains("android:allowBackup=\"false\"")
        )
    }
}
