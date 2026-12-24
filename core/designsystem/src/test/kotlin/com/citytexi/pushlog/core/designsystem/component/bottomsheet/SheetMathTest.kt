package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val WINDOW = 800
private const val TOP_INSET = 24
private const val VISIBLE = 720f

// 창 800에서 10%, 50%, 90% 자리의 오프셋.
private val SNAPS = listOf(640f, 320f, 0f)

class SheetMathTest {
    @Test
    fun closesOnlyPastQuarterOfVisibleHeight() {
        assertEquals(0, target(offset = 250f, velocity = 0f))
        assertEquals(SHEET_CLOSED, target(offset = 250.1f, velocity = 0f))
    }

    @Test
    fun closesOnlyAboveVelocityThreshold() {
        assertEquals(0, target(offset = 10f, velocity = 400f))
        assertEquals(SHEET_CLOSED, target(offset = 10f, velocity = 400.1f))
        assertEquals(0, target(offset = 100f, velocity = -5000f))
    }

    @Test
    fun picksNearestOfSeveralOpenOffsets() {
        val offsets = listOf(400f, 0f)

        assertEquals(0, target(offset = 380f, velocity = 0f, offsets = offsets))
        assertEquals(SHEET_CLOSED, target(offset = 660f, velocity = 0f, offsets = offsets))
        assertEquals(0, target(offset = 550f, velocity = 0f, offsets = offsets))
        assertEquals(SHEET_CLOSED, target(offset = 550.1f, velocity = 0f, offsets = offsets))
    }

    @Test
    fun mixedPointsSortByHeight() {
        val points =
            listOf(
                PushlogSheetSnapPoint.Fraction(0.9f),
                PushlogSheetSnapPoint.Height(100.dp),
                PushlogSheetSnapPoint.Fraction(0.5f),
            )

        val heights = points.map { height(it) }

        assertEquals(listOf(720, 100, 400), heights)
        assertEquals(listOf(1, 2, 0), snapOrder(heights))
    }

    @Test
    fun heightIsCappedByNinetyPercentAndTopInset() {
        assertEquals(720, height(PushlogSheetSnapPoint.Fraction(1f)))
        assertEquals(600, height(PushlogSheetSnapPoint.Fraction(1f), topInset = 200))
    }

    @Test
    fun keyboardRaisesSheetUpToTopInset() {
        assertEquals(776, snapSheetHeight(tallest = 720, windowHeight = WINDOW, topInset = TOP_INSET, imeBottom = 300))
        assertEquals(720, snapSheetHeight(tallest = 720, windowHeight = WINDOW, topInset = TOP_INSET, imeBottom = 0))
    }

    @Test
    fun flickGoesToNextSnapFromReleasedPosition() {
        assertEquals(1, snapTarget(offset = 300f, velocity = 400.1f))
        assertEquals(0, snapTarget(offset = 330f, velocity = 400.1f))
        assertEquals(SHEET_CLOSED, snapTarget(offset = 640f, velocity = 400.1f))
        assertEquals(1, snapTarget(offset = 330f, velocity = -400.1f))
        assertEquals(2, snapTarget(offset = 0f, velocity = -400.1f))
    }

    @Test
    fun flickSkipsSnapWithinHalfPixel() {
        assertEquals(0, snapTarget(offset = 319.7f, velocity = 400.1f))
        assertEquals(2, snapTarget(offset = 320.3f, velocity = -400.1f))
    }

    @Test
    fun flickDownFromHighDragOutOfFirstSnapDoesNotClose() {
        assertEquals(0, snapTarget(offset = 340f, velocity = 500f))
    }

    @Test
    fun velocityAtThresholdPicksNearest() {
        assertEquals(1, snapTarget(offset = 300f, velocity = 400f))
        assertEquals(1, snapTarget(offset = 300f, velocity = -400f))
    }

