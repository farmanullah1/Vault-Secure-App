package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Code Pack K: ManifestPermissionTest
 * Proves that privacy release manifest has NO INTERNET permission,
 * NO READ_PHONE_STATE, NO MANAGE_EXTERNAL_STORAGE, and disables backups.
 */
class ManifestPermissionTest {

    @Test
    fun manifestContainsNoInternetPermissionAndNoDataLeaks() {
        val manifestFile = File("src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())

        val content = manifestFile.readText()

        assertFalse(
            "Privacy manifest MUST NOT have android.permission.INTERNET",
            content.contains("android.permission.INTERNET")
        )
        assertFalse(
            "Privacy manifest MUST NOT have android.permission.READ_PHONE_STATE",
            content.contains("android.permission.READ_PHONE_STATE")
        )
        assertFalse(
            "Privacy manifest MUST NOT have android.permission.MANAGE_EXTERNAL_STORAGE",
            content.contains("android.permission.MANAGE_EXTERNAL_STORAGE")
        )
        assertTrue(
            "Manifest must set allowBackup=\"false\"",
            content.contains("android:allowBackup=\"false\"")
        )
    }
}
