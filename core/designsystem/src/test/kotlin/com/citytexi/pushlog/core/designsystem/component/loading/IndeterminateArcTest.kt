package com.citytexi.pushlog.core.designsystem.component.loading

import org.junit.Assert.assertEquals
import org.junit.Test

class IndeterminateArcTest {
    @Test
    fun sweepFollowsSeedKeyframes() {
        assertEquals(0f, indeterminateArc(0f).sweepAngle, 0.5f)
        assertEquals(149.4f, indeterminateArc(400f).sweepAngle, 0.5f)
        assertEquals(301f, indeterminateArc(664f).sweepAngle, 1f)
        assertEquals(234f, indeterminateArc(800f).sweepAngle, 1f)
        assertEquals(0f, indeterminateArc(1200f).sweepAngle, 0.5f)
        assertEquals(-90f, indeterminateArc(0f).startAngle, 0.01f)
    }
}
