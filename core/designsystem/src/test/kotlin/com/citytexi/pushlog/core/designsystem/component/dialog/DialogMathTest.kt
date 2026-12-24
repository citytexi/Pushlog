package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

/** 밀도가 1이라 dp와 px가 같다. */
class DialogMathTest {
    private val medium = DialogSizeLimits(maxWidth = 480, widthFraction = 0.9f, marginX = 0, heightFraction = 0.8f)
    private val large = DialogSizeLimits(maxWidth = 800, widthFraction = 0.9f, marginX = 0, heightFraction = 0.8f)
    private val alert = DialogSizeLimits(maxWidth = 272, widthFraction = 1f, marginX = 32, heightFraction = 1f)

    @Test
    fun widthFollowsWindow() {
        val windows = listOf(400, 700, 800, 1000)
        assertEquals("medium", listOf(360, 480, 480, 480), windows.map { width(it, medium) })
        assertEquals("large", listOf(360, 630, 720, 800), windows.map { width(it, large) })
    }

    @Test
    fun alertWidthKeepsMargin() {
        assertEquals(listOf(256, 272), listOf(320, 1000).map { width(it, alert) })
    }

    @Test
    fun sideInsetsNarrowWidthAndShiftCentre() {
        val safeArea = IntRect(left = 100, top = 0, right = 0, bottom = 0)
        assertEquals(720, constraints(IntSize(900, 800), safeArea, 0, large).maxWidth)
        assertEquals(310, dialogOffset(IntSize(1000, 800), safeArea, 0, IntSize(480, 300)).x)
    }

    @Test
    fun heightStopsAtFraction() {
        val safeArea = verticalInsets(24, 24)
        assertEquals("dialog", 640, maxHeight(800, safeArea, 0, medium))
        assertEquals("alert", 752, maxHeight(800, safeArea, 0, alert))
    }

    @Test
    fun largerVerticalInsetIsUsedOnBothSides() {
        val safeArea = verticalInsets(24, 48)
        assertEquals(704, maxHeight(800, safeArea, 0, alert))
        assertEquals(250, y(800, safeArea, 0, height = 300))
    }

    @Test
    fun keyboardWithoutOverlapDoesNotMove() {
        assertEquals(250, y(800, IntRect.Zero, keyboard = 200, height = 300))
    }

    @Test
    fun keyboardPushesByOverlap() {
        assertEquals(200, y(800, IntRect.Zero, keyboard = 300, height = 300))
    }

    @Test
    fun keyboardShrinksTallDialog() {
        val safeArea = verticalInsets(24, 24)
        assertEquals(476, maxHeight(800, safeArea, 300, medium))
        assertEquals(24, y(800, safeArea, keyboard = 300, height = 476))
    }

    @Test
    fun tinyWindowGivesZero() {
        assertEquals(0, maxHeight(100, verticalInsets(24, 24), 200, medium))
        assertEquals(0, width(40, alert))
    }

    private fun verticalInsets(
        top: Int,
        bottom: Int,
    ) = IntRect(left = 0, top = top, right = 0, bottom = bottom)

    private fun constraints(
        window: IntSize,
        safeArea: IntRect,
        keyboard: Int,
        limits: DialogSizeLimits,
    ) = dialogConstraints(window, safeArea, keyboard, limits).also { assertEquals("fixed width", it.maxWidth, it.minWidth) }

    private fun width(
        window: Int,
        limits: DialogSizeLimits,
    ): Int = constraints(IntSize(window, 800), IntRect.Zero, 0, limits).maxWidth

    private fun maxHeight(
        window: Int,
        safeArea: IntRect,
        keyboard: Int,
        limits: DialogSizeLimits,
    ): Int = constraints(IntSize(400, window), safeArea, keyboard, limits).maxHeight

    private fun y(
        window: Int,
        safeArea: IntRect,
        keyboard: Int,
        height: Int,
    ): Int = dialogOffset(IntSize(400, window), safeArea, keyboard, IntSize(360, height)).y
}
