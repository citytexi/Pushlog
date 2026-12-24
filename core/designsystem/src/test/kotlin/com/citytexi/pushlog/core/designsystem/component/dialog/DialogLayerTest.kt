package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.overlay.FRAME_SLACK_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.PANE_TITLE
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class DialogLayerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(false)
    private var paneHeight by mutableStateOf(HEIGHT.dp)
    private val reasons = mutableListOf<PushlogDismissReason>()
    private var exits = 0
    private var paneCompositions = 0
    private var keyboardInPane = 0
    private lateinit var state: ModalLayerState
    private lateinit var pane: LayoutCoordinates

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun enterShrinksFromSeedScale() {
        setLayer()
        commitWithPausedClock(true)
        assertEnterMotion()
    }

    @Test
    fun exitDoesNotScale() {
        setLayer()
        commitWithPausedClock(true)
        advance(ENTER_MILLIS + FRAME_SLACK_MILLIS)
        assertEquals(WIDTH, paneWidth(), TOLERANCE)
        commitWithPausedClock(false)
        assertWidthHeldWhileExiting(WIDTH)
        assertEquals(1, exits)
    }

    @Test
    fun exitTakesSeedDuration() {
        setLayer()
        commitWithPausedClock(true)
        advance(ENTER_MILLIS + FRAME_SLACK_MILLIS)
        commitWithPausedClock(false)
        advance(EXIT_MILLIS - 1)
        assertTrue(latestDialog().isShowing)
        advance(FRAME_SLACK_MILLIS)
        assertFalse(latestDialog().isShowing)
    }

    @Test
    fun scrimTakesSeedDuration() {
        setLayer()
        commitWithPausedClock(true)
        advance(SCRIM_MILLIS + FRAME_SLACK_MILLIS)
        assertEquals("scrim is done", 1f, state.scrimProgress)
        assertTrue("content still moving: ${state.progress}", state.progress < 1f)
        advance(ENTER_MILLIS)
        commitWithPausedClock(false)
        advance(SCRIM_MILLIS - 1)
        assertTrue("scrim still fading: ${state.scrimProgress}", state.scrimProgress > 0f)
    }

    @Test
    fun closingDuringEnterHoldsScale() {
        val held = closeDuringEnter()
        assertWidthHeldWhileExiting(held)
    }

    @Test
    fun reopeningDuringExitShrinksMonotonically() {
        val held = closeDuringEnter()
        advance(50)
        assertTrue("exit is under way", latestDialog().isShowing)
        assertEquals(held, paneWidth(), TOLERANCE)
        commitWithPausedClock(true)
        assertEquals("first frame after reopening", held, paneWidth(), TOLERANCE)
        var last = held
        repeat(((ENTER_MILLIS + FRAME_SLACK_MILLIS) / FRAME_MILLIS).toInt()) { frame ->
            val width = paneWidth()
            assertTrue("frame $frame: $last to $width", width <= last + TOLERANCE)
            last = width
            composeRule.mainClock.advanceTimeByFrame()
        }
        assertEquals(WIDTH, paneWidth(), TOLERANCE)
        assertEquals(0, exits)
    }

    @Test
    fun secondOpenAnimatesAgain() {
        setLayer()
        repeat(2) {
            commitWithPausedClock(true)
            assertEnterMotion()
            commitWithPausedClock(false)
            advance(EXIT_MILLIS + FRAME_SLACK_MILLIS)
            assertFalse(latestDialog().isShowing)
        }
    }

    @Test
    fun reduceMotionOpensAtOnce() {
        composeRule.setAnimatorScale(0f)
        setLayer()
        commitWithPausedClock(true)
        advance(FRAME_SLACK_MILLIS)
        assertEquals(1f, state.progress)
        assertEquals(WIDTH, paneWidth(), TOLERANCE)
    }

    @Test
    fun visibleFromFirstCompositionHasNoMotion() {
        composeRule.mainClock.autoAdvance = false
        visible = true
        setLayer()
        composeRule.waitForIdle()
        repeat(5) { frame ->
            assertEquals("frame $frame", WIDTH, paneWidth(), TOLERANCE)
            assertEquals("frame $frame", 1f, state.progress)
            composeRule.mainClock.advanceTimeByFrame()
        }
    }

    // 투명도가 있는 층은 자기 크기로 자른다. 배율과 다른 노드에 걸면 커진 부분이 잘린다.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun enlargedContentIsNotClipped() {
        setLayer()
        commitWithPausedClock(true)
        advance(50)
        val bounds = pane.boundsInRoot()
        val restingLeft = (WINDOW_WIDTH - WIDTH) / 2
        assertTrue("still enlarged: $bounds", bounds.left + 4 < restingLeft)
        assertTrue("half transparent: ${state.progress}", state.progress in 0.05f..0.95f)
        val pixels = composeRule.onNode(isDialog()).captureToImage().toPixelMap()
        listOf(bounds.left + 2, bounds.right - 3).forEach { x ->
            val pixel = pixels[x.toInt(), bounds.center.y.toInt()]
            assertTrue("$pixel at $x", pixel.red > pixel.green + 0.1f)
        }
    }

    @Test
    fun tapsAroundContentReachScrim() {
        open()
        val bounds = pane.boundsInRoot()
        assertEquals(Rect(64f, 250f, 336f, 550f), bounds)
        val around =
            listOf(
                Offset(1f, 1f),
                Offset(bounds.left - 1, bounds.center.y),
                Offset(bounds.right, bounds.center.y),
                Offset(bounds.center.x, bounds.top - 1),
                Offset(bounds.center.x, bounds.bottom),
            )
        around.forEach {
            composeRule.onNode(isDialog()).performTouchInput { click(it) }
            composeRule.waitForIdle()
        }
        assertEquals(List(around.size) { PushlogDismissReason.OUTSIDE }, reasons)
    }

    @Test
    fun insetsAndKeyboardPlaceContent() {
        open()
        assertEquals(250.dp, paneTop())
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 24, ime = 300)
        assertEquals(200.dp, paneTop())
    }

    @Test
    fun cutoutNarrowsAndShiftsContent() {
        open()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, cutoutLeft = 100)
        val bounds = composeRule.onNodeWithTag(PANE).getUnclippedBoundsInRoot()
        assertEquals("(400 - 100) - 2 * 32", 236.dp, bounds.width)
        assertEquals("100 + 32", 132.dp, bounds.left)
    }

    @Test
    fun insetsAreConsumedButKeyboardIsReadable() {
        open()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 24, ime = 300)
        val outer = composeRule.onNodeWithTag(PANE).getUnclippedBoundsInRoot()
        assertEquals(outer, composeRule.onNodeWithTag(PADDED).getUnclippedBoundsInRoot())
        assertEquals(300, keyboardInPane)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun keyboardDoesNotRecompose() {
        open()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 24)
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 내용의 높이를 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            paneCompositions = 0
            paneHeight = 400.dp
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $paneCompositions", paneCompositions > 0)
            tracer.compositions = 0
            paneCompositions = 0
            listOf(250, 300, 350).forEach { ime ->
                composeRule.dispatchInsets(statusBar = 24, navigationBar = 24, ime = ime)
                assertEquals("ime $ime reached the dialog", (800 - ime - 400).dp, paneTop())
            }
            composeRule.dispatchInsets(statusBar = 24, navigationBar = 24)
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("content compositions", 0, paneCompositions)
    }

    private fun assertEnterMotion() {
        assertEquals("first frame", WIDTH * 1.3f, paneWidth(), TOLERANCE)
        advance(ENTER_MILLIS - 1)
        assertTrue("still moving: ${state.progress}", state.progress < 1f)
        advance(FRAME_SLACK_MILLIS)
        assertEquals("last frame", WIDTH, paneWidth(), TOLERANCE)
        assertEquals(1f, state.progress)
    }

    /** 입장 50ms 뒤 닫고, 멈춘 너비를 돌려준다. */
    private fun closeDuringEnter(): Float {
        setLayer()
        commitWithPausedClock(true)
        advance(50)
        commitWithPausedClock(false)
        val held = paneWidth()
        assertTrue("enter is under way: $held", held > WIDTH + 1 && held < WIDTH * 1.3f - 1)
        return held
    }

    private fun assertWidthHeldWhileExiting(width: Float) {
        val dialog = latestDialog()
        var frames = 0
        while (dialog.isShowing && frames < MAX_EXIT_FRAMES) {
            assertEquals("frame $frames", width, paneWidth(), TOLERANCE)
            composeRule.mainClock.advanceTimeByFrame()
            frames++
        }
        assertFalse("window is gone", dialog.isShowing)
        assertTrue("watched $frames frames", frames > 3)
    }

    private fun open() {
        visible = true
        setLayer()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
    }

    private fun setLayer() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                DialogLayer(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    dismissOnOutsideTap = true,
                    onExited = { exits++ },
                    maxWidth = WIDTH.dp,
                    widthFraction = 1f,
                    marginX = 32.dp,
                    heightFraction = 1f,
                ) {
                    state = it
                    Pane(it, paneHeight)
                }
            }
        }
    }

    @Composable
    private fun Pane(
        state: ModalLayerState,
        height: Dp,
    ) {
        SideEffect { paneCompositions++ }
        val ime = WindowInsets.ime
        Box(
            Modifier
                .testTag(PANE)
                .onGloballyPositioned { pane = it }
                .layout { measurable, constraints ->
                    keyboardInPane = ime.getBottom(this)
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }.height(height)
                .background(Color.Red)
                .overlayPane(state, PANE_TITLE) {},
        ) { Box(Modifier.safeDrawingPadding().fillMaxSize().testTag(PADDED)) }
    }

    /** 배율을 곱한 너비. 퇴장 중에는 의미 정보 트리에 없어 좌표에서 바로 읽는다. */
    private fun paneWidth(): Float = composeRule.runOnUiThread { pane.boundsInRoot().width }

    private fun paneTop(): Dp = composeRule.onNodeWithTag(PANE).getUnclippedBoundsInRoot().top

    // 상태를 바꾸고 그 조합이 끝난 프레임에서 멈춘다. 모션은 다음 프레임에 시작한다.
    private fun commitWithPausedClock(target: Boolean) {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = target
            // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        // 새 창의 내용은 창이 붙을 때 조합된다. 메인 루퍼를 돌려 붙인다. 시계는 가지 않는다.
        composeRule.waitForIdle()
    }

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis, ignoreFrameDuration = true)

    private companion object {
        const val PANE = "pane"
        const val PADDED = "padded"
        const val WINDOW_WIDTH = 400
        const val WIDTH = 272f
        const val HEIGHT = 300
        const val TOLERANCE = 0.1f
        const val FRAME_MILLIS = 16L
        const val MAX_EXIT_FRAMES = 60

        // SEED dialog·alert-dialog 정의의 d4(입장)·d2(퇴장).
        const val ENTER_MILLIS = 200L
        const val EXIT_MILLIS = 100L

        // 같은 정의의 scrim d2. 입장과 퇴장이 같다.
        const val SCRIM_MILLIS = 100L
    }
}
