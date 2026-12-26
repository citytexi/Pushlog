package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.overlay.ENTER_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.EXIT_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.FRAME_SLACK_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. 본문은 넘치지 않는다. 스크롤하는 본문은 [PushlogBottomSheetNestedDragTest]가 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetDragTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var dismissOnDrag by mutableStateOf(true)
    private var title by mutableStateOf("제목")
    private val reasons = mutableListOf<PushlogDismissReason>()
    private var onDismiss: () -> Unit = {}
    private var exits = 0
    private var contentCompositions = 0
    private var windowHeight = 0
    private var openTop = 0f
    private var sheetHeight = 0f

    private val moved: Float get() = composeRule.sheetTop() - openTop
    private val header: Offset get() = Offset(SAMPLE_X, openTop + 40f)
    private val body: Offset get() = Offset(SAMPLE_X, openTop + sheetHeight - 100f)

    // 시트 위쪽 끝 위로 나간 손잡이 터치 영역.
    private val handleAboveSheet: Offset get() = Offset(200f, openTop - 10f)

    @Test
    fun slowDragPastQuarterDismisses() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.26f)
        assertEquals(sheetHeight * 0.26f, moved, 1f)
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)
    }

    @Test
    fun slowDragUnderQuarterReturns() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.24f)
        assertEquals(sheetHeight * 0.24f, moved, 1f)
        composeRule.releaseStill()
        assertEquals(NONE, reasons)
        assertEquals(0f, moved)
    }

    @Test
    fun quarterIsMeasuredAboveKeyboard() {
        setSheet()
        composeRule.dispatchSheetInsets(KEYBOARD)
        rememberOpenPlace()
        composeRule.dragAndHold(header, (sheetHeight - KEYBOARD) * 0.26f)
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)
    }

    @Test
    fun fastReleaseDismisses() {
        setSheet()
        composeRule.flick(header, distance = 40f, velocity = 600f)
        assertEquals(DRAG_ONCE, reasons)
    }

    @Test
    fun slowReleaseReturns() {
        setSheet()
        composeRule.flick(header, distance = 40f, velocity = 200f)
        assertEquals(NONE, reasons)
        assertEquals(0f, moved)
    }

    // 밀도가 2라 닫힘 속도 400dp/s는 800px/s다. 좌표와 거리는 px로 준다.
    @Test
    @Config(qualifiers = "w400dp-h800dp-xhdpi")
    fun closeVelocityFollowsDensity() {
        setSheet()
        val start = header * 2f
        val distance = 80f
        assertTrue("stays under a quarter of $sheetHeight dp", distance < sheetHeight * 2 * 0.25f)
        composeRule.flick(start, distance, velocity = 600f)
        assertEquals(NONE, reasons)
        composeRule.flick(start, distance, velocity = 1200f)
        assertEquals(DRAG_ONCE, reasons)
    }

    @Test
    fun handleAboveSheetDragsByDistance() {
        setSheet()
        composeRule.dragAndHold(handleAboveSheet, sheetHeight * 0.24f)
        assertEquals(sheetHeight * 0.24f, moved, 1f)
        composeRule.releaseStill()
        assertEquals(NONE, reasons)
        assertEquals(0f, moved)
        composeRule.dragAndHold(handleAboveSheet, sheetHeight * 0.26f)
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)
    }

    // 손잡이는 시트와 함께 움직이므로 손잡이 기준 좌표로 잰 속도는 0에 가깝다.
    @Test
    fun handleAboveSheetDragsByVelocity() {
        setSheet()
        composeRule.flick(handleAboveSheet, distance = 40f, velocity = 200f)
        assertEquals(NONE, reasons)
        composeRule.flick(handleAboveSheet, distance = 40f, velocity = 600f)
        assertEquals(DRAG_ONCE, reasons)
    }

    // 본문은 움직이는 층 안에 있다. 풀린 뒤 이어서 받으면 누른 뒤 시트가 올라간 만큼이 거리에 더해져 시트가 튀고 닫힌다.
    @Test
    fun dragHeldAcrossUnblockIsIgnored() {
        setSheet()
        val startsFromTop =
            mapOf(
                "header" to Offset(SAMPLE_X, 40f),
                "body" to Offset(SAMPLE_X, 120f),
                "handle" to Offset(200f, -10f),
            )
        startsFromTop.forEach { (name, startFromTop) ->
            reopenPaused()
            composeRule.mainClock.advanceTimeBy(EARLY_ENTER_MILLIS)
            assertTrue("$name: still rising at $moved", moved > 100f)
            val start = startFromTop + Offset(0f, composeRule.sheetTop())
            composeRule.sheetWindow().performTouchInput {
                down(start)
                moveBy(Offset(0f, 20f), delayMillis = 0)
            }
            composeRule.mainClock.advanceTimeBy(ENTER_MILLIS + FRAME_SLACK_MILLIS)
            assertEquals("$name: open", 0f, moved)
            repeat(5) {
                composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, 20f)) }
                composeRule.waitForIdle()
                assertEquals("$name: held", 0f, moved)
            }
            composeRule.mainClock.autoAdvance = true
            composeRule.releaseStill()
            assertEquals("$name: released", 0f, moved)
            assertEquals(name, NONE, reasons)
            composeRule.dragAndHold(startFromTop + Offset(0f, openTop), 50f)
            assertEquals("$name: a new drag works", 50f, moved, 1f)
            composeRule.releaseStill()
        }
    }

    @Test
    fun rejectedDragReturnsToPlace() {
        setSheet()
        val scrim = windowPixels()[SCRIM_X, SCRIM_Y]
        composeRule.dragAndHold(header, sheetHeight * 0.5f)
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)
        assertEquals(0f, moved)
        assertEquals(scrim, windowPixels()[SCRIM_X, SCRIM_Y])
    }

    // 앞선 요청의 답을 기다리는 동안 놓은 시트. 요청은 버려지고 시트는 돌아간다.
    @Test
    fun releaseInSameFrameAsBackSendsOnlyBack() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.4f)
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { sendBack() }
        composeRule.sheetWindow().performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        assertEquals(0f, moved)
    }

    @Test
    fun acceptedDragExitsFromReleasedPosition() {
        onDismiss = { visible = false }
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.4f)
        val released = drawnSheetTop()
        assertEquals("pixels agree with the layout", openTop + moved, released.toFloat(), 1f)
        composeRule.mainClock.autoAdvance = false
        composeRule.releaseStill()
        assertEquals(DRAG_ONCE, reasons)

        val tops = exitTops()

        assertMovesOnlyDown(released, tops)
    }

    @Test
    fun reopenAfterDragCloseLandsAtOpen() {
        onDismiss = { visible = false }
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.4f)
        composeRule.mainClock.autoAdvance = false
        composeRule.releaseStill()
        composeRule.mainClock.advanceTimeBy(EXIT_MILLIS / 2)
        assertFalse(visible)
        assertTrue("exit is under way", drawnSheetTop() > openTop + sheetHeight * 0.4f)

        setOnUiThread { visible = true }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(0f, moved)
        assertEquals(0, exits)
    }

    @Test
    fun dragUpDoesNotMove() {
        setSheet()
        composeRule.dragAndHold(header, -100f)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(NONE, reasons)
    }

    @Test
    fun dragDisabledDoesNotMove() {
        dismissOnDrag = false
        setSheet()
        listOf(header, body, handleAboveSheet).forEach { start ->
            composeRule.dragAndHold(start, 100f)
            assertEquals("from $start", 0f, moved)
            composeRule.releaseStill()
            composeRule.flick(start, distance = 100f, velocity = 2000f)
            assertEquals("from $start", 0f, moved)
        }
        assertEquals(NONE, reasons)
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun disablingDuringHeaderDragReturnsWithoutRequest() {
        setSheet()
        assertDisablingReturnsSheet(header)
    }

    @Test
    fun disablingDuringHandleDragReturnsWithoutRequest() {
        setSheet()
        assertDisablingReturnsSheet(handleAboveSheet)
    }

    @Test
    fun disablingDuringBodyDragReturnsOnReleaseWithoutRequest() {
        setSheet()
        composeRule.dragAndHold(body, sheetHeight * 0.4f)
        dismissOnDrag = false
        composeRule.waitForIdle()
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(NONE, reasons)
    }

    @Test
    fun disablingWhileClosingDoesNotRaiseSheet() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.4f)
        val released = drawnSheetTop()
        composeRule.mainClock.autoAdvance = false
        setOnUiThread {
            dismissOnDrag = false
            visible = false
        }

        assertMovesOnlyDown(released, exitTops())
        assertEquals(NONE, reasons)
    }

    @Test
    fun scrimFadesWithDrag() {
        setSheet()
        val open = windowPixels()[SCRIM_X, SCRIM_Y].alpha
        assertTrue("scrim is translucent: $open", open > 0.1f && open < 0.9f)
        composeRule.dragAndHold(header, sheetHeight * 0.5f)
        assertEquals(open / 2, windowPixels()[SCRIM_X, SCRIM_Y].alpha, 2f / 255f)
        composeRule.releaseStill()
    }

    @Test
    fun closeWhileDraggingSendsNothing() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.4f)
        visible = false
        composeRule.waitForIdle()

        assertFalse(latestDialog().isShowing)
        assertEquals(NONE, reasons)
        assertEquals(1, exits)
    }

    @Test
    fun closeDuringReturnMovesOnlyDown() {
        setSheet()
        composeRule.dragAndHold(header, sheetHeight * 0.24f)
        val released = drawnSheetTop()
        composeRule.mainClock.autoAdvance = false
        composeRule.releaseStill()
        repeat(RETURN_FRAMES) { composeRule.mainClock.advanceTimeByFrame() }
        setOnUiThread { visible = false }
        composeRule.mainClock.advanceTimeByFrame()
        val closingAt = drawnSheetTop()
        assertTrue("sheet is returning at $closingAt", closingAt > openTop + 1 && closingAt < released)

        assertMovesOnlyDown(closingAt, exitTops())
        assertEquals(NONE, reasons)
    }

    @Test
    fun headerDragCannotRaiseClosingSheet() {
        setSheet()
        assertFingerCannotRaiseClosingSheet(header)
    }

    @Test
    fun bodyDragCannotRaiseClosingSheet() {
        setSheet()
        assertFingerCannotRaiseClosingSheet(body)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun draggingDoesNotRecompose() {
        setSheet()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 제목을 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            contentCompositions = 0
            title = "바뀐 제목"
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $contentCompositions", contentCompositions > 0)
            listOf(header, body).forEach { start ->
                tracer.compositions = 0
                contentCompositions = 0
                composeRule.dragAndHold(start, 100f)
                assertEquals("from $start", 100f, moved, 1f)
                repeat(5) {
                    composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, 10f)) }
                    composeRule.waitForIdle()
                }
                assertEquals("from $start", 150f, moved, 1f)
                assertEquals("designsystem compositions from $start", 0, tracer.compositions)
                assertEquals("content compositions from $start", 0, contentCompositions)
                composeRule.releaseStill()
            }
        } finally {
            Composer.setTracer(null)
        }
    }

    // 입력 차단은 퇴장이 시작된 다음 프레임부터 걸린다. 그 사이에 온 이동을 보내려고 시간을 흘리지 않는다.
    private fun assertFingerCannotRaiseClosingSheet(start: Offset) {
        composeRule.dragAndHold(start, sheetHeight * 0.4f)
        val released = drawnSheetTop()
        composeRule.mainClock.autoAdvance = false
        setOnUiThread { visible = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.sheetWindow().performTouchInput { moveBy(Offset(0f, -60f), delayMillis = 0) }

        assertMovesOnlyDown(released, exitTops())
        assertEquals(NONE, reasons)
    }

    private fun assertDisablingReturnsSheet(start: Offset) {
        composeRule.dragAndHold(start, sheetHeight * 0.4f)
        assertEquals(sheetHeight * 0.4f, moved, 1f)
        dismissOnDrag = false
        composeRule.waitForIdle()
        assertEquals("before the finger lifts", 0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(NONE, reasons)
    }

    /** 닫았다가 다시 열고 새 창이 붙은 프레임에서 멈춘다. */
    private fun reopenPaused() {
        visible = false
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        setOnUiThread { visible = true }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.dispatchSheetInsets()
    }

    private fun setSheet() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = visible,
                    onDismissRequest = {
                        reasons += it
                        onDismiss()
                    },
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = title,
                    showHandle = true,
                    dismissOnDrag = dismissOnDrag,
                    onExited = { exits++ },
                ) {
                    SideEffect { contentCompositions++ }
                    Box(Modifier.fillMaxWidth().height(400.dp).testTag(title))
                }
            }
        }
        composeRule.dispatchSheetInsets()
        rememberOpenPlace()
    }

    private fun rememberOpenPlace() {
        openTop = composeRule.sheetTop()
        windowHeight = windowPixels().height
        sheetHeight = composeRule.sheetHeight()
    }

    private fun setOnUiThread(change: () -> Unit) =
        composeRule.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

    private fun windowPixels(): PixelMap = composeRule.sheetWindow().captureToImage().toPixelMap()

    /** 화면에 그려진 시트의 위쪽 끝. 다 내려갔으면 창 높이. 퇴장 중에는 의미 정보가 없어 픽셀로 잰다. */
    private fun drawnSheetTop(): Int {
        val pixels = windowPixels()
        return (0 until pixels.height).firstOrNull { pixels[SAMPLE_X.toInt(), it] == LightPalette.gray00 } ?: pixels.height
    }

    /** 창이 사라질 때까지 매 프레임의 시트 위치. */
    private fun exitTops(): List<Int> {
        val tops = mutableListOf<Int>()
        while (latestDialog().isShowing && tops.size < MAX_EXIT_FRAMES) {
            tops += drawnSheetTop()
            composeRule.mainClock.advanceTimeByFrame()
        }
        assertFalse("window is gone", latestDialog().isShowing)
        return tops
    }

    private fun assertMovesOnlyDown(
        from: Int,
        tops: List<Int>,
    ) {
        assertEquals("moves only down: $tops", tops.sorted(), tops)
        assertTrue("starts at $from or below: $tops", tops.first() >= from)
        assertTrue("moves through the middle: $tops", tops.distinct().size > 5)
        assertEquals("leaves the window: $tops", windowHeight, tops.last())
    }

    private companion object {
        // 제목과 닫기 버튼, 손잡이가 없는 세로줄.
        const val SAMPLE_X = 280f
        const val SCRIM_X = 5
        const val SCRIM_Y = 5
        const val KEYBOARD = 200
        const val RETURN_FRAMES = 4

        // 입장 모션이 도는 중이고 시트의 윗부분은 이미 창 안에 있다.
        const val EARLY_ENTER_MILLIS = 48L
        const val MAX_EXIT_FRAMES = 40
        val NONE = emptyList<PushlogDismissReason>()
        val DRAG_ONCE = listOf(PushlogDismissReason.DRAG)
    }
}
