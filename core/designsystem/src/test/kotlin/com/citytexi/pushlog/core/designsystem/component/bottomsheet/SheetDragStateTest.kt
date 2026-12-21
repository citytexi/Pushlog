package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
    private val clock = BroadcastFrameClock()
    private var frameTime = 0L
    private var visible = true
    private var requests = 0

    @Test
    fun beforeMeasureNothingMoves() =
        runTest {
            val state = SheetDragState()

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
        val state = SheetDragState()
        state.onMeasured(height = HEIGHT, visibleHeight = 800f)

        state.dragBy(200f)
        assertEquals(0.25f, state.dragFraction)
        state.dragBy(700f)
        assertEquals(1f, state.dragFraction)
    }

    // requestDismiss가 아무 일도 하지 않는다. 요청이 버려졌을 때도 같은 길이다.
    @Test
    fun rejectedSettleReturnsToOpen() =
        runTest {
            val state = openState()
            state.dragBy(600f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun acceptedSettleStaysWhereReleased() =
        runTest {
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
        runTest {
            val state = openState()
            state.dragBy(100f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun settleWhileClosingDoesNothing() =
        runTest {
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
        runTest {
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
        runTest {
            val state = openState()
            state.dragBy(600f)
            settle(state)
            frames(1)
            state.dragBy(20f)
            frames(ENOUGH_FRAMES)

            assertEquals(620f, state.offset)
        }

    @Test
    fun cancelledSettleLeavesNothingStuck() =
        runTest {
            val state = openState()
            state.dragBy(200f)
            val settling = settle(state)
            frames(4)
            settling.cancel()
            val stopped = state.offset
            frames(ENOUGH_FRAMES)
            assertEquals(stopped, state.offset)

            assertEquals(20f, state.dragBy(20f), 0.01f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun resetReturnsToFirstOpenOffset() =
        runTest {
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
        runTest {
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
        runTest {
            val state = SheetDragState { listOf(0f, 400f) }
            state.onMeasured(HEIGHT, HEIGHT)
            state.dragBy(380f)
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
        runTest {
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

    private fun openState() = SheetDragState().apply { onMeasured(HEIGHT, HEIGHT) }

    private fun TestScope.settle(state: SheetDragState): Job =
        backgroundScope.launch(clock) {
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
    ): Job = backgroundScope.launch(clock) { state.reset(spec) }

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
