package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.mutableIntStateOf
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEIGHT = 1000f
private const val SNAP_HEIGHT = 720f
private const val FRAME_NANOS = 16_000_000L
private const val RETURN_MILLIS = 160

// 모션 길이보다 넉넉한 프레임 수.
private const val ENOUGH_FRAMES = 20

private val SNAP_OFFSETS = listOf(640f, 320f, 0f)

@OptIn(ExperimentalCoroutinesApi::class)
class SheetDragStateTest {
    private val testScope = TestScope()
    private val clock = BroadcastFrameClock()
    private val sheetScope = testScope.backgroundScope + clock
    private var frameTime = 0L
    private var visible = true
    private var requests = 0
    private var canDismiss = true
    private var spec: AnimationSpec<Float> = tween(RETURN_MILLIS, easing = LinearEasing)

    @Test
    fun beforeMeasureNothingMoves() =
        testScope.runTest {
            val state = newState()

            assertEquals(0f, state.dragBy(50f))
            settle(state)
            reset(state)
            runCurrent()

            assertEquals(0f, state.offset)
            assertEquals(1f, state.scrimFade)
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
    fun scrimFadeIsMeasuredAgainstVisibleHeight() {
        val state = newState()
        state.onMeasured(height = HEIGHT, visibleHeight = 800f)

        state.dragBy(200f)
        assertEquals(0.75f, state.scrimFade)
        state.dragBy(700f)
        assertEquals(0f, state.scrimFade)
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
            backgroundScope.launch { state.reset() }.also { runCurrent() }.cancel()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun cancellingSheetScopeStopsReturn() =
        testScope.runTest {
            val scope = CoroutineScope(sheetScope.coroutineContext + Job())
            val state = newState(scope = scope).apply { onMeasured(HEIGHT, HEIGHT) }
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
            val state = newState()
            state.onMeasured(HEIGHT, HEIGHT, SheetSnaps(listOf(400f, 0f), hasSnapPoints = true))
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
            spec = tween(RETURN_MILLIS, easing = { if (it < 1f) it * 2 else 1f })
            reset(state)
            val offsets =
                List(ENOUGH_FRAMES) {
                    frames(1)
                    state.offset
                }

            assertEquals(0f, offsets.min())
            assertEquals(0f, offsets.last())
        }

    @Test
    fun opensAtFirstSnap() {
        val state = snapState()

        assertEquals(640f, state.offset)
        assertEquals(640f, state.restingOffset)
        assertTrue(state.isResting)
        assertEquals(1f, state.scrimFade)
    }

    @Test
    fun restoredSnapSurvivesResetBeforeAndAfterMeasure() =
        testScope.runTest {
            val state = newState(current = 1)
            reset(state)
            frames(ENOUGH_FRAMES)
            measure(state)
            assertEquals(320f, state.offset)

            reset(state)
            frames(ENOUGH_FRAMES)

            assertEquals(320f, state.offset)
        }

    @Test
    fun stepDuringMoveCountsFromTarget() =
        testScope.runTest {
            val state = snapState()
            assertTrue(state.step(up = true))
            frames(4)
            val moving = state.offset
            assertTrue("still moving: $moving", moving > 320f && moving < 640f)

            assertTrue(state.step(up = true))
            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    @Test
    fun stepAtTopReturnsFalse() {
        val state = snapState(current = 2)

        assertFalse(state.step(up = true))
        assertFalse(state.isSettling)
    }

    @Test
    fun stepWhileClosingDoesNothing() {
        val state = snapState()
        visible = false

        assertFalse(state.step(up = true))
        assertNull(state.expandFully())
        assertEquals(640f, state.restingOffset)
    }

    @Test
    fun expandFullyGoesToTopOnce() =
        testScope.runTest {
            val state = snapState()
            val move = state.expandFully()
            assertNull("already heading to the top", state.expandFully())
            frames(ENOUGH_FRAMES)

            assertEquals(true, move?.isCompleted)
            assertEquals(0f, state.offset)
        }

    @Test
    fun rejectedDismissReturnsToCurrentSnap() =
        testScope.runTest {
            val state = snapState(current = 1)
            state.dragBy(390f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(320f, state.offset)
        }

    @Test
    fun grabbedDuringMoveReturnsToTargetSnap() =
        testScope.runTest {
            val state = snapState()
            state.step(up = true)
            frames(4)
            state.dragBy(HEIGHT)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(320f, state.offset)
        }

    @Test
    fun releaseWithoutDismissReturnsToFirstSnap() =
        testScope.runTest {
            val state = snapState()
            state.dragBy(70f)
            settle(state, mayDismiss = false)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(640f, state.offset)
        }

    @Test
    fun overlappingSnapsKeepIndex() =
        testScope.runTest {
            val state = snapState(current = 1)
            measure(state, snaps = SheetSnaps(listOf(0f, 0f, 0f), hasSnapPoints = true))
            assertEquals(0f, state.offset)
            state.dragBy(100f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)

            measure(state)

            assertEquals(320f, state.offset)
        }

    @Test
    fun fewerSnapsClampIndex() {
        val state = snapState(current = 2)
        measure(state, snaps = SheetSnaps(listOf(500f, 100f), hasSnapPoints = true))
        assertEquals(100f, state.offset)

        measure(state)

        assertEquals("the clamped index is kept", 320f, state.offset)
    }

    @Test
    fun nullToSnapsTakesTop() {
        val state = newState()
        state.onMeasured(SNAP_HEIGHT, SNAP_HEIGHT)
        measure(state)
        assertEquals(0f, state.offset)
        assertTrue(state.canCollapse)
        assertFalse(state.canExpand)
    }

    @Test
    fun snapsToNullTakesZero() {
        val state = snapState(current = 1)
        state.onMeasured(SNAP_HEIGHT, SNAP_HEIGHT)

        assertEquals(0f, state.offset)
        assertTrue(state.isResting)
    }

    @Test
    fun keyboardMovesToTopWithoutJump() =
        testScope.runTest {
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 20f)
            assertEquals("the sheet stays where it was on screen", 340f, state.offset)
            frames(1)
            assertEquals(340f, state.offset)
            frames(4)
            assertTrue("moving: ${state.offset}", state.offset > 0f && state.offset < 340f)

            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    @Test
    fun keyboardDuringMoveContinuesToTop() =
        testScope.runTest {
            val state = snapState()
            state.step(up = true)
            frames(4)
            val moving = state.offset
            measureWithKeyboard(state, keyboard = 20f)
            assertEquals(moving + 20f, state.offset, 0.01f)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)

            measure(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the snap it was heading to", 320f, state.offset)
        }

    @Test
    fun heightChangesDuringMoveDoNotRestartIt() =
        testScope.runTest {
            spec = tween(300, easing = LinearEasing)
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 20f)
            repeat(ENOUGH_FRAMES) {
                frames(1)
                measureWithKeyboard(state, keyboard = 20f * (it + 2))
            }

            assertEquals(0f, state.offset)
            assertTrue(state.isResting)
        }

    // 자리의 오프셋이 이동 중에 바뀌면 그 프레임의 값으로 간다.
    @Test
    fun moveEndsAtOffsetOfLastMeasure() =
        testScope.runTest {
            val state = snapState()
            state.step(up = true)
            frames(4)
            measure(state, snaps = SheetSnaps(listOf(600f, 300f, 0f), hasSnapPoints = true))
            frames(ENOUGH_FRAMES)

            assertEquals(300f, state.offset)
        }

    @Test
    fun keyboardGoneReturnsToSnap() =
        testScope.runTest {
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 300f)
            frames(ENOUGH_FRAMES)
            assertFalse(state.step(up = false))
            assertNull(state.expandFully())

            measure(state)
            assertEquals("starts from where the sheet is", 0f, state.offset)
            frames(ENOUGH_FRAMES)

            assertEquals(320f, state.offset)
        }

    @Test
    fun keyboardDuringDragKeepsOffset() =
        testScope.runTest {
            val state = snapState(current = 1)
            state.dragBy(50f)
            measureWithKeyboard(state, keyboard = 300f)
            frames(ENOUGH_FRAMES)
            assertEquals(370f, state.offset)

            settle(state, mayDismiss = false)
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)

            measure(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the keyboard does not change the snap", 320f, state.offset)
        }

    @Test
    fun keyboardWhileWaitingForAnswerStartsNoMove() =
        testScope.runTest {
            val state = snapState()
            state.dragBy(70f)
            settle(state)
            measureWithKeyboard(state, keyboard = 300f)
            frames(1)
            assertEquals(710f, state.offset)

            frames(ENOUGH_FRAMES)

            assertEquals(1, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun keyboardWhileClosingDoesNotMove() =
        testScope.runTest {
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 300f)
            frames(ENOUGH_FRAMES)
            visible = false
            measure(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    // 자리가 없는 시트는 내용 높이와 함께 키보드를 따라간다. 모션을 더하면 늦게 따라간다.
    @Test
    fun keyboardDoesNotMoveSheetWithoutSnapPoints() {
        val state = openState()

        state.onMeasured(height = 1200f, visibleHeight = 900f, isKeyboardVisible = true)

        assertEquals(0f, state.offset)
        assertFalse(state.isSettling)
    }

    @Test
    fun dismissDisabledClampsAtFirstSnap() {
        canDismiss = false
        val state = snapState(current = 1)

        assertEquals(320f, state.dragBy(HEIGHT))
        assertEquals(640f, state.offset)
        assertEquals(-640f, state.dragBy(-HEIGHT))
    }

    @Test
    fun disabledBelowFirstSnapDoesNotGoLower() =
        testScope.runTest {
            val state = snapState()
            state.dragBy(60f)
            canDismiss = false
            assertEquals(0f, state.dragBy(10f))
            assertEquals(700f, state.offset)
            assertEquals(-10f, state.dragBy(-10f))

            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(640f, state.offset)
        }

    @Test
    fun canExpandAndCollapseFollowSnapNotOffset() {
        val state = snapState()
        assertTrue(state.canExpand)
        assertFalse(state.canCollapse)

        state.dragBy(-640f)
        assertTrue("dragging does not change the snap", state.canExpand)
        assertFalse(state.canCollapse)

        state.step(up = true)
        assertTrue(state.canExpand && state.canCollapse)
        state.step(up = true)
        assertFalse(state.canExpand)
        assertTrue(state.canCollapse)

        measureWithKeyboard(state, keyboard = 300f)
        assertFalse(state.canExpand || state.canCollapse)
    }

    private fun newState(
        current: Int = 0,
        scope: CoroutineScope = sheetScope,
    ) = SheetDragState(scope, mutableIntStateOf(current), { spec }, { visible }, { canDismiss })

    private fun openState() = newState().apply { onMeasured(HEIGHT, HEIGHT) }

    private fun snapState(current: Int = 0) = newState(current).also { measure(it) }

    private fun measure(
        state: SheetDragState,
        snaps: SheetSnaps = SheetSnaps(SNAP_OFFSETS, hasSnapPoints = true),
    ) = state.onMeasured(SNAP_HEIGHT, SNAP_HEIGHT, snaps)

    private fun measureWithKeyboard(
        state: SheetDragState,
        keyboard: Float,
    ) = state.onMeasured(
        height = SNAP_HEIGHT + keyboard,
        visibleHeight = SNAP_HEIGHT,
        snaps = SheetSnaps(SNAP_OFFSETS.map { it + keyboard }, hasSnapPoints = true),
        isKeyboardVisible = true,
    )

    private fun TestScope.settle(
        state: SheetDragState,
        mayDismiss: Boolean = true,
    ): Job =
        backgroundScope.launch {
            state.settle(velocity = 0f, velocityThreshold = 400f, mayDismiss = mayDismiss) { requests++ }
        }

    private fun TestScope.reset(state: SheetDragState): Job = backgroundScope.launch { state.reset() }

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
