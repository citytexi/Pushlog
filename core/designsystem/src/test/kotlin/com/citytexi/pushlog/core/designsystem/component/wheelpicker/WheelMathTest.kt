package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WheelMathTest {
    @Test
    fun requireRejectsEmptyMissingDuplicate() {
        val empty =
            assertThrows(IllegalArgumentException::class.java) {
                requireWheelItems(emptyList<Int>(), 1)
            }
        assertEquals("items must not be empty", empty.message)
        val missing =
            assertThrows(IllegalArgumentException::class.java) {
                requireWheelItems(listOf(1, 2), 3)
            }
        assertEquals("value must be in items", missing.message)
        val duplicate =
            assertThrows(IllegalArgumentException::class.java) {
                requireWheelItems(listOf(1, 1), 1)
            }
        assertEquals("items must not contain duplicates", duplicate.message)
        requireWheelItems(listOf(1, 2), 2)
    }

    @Test
    fun loopIndexWraps() {
        assertEquals(11, wheelIndex(-1, 12))
        assertEquals(0, wheelIndex(24, 12))
    }

    @Test
    fun boundedSnapClamps() {
        assertEquals(4, wheelSnapCell(7.4f, 5, loop = false))
        assertEquals(0, wheelSnapCell(-2f, 5, loop = false))
        assertEquals(-2, wheelSnapCell(-2.3f, 5, loop = true))
    }

    @Test
    fun clampCellKeepsLoopUntouched() {
        assertEquals(-7, wheelClampCell(-7, 5, loop = true))
        assertEquals(0, wheelClampCell(-7, 5, loop = false))
        assertEquals(4, wheelClampCell(9, 5, loop = false))
    }

    @Test
    fun nearestCellPicksClosestTurn() {
        assertEquals(12, wheelNearestCell(11.6f, 0, 12, loop = true))
        assertEquals(-1, wheelNearestCell(0.2f, 11, 12, loop = true))
        assertEquals(3, wheelNearestCell(40f, 3, 5, loop = false))
    }

    @Test
    fun stepDeltaAcrossManyTurns() {
        assertEquals(30, wheelStepDelta(5, 35))
        assertEquals(-25, wheelStepDelta(0, -25))
    }

    @Test
    fun motionMillisCapped() {
        assertEquals(260, wheelMotionMillis(1))
        assertEquals(360, wheelMotionMillis(5))
        assertEquals(360, wheelMotionMillis(40))
        assertEquals(260, wheelMotionMillis(-1))
    }

    @Test
    fun keyTargets() {
        assertEquals(12, wheelKeyTarget(11, WheelKey.DOWN, 12, loop = true))
        assertEquals(4, wheelKeyTarget(4, WheelKey.DOWN, 5, loop = false))
        assertEquals(0, wheelKeyTarget(3, WheelKey.HOME, 5, loop = false))
        assertEquals(0, wheelKeyTarget(0, WheelKey.UP, 5, loop = false))
        assertEquals(-1, wheelKeyTarget(0, WheelKey.UP, 12, loop = true))
        assertEquals(4, wheelKeyTarget(1, WheelKey.END, 5, loop = false))
        assertEquals(24, wheelKeyTarget(25, WheelKey.HOME, 12, loop = true))
        assertEquals(23, wheelKeyTarget(25, WheelKey.END, 12, loop = true))
    }
}
