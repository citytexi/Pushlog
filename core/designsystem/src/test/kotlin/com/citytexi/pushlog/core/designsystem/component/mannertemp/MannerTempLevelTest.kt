package com.citytexi.pushlog.core.designsystem.component.mannertemp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MannerTempLevelTest {
    @Test
    fun boundariesIncludeLower() {
        val boundaries = listOf(30.0, 36.0, 36.5, 37.0, 40.0, 45.0, 55.0, 65.0, 80.0)
        val levels = PushlogMannerTempLevel.entries
        assertEquals(levels.drop(1), boundaries.map { mannerTempLevel(it) })
        assertEquals(levels.dropLast(1), boundaries.map { mannerTempLevel(Math.nextDown(it)) })
    }

    @Test
    fun farFiniteValues() {
        assertEquals(PushlogMannerTempLevel.L1, mannerTempLevel(-Double.MAX_VALUE))
        assertEquals(PushlogMannerTempLevel.L10, mannerTempLevel(Double.MAX_VALUE))
    }

    @Test
    fun rejectsNonFinite() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach {
            assertThrows("$it", IllegalArgumentException::class.java) { mannerTempLevel(it) }
        }
    }
}
