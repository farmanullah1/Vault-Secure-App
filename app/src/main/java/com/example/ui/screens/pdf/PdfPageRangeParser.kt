package com.example.ui.screens.pdf

enum class PdfPageRangePreset {
    CURRENT,
    ALL,
    FIRST,
    EVEN,
    ODD
}

sealed interface PdfPageRangeResult {
    data class Valid(val indices: Set<Int>) : PdfPageRangeResult
    data class Invalid(val errorKind: PdfPageRangeError) : PdfPageRangeResult
}

enum class PdfPageRangeError {
    EMPTY,
    INVALID_FORMAT,
    OUT_OF_BOUNDS
}

object PdfPageRangeParser {

    fun resolvePreset(
        preset: PdfPageRangePreset,
        currentPageIndex: Int,
        pageCount: Int
    ): Set<Int> {
        if (pageCount <= 0) return emptySet()
        return when (preset) {
            PdfPageRangePreset.CURRENT -> setOf(currentPageIndex.coerceIn(0, pageCount - 1))
            PdfPageRangePreset.ALL -> (0 until pageCount).toSet()
            PdfPageRangePreset.FIRST -> setOf(0)
            PdfPageRangePreset.EVEN -> (0 until pageCount).filter { (it + 1) % 2 == 0 }.toSet()
            PdfPageRangePreset.ODD -> (0 until pageCount).filter { (it + 1) % 2 == 1 }.toSet()
        }
    }

    /**
     * Parses 1-based comma-separated page expressions like `"1-3, 5, 8"` into
     * sorted 0-based page indices validated against `1..pageCount`.
     */
    fun parseCustom(expression: String, pageCount: Int): PdfPageRangeResult {
        if (pageCount <= 0) return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return PdfPageRangeResult.Invalid(PdfPageRangeError.EMPTY)

        val indices = linkedSetOf<Int>()
        val tokens = trimmed.split(",")
        for (rawToken in tokens) {
            val token = rawToken.trim()
            if (token.isEmpty()) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
            if (token.contains("-")) {
                val parts = token.split("-")
                if (parts.size != 2) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                val start = parts[0].trim().toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                val end = parts[1].trim().toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (start > end) return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (start < 1 || end > pageCount) {
                    return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
                }
                for (page1Based in start..end) {
                    indices.add(page1Based - 1)
                }
            } else {
                val page1Based = token.toIntOrNull()
                    ?: return PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT)
                if (page1Based < 1 || page1Based > pageCount) {
                    return PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS)
                }
                indices.add(page1Based - 1)
            }
        }
        return if (indices.isEmpty()) {
            PdfPageRangeResult.Invalid(PdfPageRangeError.EMPTY)
        } else {
            PdfPageRangeResult.Valid(indices.toSortedSet())
        }
    }
}
