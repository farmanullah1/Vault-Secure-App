package com.example.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeClassifierTest {

    private val classifier = SwipeClassifier(slopPx = 10f, deadZonePx = 24f, axisRatio = 1.5f)

    @Test
    fun withinDeadZone_returnsNone() {
        val swipe = classifier.classify(totalDx = 5f, totalDy = 5f, startX = 100f, widthPx = 1000f)
        assertEquals(Swipe.None, swipe)
    }

    @Test
    fun horizontalSwipe_classifiedAsHorizontal() {
        // dx = 60, dy = 10 -> ratio 6.0 > 1.5 -> horizontal
        val swipe = classifier.classify(totalDx = 60f, totalDy = 10f, startX = 100f, widthPx = 1000f)
        assertEquals(Swipe.Horizontal, swipe)
    }

    @Test
    fun verticalSwipe_leftHalf_classifiedAsVerticalLeft() {
        // dy = 60, dx = 10 -> ratio 6.0 > 1.5 -> vertical. startX = 200 < 500 -> leftHalf = true (brightness)
        val swipe = classifier.classify(totalDx = 10f, totalDy = 60f, startX = 200f, widthPx = 1000f)
        assertTrue(swipe is Swipe.Vertical)
        assertEquals(true, (swipe as Swipe.Vertical).leftHalf)
    }

    @Test
    fun verticalSwipe_rightHalf_classifiedAsVerticalRight() {
        val swipe = classifier.classify(totalDx = 10f, totalDy = 60f, startX = 800f, widthPx = 1000f)
        assertTrue(swipe is Swipe.Vertical)
        assertEquals(false, (swipe as Swipe.Vertical).leftHalf)
    }

    @Test
    fun ambiguousSwipe_returnsNone() {
        // dx = 30, dy = 30 -> ratio 1.0 < 1.5 -> ambiguous
        val swipe = classifier.classify(totalDx = 30f, totalDy = 30f, startX = 200f, widthPx = 1000f)
        assertEquals(Swipe.None, swipe)
    }
}
