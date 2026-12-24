package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PushlogGradientTest {
    @Test
    fun shimmerValuesFollowSeed() {
        assertStops(LightPushlogColors.gradient.shimmerNeutral, 0xFFFFFF, middleAlpha = 0xAB)
        assertStops(DarkPushlogColors.gradient.shimmerNeutral, 0xFFFFFF, middleAlpha = 0x1A)
        assertStops(LightPushlogColors.gradient.shimmerMagic, 0xFFF9F5, middleAlpha = 0xCC)
        assertStops(DarkPushlogColors.gradient.shimmerMagic, 0xFFF9F5, middleAlpha = 0x1A)
    }

    @Test
    fun rejectsSingleStop() = assertRejected(0f)

    @Test
    fun rejectsNegativePosition() = assertRejected(-0.1f, 1f)

    @Test
    fun rejectsPositionAboveOne() = assertRejected(0f, 1.1f)

    @Test
    fun rejectsDescendingPositions() = assertRejected(0.5f, 0.2f)

    @Test
    fun rejectsNanPosition() = assertRejected(0f, Float.NaN)

    @Test
    fun allowsNonZeroFirstPosition() {
        gradientOf(0.2f, 1f)
    }

    @Test
    fun allowsEqualPositions() {
        gradientOf(0f, 0.5f, 0.5f, 1f)
    }

    private fun assertRejected(vararg positions: Float) {
        assertThrows(IllegalArgumentException::class.java) { gradientOf(*positions) }
    }

    private fun gradientOf(vararg positions: Float) = PushlogGradient(positions.map { PushlogGradientStop(it, Color.White) })

    private fun assertStops(
        gradient: PushlogGradient,
        rgb: Int,
        middleAlpha: Int,
    ) {
        val edge = Color(rgb)
        val middle = Color((middleAlpha shl 24) or rgb)
        assertEquals(
            listOf(
                PushlogGradientStop(0f, edge.copy(alpha = 0f)),
                PushlogGradientStop(0.46f, middle),
                PushlogGradientStop(0.54f, middle),
                PushlogGradientStop(1f, edge.copy(alpha = 0f)),
            ),
            gradient.stops,
        )
    }
}
