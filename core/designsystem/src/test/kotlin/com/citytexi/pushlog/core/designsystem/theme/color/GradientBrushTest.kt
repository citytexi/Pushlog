package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GradientBrushTest {
    @Test
    fun ninetyDegreesRunsLeftToRight() = assertLine(angle = 90f, start = Offset(0f, 50f), end = Offset(200f, 50f))

    @Test
    fun zeroDegreesRunsBottomToTop() = assertLine(angle = 0f, start = Offset(100f, 100f), end = Offset(100f, 0f))

    @Test
    fun twoSeventyDegreesRunsRightToLeft() = assertLine(angle = 270f, start = Offset(200f, 50f), end = Offset(0f, 50f))

    @Test
    fun eightyEightDegreesKeepsCssLineLength() {
        val radians = 88 * PI / 180
        val length = 200 * sin(radians) + 100 * cos(radians)
        val dx = (sin(radians) * length / 2).toFloat()
        val dy = (-cos(radians) * length / 2).toFloat()

        assertLine(angle = 88f, start = Offset(100f - dx, 50f - dy), end = Offset(100f + dx, 50f + dy))
    }

    @Test
    fun brushEqualityFollowsStopsAndAngle() {
        val gradient = LightPushlogColors.gradient.shimmerNeutral

        assertEquals(gradient.toBrush(90f), gradient.copy().toBrush(90f))
        assertNotEquals(gradient.toBrush(90f), gradient.toBrush(88f))
        assertNotEquals(gradient.toBrush(90f), DarkPushlogColors.gradient.shimmerNeutral.toBrush(90f))
    }

    private fun assertLine(
        angle: Float,
        start: Offset,
        end: Offset,
    ) {
        val (actualStart, actualEnd) = gradientLine(Size(200f, 100f), angle)

        assertEquals(start.x, actualStart.x, TOLERANCE)
        assertEquals(start.y, actualStart.y, TOLERANCE)
        assertEquals(end.x, actualEnd.x, TOLERANCE)
        assertEquals(end.y, actualEnd.y, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
