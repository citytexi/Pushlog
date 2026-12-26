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
            assertEquals("the nearest snap", 0f, state.offset)
        }

    // 자리가 없는 시트는 내용 높이와 함께 키보드를 따라간다. 모션을 더하면 늦게 따라간다.
    @Test
    fun keyboardDoesNotMoveSheetWithoutSnapPoints() {
        val state = openState()

        state.onMeasured(height = 1200f, visibleHeight = 900f, isKeyboardVisible = true)

        assertEquals(0f, state.offset)
        assertFalse(state.isSettling)
    }

    /** 320에 있다가 키보드가 나타나 0으로 올라가는 중인 시트. 오프셋은 238이다. */
    private fun TestScope.risingState(): SheetDragState {
        val state = snapState(current = 1)
        measureWithKeyboard(state, keyboard = 20f)
        frames(4)
        assertEquals(238f, state.offset, 0.01f)
        return state
    }
}
