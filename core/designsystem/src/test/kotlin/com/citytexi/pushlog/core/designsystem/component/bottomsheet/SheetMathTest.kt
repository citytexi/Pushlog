package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetMathTest {
    @Test
    fun closesOnlyPastQuarterOfVisibleHeight() {
        assertEquals(0, target(offset = 250f, velocity = 0f))
        assertEquals(SHEET_CLOSED, target(offset = 250.1f, velocity = 0f))
    }

    @Test
    fun closesOnlyAboveVelocityThreshold() {
        assertEquals(0, target(offset = 10f, velocity = 400f))
        assertEquals(SHEET_CLOSED, target(offset = 10f, velocity = 400.1f))
        assertEquals(0, target(offset = 100f, velocity = -5000f))
    }

    @Test
    fun picksNearestOfSeveralOpenOffsets() {
        assertEquals(1, target(offset = 380f, velocity = 0f, openOffsets = listOf(0f, 400f)))
        assertEquals(SHEET_CLOSED, target(offset = 660f, velocity = 0f, openOffsets = listOf(0f, 400f)))
    }

    @Test
    fun maxHeightStaysBelowTopInsetAndGrowsBehindKeyboard() {
        assertEquals(720, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 0))
        assertEquals(700, sheetMaxHeight(windowHeight = 800, topInset = 100, imeBottom = 0))
        assertEquals(776, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 300))
    }

    private fun target(
        offset: Float,
        velocity: Float,
        openOffsets: List<Float> = listOf(0f),
    ) = sheetReleaseTarget(offset, velocity, openOffsets, visibleHeight = 1000f, velocityThreshold = 400f)
}
