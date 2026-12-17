package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QuantityPickerRulesTest {
    @Test
    fun incrementAndDecrementClampAtBounds() {
        assertEquals(5, quantityIncrement(4, 2, 5))
        assertEquals(1, quantityDecrement(2, 2, 1))
        assertEquals(3, quantityIncrement(1, 2, 5))
    }

    @Test
    fun stepLargerThanRangeClampsToBound() {
        assertEquals(3, quantityIncrement(0, 5, 3))
        assertEquals(0, quantityDecrement(3, 5, 0))
    }

    @Test
    fun noOverflowNearIntLimits() {
        assertEquals(Int.MAX_VALUE, quantityIncrement(Int.MAX_VALUE - 1, 10, Int.MAX_VALUE))
        assertEquals(Int.MIN_VALUE, quantityDecrement(Int.MIN_VALUE + 1, 10, Int.MIN_VALUE))
    }

    @Test
    fun valueAtIntLimitStaysAtBound() {
        assertEquals(Int.MAX_VALUE, quantityIncrement(Int.MAX_VALUE, 1, Int.MAX_VALUE))
        assertEquals(Int.MIN_VALUE, quantityDecrement(Int.MIN_VALUE, 1, Int.MIN_VALUE))
    }

    @Test
    fun maxStepAcrossFullIntRange() {
        assertEquals(Int.MAX_VALUE, quantityIncrement(0, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(-1, quantityIncrement(Int.MIN_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Int.MAX_VALUE - 1, quantityIncrement(-1, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Int.MIN_VALUE + 1, quantityDecrement(0, Int.MAX_VALUE, Int.MIN_VALUE))
        assertEquals(0, quantityDecrement(Int.MAX_VALUE, Int.MAX_VALUE, Int.MIN_VALUE))
        assertEquals(Int.MIN_VALUE + 2, quantityDecrement(1, Int.MAX_VALUE, Int.MIN_VALUE))
    }

    @Test
    fun offGridValueIsValid() {
        requireQuantityArgs(value = 3, min = 0, max = 10, step = 2)
    }

    @Test
    fun requireRejectsBadArgsWithoutValues() {
        assertRejected("min must be <= max", value = 5, min = 6, max = 5, step = 1)
        assertRejected("step must be > 0", value = 1, min = 0, max = 5, step = 0)
        assertRejected("value must be in min..max", value = 9, min = 0, max = 5, step = 1)
    }

    @Test
    fun removeShowsOnlyAtMinWhenRemovable() {
        assertTrue(quantityShowsRemove(1, 1, true))
        assertFalse(quantityShowsRemove(2, 1, true))
        assertFalse(quantityShowsRemove(1, 1, false))
    }

    private fun assertRejected(
        expected: String,
        value: Int,
        min: Int,
        max: Int,
        step: Int,
    ) {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                requireQuantityArgs(value = value, min = min, max = max, step = step)
            }
        assertEquals(expected, error.message)
        listOf("9", "6").forEach { assertFalse(error.message.orEmpty().contains(it)) }
    }
}
