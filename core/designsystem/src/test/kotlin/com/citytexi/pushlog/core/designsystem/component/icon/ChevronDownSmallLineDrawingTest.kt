package com.citytexi.pushlog.core.designsystem.component.icon

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** 24x24 viewBox를 24px에 그려, 꺾인 끝이 아래를 향하는지 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChevronDownSmallLineDrawingTest {
    @Test
    fun pointsDown() {
        val pixels = render()
        assertFilled(pixels, 12, 15)
        assertEmpty(pixels, 12, 9)
    }

    private fun render(): PixelMap {
        val image = ImageBitmap(SIZE_PX, SIZE_PX)
        val size = Size(SIZE_PX.toFloat(), SIZE_PX.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
            drawChevronDownSmallLineIcon(Color.Black)
        }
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

        // 둥근 끝이 걸친 픽셀은 덮임이 1보다 작다.
        const val FILLED = 0.5f
        const val EMPTY = 0.1f
    }
}
