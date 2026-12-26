package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.citytexi.pushlog.core.designsystem.component.overlay.ArrowDirection
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HelpBubbleArrowTest {
    @Test
    fun tipIsOnTheSideItPointsTo() =
        forEachDirection { direction, pixels ->
            // 둥근 끝의 맨 끝 줄은 비어 있어 두 줄 안쪽을 본다.
            assertEquals("$direction tip", 1f, pixels.alphaAt(direction, fromTip = 2, across = WIDTH / 2))
            assertEquals("$direction first corner", 0f, pixels.alphaAt(direction, fromTip = 0, across = 0))
            assertEquals("$direction last corner", 0f, pixels.alphaAt(direction, fromTip = 0, across = WIDTH - 1))
        }

    @Test
    fun baseOverlapsBodyByOnePixel() =
        forEachDirection { direction, pixels ->
            listOf(0, WIDTH / 2, WIDTH - 1).forEach { across ->
                assertEquals("$direction overlap at $across", 1f, pixels.alphaAt(direction, fromTip = HEIGHT, across = across))
                assertEquals("$direction beyond at $across", 0f, pixels.alphaAt(direction, fromTip = HEIGHT + 1, across = across))
            }
        }

    private fun forEachDirection(check: (ArrowDirection, PixelMap) -> Unit) = ArrowDirection.entries.forEach { check(it, draw(it)) }

    /** 노드 밖에 그려지는 겹침도 보이게 노드 둘레에 [MARGIN]을 둔다. */
    private fun draw(direction: ArrowDirection): PixelMap {
        val isVertical = direction == ArrowDirection.UP || direction == ArrowDirection.DOWN
        val width = (if (isVertical) WIDTH else HEIGHT) + MARGIN * 2
        val height = (if (isVertical) HEIGHT else WIDTH) + MARGIN * 2
        val bitmap = ImageBitmap(width, height)
        val path = helpBubbleArrowPath(Size(WIDTH.toFloat(), HEIGHT.toFloat()), TIP_RADIUS)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
            inset(MARGIN.toFloat()) { drawHelpBubbleArrow(path, direction, Color.Black) }
        }
        return bitmap.toPixelMap()
    }

    /** [fromTip]은 노드의 끝 쪽 변에서 몸통 쪽으로 센 줄, [across]는 그 줄 안의 자리다. */
    private fun PixelMap.alphaAt(
        direction: ArrowDirection,
        fromTip: Int,
        across: Int,
    ): Float {
        val near = MARGIN + fromTip
        val far = MARGIN + HEIGHT - 1 - fromTip
        val side = MARGIN + across
        return when (direction) {
            ArrowDirection.UP -> this[side, near]
            ArrowDirection.DOWN -> this[side, far]
            ArrowDirection.LEFT -> this[near, side]
            ArrowDirection.RIGHT -> this[far, side]
        }.alpha
    }

    private companion object {
        const val WIDTH = 12
        const val HEIGHT = 8
        const val TIP_RADIUS = 2f
        const val MARGIN = 4
    }
}
