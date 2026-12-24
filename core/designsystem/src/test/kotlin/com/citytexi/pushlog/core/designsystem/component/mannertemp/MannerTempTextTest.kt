package com.citytexi.pushlog.core.designsystem.component.mannertemp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MannerTempTextTest {
    @Test
    fun dropsTrailingZerosOnly() {
        assertEquals("36°C", mannerTempText(36.0))
        assertEquals("36.5°C", mannerTempText(36.5))
        assertEquals("36.46°C", mannerTempText(36.46))
        assertEquals("-5°C", mannerTempText(-5.0))
        assertEquals("100°C", mannerTempText(100.0))
    }

    @Test
    fun zeroHasNoSign() {
        assertEquals("0°C", mannerTempText(0.0))
        assertEquals("0°C", mannerTempText(-0.0))
    }

    @Test
    fun hugeValueHasNoExponent() {
        val text = mannerTempText(1e300)
        assertFalse(text.contains('E'))
        assertTrue(text.endsWith("°C"))
    }
}
