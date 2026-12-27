package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** 밀도가 1이라 dp와 px가 같다. 창 높이가 800이라 30%, 60%, 90% 자리의 위쪽 끝은 560, 320, 80이다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetSnapTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var childVisible by mutableStateOf(false)
    private var title by mutableStateOf("제목")
    private var snapPoints by mutableStateOf<List<PushlogSheetSnapPoint>?>(THREE_SNAPS)
    private var fadeFromIndex by mutableStateOf(0)
    private var dismissOnDrag by mutableStateOf(true)
    private val listState = LazyListState()
    private val reasons = mutableListOf<PushlogDismissReason>()
    private val sheetHeights = mutableListOf<Int>()
    private var contentCompositions = 0
    private var contentMeasures = 0

    private val top: Float get() = composeRule.sheetTop()
    private val header: Offset get() = Offset(SAMPLE_X, top + 40f)
    private val body: Offset get() = Offset(SAMPLE_X, top + 150f)

    /** 본문이 스크롤된 거리. */
    private val scrolled: Float get() = contentStart - (boundsTop(CONTENT) - top)
    private var contentStart = 0f

    @Test
    fun opensAtLowestSnap() {
        setSheet()
        assertEquals(LOW, top)
    }

    @Test
    fun slowDragSettlesAtNearestSnap() {
        setSheet()
        composeRule.dragAndHold(header, -150f)
        assertEquals(LOW - 150f, top, 1f)
        composeRule.releaseStill()
        assertEquals(MIDDLE, top)

        composeRule.dragAndHold(header, 100f)
        composeRule.releaseStill()
        assertEquals(MIDDLE, top)

        composeRule.dragAndHold(header, 150f)
        composeRule.releaseStill()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun flickUpMovesOneSnap() {
        setSheet()
        flickUp()
        assertEquals(MIDDLE, top)
        flickUp()
        assertEquals(HIGH, top)
    }

    @Test
    fun flickDownMovesOneSnap() {
        setSheet()
        raiseToTop()
        flickDown()
        assertEquals(MIDDLE, top)
        flickDown()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun flickDownAtLowestSnapDismisses() {
        setSheet()
        flickDown()
        assertEquals(DRAG_ONCE, reasons)
        assertEquals("rejected sheet is back", LOW, top)
    }

    // 첫 자리에서 보이는 높이가 240이라 기준은 60이다.
    @Test
    fun slowDragPastQuarterOfLowestSnapDismisses() {
        setSheet()
        composeRule.dragAndHold(header, 55f)
        composeRule.releaseStill()
        assertEquals(NONE, reasons)
        assertEquals(LOW, top)

        composeRule.dragAndHold(header, 65f)
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)
    }

    @Test
    fun highDragThenFlickDownDoesNotDismiss() {
        setSheet()
        composeRule.dragAndHold(header, -200f)
        composeRule.sheetWindow().performTouchInput {
            repeat(4) { moveBy(Offset.Zero, delayMillis = 50) }
            repeat(10) { moveBy(Offset(0f, 6f), delayMillis = 10) }
            up()
        }
        composeRule.waitForIdle()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun tapAtLowerSnapDoesNotMove() {
        setSheet()
        flickUp()
        listOf(header, body).forEach { place ->
            composeRule.sheetWindow().performTouchInput { click(place) }
            composeRule.waitForIdle()
            assertEquals("tap at $place", MIDDLE, top)
        }
        assertEquals(NONE, reasons)
    }

    @Test
    fun scrolledBodyFlingsAtLowerSnap() {
        setSheet { Block(TALL) }
        raiseToTop()
        composeRule.dragAndHold(Offset(SAMPLE_X, 700f), -500f)
        composeRule.releaseStill()
        assertEquals(500f, scrolled, 1f)
        flickDown()
        assertEquals(MIDDLE, top)

        composeRule.flick(body, distance = 60f, velocity = 1500f)

        assertTrue("the body kept moving: $scrolled", scrolled < 500f - 60f - 30f)
        assertEquals(MIDDLE, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun bodyDragToTopThenScrollStaysAtTop() {
        setSheet { Block(TALL) }
        flickUp()
        composeRule.dragAndHold(Offset(SAMPLE_X, 700f), -(MIDDLE - HIGH + 100f))
        assertEquals(HIGH, top)
        assertEquals(100f, scrolled, 1f)
        composeRule.releaseStill()
        assertEquals(HIGH, top)

        // 키보드가 사라지면 기억한 자리로 간다. 최대 자리가 지금 자리로 적혔는지 여기서 드러난다.
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.dispatchSheetInsets()
        assertEquals(HIGH, top)
    }

    @Test
    fun lazyBodyRaisesSheetThenScrolls() {
        setLazySheet()
        assertEquals(LOW, top)
        composeRule.dragAndHold(Offset(SAMPLE_X, 700f), -(LOW - HIGH + 100f))
        assertEquals(HIGH, top)
        assertEquals(100f, listState.firstVisibleItemIndex * ROW + listState.firstVisibleItemScrollOffset.toFloat(), 1f)
        composeRule.releaseStill()
        assertEquals(HIGH, top)
    }

    @Test
    fun closingChildSheetKeepsParentSnap() {
        setSheet {
            Block(SHORT)
            PushlogBottomSheet(childVisible, { childVisible = false }, title = "자식") { Box(Modifier.height(100.dp)) }
        }
        flickUp()
        val parent = latestDialog()
        childVisible = true
        composeRule.waitForIdle()
        val child = latestDialog()
        assertTrue("the child has its own window", child !== parent && child.isShowing)
        childVisible = false
        composeRule.waitForIdle()
        assertFalse(child.isShowing)
        assertEquals(MIDDLE, top)
    }

    @Test
    fun dismissDisabledStillMovesBetweenSnaps() {
        dismissOnDrag = false
        setSheet()
        flickUp()
        assertEquals(MIDDLE, top)
        flickDown()
        assertEquals(LOW, top)
        flickDown()
        assertEquals(LOW, top)
        composeRule.dragAndHold(header, 150f)
        assertEquals("the lowest snap is the floor", LOW, top)
        composeRule.releaseStill()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun disablingDuringDragReturnsToSnap() {
        setSheet()
        composeRule.dragAndHold(header, 100f)
        dismissOnDrag = false
        composeRule.waitForIdle()
        assertEquals("the finger still holds the sheet", LOW + 100f, top, 1f)
        composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, 50f)) }
        composeRule.waitForIdle()
        assertEquals("no further down", LOW + 100f, top, 1f)
        composeRule.releaseStill()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun sheetHeightIsTallestSnapWithShortContent() {
        setSheet { Block(SHORT) }
        assertEquals(TALLEST, composeRule.sheetHeight())
        val footer = composeRule.onNodeWithTag(FOOTER).getUnclippedBoundsInRoot()
        assertEquals("above the footer padding", top + TALLEST - 16f, footer.bottom.value)
    }

    @Test
    fun tallContentScrollsInsideTallestSnap() {
        setSheet { Block(TALL) }
        assertEquals(TALLEST, composeRule.sheetHeight())
        raiseToTop()
        composeRule.dragAndHold(Offset(SAMPLE_X, 700f), -300f)
        composeRule.releaseStill()
        assertEquals(300f, scrolled, 1f)
        assertEquals(HIGH, top)
    }

    @Test
    fun unsortedPointsOpenAtLowest() {
        snapPoints = fractions(0.9f, 0.6f) + PushlogSheetSnapPoint.Height(240.dp)
        setSheet()
        assertEquals(LOW, top)
        flickUp()
        assertEquals(MIDDLE, top)
        flickUp()
        assertEquals(HIGH, top)
    }

    @Test
    fun scrimIsFullAtLowestSnapByDefault() {
        setSheet()
        val lowest = scrimAlpha()
        assertTrue("scrim is visible: $lowest", lowest > 0.1f)
        composeRule.dragAndHold(header, 120f)
        assertEquals("half of the lowest snap", lowest / 2, scrimAlpha(), ALPHA_TOLERANCE)
        composeRule.releaseStill()
        raiseToTop()
        assertEquals(lowest, scrimAlpha())
    }

    // 정렬하면 0.6은 1번이다. 준 번호 2를 그대로 쓰면 최대 자리부터 어두워진다.
    @Test
    fun scrimIsClearBelowFadeStart() {
        snapPoints = fractions(0.9f, 0.3f, 0.6f)
        fadeFromIndex = 2
        setSheet()
        assertEquals(0f, scrimAlpha())
        composeRule.sheetWindow().performTouchInput { click(Offset(SCRIM.toFloat(), SCRIM.toFloat())) }
        composeRule.waitForIdle()
        assertEquals("a clear scrim is still the outside", OUTSIDE_ONCE, reasons)
        flickUp()
        val middle = scrimAlpha()
        assertTrue("scrim is visible: $middle", middle > 0.1f)
        flickUp()
        assertEquals(middle, scrimAlpha())
        assertEquals(OUTSIDE_ONCE, reasons)
    }

    @Test
    fun keyboardExpandsAndRestoresSnap() {
        setSheet()
        flickUp()
        composeRule.dispatchSheetInsets(KEYBOARD)
        assertEquals("as tall as the status bar allows", STATUS_BAR, top)
        val footer = composeRule.onNodeWithTag(FOOTER).getUnclippedBoundsInRoot()
        assertEquals("footer is above the keyboard", WINDOW - KEYBOARD - 16f, footer.bottom.value)

        composeRule.dispatchSheetInsets()

        assertEquals(MIDDLE, top)
    }

    @Test
    fun keyboardDoesNotMoveSheetUnderStillFinger() {
        setSheet()
        flickUp()
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.sheetWindow().performTouchInput { down(header) }
        composeRule.dispatchSheetInsets()
        // 키보드만큼 늘었던 높이가 줄어 56 내려간다. 다른 자리로 가지는 않는다.
        assertEquals("only the height changes", HIGH, top)
        composeRule.releaseStill()
        assertEquals("returns to the remembered snap", MIDDLE, top)
    }

    @Test
    fun cancelledTouchReturnsToRememberedSnap() {
        setSheet()
        flickUp()
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.sheetWindow().performTouchInput { down(header) }
        composeRule.dispatchSheetInsets()
        assertEquals(HIGH, top)
        composeRule.sheetWindow().performTouchInput { cancel() }
        composeRule.waitForIdle()
        assertEquals(MIDDLE, top)
    }

    @Test
    fun smallDragWhileKeyboardHidesReturnsToSnap() {
        dismissOnDrag = false
        setSheet()
        flickUp()
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.dragAndHold(header, 40f)
        assertEquals("the keyboard leaves one snap", STATUS_BAR, top)
        composeRule.dispatchSheetInsets()
        assertEquals("only the height changes", HIGH, top)
        composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, 5f)) }
        composeRule.waitForIdle()
        assertEquals("the finger moves the sheet", HIGH + 5f, top, 1f)
        composeRule.releaseStill()
        assertEquals(MIDDLE, top)
    }

    @Test
    fun draggingTopSheetUpStaysAtTop() {
        setSheet()
        flickUp()
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.sheetWindow().performTouchInput { down(header) }
        composeRule.dispatchSheetInsets()
        composeRule.sheetWindow().performTouchInput { repeat(4) { moveBy(Offset(0f, -10f)) } }
        composeRule.waitForIdle()
        assertEquals(HIGH, top)
        composeRule.releaseStill()
        assertEquals(HIGH, top)
    }

    @Test
    fun snapPointsWithoutHandleThrow() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogBottomSheet(true, {}, title = title, snapPoints = THREE_SNAPS) {} }
        }
    }

    @Test
    fun snapPointCountIsChecked() {
        listOf(0, 1, 4).forEach { count -> assertRejected(List(count) { PushlogSheetSnapPoint.Fraction(0.5f) }) }
        listOf(2, 3).forEach { count -> requireSnapPoints(List(count) { PushlogSheetSnapPoint.Fraction(0.5f) }, 0, showHandle = true) }
    }

    @Test
    fun snapPointValuesAreChecked() {
        val fractions = fractions(0f, -0.1f, 1.1f, Float.NaN)
        val heights = listOf(0.dp, (-1).dp, Dp.Unspecified).map { PushlogSheetSnapPoint.Height(it) }
        (fractions + heights).forEach { assertRejected(listOf(PushlogSheetSnapPoint.Fraction(0.5f), it)) }
        requireSnapPoints(listOf(PushlogSheetSnapPoint.Fraction(1f), PushlogSheetSnapPoint.Height(1.dp)), 0, showHandle = true)
    }

    @Test
    fun fadeFromIndexIsChecked() {
        listOf(-1, 3).forEach { assertRejected(THREE_SNAPS, fadeFromIndex = it) }
        assertRejected(null, fadeFromIndex = 1)
        requireSnapPoints(THREE_SNAPS, 2, showHandle = true)
        requireSnapPoints(null, 0, showHandle = false)
    }

    @Test
    fun closedSheetIsNotChecked() {
        composeRule.setContent {
            PushlogBottomSheet(false, {}, snapPoints = listOf(PushlogSheetSnapPoint.Fraction(2f)), fadeFromIndex = 5) {}
        }
        composeRule.waitForIdle()
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun clearingSnapPointsWithVisibleKeepsExitHeight() {
        fadeFromIndex = 2
        setSheet()
        sheetHeights.clear()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = false
            snapPoints = null
            fadeFromIndex = 5
        }
        // 바꾼 값이 조합되고 다시 재지려면 프레임마다 메인 루퍼가 비워져야 한다.
        repeat(3) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
        // scrim의 진하기는 그릴 때만 구한다. 그리지 않으면 범위 밖 번호를 받아도 드러나지 않는다.
        composeRule.sheetWindow().captureToImage()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(latestDialog().isShowing)
        assertEquals("height never changed", emptyList<Int>(), sheetHeights)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun draggingBetweenSnapsNeitherRecomposesNorRemeasuresBody() {
        setSheet()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            assertCountersWork(tracer)
            composeRule.dragAndHold(header, -100f)
            repeat(5) {
                composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, -60f)) }
                composeRule.waitForIdle()
            }
            assertEquals("passed the middle snap", LOW - 400f, top, 1f)
            assertEquals("designsystem compositions", 0, tracer.compositions)
            assertEquals("content compositions", 0, contentCompositions)
            assertEquals("content measures", 0, contentMeasures)
            composeRule.releaseStill()
        } finally {
            Composer.setTracer(null)
        }
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun keyboardDoesNotRecompose() {
        setSheet()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            assertCountersWork(tracer)
            listOf(20, 160, 300, 160).forEach { keyboard ->
                composeRule.dispatchSheetInsets(keyboard)
                assertEquals("keyboard $keyboard", maxOf(HIGH - keyboard, STATUS_BAR), top)
            }
            composeRule.dispatchSheetInsets()
            assertEquals(LOW, top)
            assertEquals("designsystem compositions", 0, tracer.compositions)
            assertEquals("content compositions", 0, contentCompositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun keyboardUnderFingerDoesNotRecompose() {
        setSheet()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            assertCountersWork(tracer)
            composeRule.sheetWindow().performTouchInput { down(header) }
            listOf(20, 160, 300, 160, 0).forEach { keyboard ->
                composeRule.dispatchSheetInsets(keyboard)
                assertEquals("keyboard $keyboard", maxOf(LOW - keyboard, LOW - HIGH + STATUS_BAR), top)
            }
            composeRule.releaseStill()
            assertEquals(LOW, top)
            assertEquals("designsystem compositions", 0, tracer.compositions)
            assertEquals("content compositions", 0, contentCompositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    /** 대조군: 제목을 바꾸면 모두 센다. 0이면 뒤의 단언이 의미 없이 통과한다. */
    private fun assertCountersWork(tracer: CountingTracer) {
        contentCompositions = 0
        contentMeasures = 0
        title = "바뀐 제목"
        composeRule.waitForIdle()
        assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
        assertTrue("content counted $contentCompositions", contentCompositions > 0)
        assertTrue("content measured $contentMeasures", contentMeasures > 0)
        tracer.compositions = 0
        contentCompositions = 0
        contentMeasures = 0
    }

    private fun assertRejected(
        points: List<PushlogSheetSnapPoint>?,
        fadeFromIndex: Int = 0,
    ) {
        assertThrows("$points, $fadeFromIndex", IllegalArgumentException::class.java) {
            requireSnapPoints(points, fadeFromIndex, showHandle = true)
        }
    }

    private fun flickUp() = composeRule.flick(header, distance = -40f, velocity = -600f)

    private fun flickDown() = composeRule.flick(header, distance = 40f, velocity = 600f)

    private fun raiseToTop() {
        flickUp()
        flickUp()
        assertEquals(HIGH, top)
    }

    private fun scrimAlpha(): Float =
        composeRule
            .sheetWindow()
            .captureToImage()
            .toPixelMap()[SCRIM, SCRIM]
            .alpha

    private fun boundsTop(tag: String): Float =
        composeRule
            .onNodeWithTag(tag)
            .getUnclippedBoundsInRoot()
            .top.value

    @Composable
    private fun Block(height: Int) {
        SideEffect { contentCompositions++ }
        Box(
            Modifier
                .testTag(CONTENT)
                .layout { measurable, constraints ->
                    contentMeasures++
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }.fillMaxWidth()
                // 제목이 바뀌면 본문도 다시 재는 대조군이다.
                .height((height + title.length).dp),
        )
    }

    private fun setSheet(content: @Composable () -> Unit = { Block(SHORT) }) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(DRAGGED_SHEET).onSizeChanged { sheetHeights += it.height },
                    title = title,
                    showHandle = true,
                    dismissOnDrag = dismissOnDrag,
                    snapPoints = snapPoints,
                    fadeFromIndex = fadeFromIndex,
                    footer = { Box(Modifier.fillMaxWidth().height(50.dp).testTag(FOOTER)) },
                ) { content() }
            }
        }
        composeRule.dispatchSheetInsets()
        contentStart = boundsTop(CONTENT) - top
    }

    private fun setLazySheet() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = true,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = title,
                    showHandle = true,
                    snapPoints = snapPoints,
                    bodyScrollableState = listState,
                ) {
                    LazyColumn(state = listState) { items(40) { Box(Modifier.fillMaxWidth().height(ROW.dp)) } }
                }
            }
        }
        composeRule.dispatchSheetInsets()
    }

    private companion object {
        const val CONTENT = "content"
        const val FOOTER = "footer"

        // 제목과 닫기 버튼, 손잡이가 없는 세로줄.
        const val SAMPLE_X = 280f
        const val SCRIM = 5
        const val ALPHA_TOLERANCE = 2f / 255f
        const val WINDOW = 800f
        const val STATUS_BAR = 24f
        const val KEYBOARD = 300
        const val LOW = 560f
        const val MIDDLE = 320f
        const val HIGH = 80f
        const val TALLEST = 720f
        const val TALL = 2000
        const val SHORT = 100
        const val ROW = 50
        val THREE_SNAPS = fractions(0.3f, 0.6f, 0.9f)
        val NONE = emptyList<PushlogDismissReason>()
        val DRAG_ONCE = listOf(PushlogDismissReason.DRAG)
        val OUTSIDE_ONCE = listOf(PushlogDismissReason.OUTSIDE)

        fun fractions(vararg values: Float): List<PushlogSheetSnapPoint> = values.map { PushlogSheetSnapPoint.Fraction(it) }
    }
}
