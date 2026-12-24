package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEIGHT = 1000f
private const val FRAME_NANOS = 16_000_000L
private const val RETURN_MILLIS = 160

// 모션 길이보다 넉넉한 프레임 수.
private const val ENOUGH_FRAMES = 20

@OptIn(ExperimentalCoroutinesApi::class)
class SheetDragStateTest {
    private val testScope = TestScope()
    private val clock = BroadcastFrameClock()
    private val sheetScope = testScope.backgroundScope + clock
    private var frameTime = 0L
    private var visible = true
    private var requests = 0

    @Test
    fun beforeMeasureNothingMoves() =
        testScope.runTest {
            val state = SheetDragState(sheetScope)

            assertEquals(0f, state.dragBy(50f))
            settle(state)
            reset(state)
            runCurrent()

            assertEquals(0f, state.offset)
            assertEquals(0f, state.dragFraction)
            assertEquals(0, requests)
        }

    @Test
    fun dragIsClampedToSheet() {
        val state = openState()

        assertEquals(0f, state.dragBy(-50f))
        assertEquals(0f, state.offset)
        assertEquals(HEIGHT, state.dragBy(HEIGHT + 200f))
        assertEquals(HEIGHT, state.offset)
    }

    @Test
    fun dragFractionIsMeasuredAgainstVisibleHeight() {
        val state = SheetDragState(sheetScope)
        state.onMeasured(height = HEIGHT, visibleHeight = 800f)

        state.dragBy(200f)
        assertEquals(0.25f, state.dragFraction)
        state.dragBy(700f)
        assertEquals(1f, state.dragFraction)
    }

