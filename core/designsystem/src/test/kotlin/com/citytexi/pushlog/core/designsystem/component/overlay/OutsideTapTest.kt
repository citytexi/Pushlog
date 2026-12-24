package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutsideTapTest {
    @Test
    fun smallAnchorGrowsAroundCenter() {
        assertEquals(Rect(88f, 188f, 136f, 236f), anchorTapArea(Rect(100f, 200f, 124f, 224f), MIN_SIZE))
        assertEquals(Rect(100f, 186f, 160f, 234f), anchorTapArea(Rect(100f, 200f, 160f, 220f), MIN_SIZE))
    }

    @Test
    fun hiddenAnchorHasNoArea() {
        assertNull(anchorTapArea(Rect.Zero, MIN_SIZE))
        assertNull("clipped to a line", anchorTapArea(Rect(100f, 200f, 124f, 200f), MIN_SIZE))
    }

    @Test
    fun clearedCoordinatesAreNotOutside() {
        assertFalse(isOutsideTap(0f, 0f, pressure = 0f, anchorArea = null))
        assertFalse("rotated screen", isOutsideTap(0f, 1080f, pressure = 0f, anchorArea = null))
        assertFalse(isOutsideTap(0f, 0f, pressure = 0f, anchorArea = Rect(88f, 188f, 136f, 236f)))
    }

    @Test
    fun grownAnchorIsNotOutside() {
        val area = anchorTapArea(Rect(100f, 200f, 124f, 224f), MIN_SIZE)

        assertFalse(isOutsideTap(89f, 189f, pressure = 1f, anchorArea = area))
        assertTrue(isOutsideTap(87f, 189f, pressure = 1f, anchorArea = area))
        assertTrue(isOutsideTap(89f, 237f, pressure = 1f, anchorArea = area))
    }

    @Test
    fun everyRealTapIsOutsideWithoutArea() {
        assertTrue(isOutsideTap(112f, 212f, pressure = 1f, anchorArea = null))
        assertTrue("on the top left corner of the screen", isOutsideTap(0f, 0f, pressure = 1f, anchorArea = null))
        assertTrue("on the left edge of the screen", isOutsideTap(0f, 212f, pressure = 1f, anchorArea = null))
        assertTrue("on the top edge of the screen", isOutsideTap(112f, 0f, pressure = 1f, anchorArea = null))
    }

    private companion object {
        const val MIN_SIZE = 48f
    }
}
