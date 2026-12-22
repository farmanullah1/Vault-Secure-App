package com.example

import com.example.ui.screens.pdfstudio.PdfMarginPreset
import com.example.ui.screens.pdfstudio.PdfOrientation
import com.example.ui.screens.pdfstudio.PdfPageSize
import com.example.ui.screens.pdfstudio.PdfPhotoBundleConfig
import com.example.ui.screens.pdfstudio.PdfQualityPreset
import com.example.ui.screens.pdfstudio.PdfStudioHelpers
import com.example.ui.screens.pdfstudio.PdfStudioMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PdfStudioModelsAndEngineTest {

    @Test
    fun rotationNormalization_wrapsAllAnglesToQuadrants() {
        assertEquals(0, PdfStudioHelpers.normalizeRotation(0))
        assertEquals(90, PdfStudioHelpers.normalizeRotation(90))
        assertEquals(0, PdfStudioHelpers.normalizeRotation(360))
        assertEquals(270, PdfStudioHelpers.normalizeRotation(-90))
        assertEquals(180, PdfStudioHelpers.rotateNext90(90))
        assertEquals(0, PdfStudioHelpers.rotateNext90(270))
    }

    @Test
    fun sanitizeOutputName_stripsUnsafeCharsAndEnforcesPdfExtension() {
        assertEquals(
            "tax_2026_final.pdf",
            PdfStudioHelpers.sanitizePdfOutputName("  tax/2026:final  ", "fallback")
        )
        assertEquals(
            "fallback.pdf",
            PdfStudioHelpers.sanitizePdfOutputName("   ", "fallback.pdf")
        )
        assertEquals(
            "report.pdf",
            PdfStudioHelpers.sanitizePdfOutputName("report.PDF", "fallback")
        )
    }

    @Test
    fun splitPageFileName_formatsZeroPaddedPageSuffix() {
        assertEquals(
            "passport_p03.pdf",
            PdfStudioHelpers.buildSplitPageFileName("passport.pdf", 3)
        )
        assertEquals(
            "passport_p12.pdf",
            PdfStudioHelpers.buildSplitPageFileName("passport", 12)
        )
    }

    @Test
    fun pageSpecOperations_moveRotateDuplicateAndRemoveCleanly() {
        val initial = PdfStudioHelpers.buildPageSpecs(sourceMediaId = 42L, pageCount = 3)
        assertEquals(listOf(0, 1, 2), initial.map { it.sourcePageIndex })

        val moved = PdfStudioHelpers.moveItem(initial, 0, 2)
        assertEquals(listOf(1, 2, 0), moved.map { it.sourcePageIndex })

        val rotated = PdfStudioHelpers.rotatePageAt(moved, 1)
        assertEquals(90, rotated[1].rotationDegrees)
        assertEquals(0, rotated[0].rotationDegrees)

        val duplicated = PdfStudioHelpers.duplicatePageAt(rotated, 1)
        assertEquals(4, duplicated.size)
        assertEquals(duplicated[1].sourcePageIndex, duplicated[2].sourcePageIndex)
        assertTrue(duplicated[1].uid != duplicated[2].uid)

        val removed = PdfStudioHelpers.removePageAt(duplicated, 2)
        assertEquals(3, removed.size)
        assertEquals(listOf(1, 2, 0), removed.map { it.sourcePageIndex })
    }

    @Test
    fun photoPageGeometry_autoOrientationAndMarginsPreserveAspectRatio() {
        val landscapeA4 = PdfStudioHelpers.computePhotoPageGeometry(
            imageWidthPx = 4000,
            imageHeightPx = 2000,
            config = PdfPhotoBundleConfig(
                pageSize = PdfPageSize.A4,
                orientation = PdfOrientation.AUTO,
                margin = PdfMarginPreset.COMPACT
            )
        )
        assertEquals(842, landscapeA4.pageWidthPt)
        assertEquals(595, landscapeA4.pageHeightPt)
        val drawW = landscapeA4.drawRight - landscapeA4.drawLeft
        val drawH = landscapeA4.drawBottom - landscapeA4.drawTop
        assertTrue(drawW <= landscapeA4.pageWidthPt - 48f + 0.01f)
        assertTrue(drawH <= landscapeA4.pageHeightPt - 48f + 0.01f)
        assertEquals(2.0f, drawW / drawH, 0.01f)

        val forcedPortraitLetter = PdfStudioHelpers.computePhotoPageGeometry(
            imageWidthPx = 4000,
            imageHeightPx = 2000,
            config = PdfPhotoBundleConfig(
                pageSize = PdfPageSize.US_LETTER,
                orientation = PdfOrientation.PORTRAIT,
                margin = PdfMarginPreset.STANDARD
            )
        )
        assertEquals(612, forcedPortraitLetter.pageWidthPt)
        assertEquals(792, forcedPortraitLetter.pageHeightPt)
        assertTrue(forcedPortraitLetter.drawLeft >= 47.9f)
    }

    @Test
    fun photoPageGeometry_fitImageCapsLongEdgeAndSampleSizeScalesPowersOfTwo() {
        val fit = PdfStudioHelpers.computePhotoPageGeometry(
            imageWidthPx = 2400,
            imageHeightPx = 1200,
            config = PdfPhotoBundleConfig(
                pageSize = PdfPageSize.FIT_IMAGE,
                margin = PdfMarginPreset.NONE,
                quality = PdfQualityPreset.BALANCED
            )
        )
        assertEquals(1200, fit.pageWidthPt)
        assertEquals(600, fit.pageHeightPt)

        assertEquals(1, PdfStudioHelpers.calculateSampleSize(1200, 900, 1600))
        assertEquals(2, PdfStudioHelpers.calculateSampleSize(4000, 3000, 1600))
        assertEquals(4, PdfStudioHelpers.calculateSampleSize(8000, 6000, 1600))
    }

    @Test
    fun studioModeFromKey_defaultsSafelyToMerge() {
        assertEquals(PdfStudioMode.ORGANIZE, PdfStudioMode.fromKey("organize"))
        assertEquals(PdfStudioMode.PHOTOS_TO_PDF, PdfStudioMode.fromKey("PHOTOS_TO_PDF"))
        assertEquals(PdfStudioMode.MERGE, PdfStudioMode.fromKey("unknown_mode"))
    }
}
