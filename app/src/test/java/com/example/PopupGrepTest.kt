package com.example

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Code Pack K: PopupGrepTest
 * Proves and enforces that Toast.makeText and SnackbarDuration.Indefinite
 * NEVER appear in the production Kotlin source code outside TransientMessenger.
 */
class PopupGrepTest {

    @Test
    fun noForbiddenToastsOrIndefiniteSnackbarsInSource() {
        val srcDir = File("src/main/java")
        val violations = mutableListOf<String>()

        if (srcDir.exists()) {
            srcDir.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    val lines = file.readLines()
                    lines.forEachIndexed { index, line ->
                        val lineNum = index + 1
                        if (line.contains("Toast.makeText") || line.contains("Toast.")) {
                            violations.add("${file.path}:$lineNum has Toast call: $line")
                        }
                        if (line.contains("SnackbarDuration.Indefinite")) {
                            violations.add("${file.path}:$lineNum has Indefinite Snackbar: $line")
                        }
                    }
                }
        }

        assertTrue(
            "Found forbidden Toast/Snackbar calls:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }
}
