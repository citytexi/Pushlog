package com.citytexi.pushlog.core.designsystem.component.quantitypicker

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

/** 아이콘을 [SIZE_PX] 정사각형에 그리고, 24x24 viewBox 좌표의 점이 채워졌는지 본다. 점은 모양 가장자리에서 떨어진 곳을 고른다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuantityPickerIconDrawingTest {
    @Test
    fun minusFillsHorizontalBarOnly() {
        val pixels = render(QuantityPickerIcon.MINUS)
        assertFilled(pixels, 12f, 12f)
        assertFilled(pixels, 4f, 12f)
        assertEmpty(pixels, 12f, 6f)
        assertEmpty(pixels, 12f, 18f)
        assertEmpty(pixels, 1.5f, 12f)
    }

    @Test
    fun plusFillsBothBars() {
        val pixels = render(QuantityPickerIcon.PLUS)
        assertFilled(pixels, 12f, 12f)
        assertFilled(pixels, 12f, 4f)
        assertFilled(pixels, 20f, 12f)
        assertEmpty(pixels, 6f, 6f)
        assertEmpty(pixels, 18f, 18f)
    }

    @Test
    fun trashcanKeepsBodyHollow() {
        val pixels = render(QuantityPickerIcon.TRASHCAN)
        assertFilled(pixels, 9.5f, 13f)
        assertFilled(pixels, 14.5f, 13f)
        assertFilled(pixels, 4.6f, 12f)
        assertFilled(pixels, 12f, 2f)
        // 몸통과 뚜껑 안쪽은 EvenOdd로 뚫린 구멍이다.
        assertEmpty(pixels, 12f, 13f)
        assertEmpty(pixels, 7f, 13f)
        assertEmpty(pixels, 12f, 3.75f)
    }

    @Test
    fun iconScalesToDrawArea() {
        val small = render(QuantityPickerIcon.PLUS, sizePx = SIZE_PX / 2)
        assertFilled(small, 20f, 12f, sizePx = SIZE_PX / 2)
        assertEmpty(small, 6f, 6f, sizePx = SIZE_PX / 2)
    }

    private fun render(
        icon: QuantityPickerIcon,
        sizePx: Int = SIZE_PX,
    ): PixelMap {
        val image = ImageBitmap(sizePx, sizePx)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(sizePx.toFloat(), sizePx.toFloat())) {
            draw(icon, Color.Black)
        }
        return image.toPixelMap()
    }

    private fun alphaAt(
        pixels: PixelMap,
        x: Float,
        y: Float,
        sizePx: Int,
    ): Float {
        val scale = sizePx / VIEWBOX
        return pixels[(x * scale).toInt(), (y * scale).toInt()].alpha
    }

    private fun assertFilled(
        pixels: PixelMap,
        x: Float,
        y: Float,
        sizePx: Int = SIZE_PX,
    ) {
        val alpha = alphaAt(pixels, x, y, sizePx)
        assertTrue("($x, $y) alpha $alpha should be filled", alpha > FILLED)
    }

    private fun assertEmpty(
        pixels: PixelMap,
        x: Float,
        y: Float,
        sizePx: Int = SIZE_PX,
    ) {
        val alpha = alphaAt(pixels, x, y, sizePx)
        assertTrue("($x, $y) alpha $alpha should be empty", alpha < EMPTY)
    }

    private companion object {
        const val SIZE_PX = 96
        const val VIEWBOX = 24f
        const val FILLED = 0.9f
        const val EMPTY = 0.1f
    }
}