    @Test
    fun slowReleaseClosesPastQuarterOfFirstSnap() {
        assertEquals(0, snapTarget(offset = 660f, velocity = 0f))
        assertEquals(SHEET_CLOSED, snapTarget(offset = 660.1f, velocity = 0f))
    }

    @Test
    fun zeroBasisDoesNotCloseRestingSheet() {
        val target =
            sheetReleaseTarget(
                offset = 640.5f,
                velocity = 0f,
                offsets = listOf(640f, 0f),
                visibleHeight = 600f,
                velocityThreshold = 400f,
            )

        assertEquals(0, target)
    }

    @Test
    fun overlappingSnapsAreSkipped() {
        val offsets = listOf(320.4f, 320f, 0f)

        assertEquals(2, nextSnap(offsets, from = 0, up = true))
        assertNull(nextSnap(offsets, from = 1, up = false))
    }

    @Test
    fun singleSnapKeepsOldRule() {
        assertEquals(SHEET_CLOSED, target(offset = 300f, velocity = -1000f))
    }

    // 작은 창에서 겹친 자리는 번호가 여럿이어도 자리가 하나다.
    @Test
    fun fullyOverlappingSnapsFollowSingleSnapRule() {
        assertEquals(SHEET_CLOSED, target(offset = 300f, velocity = -1000f, offsets = listOf(0f, 0f)))
    }

    @Test
    fun scrimFadesBetweenStartAndNextLowerSnap() {
        assertEquals(1f, fade(offset = 640f, fadeFrom = 0))
        assertEquals(0.5f, fade(offset = 680f, fadeFrom = 0))
        assertEquals(0f, fade(offset = 720f, fadeFrom = 0))
        assertEquals(1f, fade(offset = 0f, fadeFrom = 2))
        assertEquals(0.5f, fade(offset = 160f, fadeFrom = 2))
        assertEquals(0f, fade(offset = 320f, fadeFrom = 2))
        assertEquals(0f, fade(offset = 640f, fadeFrom = 2))
    }

    @Test
    fun scrimSkipsOverlappingSnap() {
        val offsets = listOf(640f, 320.4f, 320f)

        assertEquals(0.5f, sheetScrimFade(offset = 480f, offsets = offsets, fadeFrom = 2, visibleHeight = VISIBLE))
    }

    @Test
    fun scrimIsZeroWhenRangeIsEmpty() {
        val offsets = listOf(640f, 0f)

        assertEquals(1f, sheetScrimFade(offset = 640f, offsets = offsets, fadeFrom = 0, visibleHeight = 640f))
        assertEquals(0f, sheetScrimFade(offset = 641f, offsets = offsets, fadeFrom = 0, visibleHeight = 640f))
        assertEquals(0f, sheetScrimFade(offset = 641f, offsets = offsets, fadeFrom = 0, visibleHeight = 600f))
    }

    @Test
    fun maxHeightStaysBelowTopInsetAndGrowsBehindKeyboard() {
        assertEquals(720, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 0))
        assertEquals(700, sheetMaxHeight(windowHeight = 800, topInset = 100, imeBottom = 0))
        assertEquals(776, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 300))
    }

    private fun target(
        offset: Float,
        velocity: Float,
        offsets: List<Float> = listOf(0f),
    ) = sheetReleaseTarget(offset, velocity, offsets, visibleHeight = 1000f, velocityThreshold = 400f)

    private fun snapTarget(
        offset: Float,
        velocity: Float,
    ) = sheetReleaseTarget(offset, velocity, SNAPS, VISIBLE, velocityThreshold = 400f)

    private fun height(
        point: PushlogSheetSnapPoint,
        topInset: Int = TOP_INSET,
    ) = snapHeight(point, WINDOW, sheetMaxHeight(WINDOW, topInset, imeBottom = 0), Density(1f))

    private fun fade(
        offset: Float,
        fadeFrom: Int,
    ) = sheetScrimFade(offset, SNAPS, fadeFrom, VISIBLE)
}
