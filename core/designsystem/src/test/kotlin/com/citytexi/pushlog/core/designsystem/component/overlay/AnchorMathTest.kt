package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class AnchorMathTest {
    private val boundary = IntRect(0, 0, 1000, 1000)
    private val anchor = IntRect(450, 480, 550, 520)
    private val content = IntSize(200, 100)
    private val limits = AnchorSizeLimits(minWidth = 320, maxWidth = 480, maxHeight = 600, minHeightWhenCramped = 240)

    @Test
    fun placesTwelveDirections() {
        val expected =
            mapOf(
                PushlogPlacement.TOP to IntOffset(400, 370),
                PushlogPlacement.TOP_START to IntOffset(450, 370),
                PushlogPlacement.TOP_END to IntOffset(350, 370),
                PushlogPlacement.BOTTOM to IntOffset(400, 530),
                PushlogPlacement.BOTTOM_START to IntOffset(450, 530),
                PushlogPlacement.BOTTOM_END to IntOffset(350, 530),
                PushlogPlacement.START to IntOffset(240, 450),
                PushlogPlacement.START_TOP to IntOffset(240, 480),
                PushlogPlacement.START_BOTTOM to IntOffset(240, 420),
                PushlogPlacement.END to IntOffset(560, 450),
                PushlogPlacement.END_TOP to IntOffset(560, 480),
                PushlogPlacement.END_BOTTOM to IntOffset(560, 420),
            )

        val actual = PushlogPlacement.entries.associateWith { position(it).offset }

        assertEquals(expected, actual)
        PushlogPlacement.entries.forEach { assertEquals(it, position(it).placement) }
    }

    @Test
    fun rtlSwapsStartAndEnd() {
        assertEquals(IntOffset(560, 450), rtlOffset(PushlogPlacement.START))
        assertEquals(IntOffset(240, 450), rtlOffset(PushlogPlacement.END))
        assertEquals(IntOffset(350, 370), rtlOffset(PushlogPlacement.TOP_START))
        assertEquals(IntOffset(400, 530), rtlOffset(PushlogPlacement.BOTTOM))
    }

    @Test
    fun rtlFlipReportsLogicalPlacement() {
        val side =
            position(
                PushlogPlacement.START,
                anchor = IntRect(900, 480, 980, 520),
                layoutDirection = LayoutDirection.Rtl,
            )
        val aligned =
            position(
                PushlogPlacement.BOTTOM_START,
                anchor = IntRect(0, 480, 80, 520),
                layoutDirection = LayoutDirection.Rtl,
            )

        assertEquals(PushlogPlacement.END, side.placement)
        assertEquals(690, side.offset.x)
        assertEquals(PushlogPlacement.BOTTOM_END, aligned.placement)
        assertEquals(0, aligned.offset.x)
    }

    @Test
    fun flipsWhenPreferredSideIsShort() {
        val result = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 900, 550, 940))

        assertEquals(PushlogPlacement.TOP, result.placement)
        assertEquals(790, result.offset.y)
    }

    @Test
    fun exactFitDoesNotFlip() {
        val fits = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 850, 550, 890))
        val short = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 851, 550, 891))

        assertEquals(PushlogPlacement.BOTTOM, fits.placement)
        assertEquals(PushlogPlacement.TOP, short.placement)
    }

    @Test
    fun bothSidesShortUsesWiderSide() {
        val result =
            position(
                PushlogPlacement.TOP,
                anchor = IntRect(450, 400, 550, 440),
                content = IntSize(200, 600),
            )

        assertEquals(PushlogPlacement.BOTTOM, result.placement)
        assertEquals(400, result.offset.y)
    }

    @Test
    fun equalShortSidesKeepPreferred() {
        val result = position(PushlogPlacement.TOP, content = IntSize(200, 600))

        assertEquals(PushlogPlacement.TOP, result.placement)
    }

    @Test
    fun alignedPlacementFlipsAlignment() {
        val result = position(PushlogPlacement.BOTTOM_START, anchor = IntRect(900, 480, 980, 520))

        assertEquals(PushlogPlacement.BOTTOM_END, result.placement)
        assertEquals(780, result.offset.x)
    }

    @Test
    fun centeredContentShiftsIntoBoundary() {
        val result = position(PushlogPlacement.BOTTOM, anchor = IntRect(0, 480, 40, 520))

        assertEquals(0, result.offset.x)
        assertEquals(PushlogPlacement.BOTTOM, result.placement)
    }

    @Test
    fun boundaryInsetsAreRespected() {
        val inset = IntRect(16, 40, 984, 900)

        val left = position(PushlogPlacement.BOTTOM, anchor = IntRect(0, 480, 40, 520), boundary = inset)
        val low = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 800, 550, 840), boundary = inset)

        assertEquals(16, left.offset.x)
        assertEquals(PushlogPlacement.TOP, low.placement)
    }

    @Test
    fun contentLargerThanBoundaryStartsAtBoundary() {
        val result = position(PushlogPlacement.BOTTOM, content = IntSize(1200, 100))

        assertEquals(0, result.offset.x)
    }

    @Test
    fun offscreenAnchorIsFollowed() {
        val above = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, -300, 550, -260))
        val below = position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 1300, 550, 1340))

        assertEquals(-250, above.offset.y)
        assertEquals(PushlogPlacement.TOP, below.placement)
        assertEquals(1190, below.offset.y)
    }

    @Test
    fun sidewaysOffscreenAnchorIsFollowed() {
        val left = position(PushlogPlacement.BOTTOM, anchor = IntRect(-300, 480, -200, 520))
        val right = position(PushlogPlacement.BOTTOM, anchor = IntRect(1200, 480, 1300, 520))

        assertEquals("starts where the anchor ends", -200, left.offset.x)
        assertEquals("ends where the anchor starts", 1200 - content.width, right.offset.x)
    }

    @Test
    fun anchorHiddenByKeyboardIsLifted() {
        assertEquals(IntRect(450, 444, 550, 484), aboveKeyboard(IntRect(450, 600, 550, 640)))
        assertEquals("above the keyboard", IntRect(450, 300, 550, 340), aboveKeyboard(IntRect(450, 300, 550, 340)))
        // 키보드가 없어도 창 밖인 앵커는 키보드 높이만큼만 올라가 여전히 경계 밖이다.
        assertEquals("outside the window", IntRect(450, 600, 550, 640), aboveKeyboard(IntRect(450, 900, 550, 940)))
    }

    @Test
    fun anchorIsNotLiftedWithoutKeyboard() {
        val anchor = IntRect(450, 600, 550, 640)
        assertEquals(anchor, aboveKeyboard(anchor, boundaryBottomWithoutKeyboard = 484))
    }

    @Test
    fun originFacesAnchor() {
        assertEquals(TransformOrigin(0.5f, 0f), position(PushlogPlacement.BOTTOM).origin)
        assertEquals(TransformOrigin(0f, 1f), position(PushlogPlacement.TOP_START).origin)
        assertEquals(
            TransformOrigin(1f, 1f),
            position(PushlogPlacement.TOP_START, layoutDirection = LayoutDirection.Rtl).origin,
        )
        assertEquals(TransformOrigin(1f, 0.5f), position(PushlogPlacement.START).origin)
        assertEquals(
            TransformOrigin(0f, 0.5f),
            position(PushlogPlacement.START, layoutDirection = LayoutDirection.Rtl).origin,
        )
        assertEquals(
            TransformOrigin(0.5f, 1f),
            position(PushlogPlacement.BOTTOM, anchor = IntRect(450, 900, 550, 940)).origin,
        )
    }

    @Test
    fun heightIsCappedByWiderSide() {
        val result = constraints(PushlogPlacement.BOTTOM)

        assertEquals(470, result.maxHeight)
    }

    @Test
    fun heightFollowsWiderSideRegardlessOfPreference() {
        val result = constraints(PushlogPlacement.TOP, anchor = IntRect(450, 400, 550, 440))

        assertEquals(550, result.maxHeight)
    }

    @Test
    fun widerSideHeightIsCappedByLimit() {
        val high = IntRect(450, 200, 550, 240)

        assertEquals(600, constraints(PushlogPlacement.BOTTOM, anchor = high).maxHeight)
        assertEquals(600, constraints(PushlogPlacement.TOP, anchor = high).maxHeight)
    }

    @Test
    fun widthFollowsWiderSide() {
        val result = constraints(PushlogPlacement.START, anchor = IntRect(100, 480, 200, 520))

        assertEquals(480, result.maxWidth)
    }

    @Test
    fun crampedHeightKeepsMinimum() {
        val small = IntRect(450, 130, 550, 170)

        val tall = constraints(PushlogPlacement.BOTTOM, anchor = small, boundary = IntRect(0, 0, 1000, 300))
        val short = constraints(PushlogPlacement.BOTTOM, anchor = small, boundary = IntRect(0, 0, 1000, 200))

        assertEquals(240, tall.maxHeight)
        assertEquals(200, short.maxHeight)
    }

    @Test
    fun narrowBoundaryShrinksMinWidth() {
        val result = constraints(PushlogPlacement.BOTTOM, boundary = IntRect(0, 0, 300, 1000))

        assertEquals(300, result.minWidth)
        assertEquals(300, result.maxWidth)
    }

    @Test
    fun sidePlacementKeepsMinWidth() {
        val result =
            constraints(
                PushlogPlacement.END,
                anchor = IntRect(130, 480, 230, 520),
                boundary = IntRect(0, 0, 360, 1000),
            )

        assertEquals(320, result.minWidth)
        assertEquals(320, result.maxWidth)
    }

    @Test
    fun minWidthWhenCrampedKeepsReadableWidth() {
        val cramped = limits.copy(minWidth = 0, minWidthWhenCramped = 140)
        val narrowSide =
            constraints(
                PushlogPlacement.END,
                anchor = IntRect(70, 480, 290, 520),
                boundary = IntRect(0, 0, 360, 1000),
                limits = cramped,
            )
        val wideSide =
            constraints(
                PushlogPlacement.END,
                anchor = IntRect(70, 480, 150, 520),
                boundary = IntRect(0, 0, 360, 1000),
                limits = cramped,
            )

        assertEquals(140, narrowSide.maxWidth)
        assertEquals(200, wideSide.maxWidth)
    }

    @Test
    fun minWidthBeatsSmallerMaxWidth() {
        val crossed = limits.copy(minWidth = 480, maxWidth = 320)

        listOf(PushlogPlacement.BOTTOM, PushlogPlacement.END).forEach { placement ->
            val wide = constraints(placement, limits = crossed)
            val narrow = constraints(placement, boundary = IntRect(0, 0, 400, 1000), limits = crossed)

            assertEquals("$placement", 480 to 480, wide.minWidth to wide.maxWidth)
            assertEquals("$placement in a narrow boundary", 400 to 400, narrow.minWidth to narrow.maxWidth)
        }
    }

    @Test
    fun invertedBoundaryDoesNotThrow() {
        val inverted = IntRect(100, 100, 50, 50)

        PushlogPlacement.entries.forEach {
            assertEquals(Constraints(maxWidth = 0, maxHeight = 0), constraints(it, boundary = inverted))
        }
    }

    private fun position(
        placement: PushlogPlacement,
        anchor: IntRect = this.anchor,
        boundary: IntRect = this.boundary,
        content: IntSize = this.content,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = anchorPosition(anchor, boundary, content, placement, gutter = 10, layoutDirection = layoutDirection)

    private fun rtlOffset(placement: PushlogPlacement) = position(placement, layoutDirection = LayoutDirection.Rtl).offset

    private fun constraints(
        placement: PushlogPlacement,
        anchor: IntRect = this.anchor,
        boundary: IntRect = this.boundary,
        limits: AnchorSizeLimits = this.limits,
    ) = anchorConstraints(anchor, boundary, placement, gutter = 10, limits = limits)

    private fun aboveKeyboard(
        anchor: IntRect,
        boundaryBottomWithoutKeyboard: Int = 784,
    ): IntRect = anchorAboveKeyboard(anchor, IntRect(0, 0, 1000, 484), boundaryBottomWithoutKeyboard)
}
