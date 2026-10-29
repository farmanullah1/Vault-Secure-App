package com.example.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * DiagLogScrubTest per Master Spec 04 §X-U:
 * Proves that URIs and storage paths never appear in plain text in the diagnostics log.
 */
class DiagLogScrubTest {

    @Before
    fun setUp() {
        DiagLog.clear()
        DiagLog.minLevel = DiagLog.Level.DEBUG
    }

    @Test
    fun urisAndPathsAreScrubbedFromDiagnosticsLog() {
        val testUri1 = "content://com.android.externalstorage.documents/tree/ABCD%3A"
        val testUri2 = "file:///data/user/0/com.aistudio.simvault.pzxyvw/cache/file.mp4"
        val testPath = "/storage/ABCD-1234/new/private_video.mp4"

        DiagLog.i("test", "Opening uri $testUri1 for index")
        DiagLog.w("test", "Failed reading $testPath: not accessible")
        DiagLog.e("test", "File error on $testUri2", RuntimeException("IO"))

        val logText = DiagLog.text()

        // Assert neither raw URI nor storage path appear in plain text
        assertFalse("Log must not contain content:// URI", logText.contains(testUri1))
        assertFalse("Log must not contain file:// URI", logText.contains(testUri2))
        assertFalse("Log must not contain /storage/ path", logText.contains(testPath))

        // Assert that scrubbed markers appear instead
        assertTrue("Log should contain <uri> token", logText.contains("<uri>"))
        assertTrue("Log should contain <path> token", logText.contains("<path>"))
    }

    @Test
    fun scrubHelperFunctionReplacesPatternsDirectly() {
        val scrubbed = DiagLog.scrub("Loaded content://media/external/123 from /storage/emulated/0/DCIM/pic.jpg")
        assertEquals("Loaded <uri> from <path>", scrubbed)
    }

    private fun assertEquals(expected: String, actual: String) {
        org.junit.Assert.assertEquals(expected, actual)
    }
}
