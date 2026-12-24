package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ArrowMathTest {
    private val boundary = IntRect(16, 16, 384, 784)
    private val anchor = IntRect(180, 380, 220, 420)
    private val body = IntSize(100, 60)
    private val arrow = ArrowSpec(width = 12, height = 8, cornerPadding = 14, gutter = 4)

    @Test
    fun pointsAtAnchorCenterInTwelveDirections() {
        PushlogPlacement.entries.forEach { placement ->
            val result = position(placement)

            assertPointsAtAnchorCenter(placement, result)
            assertEquals("$placement", ltrDirection(placement), result.direction)
        }
    }

    @Test
    fun rtlPointsAtAnchorCenter() {
        PushlogPlacement.entries.forEach { placement ->
            assertPointsAtAnchorCenter(placement, position(placement, layoutDirection = LayoutDirection.Rtl))
        }
        assertEquals(
            ArrowDirection.LEFT,
            position(PushlogPlacement.START, layoutDirection = LayoutDirection.Rtl).direction,
        )
        assertEquals(
            ArrowDirection.RIGHT,
            position(PushlogPlacement.END, layoutDirection = LayoutDirection.Rtl).direction,
        )
    }

    @Test
    fun directionFollowsFlip() {
        val high = IntRect(180, 40, 220, 80)

        val result = position(PushlogPlacement.TOP, anchor = high)

        assertEquals(ArrowDirection.UP, result.direction)
        assertEquals(high.bottom + arrow.gutter + arrow.height, result.bodyInHost.top)
    }

    @Test
    fun smallAnchorShiftsBody() {
        mapOf(24 to 8, 32 to 4, 40 to 0).forEach { (width, shift) ->
            val small = IntRect(180, 380, 180 + width, 420)

            val result = position(PushlogPlacement.TOP_START, anchor = small)

            assertEquals("width $width", small.left - shift, result.bodyInHost.left)
            assertEquals("width $width", small.center.x, result.tipInHost.x)
        }
    }

    @Test
    fun edgeKeepsMarginThenCornerPadding() {
        mapOf(12 to 24, 28 to 8, 36 to 0).forEach { (center, gap) ->
            val result = position(PushlogPlacement.TOP, anchor = IntRect(center - 12, 380, center + 12, 420))

            assertEquals("center $center", 16, result.bodyInHost.left)
            assertEquals("center $center", 36, result.tipInHost.x)
            assertEquals("center $center", gap, result.tipInHost.x - center)
        }
    }

    @Test
    fun farEdgeKeepsMarginThenCornerPadding() {
        mapOf(388 to 24, 372 to 8, 364 to 0).forEach { (center, gap) ->
            val result = position(PushlogPlacement.TOP, anchor = IntRect(center - 12, 380, center + 12, 420))

            assertEquals("center $center", 384, result.bodyInHost.right)
            assertEquals("center $center", 364, result.tipInHost.x)
            assertEquals("center $center", gap, center - result.tipInHost.x)
        }
    }

    @Test
    fun bottomEdgeKeepsMarginThenCornerPadding() {
        val result = position(PushlogPlacement.END, anchor = IntRect(100, 760, 140, 784))

        assertEquals(784, result.bodyInHost.bottom)
        assertEquals("the anchor center is 772", 764, result.tipInHost.y)
    }

    @Test
    fun fractionalDensityKeepsCornerPadding() {
        listOf(2.625f, 1.75f, 2.25f, 2.75f).forEach { density ->
            val spec =
                with(Density(density)) {
                    ArrowSpec(12.dp.roundToPx(), 8.dp.roundToPx(), 14.dp.roundToPx(), 4.dp.roundToPx())
                }
            val square = IntSize(spec.minBodyLength, spec.minBodyLength)

            PushlogPlacement.entries.forEach { placement ->
                val result =
                    position(
                        placement,
                        anchor = IntRect(480, 480, 521, 521),
                        boundary = IntRect(0, 0, 1000, 1000),
                        body = square,
                        arrow = spec,
                    )

                val (before, after) = result.cornerGaps(placement.isVertical)
                assertTrue("$density $placement before $before", before >= spec.cornerPadding)
                assertTrue("$density $placement after $after", after >= spec.cornerPadding)
            }
        }
    }

    @Test
    fun tinyBodyDoesNotThrow() {
        listOf(PushlogPlacement.TOP, PushlogPlacement.BOTTOM, PushlogPlacement.START, PushlogPlacement.END).forEach { placement ->
            (0..59).forEach { length ->
                val result = position(placement, body = IntSize(length, length))

                listOf(result.body, result.strip, result.arrow).forEach {
                    assertTrue("$placement $length $it", it.width >= 0 && it.height >= 0)
                }
                assertEquals("$placement $length", IntSize(length, length), result.body.size)
            }
        }
    }

    @Test
    fun shortBodyCentersArrow() {
        listOf(PushlogPlacement.TOP, PushlogPlacement.BOTTOM, PushlogPlacement.START, PushlogPlacement.END).forEach { placement ->
            (12..39).forEach { length ->
                val (before, after) = position(placement, body = IntSize(length, length)).cornerGaps(placement.isVertical)

                assertTrue("$placement $length before $before after $after", before >= 0 && after >= 0)
                assertTrue("$placement $length before $before after $after", abs(before - after) <= 1)
            }
        }
    }

    @Test
    fun arrowHiddenPastFarEdge() {
        // 양쪽 자리가 같아 원하는 쪽을 지키고, 경계에 걸린 창이 앵커를 덮는다.
        mapOf(
            PushlogPlacement.TOP to IntSize(100, 396),
            PushlogPlacement.BOTTOM to IntSize(100, 396),
            PushlogPlacement.START to IntSize(196, 60),
            PushlogPlacement.END to IntSize(196, 60),
        ).forEach { (placement, reaching) ->
            val past =
                if (placement.isVertical) {
                    IntSize(reaching.width, reaching.height + 1)
                } else {
                    IntSize(reaching.width + 1, reaching.height)
                }

            val atEdge = position(placement, body = reaching)
            val beyond = position(placement, body = past)

            assertEquals("$placement", ltrDirection(placement), beyond.direction)
            assertTrue("$placement at the far edge", atEdge.isArrowVisible)
            assertFalse("$placement past the far edge", beyond.isArrowVisible)
            assertEquals("$placement keeps the strip", atEdge.strip.size, beyond.strip.size)
        }
    }

    @Test
    fun liftedAnchorArrow() {
        val halfHeight = anchor.height / 2

        assertTrue(lifted(PushlogPlacement.TOP, by = 200).isArrowVisible)
        listOf(PushlogPlacement.START, PushlogPlacement.END).forEach { placement ->
            assertTrue("$placement", lifted(placement, by = halfHeight).isArrowVisible)
            assertFalse("$placement", lifted(placement, by = halfHeight + 1).isArrowVisible)
        }
    }

    @Test
    fun offscreenAnchorCarriesBody() {
        val offscreen = IntRect(-100, 380, -60, 420)

        val result = position(PushlogPlacement.TOP, anchor = offscreen)

        assertEquals(offscreen.right, result.bodyInHost.left)
        assertEquals(arrow.cornerPadding, result.arrow.left)
    }

    @Test
    fun constraintsReserveArrow() {
        val top = constraints(PushlogPlacement.TOP)
        val end = constraints(PushlogPlacement.END)

        assertEquals(Constraints(minWidth = 40, maxWidth = 280, maxHeight = 760), top)
        assertEquals(0, end.minWidth)
        assertEquals(40, end.minHeight)
        assertEquals(768, end.maxHeight)
    }

    @Test
    fun constraintsKeepWidthBesideWideAnchor() {
        val wide = constraints(PushlogPlacement.START, anchor = IntRect(0, 380, 400, 420))
        val roomy = constraints(PushlogPlacement.START, anchor = IntRect(220, 380, 400, 420))

        assertEquals(140, wide.maxWidth)
        assertEquals(192, roomy.maxWidth)
    }

    @Test
    fun infiniteMaxWidthDoesNotOverflow() {
        val top = constraints(PushlogPlacement.TOP, maxWidth = Constraints.Infinity)
        val start =
            constraints(
                PushlogPlacement.START,
                anchor = IntRect(220, 380, 400, 420),
                maxWidth = Constraints.Infinity,
            )

        assertEquals(368, top.maxWidth)
        assertEquals(192, start.maxWidth)
    }

    @Test
    fun incomingConstraintsCap() {
        val wideBoundary = IntRect(16, 16, 984, 784)
        val incoming = Constraints(maxWidth = 300, maxHeight = 200)

        val top = constraints(PushlogPlacement.TOP, boundary = wideBoundary, maxWidth = 600, incoming = incoming)
        val end = constraints(PushlogPlacement.END, boundary = wideBoundary, maxWidth = 600, incoming = incoming)

        assertEquals(300 to 200 - arrow.height, top.maxWidth to top.maxHeight)
        assertEquals(300 - arrow.height to 200, end.maxWidth to end.maxHeight)
    }

    @Test
    fun crossedLimitsDoNotThrow() {
        val narrowBody = constraints(PushlogPlacement.TOP, maxWidth = 20)
        assertEquals("the arrow needs its length", 40 to 40, narrowBody.minWidth to narrowBody.maxWidth)

        listOf(IntRect(16, 16, 21, 21), IntRect(100, 100, 50, 50)).forEach { small ->
            val length = small.width.coerceAtLeast(0)
            assertEquals(
                Constraints(minWidth = length, maxWidth = length, maxHeight = 0),
                constraints(PushlogPlacement.TOP, boundary = small),
            )
            assertEquals(
                Constraints(maxWidth = 0, minHeight = length, maxHeight = length),
                constraints(PushlogPlacement.END, boundary = small),
            )
        }
    }

    private fun assertPointsAtAnchorCenter(
        placement: PushlogPlacement,
        result: ArrowPosition,
    ) {
        val vertical = placement.isVertical
        val tip = result.tipInHost
        val gap =
            when (result.direction) {
                ArrowDirection.DOWN -> anchor.top - tip.y
                ArrowDirection.UP -> tip.y - anchor.bottom
                ArrowDirection.RIGHT -> anchor.left - tip.x
                ArrowDirection.LEFT -> tip.x - anchor.right
            }
        val (before, after) = result.cornerGaps(vertical)

        assertEquals("$placement", if (vertical) 200 else 400, if (vertical) tip.x else tip.y)
        assertEquals("$placement", arrow.gutter, gap)
        assertTrue("$placement before $before", before >= arrow.cornerPadding)
        assertTrue("$placement after $after", after >= arrow.cornerPadding)
        assertTrue("$placement", result.isArrowVisible)
        assertEquals("$placement", body, result.body.size)
        assertFalse("$placement", result.body.overlaps(result.strip))
        val union =
            IntSize(
                maxOf(result.body.right, result.strip.right),
                maxOf(result.body.bottom, result.strip.bottom),
            )
        assertEquals("$placement", result.windowSize, union)
        assertEquals("$placement", result.arrow, result.arrow.intersect(result.strip))
    }

    private fun ltrDirection(placement: PushlogPlacement) =
        when (placement) {
            PushlogPlacement.TOP, PushlogPlacement.TOP_START, PushlogPlacement.TOP_END -> ArrowDirection.DOWN
            PushlogPlacement.BOTTOM, PushlogPlacement.BOTTOM_START, PushlogPlacement.BOTTOM_END -> ArrowDirection.UP
            PushlogPlacement.START, PushlogPlacement.START_TOP, PushlogPlacement.START_BOTTOM -> ArrowDirection.RIGHT
            PushlogPlacement.END, PushlogPlacement.END_TOP, PushlogPlacement.END_BOTTOM -> ArrowDirection.LEFT
        }

    private val ArrowPosition.bodyInHost get() = body.translate(offset)
    private val ArrowPosition.tipInHost get() = offset + tip

    /** 몸통의 앞 끝과 뒤 끝에서 화살표까지. */
    private fun ArrowPosition.cornerGaps(vertical: Boolean): Pair<Int, Int> =
        if (vertical) {
            arrow.left - body.left to body.right - arrow.right
        } else {
            arrow.top - body.top to body.bottom - arrow.bottom
        }

    private fun lifted(
        placement: PushlogPlacement,
        by: Int,
    ) = position(placement, liftedAnchor = anchor.translate(0, -by))

    private fun position(
        placement: PushlogPlacement,
        anchor: IntRect = this.anchor,
        liftedAnchor: IntRect = anchor,
        boundary: IntRect = this.boundary,
        body: IntSize = this.body,
        arrow: ArrowSpec = this.arrow,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = arrowPosition(anchor, liftedAnchor, boundary, body, placement, arrow, layoutDirection)

    private fun constraints(
        placement: PushlogPlacement,
        anchor: IntRect = this.anchor,
        boundary: IntRect = this.boundary,
        maxWidth: Int = 280,
        incoming: Constraints = Constraints(),
    ) = bodyConstraints(anchor, boundary, placement, arrow, maxWidth, minWidthWhenCramped = 140, incoming = incoming)
}
