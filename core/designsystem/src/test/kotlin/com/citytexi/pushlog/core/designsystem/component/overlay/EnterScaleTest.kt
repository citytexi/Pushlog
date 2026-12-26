package com.citytexi.pushlog.core.designsystem.component.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class EnterScaleTest {
    private val scale = EnterScale(1.3f)

    @Test
    fun freshOpenStartsAtSeedScale() {
        assertNext(1.3f, progress = 0f, entering = true)
        assertNext(1.15f, progress = 0.5f, entering = true)
        assertNext(1f, progress = 1f, entering = true)
    }

    @Test
    fun openFromStartStaysAtOne() {
        assertNext(1f, progress = 1f, entering = true)
        assertNext(1f, progress = 0.5f, entering = false)
    }

    @Test
    fun openFromStartThenImmediateExitStaysAtOne() {
        assertNext(1f, progress = 1f, entering = false)
        assertNext(1f, progress = 0.5f, entering = false)
    }

    @Test
    fun exitKeepsLastScale() = closeHalfway()

    @Test
    fun reopenContinuesFromHeldScale() {
        closeHalfway()
        assertNext(1.15f, progress = 0.1f, entering = true)
        assertNext(1.075f, progress = 0.55f, entering = true)
        assertNext(1f, progress = 1f, entering = true)
    }

    @Test
    fun progressBelowTurningPointDoesNotGrow() {
        closeHalfway()
        assertNext(1.15f, progress = 0.1f, entering = true)
        assertNext(1.15f, progress = 0.05f, entering = true)
    }

    @Test
    fun turnAtFullProgressIsOne() {
        assertNext(1.3f, progress = 0f, entering = true)
        assertNext(1.3f, progress = 1f, entering = false)
        assertNext(1f, progress = 1f, entering = true)
    }

    @Test
    fun hiddenScaleBelowOneGrowsAndHoldsOnExit() {
        val growing = EnterScale(0.9f)
        assertEquals(0.9f, growing.next(0f, entering = true), 0.0001f)
        assertEquals(0.95f, growing.next(0.5f, entering = true), 0.0001f)
        assertEquals(1f, growing.next(1f, entering = true), 0.0001f)
        assertEquals(1f, growing.next(0.5f, entering = false), 0.0001f)
    }

    private fun closeHalfway() {
        assertNext(1.15f, progress = 0.5f, entering = true)
        assertNext(1.15f, progress = 0.3f, entering = false)
        assertNext(1.15f, progress = 0.1f, entering = false)
    }

    /** 그리기 블록은 한 프레임에 여러 번 불릴 수 있어 같은 인자로 두 번 부른다. */
    private fun assertNext(
        expected: Float,
        progress: Float,
        entering: Boolean,
    ) = repeat(2) { assertEquals("call $it", expected, scale.next(progress, entering), 0.001f) }
}