    // requestDismiss가 아무 일도 하지 않는다. 요청이 버려졌을 때도 같은 길이다.
    @Test
    fun rejectedSettleReturnsToOpen() =
        testScope.runTest {
            val state = openState()
            state.dragBy(600f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun acceptedSettleStaysWhereReleased() =
        testScope.runTest {
            val state = openState()
            state.dragBy(600f)
            settle(state)
            frames(1)
            // 프레임 콜백은 그 프레임의 recomposition보다 먼저 깨어난다. 새 visible은 첫 프레임 뒤에야 보인다.
            visible = false
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(600f, state.offset)
        }

    @Test
    fun smallDragReturnsWithoutRequest() =
        testScope.runTest {
            val state = openState()
            state.dragBy(100f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun settleWhileClosingDoesNothing() =
        testScope.runTest {
            val state = openState()
            state.dragBy(100f)
            visible = false
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(100f, state.offset)

            state.dragBy(500f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(600f, state.offset)
        }

    @Test
    fun dragDuringReturnTakesOver() =
        testScope.runTest {
            val state = openState()
            state.dragBy(200f)
            val settling = settle(state)
            frames(4)
            val returning = state.offset
            assertTrue("still returning: $returning", returning > 0f && returning < 200f)

            assertEquals(20f, state.dragBy(20f), 0.01f)
            frames(ENOUGH_FRAMES)

            assertEquals(returning + 20f, state.offset, 0.01f)
            assertTrue("settle ends when taken over", settling.isCompleted && !settling.isCancelled)

            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun dragWhileWaitingForAnswerTakesOver() =
        testScope.runTest {
            val state = openState()
            state.dragBy(600f)
            settle(state)
            frames(1)
            state.dragBy(20f)
            frames(ENOUGH_FRAMES)

            assertEquals(620f, state.offset)
        }

    // 닫힘 모션은 시트를 내리기만 한다. 되돌아가는 모션이 남으면 시트가 올라갔다 내려간다.
    @Test
    fun closingDuringReturnStopsReturn() =
        testScope.runTest {
            val state = openState()
            state.dragBy(200f)
            settle(state)
            frames(4)
            visible = false
            val closingAt = state.offset
            assertTrue("returning at $closingAt", closingAt > 0f && closingAt < 200f)
            frames(ENOUGH_FRAMES)

            assertEquals(closingAt, state.offset)
            assertEquals(false, state.isSettling)
        }

    // 끌기를 받던 modifier가 사라지면 settle을 부른 코루틴도 함께 취소된다.
    @Test
    fun callerCancelledWhileWaitingForAnswerStillReturns() =
        testScope.runTest {
            val state = openState()
            state.dragBy(600f)
            val caller = settle(state)
            frames(1)
            caller.cancel()
            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    @Test
    fun callerCancelledDuringReturnStillReturns() =
        testScope.runTest {
            val state = openState()
            state.dragBy(200f)
            val caller = settle(state)
            frames(4)
            caller.cancel()
            runCurrent()
            assertTrue("still returning", state.isSettling)

            assertEquals(20f, state.dragBy(20f), 0.01f)
            val taken = state.offset
            frames(ENOUGH_FRAMES)
            assertEquals("a drag still takes over", taken, state.offset)

            settle(state)
            frames(4)
            backgroundScope.launch { state.reset(tween(RETURN_MILLIS)) { visible } }.also { runCurrent() }.cancel()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun cancellingSheetScopeStopsReturn() =
        testScope.runTest {
            val scope = CoroutineScope(sheetScope.coroutineContext + Job())
            val state = SheetDragState(scope).apply { onMeasured(HEIGHT, HEIGHT) }
            state.dragBy(200f)
            val caller = settle(state)
            frames(4)
            scope.cancel()
            val stopped = state.offset
            frames(ENOUGH_FRAMES)

            assertEquals(stopped, state.offset)
            assertTrue("caller is released", caller.isCompleted)
        }

    @Test
    fun resetReturnsToFirstOpenOffset() =
        testScope.runTest {
            val state = openState()
            state.dragBy(600f)
            reset(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    @Test
    fun heightChangeKeepsOpenSheetAtZero() {
        val state = openState()

        state.onMeasured(height = 600f, visibleHeight = 600f)

        assertEquals(0f, state.offset)
        assertEquals(600f, state.dragBy(HEIGHT))
    }

    // 키보드가 내려가며 닫히는 시트의 높이가 바뀌어도 놓은 자리에서 튀지 않는다.
    @Test
    fun heightChangeKeepsDraggedSheetInPlace() {
        val state = openState()
        state.dragBy(600f)

        state.onMeasured(height = 700f, visibleHeight = 700f)
        assertEquals(600f, state.offset)

        state.onMeasured(height = 500f, visibleHeight = 500f)
        assertEquals(500f, state.offset)
    }

    @Test
    fun heightChangeDuringReturnStillReachesOpen() =
        testScope.runTest {
            val state = openState()
            state.dragBy(200f)
            settle(state)
            frames(4)
            state.onMeasured(height = 700f, visibleHeight = 700f)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)

            state.dragBy(100f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun rejectedSettleReturnsToOpenOffsetItLeft() =
        testScope.runTest {
            val state = SheetDragState(sheetScope) { listOf(400f, 0f) }
            state.onMeasured(HEIGHT, HEIGHT)
            state.dragBy(-20f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(400f, state.offset)

            state.dragBy(300f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(400f, state.offset)
        }

    // 측정 중에 읽은 값이 관찰되면 끄는 프레임마다 다시 측정한다.
    @Test
    fun measuringDoesNotObserveOffset() {
        val state = openState()
        state.dragBy(300f)
        val reads = mutableListOf<Any>()

        Snapshot.observe(readObserver = { reads += it }) { state.onMeasured(height = 900f, visibleHeight = 900f) }

        assertEquals(emptyList<Any>(), reads)
    }

    @Test
    fun overshootingCurveNeverLiftsSheetAboveOpen() =
        testScope.runTest {
            val state = openState()
            state.dragBy(200f)
            reset(state, tween(RETURN_MILLIS, easing = { if (it < 1f) it * 2 else 1f }))
            val offsets =
                List(ENOUGH_FRAMES) {
                    frames(1)
                    state.offset
                }

            assertEquals(0f, offsets.min())
            assertEquals(0f, offsets.last())
        }

    private fun openState() = SheetDragState(sheetScope).apply { onMeasured(HEIGHT, HEIGHT) }

    private fun TestScope.settle(state: SheetDragState): Job =
        backgroundScope.launch {
            state.settle(
                velocity = 0f,
                velocityThreshold = 400f,
                spec = tween(RETURN_MILLIS, easing = LinearEasing),
                isVisible = { visible },
                requestDismiss = { requests++ },
            )
        }

    private fun TestScope.reset(
        state: SheetDragState,
        spec: AnimationSpec<Float> = tween(RETURN_MILLIS, easing = LinearEasing),
    ): Job = backgroundScope.launch { state.reset(spec) { visible } }

    private fun TestScope.frames(count: Int) {
        runCurrent()
        repeat(count) {
            Snapshot.sendApplyNotifications()
            runCurrent()
            frameTime += FRAME_NANOS
            clock.sendFrame(frameTime)
            runCurrent()
        }
    }
}
