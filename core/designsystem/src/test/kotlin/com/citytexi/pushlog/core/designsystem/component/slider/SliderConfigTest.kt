package com.citytexi.pushlog.core.designsystem.component.slider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SliderConfigTest {
    @Test
    fun stepGridRoundsAndClamps() {
        val c = SliderConfig(0f..10f, step = 0.5f, allowedValues = null)
        assertEquals(2.5f, c.normalize(2.6f), 0f)
        assertEquals(10f, c.normalize(12f), 0f)
        assertEquals(0f, c.normalize(-3f), 0f)
    }

    @Test
    fun stepGridIsAnchoredAtRangeStart() {
        val c = SliderConfig(1f..10f, step = 2f, allowedValues = null)
        assertEquals(3f, c.normalize(3.4f), 0f)
        assertEquals(10f, c.normalize(10f), 0f)
    }

    @Test
    fun stepDecimalsRemoveFloatNoise() {
        assertEquals(0.3f, SliderConfig(0f..1f, 0.1f, null).normalize(0.30000004f), 0f)
    }

    @Test
    fun continuousOnlyClamps() {
        val c = SliderConfig(0f..1f, null, null)
        assertEquals(0.123f, c.normalize(0.123f), 0f)
        assertEquals(1f, c.normalize(2f), 0f)
    }

    @Test
    fun allowedValuesPickNearestFirstOnTieNoClamp() {
        val c = SliderConfig(0f..10f, null, listOf(0f, 4f, 8f, 20f))
        assertEquals(4f, c.normalize(5f), 0f)
        assertEquals(0f, c.normalize(2f), 0f)
        assertEquals(20f, c.normalize(50f), 0f)
    }

    @Test
    fun minStepsViolationDiscardsUpdate() {
        val c = SliderConfig(0f..10f, 1f, null, minStepsBetweenThumbs = 2)
        assertNull(c.update(listOf(2f, 5f), 0, 4f))
        assertEquals(listOf(3f, 5f), c.update(listOf(2f, 5f), 0, 3f))
    }

    @Test
    fun minStepsIgnoredForAllowedValues() {
        val c = SliderConfig(0f..10f, null, listOf(0f, 1f, 5f), minStepsBetweenThumbs = 3)
        assertEquals(listOf(1f, 5f), c.update(listOf(0f, 5f), 0, 1f))
    }

    @Test
    fun crossingThumbsSorted() {
        assertEquals(listOf(5f, 7f), SliderConfig(0f..10f, 1f, null).update(listOf(2f, 5f), 0, 7f))
    }

    @Test
    fun sameValueReturnsNull() {
        assertNull(SliderConfig(0f..10f, 1f, null).update(listOf(3f), 0, 3.2f))
    }

    @Test
    fun continuousKeyStepIsOnePercent() {
        assertEquals(0.5f, SliderConfig(0f..50f, null, null).keyStep, 0f)
        assertEquals(2f, SliderConfig(0f..50f, 2f, null).keyStep, 0f)
    }

    @Test
    fun keyTargetStepModeMovesAndClamps() {
        val c = SliderConfig(0f..10f, 1f, null)
        assertEquals(6f, c.keyTarget(5f, +1, 1), 0f)
        assertEquals(0f, c.keyTarget(5f, -1, 10), 0f)
        assertEquals(10f, c.keyTarget(5f, +1, 10), 0f)
    }

    @Test
    fun keyTargetAllowedMovesToNextAllowed() {
        val c = SliderConfig(0f..100f, null, listOf(0f, 50f, 100f))
        assertEquals(50f, c.keyTarget(0f, +1, 1), 0f)
        assertEquals(100f, c.keyTarget(0f, +1, 5), 0f)
        assertEquals(0f, c.keyTarget(50f, -1, 1), 0f)
        assertEquals(0f, c.keyTarget(0f, -1, 1), 0f)
    }

    @Test
    fun accessibilityStepsPerMode() {
        assertEquals(9, SliderConfig(0f..10f, 1f, null).accessibilitySteps)
        assertEquals(1, SliderConfig(0f..100f, null, listOf(0f, 50f, 100f)).accessibilitySteps)
        assertEquals(0, SliderConfig(0f..100f, null, listOf(0f)).accessibilitySteps)
        assertEquals(0, SliderConfig(0f..1f, null, null).accessibilitySteps)
    }

    @Test
    fun accessibilityTargetSkipsToNextAllowed() {
        val c = SliderConfig(0f..100f, null, listOf(0f, 50f, 100f))
        assertEquals(50f, c.accessibilityTarget(0f, 5f), 0f)
        assertEquals(0f, c.accessibilityTarget(50f, 45f), 0f)
    }

    @Test
    fun accessibilityTargetUsesNormalizedRequestWhenItMoves() {
        val c = SliderConfig(0f..10f, 1f, null)
        assertEquals(7f, c.accessibilityTarget(5f, 6.8f), 0f)
        assertEquals(6f, c.accessibilityTarget(5f, 5.2f), 0f)
    }

    @Test
    fun requireMessagesHaveNoValues() {
        assertMessage("valueRange must not be empty") { SliderConfig(0f..0f, null, null) }
        assertMessage("step must be > 0") { SliderConfig(0f..1f, 0f, null) }
        assertMessage("allowedValues must not be empty") { SliderConfig(0f..1f, null, emptyList()) }
    }

    @Test
    fun nameRequired() {
        assertThrows(IllegalArgumentException::class.java) { requireSliderName(null, null) }
        assertEquals("음량", requireSliderName(null, "음량"))
        assertEquals("볼륨", requireSliderName("볼륨", "음량"))
    }

    private fun assertMessage(
        expected: String,
        block: () -> Unit,
    ) {
        val error = assertThrows(IllegalArgumentException::class.java) { block() }
        assertEquals(expected, error.message)
    }
}
