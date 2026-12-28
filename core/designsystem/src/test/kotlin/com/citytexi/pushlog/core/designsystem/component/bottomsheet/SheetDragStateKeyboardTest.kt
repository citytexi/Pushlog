package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SheetDragStateKeyboardTest : SheetDragStateTestBase() {
    @Test
    fun measuringThatStartsMoveDoesNotObserve() {
        val state = snapState()
        val reads = mutableListOf<Any>()

        Snapshot.observe(readObserver = { reads += it }) { measureWithKeyboard(state, keyboard = 20f) }

        assertTrue(state.isSettling)
        assertEquals(emptyList<Any>(), reads)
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

            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0, requests)
            assertEquals(0f, state.offset)

            measure(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the keyboard does not change the snap", 320f, state.offset)
        }

    @Test
    fun grabbedWhileKeyboardRaisesSheetIsNotDismissed() =
        testScope.runTest {
            val state = risingState()
            state.dragBy(0f)
            settle(state)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun flickUpWhileKeyboardRaisesSheetIsNotDismissed() =
        testScope.runTest {
            val state = risingState()
            state.dragBy(-10f)
            settle(state, velocity = -1000f)
            frames(ENOUGH_FRAMES)

            assertEquals(0, requests)
            assertEquals(0f, state.offset)
        }

    @Test
    fun flickDownWhileKeyboardRaisesSheetDismisses() =
        testScope.runTest {
            val state = risingState()
            state.dragBy(10f)
            settle(state, velocity = 1000f)

            runCurrent()
            assertEquals(1, requests)
        }

    // 238에서 잡았으므로 기준은 0.25 × (720 - 238) = 120.5만큼 내린 곳이다.
    @Test
    fun closeDistanceIsMeasuredFromWhereKeyboardRaisedSheet() =
        testScope.runTest {
            val inside = risingState()
            inside.dragBy(120f)
            settle(inside)
            frames(ENOUGH_FRAMES)
            assertEquals(0, requests)
            assertEquals(0f, inside.offset)

            val outside = risingState()
            outside.dragBy(121f)
            settle(outside)
            frames(ENOUGH_FRAMES)
            assertEquals(1, requests)
            assertEquals(0f, outside.offset)
        }

    // 손가락으로 다 올린 시트도 모션이 끝난 시트와 같다.
    @Test
    fun closeDistanceIsMeasuredFromTopOnceReached() =
        testScope.runTest {
            val state = risingState()
            state.dragBy(-HEIGHT)
            state.dragBy(180f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0, requests)

            state.dragBy(181f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(1, requests)
        }

    @Test
    fun keyboardKeepsCloseDistanceWithoutSnapPoints() =
        testScope.runTest {
            val state = openState()
            state.dragBy(100f)
            state.onMeasured(height = 1200f, visibleHeight = 900f, isKeyboardVisible = true)
            state.dragBy(125f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0, requests)

            state.dragBy(226f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(1, requests)
        }

    @Test
    fun keyboardAfterStepTookOverWaitingMovesToTop() =
        testScope.runTest {
            val state = snapState()
            state.dragBy(70f)
            settle(state)
            frames(1)
            assertTrue(state.step(up = true))
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)

            measureWithKeyboard(state, keyboard = 20f)
            frames(ENOUGH_FRAMES)

            assertEquals(0f, state.offset)
        }

    @Test
    fun keyboardWhileWaitingForAnswerStartsNoMove() =
        testScope.runTest {
            val state = snapState()
            state.dragBy(70f)
            settle(state)
            runCurrent()
            assertEquals("waiting for the answer", 1, requests)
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

            visible = true
            reset(state)
            frames(ENOUGH_FRAMES)
            assertEquals("reopening returns to the snap", 320f, state.offset)
        }

    // 멈춰 있을 오프셋으로 재면 키보드가 나타나는 순간 뒤 화면이 밝아졌다가 다시 어두워진다.
    @Test
    fun keyboardDoesNotLightenScrim() =
        testScope.runTest {
            val state = snapState()
            measureWithKeyboard(state, keyboard = 20f)
            assertEquals(1f, state.scrimFade)
            frames(4)
            assertTrue("moving: ${state.offset}", state.offset > 0f && state.offset < 660f)
            assertEquals(1f, state.scrimFade)
        }

    @Test
    fun keyboardGoneDuringDragKeepsOffset() =
        testScope.runTest {
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 300f)
            frames(ENOUGH_FRAMES)
            state.dragBy(100f)

            measure(state)
            assertFalse(state.isSettling)
            frames(ENOUGH_FRAMES)
            assertEquals(100f, state.offset)

            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(0, requests)
            assertEquals("the remembered snap", 320f, state.offset)
        }

    @Test
    fun smallDragAfterKeyboardGoneReturnsToRememberedSnap() =
        testScope.runTest {
            val state = keyboardGoneAt(100f)
            state.dragBy(TOUCH_SLOP)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun clearDragAfterKeyboardGoneFollowsRelease() =
        testScope.runTest {
            val state = keyboardGoneAt(100f)
            state.dragBy(TOUCH_SLOP + 1f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 0f, state.offset)
        }

    @Test
    fun flickAfterKeyboardGoneMovesOneSnap() =
        testScope.runTest {
            // 두 경우 모두 기억한 자리(320)와 다른 답이다.
            listOf(Triple(100f, -1000f, 0f), Triple(400f, 1000f, 640f)).forEach { (offset, velocity, snap) ->
                val state = keyboardGoneAt(offset)
                settle(state, velocity)
                frames(ENOUGH_FRAMES)
                assertEquals("velocity $velocity", snap, state.offset)
            }
            assertEquals(0, requests)
        }

    @Test
    fun caughtKeyboardMoveReturnsToRememberedSnap() =
        testScope.runTest {
            val state = returningState()
            repeat(3) {
                state.dragBy(TOUCH_SLOP)
                assertFalse(state.isSettling)
                settle(state)
                frames(MOVING_FRAMES)
                assertTrue("moving again: ${state.offset}", state.isSettling && state.offset < 320f)
            }
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun caughtKeyboardMoveFollowsClearDrag() =
        testScope.runTest {
            val state = returningState()
            state.dragBy(-TOUCH_SLOP - 1f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 0f, state.offset)
        }

    @Test
    fun releaseDuringKeyboardMoveKeepsRememberedSnap() =
        testScope.runTest {
            val state = returningState()
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun caughtStepFollowsRelease() =
        testScope.runTest {
            // 앞서 돌던 키보드의 이동을 step이 이어받는다.
            val state = returningState()
            assertTrue(state.step(up = false))
            frames(MOVING_FRAMES)
            state.dragBy(TOUCH_SLOP)
            assertTrue("near the middle: ${state.offset}", state.offset in 160f..320f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 320f, state.offset)
        }

    @Test
    fun caughtExpandAndResetFollowRelease() =
        testScope.runTest {
            val expanding = returningState()
            frames(5)
            assertTrue("near the middle: ${expanding.offset}", expanding.offset in 200f..319f)
            expanding.expandFully()
            settle(expanding)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 320f, expanding.offset)

            val resetting = returningState()
            reset(resetting)
            frames(1)
            settle(resetting)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 0f, resetting.offset)
        }

    // 닫기를 묻기 전에 키보드의 이동을 잡았어도 그 뒤의 이동은 키보드의 것이 아니다.
    @Test
    fun refusedCloseMoveIsNotKeyboardMove() =
        testScope.runTest {
            val state = returningState()
            state.dragBy(710f - state.offset)
            settle(state)
            frames(6)
            assertEquals(1, requests)
            assertTrue("returning near the lowest snap: ${state.offset}", state.isSettling && state.offset in 480f..655f)

            state.dragBy(0f)
            assertFalse(state.keepsRememberedSnap)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the nearest snap", 640f, state.offset)
        }

    // 놓은 위치로 고른 자리에 가는 이동은 도중에 다시 놓아도 놓은 위치를 따른다.
    @Test
    fun caughtReleaseMoveFollowsRelease() =
        testScope.runTest {
            val state = returningState()
            state.dragBy(600f - state.offset)
            settle(state)
            frames(MOVING_FRAMES)
            assertTrue(state.isSettling)
            state.dragBy(0f)
            assertFalse(state.keepsRememberedSnap)
        }

    @Test
    fun caughtAppearingKeyboardMoveIsNotHeld() =
        testScope.runTest {
            val state = risingState()
            state.dragBy(0f)
            measure(state)
            assertTrue("the keyboard went away under the drag", state.keepsRememberedSnap)

            val rising = risingState()
            rising.dragBy(121f)
            settle(rising)
            runCurrent()
            assertEquals("keeps the old distance", 1, requests)
        }

    // 첫 자리 640에서 0.25 × (720 - 640) = 20을 넘게 내려가 있다.
    @Test
    fun closeDistanceWinsOverRememberedSnap() =
        testScope.runTest {
            val closing = keyboardGoneAt(670f)
            settle(closing)
            frames(ENOUGH_FRAMES)
            assertEquals(1, requests)
            assertEquals("refused", 320f, closing.offset)

            val locked = keyboardGoneAt(670f)
            canDismiss = false
            settle(locked)
            frames(ENOUGH_FRAMES)
            assertEquals(1, requests)
            assertEquals(320f, locked.offset)
        }

    @Test
    fun clearDragDoesNotAskFocus() =
        testScope.runTest {
            var asked = 0
            val state = keyboardGoneAt(0f)
            state.hidesFocus = {
                asked++
                true
            }
            state.dragBy(300f)
            settle(state)
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
            assertEquals(0, asked)

            val held = keyboardGoneAt(0f)
            held.hidesFocus = { true }
            settle(held)
            frames(ENOUGH_FRAMES)
            assertEquals("the top keeps the field visible", 0f, held.offset)
        }

    // 자리가 없는 시트는 내용 높이와 함께 키보드를 따라간다. 모션을 더하면 늦게 따라간다.
    @Test
    fun keyboardDoesNotMoveSheetWithoutSnapPoints() {
        val state = openState()

        state.onMeasured(height = 1200f, visibleHeight = 900f, isKeyboardVisible = true)

        assertEquals(0f, state.offset)
        assertFalse(state.isSettling)
    }

    /** 기억한 자리는 320이고, 키보드가 있을 때 [offset]까지 끈 뒤 키보드가 사라진 시트. */
    private fun TestScope.keyboardGoneAt(offset: Float): SheetDragState {
        val state = snapState(current = 1)
        measureWithKeyboard(state, keyboard = 300f)
        frames(ENOUGH_FRAMES)
        state.onTouchStart()
        state.dragBy(offset)
        measure(state)
        assertEquals(offset, state.offset)
        return state
    }

    /** 닿지 않은 채 키보드가 사라져 0에서 320으로 돌아가기 시작한 시트. 아직 0에 더 가깝다. */
    private fun TestScope.returningState(): SheetDragState {
        val state = snapState(current = 1)
        measureWithKeyboard(state, keyboard = 300f)
        frames(ENOUGH_FRAMES)
        measure(state)
        frames(MOVING_FRAMES)
        assertTrue("moving near the top: ${state.offset}", state.isSettling && state.offset in 10f..150f)
        return state
    }

    /** 320에 있다가 키보드가 나타나 0으로 올라가는 중인 시트. 오프셋은 238이다. */
    private fun TestScope.risingState(): SheetDragState {
        val state = snapState(current = 1)
        measureWithKeyboard(state, keyboard = 20f)
        frames(4)
        assertEquals(238f, state.offset, 0.01f)
        return state
    }

    private companion object {
        // 이동이 시작됐지만 끝나지 않은 프레임 수.
        const val MOVING_FRAMES = 4
    }
}
