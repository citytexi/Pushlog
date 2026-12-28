package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 손가락이 닿아 있는 동안 키보드가 바뀐 시트. */
@OptIn(ExperimentalCoroutinesApi::class)
class SheetDragStateTouchTest : SheetDragStateTestBase() {
    @Test
    fun touchHoldsKeyboardMove() =
        testScope.runTest {
            val state = heldState()

            state.onTouchEnd()
            frames(1)
            assertFalse("waits for two frames", state.isSettling)
            assertEquals(0f, state.offset)
            frames(ENOUGH_FRAMES)

            assertEquals(320f, state.offset)
        }

    @Test
    fun touchHoldsRisingSheet() =
        testScope.runTest {
            val state = snapState(current = 1)
            measureWithKeyboard(state, keyboard = 20f)
            frames(4)
            state.onTouchStart()
            frames(1)
            val touched = state.offset
            assertTrue("a still finger does not stop the move: $touched", touched > 0f && touched < 238f)

            measure(state)
            assertFalse(state.isSettling)
            frames(ENOUGH_FRAMES)
            assertEquals(touched, state.offset)

            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun keyboardBackDuringTouchReturnsToTop() =
        testScope.runTest {
            val state = heldState()
            state.dragBy(100f)
            measureWithKeyboard(state, keyboard = 300f)
            frames(ENOUGH_FRAMES)
            assertEquals(100f, state.offset)

            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
            assertEquals(0, requests)

            measure(state)
            frames(ENOUGH_FRAMES)
            assertEquals("the snap is unchanged", 320f, state.offset)
        }

    @Test
    fun removedSnapPointsDuringTouchReturnToTop() =
        testScope.runTest {
            listOf(0f, 100f).forEach { dragged ->
                val state = heldState()
                state.dragBy(dragged)
                measure(state, SheetSnaps(listOf(0f)))
                assertEquals(dragged, state.offset)

                state.onTouchEnd()
                settle(state)
                frames(ENOUGH_FRAMES)
                assertEquals("dragged $dragged", 0f, state.offset)
            }
            assertEquals(0, requests)
        }

    @Test
    fun secondTouchKeepsHolding() =
        testScope.runTest {
            val state = heldState()
            state.onTouchStart()
            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals("one area is still touched", 0f, state.offset)

            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun touchAgainWithinTwoFramesKeepsHolding() =
        testScope.runTest {
            val state = heldState()
            state.dragBy(5f)
            // 메인 스레드가 밀리면 코루틴이 돌기 전에 다시 닿기도 한다.
            listOf(0, 1).forEach { gap ->
                state.onTouchEnd()
                if (gap > 0) frames(gap)
                state.onTouchStart()
                frames(ENOUGH_FRAMES)
                assertEquals("touched again after $gap frames", 5f, state.offset)
            }
            state.dragBy(5f)
            assertFalse("the distance goes on", state.keepsRememberedSnap)
            state.dragBy(-5f)

            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    // 창 800, 상단 24, 자리 30%, 60%, 90%. 키보드가 300이면 보이는 높이가 476이라 기준은 119다.
    @Test
    fun slightPullUnderAppearingKeyboardDoesNotClose() =
        testScope.runTest {
            listOf(1f to 0, 119f to 0, 120f to 1).forEach { (pull, expected) ->
                requests = 0
                val state = newState()
                state.onMeasured(720f, 720f, SheetSnaps(listOf(480f, 240f, 0f), hasSnapPoints = true))
                state.onTouchStart()
                state.onMeasured(
                    height = 776f,
                    visibleHeight = 476f,
                    snaps = SheetSnaps(listOf(536f, 296f, 56f), hasSnapPoints = true),
                    isKeyboardVisible = true,
                )
                frames(ENOUGH_FRAMES)
                assertEquals("stays under the finger", 480f, state.offset)

                state.dragBy(pull)
                settle(state)
                state.onTouchEnd()
                frames(ENOUGH_FRAMES)

                assertEquals("requests after $pull", expected, requests)
                assertEquals(0f, state.offset)
            }
        }

    @Test
    fun heldMoveDoesNotLeakIntoNextTouch() =
        testScope.runTest {
            val state = heldState()
            state.dragBy(320f)
            state.onTouchEnd()
            frames(2)
            assertTrue(state.isResting)

            state.onTouchStart()
            state.dragBy(-320f)
            settle(state)
            state.onTouchEnd()
            frames(ENOUGH_FRAMES)

            assertEquals("the top the finger chose", 0f, state.offset)
        }

    @Test
    fun heldMoveIsDroppedWhenClosing() =
        testScope.runTest {
            val state = heldState()
            visible = false
            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
            assertFalse(state.keepsRememberedSnap)

            visible = true
            reset(state)
            frames(ENOUGH_FRAMES)
            assertEquals("reopening returns to the snap", 320f, state.offset)
        }

    @Test
    fun reopeningDropsHeldMove() =
        testScope.runTest {
            val state = heldState()
            visible = false
            frames(1)
            visible = true
            reset(state)
            runCurrent()
            assertFalse(state.keepsRememberedSnap)
            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    @Test
    fun heldMoveIsDroppedByStep() =
        testScope.runTest {
            val stepped = heldState()
            assertTrue(stepped.step(up = false))
            assertFalse(stepped.keepsRememberedSnap)
            frames(ENOUGH_FRAMES)
            assertEquals("moves at once", 640f, stepped.offset)

            val expanded = heldState()
            assertNotNull(expanded.expandFully())
            assertFalse(expanded.keepsRememberedSnap)
            expanded.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, expanded.offset)
        }

    @Test
    fun heldMoveIsDroppedByAdoptingTop() =
        testScope.runTest {
            val state = heldState()
            state.adoptTop()
            assertFalse(state.keepsRememberedSnap)
            state.onTouchEnd()
            frames(ENOUGH_FRAMES)
            assertEquals(0f, state.offset)
        }

    @Test
    fun keyboardWhileWaitingForAnswerIsNotHeld() =
        testScope.runTest {
            val state = snapState(current = 1)
            state.onTouchStart()
            state.dragBy(390f)
            settle(state)
            runCurrent()
            assertEquals("waiting for the answer", 1, requests)
            measureWithKeyboard(state, keyboard = 300f)
            measure(state)
            assertFalse(state.keepsRememberedSnap)
            frames(1)
            assertEquals(710f, state.offset)

            frames(ENOUGH_FRAMES)
            assertEquals(320f, state.offset)
        }

    /** 기억한 자리는 320이고, 손가락이 닿은 채 키보드가 사라져 0에 남은 시트. */
    private fun TestScope.heldState(): SheetDragState {
        val state = snapState(current = 1)
        measureWithKeyboard(state, keyboard = 300f)
        frames(ENOUGH_FRAMES)
        state.onTouchStart()
        measure(state)
        frames(ENOUGH_FRAMES)
        assertEquals("stays under the finger", 0f, state.offset)
        return state
    }
}
