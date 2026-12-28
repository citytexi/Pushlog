package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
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
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class SnackbarHostMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state by lazy { composeRule.snackbarState() }
    private lateinit var scope: CoroutineScope
    private var hostPresent by mutableStateOf(true)

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun replacementKeepsOneBarAtATime() {
        setHost()
        show(FIRST)
        composeRule.settle()
        val firstBar = composeRule.bars().single().id
        show(SECOND)
        assertOneBarAtATime(firstBar)
    }

    @Test
    fun queuedItemEntersAfterTimeoutWithOneBarAtATime() {
        setHost()
        val first = show(FIRST)
        composeRule.settle()
        val firstBar = composeRule.bars().single().id
        val second = show(SECOND, PushlogSnackbarStrategy.QUEUED)
        advanceUntil(TIMEOUT_FRAMES) { first.isCompleted }
        assertEquals(PushlogSnackbarResult.TIMED_OUT, first.getCompleted())
        assertOneBarAtATime(firstBar)
        assertTrue(composeRule.isMessageDrawn(SECOND))
        assertFalse(second.isCompleted)
    }

    @Test
    fun itemEndedDuringEnterExitsFromCurrentProgress() {
        setHost()
        val first = show(FIRST)
        advanceIntoEnter()
        val reached = composeRule.barScale()
        assertTrue("$reached", reached > HIDDEN_SCALE && reached < 1f)
        first.cancel()
        val scales = mutableListOf<Float>()
        repeat(TRANSITION_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            if (composeRule.bars().isNotEmpty()) scales += composeRule.barScale()
        }
        assertTrue("shrinks from $reached: $scales", scales.size > 2 && scales.zipWithNext().all { (a, b) -> a >= b })
        // 취소가 전달되는 프레임에는 입장이 조금 더 갈 수 있다.
        assertTrue("does not jump to the end: $scales", scales.max() < 1f)
        assertEquals(0, composeRule.bars().size)
    }

    @Test
    fun itemReplacedDuringExitIsNeverDrawn() {
        setHost()
        show(FIRST)
        composeRule.settle()
        val second = show(SECOND)
        advanceIntoExit()
        show(THIRD)
        assertNeverDrawn(SECOND)
        assertEquals(PushlogSnackbarResult.REPLACED, second.getCompleted())
        assertTrue(composeRule.isMessageDrawn(THIRD))
    }

    @Test
    fun itemCancelledDuringPreviousExitIsNeverDrawn() {
        setHost()
        show(FIRST)
        composeRule.settle()
        val second = show(SECOND)
        advanceIntoExit()
        // 항목은 부른 코루틴의 finally가 실행될 때 빠진다. 퇴장이 끝나기 전 프레임에서 실행된다.
        second.cancel()
        assertNeverDrawn(SECOND)
        assertEquals(null, state.current)
        assertEquals(0, composeRule.bars().size)
    }

    @Test
    fun heldActionDoesNotCarryOverToNextItem() {
        setHost()
        val first = show(FIRST)
        composeRule.settle()
        val action = actionCenter()
        root().performTouchInput { down(action) }
        composeRule.mainClock.advanceTimeByFrame()
        val second = show(SECOND)
        advanceIntoExit()
        root().performTouchInput { up() }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.REPLACED, first.getCompleted())
        assertEquals("released during exit", SECOND, state.current?.message)

        root().performTouchInput { down(action) }
        composeRule.mainClock.advanceTimeByFrame()
        val third = show(THIRD)
        composeRule.settle()
        root().performTouchInput { up() }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.REPLACED, second.getCompleted())
        assertEquals("released over the next bar", THIRD, state.current?.message)
        assertFalse(third.isCompleted)
    }

    /** 끝난 항목의 onAction은 상태가 무시해서 호스트 밖에서는 불렸는지 알 수 없다. 막대만 띄워 센다. */
    @Test
    fun heldActionIsCancelledWhenExitStarts() {
        var exiting by mutableStateOf(false)
        var actions = 0
        val item = SnackbarItem(FIRST, ACTION, PushlogSnackbarVariant.DEFAULT)
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                SnackbarItemBar(item, progress = { 1f }, isExiting = exiting, onAction = { actions++ }, onDismiss = { true })
            }
        }
        val action =
            composeRule
                .onNodeWithText(ACTION)
                .fetchSemanticsNode()
                .boundsInRoot.center
        composeRule.onNodeWithText(ACTION).performTouchInput {
            down(center)
            up()
        }
        assertEquals("control: the action works before exit", 1, actions)
        val root = composeRule.onNode(isRoot())
        root.performTouchInput { down(action) }
        exiting = true
        composeRule.waitForIdle()
        root.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(1, actions)
    }

    @Test
    fun enterKeyDuringExitIsIgnored() {
        setHost(InputMode.Keyboard)
        val first = show(FIRST)
        composeRule.settle()
        composeRule.onNodeWithText(ACTION).requestFocus()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText(ACTION).assertIsFocused()
        val second = show(SECOND)
        advanceIntoExit()
        root().performKeyInput { pressKey(Key.Enter) }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.REPLACED, first.getCompleted())
        assertFalse(second.isCompleted)
        assertEquals(SECOND, state.current?.message)

        // 대조군: 퇴장이 아니면 같은 키가 버튼을 누른다.
        composeRule.onNodeWithText(ACTION).requestFocus()
        composeRule.mainClock.advanceTimeByFrame()
        root().performKeyInput { pressKey(Key.Enter) }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, second.getCompleted())
    }

    @Test
    fun reduceMotionShowsAndHidesWithoutFrames() {
        composeRule.setAnimatorScale(0f)
        setHost()
        val first = show(FIRST)
        val scales = mutableListOf<Float>()
        repeat(SNAP_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            if (composeRule.bars().isNotEmpty()) scales += composeRule.barScale()
        }
        assertTrue("shown within $SNAP_FRAMES frames", scales.isNotEmpty())
        assertTrue("no frame in between: $scales", scales.all { it == 1f })
        first.cancel()
        repeat(SNAP_FRAMES) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals(0, composeRule.bars().size)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun motionDoesNotRecompose() {
        setHost()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            show(FIRST)
            advanceIntoEnter()
            // 대조군: 막대가 나타날 때는 센다. 0이면 아래 단언이 의미 없이 통과한다.
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            tracer.compositions = 0
            repeat(MID_FRAMES) {
                val before = composeRule.barScale()
                composeRule.mainClock.advanceTimeByFrame()
                assertTrue("frame $it moved", composeRule.barScale() > before)
            }
            assertEquals("enter", 0, tracer.compositions)

            composeRule.settle()
            tracer.compositions = 0
            show(SECOND)
            advanceIntoExit()
            // 대조군: 퇴장이 시작될 때는 센다.
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            tracer.compositions = 0
            repeat(MID_FRAMES) {
                val before = composeRule.barScale()
                composeRule.mainClock.advanceTimeByFrame()
                assertTrue("frame $it moved", composeRule.barScale() < before)
            }
            assertEquals("exit", 0, tracer.compositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    @Test
    fun reattachedHostDrawsCurrentItemAgain() {
        setHost()
        val first = show(FIRST)
        composeRule.settle()
        reattachHost()
        assertTrue(composeRule.isMessageDrawn(FIRST))
        assertTrue("enters again: ${composeRule.barScale()}", composeRule.barScale() < 1f)
        composeRule.settle()
        assertEquals(1f, composeRule.barScale(), 0f)
        assertFalse(first.isCompleted)

        show(SECOND)
        advanceIntoExit()
        reattachHost()
        assertTrue("does not resume the exiting bar", composeRule.isMessageDrawn(SECOND))
    }

    /** [firstBar]가 퇴장을 마친 뒤에 다음 막대가 숨은 크기에서 입장하는지 프레임마다 본다. */
    private fun assertOneBarAtATime(firstBar: Int) {
        val frames = mutableListOf<Pair<Boolean, Float>>()
        repeat(TRANSITION_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            val bars = composeRule.bars()
            assertTrue("frame $it has ${bars.size} bars", bars.size <= 1)
            if (bars.isNotEmpty()) frames += (bars.single().id == firstBar) to composeRule.barScale()
        }
        val (old, new) = frames.partition { it.first }
        assertEquals("old bar never comes back", frames, old + new)
        assertTrue("old shrinks: $old", old.size > 2 && old.zipWithNext().all { (a, b) -> a.second >= b.second })
        assertTrue("new grows: $new", new.size > 2 && new.zipWithNext().all { (a, b) -> a.second <= b.second })
        assertEquals("starts hidden", HIDDEN_SCALE, new.first().second, SCALE_TOLERANCE)
        assertEquals(1f, new.last().second, 0f)
    }

    private fun setHost(inputMode: InputMode = InputMode.Touch) {
        scope = composeRule.setSnackbarHost(state, { hostPresent }, inputMode)
    }

    /** `show`를 부르기만 한다. 시계를 흘려야 실행된다. */
    private fun show(
        message: String,
        strategy: PushlogSnackbarStrategy = PushlogSnackbarStrategy.IMMEDIATE,
    ): Deferred<PushlogSnackbarResult> = scope.async { state.show(message, ACTION, strategy = strategy) }

    private fun advanceIntoEnter() {
        advanceUntil { composeRule.bars().isNotEmpty() && composeRule.barScale() > HIDDEN_SCALE + SCALE_TOLERANCE }
    }

    private fun advanceIntoExit() = advanceUntil { composeRule.barScale() < 1f }

    private fun advanceUntil(
        maxFrames: Int = TRANSITION_FRAMES,
        condition: () -> Boolean,
    ) {
        repeat(maxFrames) {
            composeRule.mainClock.advanceTimeByFrame()
            if (condition()) return
        }
        throw AssertionError("not reached in $maxFrames frames")
    }

    private fun assertNeverDrawn(message: String) =
        repeat(TRANSITION_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            assertFalse("frame $it", composeRule.isMessageDrawn(message))
        }

    private fun reattachHost() {
        composeRule.writeNow { hostPresent = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.writeNow { hostPresent = true }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
    }

    private fun root() = composeRule.onNodeWithTag(ROOT)

    private fun actionCenter(): Offset =
        composeRule
            .onNodeWithText(ACTION)
            .fetchSemanticsNode()
            .boundsInRoot.center

    private companion object {
        const val FIRST = "첫째"
        const val SECOND = "둘째"
        const val THIRD = "셋째"

        // SEED 값이다. 구현의 상수를 읽지 않아야 값이 바뀐 것을 잡는다.
        const val HIDDEN_SCALE = 0.8f
        const val SCALE_TOLERANCE = 0.005f

        // 퇴장 100ms와 입장 150ms를 16ms 프레임으로 모두 지난다.
        const val TRANSITION_FRAMES = 25
        const val MID_FRAMES = 3

        // 표시 시간 4초를 16ms 프레임으로 지난다.
        const val TIMEOUT_FRAMES = 260

        // show가 실행되는 프레임과 그것을 조합하는 프레임, 여유 하나다.
        const val SNAP_FRAMES = 3
    }
}
