package com.citytexi.pushlog.core.designsystem.component.icon

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** 24x24 viewBox를 24px에 그려, 원은 칠해지고 안쪽 기호는 뚫려 있는지 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CircleIconDrawingTest {
    @Test
    fun exclamationCircleKeepsMarkHollow() {
        val pixels = render { drawExclamationCircleIcon(Color.Black) }
        assertFilled(pixels, 4, 12)
        assertEmpty(pixels, 12, 9)
        assertEmpty(pixels, 1, 1)
    }

    @Test
    fun checkmarkCircleKeepsCheckHollow() {
        val pixels = render { drawCheckmarkCircleIcon(Color.Black) }
        assertFilled(pixels, 4, 12)
        assertEmpty(pixels, 11, 15)
        assertEmpty(pixels, 1, 1)
    }

    private fun render(icon: DrawScope.() -> Unit): PixelMap {
        val image = ImageBitmap(SIZE_PX, SIZE_PX)
        val size = Size(SIZE_PX.toFloat(), SIZE_PX.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size, icon)
        return image.toPixelMap()
    }

    private fun assertFilled(
        pixels: PixelMap,
        x: Int,
        y: Int,
    ) {
        val alpha = pixels[x, y].alpha
        assertTrue("($x, $y) alpha $alpha should be filled", alpha > FILLED)
    }

    private fun assertEmpty(
        pixels: PixelMap,
        x: Int,
        y: Int,
    ) {
        val alpha = pixels[x, y].alpha
        assertTrue("($x, $y) alpha $alpha should be empty", alpha < EMPTY)
    }

    private companion object {
        const val SIZE_PX = 24
        const val FILLED = 0.9f
        const val EMPTY = 0.1f
    }
}
