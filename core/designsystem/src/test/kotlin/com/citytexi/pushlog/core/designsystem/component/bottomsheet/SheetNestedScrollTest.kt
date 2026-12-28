package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.SideEffect
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.UserInput
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SheetNestedScrollTest {
    private val testScope = TestScope()
    private val clock = BroadcastFrameClock()
    private var frameTime = 0L
    private val settled = mutableListOf<Float>()
    private var returns = 0
    private var enabled = true
    private var visible = true
    private val drag = newDrag().apply { onMeasured(height = 1000f, visibleHeight = 1000f) }
    private val connection = connect(drag)

    @Test
    fun downwardLeftoverMovesSheet() {
        connection.onTouchStart()

        assertEquals(Offset(0f, 30f), post(consumed = 0f, available = 30f))
        assertEquals(30f, drag.offset)
    }

    @Test
    fun upwardDragRaisesSheetBeforeBody() {
        drag.dragBy(30f)
        connection.onTouchStart()

        assertEquals(Offset(0f, -20f), pre(-20f))
        assertEquals("only what the sheet used", Offset(0f, -10f), pre(-50f))
        assertEquals(0f, drag.offset)
        assertEquals(Offset.Zero, pre(-50f))
    }

    @Test
    fun downwardDragGoesToBodyFirst() {
        drag.dragBy(30f)
        connection.onTouchStart()

        assertEquals(Offset.Zero, pre(20f))
        assertEquals(30f, drag.offset)
    }

    @Test
    fun upwardLeftoverDoesNotMoveSheet() {
        drag.dragBy(30f)
        connection.onTouchStart()

        assertEquals(Offset.Zero, post(consumed = 0f, available = -20f))
        assertEquals(30f, drag.offset)
    }

    // 페이지 키, 마우스 휠, 접근성 스크롤은 손가락 없이 UserInput으로 온다.
    @Test
    fun inputWithoutTouchNeitherMovesSheetNorIsRecorded() =
        testScope.runTest {
            assertEquals(Offset.Zero, post(consumed = 0f, available = 800f))
            assertEquals(Offset.Zero, post(consumed = 10f, available = 0f))
            assertEquals(0f, drag.offset)

            connection.onTouchStart()
            assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))
            connection.onTouchEnd()
            frames(2)

            assertEquals("touch is over", Offset.Zero, post(consumed = 0f, available = 20f))
            assertEquals(Offset.Zero, pre(-20f))
            assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, 900f)))
            assertEquals(20f, drag.offset)
        }

    @Test
    fun scrollWithoutTouchExpandsLowerSnapAndWaits() =
        testScope.runTest {
            val snapped = snappedDrag()
            val connection = connect(snapped)
            connection.onPreScroll(Offset(0f, 20f), UserInput)
            connection.onPreScroll(Offset(0f, -20f), SideEffect)
            assertTrue("neither upward nor a fling", snapped.isResting)

            assertEquals(Offset(0f, -20f), connection.onPreScroll(Offset(0f, -20f), UserInput))
            frames(3)
            assertTrue("expanding", snapped.isSettling && snapped.offset < 640f)
            assertEquals(Offset(0f, -20f), connection.onPreScroll(Offset(0f, -20f), UserInput))
            assertEquals("upward scroll is not held", Offset.Zero, connection.onPreScroll(Offset(0f, 20f), UserInput))

            frames(MOVE_FRAMES)
            assertEquals(0f, snapped.offset)
            assertEquals(Offset.Zero, connection.onPreScroll(Offset(0f, -20f), UserInput))
        }

    @Test
    fun recordLivesExactlyOneTouch() =
        testScope.runTest {
            connection.onTouchStart()
            assertEquals("same event reaches the top", Offset.Zero, post(consumed = 10f, available = 20f))
            assertEquals("sheet at rest leaves the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, 900f)))
            assertEquals("second finger of the same touch", Offset.Zero, post(consumed = 0f, available = 20f))
            assertEquals(0f, drag.offset)

            connection.onTouchStart()
            assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))
        }

    @Test
    fun flingNeitherMovesSheetNorIsRecorded() {
        connection.onTouchStart()
        assertEquals(Offset.Zero, post(consumed = 10f, available = 20f, source = SideEffect))
        assertEquals(0f, drag.offset)
        assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))

        assertEquals(Offset.Zero, pre(-10f, source = SideEffect))
        assertEquals(20f, drag.offset)
    }

    // 손을 뗀 신호는 부모가 먼저 받고, 마지막 이동과 onPreFling은 그 뒤에 온다.
    @Test
    fun normalReleaseSettlesOnceWithItsVelocity() =
        testScope.runTest {
            connection.onTouchStart()
            connection.onTouchEnd()
            assertEquals(Offset(0f, 30f), post(consumed = 0f, available = 30f))
            assertEquals(Velocity(5f, 900f), connection.onPreFling(Velocity(5f, 900f)))
            frames(3)

            assertEquals(listOf(900f), settled)
        }

    @Test
    fun touchEndWithoutFlingSettlesAfterTwoFrames() =
        testScope.runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            connection.onTouchEnd()
            frames(1)
            assertEquals(emptyList<Float>(), settled)
            frames(1)

            assertEquals(listOf(0f), settled)
        }

    // 한 스크롤이 놓인 뒤 같은 터치의 다른 스크롤이 시트를 다시 끌다 사라진 경우다.
    @Test
    fun sheetMovedAgainAfterSettleIsSettledAtTouchEnd() =
        testScope.runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            connection.onPreFling(Velocity(0f, 100f))
            post(consumed = 0f, available = 30f)
            connection.onTouchEnd()
            frames(2)

            assertEquals(listOf(100f, 0f), settled)
        }

    @Test
    fun touchEndLeavesStrandedSheetToNextTouch() =
        testScope.runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            connection.onTouchEnd()
            frames(1)
            connection.onTouchStart()
            frames(3)
            assertEquals(emptyList<Float>(), settled)
            assertEquals("new touch still moves the sheet", Offset(0f, 5f), post(consumed = 0f, available = 5f))

            connection.onTouchEnd()
            frames(2)
            assertEquals(listOf(0f), settled)
        }

    // 되돌아가는 시트를 두고 본문만 스크롤하거나 가볍게 누른 손짓은 닫기 요청으로 이어지지 않는다.
    @Test
    fun touchDuringReturnLeavesReturningSheetAlone() =
        testScope.runTest {
            startReturning(from = 600f)
            connection.onTouchStart()
            post(consumed = 10f, available = 0f)
            assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, 5000f)))
            connection.onTouchEnd()
            frames(3)

            assertTrue("still returning", drag.isSettling)
            assertEquals(emptyList<Float>(), settled)
            assertEquals(0, returns)
        }

    // 본문을 스크롤한 뒤 위로 되밀어 복귀를 멈춘 손짓. 거리도 속도도 닫기로 보지 않는다.
    @Test
    fun bodyScrollThatStoppedReturnGoesBackToOpen() =
        testScope.runTest {
            startReturning(from = 600f)
            connection.onTouchStart()
            post(consumed = 10f, available = 0f)
            pre(-10f)

            assertEquals(Velocity(0f, 5000f), connection.onPreFling(Velocity(0f, 5000f)))
            connection.onTouchEnd()
            frames(3)

            assertEquals(1, returns)
            assertEquals(emptyList<Float>(), settled)
        }

    @Test
    fun disabledConnectionLeavesSheetAlone() {
        enabled = false
        connection.onTouchStart()
        assertEquals(Offset.Zero, post(consumed = 0f, available = 30f))
        assertEquals(0f, drag.offset)

        drag.dragBy(30f)
        assertEquals(Offset.Zero, pre(-20f))
        assertEquals(30f, drag.offset)
    }

    // 끄는 도중 꺼지면 닫기를 요청하지 않되 시트가 중간에 멈춰 있지도 않게 한다.
    @Test
    fun releaseAfterDisablingReturnsWithoutRequest() =
        testScope.runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 600f)
            enabled = false
            connection.onPreFling(Velocity(0f, 5000f))
            assertEquals(1, returns)

            connection.onTouchStart()
            connection.onTouchEnd()
            frames(2)

            assertEquals("released by touch end", 2, returns)
            assertEquals(emptyList<Float>(), settled)
        }

    @Test
    fun releaseWhileClosingLeavesSheetInPlace() =
        testScope.runTest {
            startReturning(from = 600f)
            connection.onTouchStart()
            post(consumed = 10f, available = 0f)
            pre(-10f)
            val stopped = drag.offset
            visible = false
            connection.onPreFling(Velocity(0f, 900f))
            connection.onTouchEnd()
            frames(3)

            assertEquals(0, returns)
            assertEquals(emptyList<Float>(), settled)
            assertEquals(stopped, drag.offset)
        }

    // 메인 스레드가 밀리면 뗌과 다음 누름이 코루틴 실행 없이 이어서 처리된다.
    @Test
    fun touchStartedRightAfterEndIsNotClosedByIt() =
        testScope.runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            connection.onTouchEnd()
            connection.onTouchStart()
            frames(3)

            assertEquals(emptyList<Float>(), settled)
            assertEquals(Offset(0f, 5f), post(consumed = 0f, available = 5f))

            connection.onTouchEnd()
            frames(2)
            assertEquals(listOf(0f), settled)
        }

    // 낮은 자리에서 본문만 스크롤하고 튕긴 손짓이다.
    @Test
    fun restingLowerSnapIsNotReleased() =
        testScope.runTest {
            val snapped = snappedDrag()
            val connection = connect(snapped)
            connection.onTouchStart()

            assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, 900f)))
            connection.onTouchEnd()
            frames(3)

            assertEquals(emptyList<Float>(), settled)
            assertEquals(640f, snapped.offset)
        }

    @Test
    fun draggedExactlyToTopBecomesCurrentSnap() =
        testScope.runTest {
            val snapped = snappedDrag()
            val connection = connect(snapped)
            connection.onTouchStart()
            connection.onPreScroll(Offset(0f, -700f), UserInput)

            assertEquals("the body keeps the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
            connection.onTouchEnd()
            frames(3)

            assertEquals(emptyList<Float>(), settled)
            assertEquals(0f, snapped.restingOffset)
            assertTrue(snapped.isResting)
        }

    @Test
    fun scrolledTouchNeitherDismissesNorLowers() =
        testScope.runTest {
            val snapped = snappedDrag()
            snapped.step(up = true)
            frames(MOVE_FRAMES)
            val connection =
                connect(snapped) { velocity, mayDismiss ->
                    snapped.settle(velocity, velocityThreshold = 400f, mayDismiss = mayDismiss) { settled += velocity }
                }
            connection.onTouchStart()
            connection.onPostScroll(Offset(0f, 10f), Offset.Zero, UserInput)
            connection.onPreScroll(Offset(0f, -20f), UserInput)
            assertEquals(300f, snapped.offset)

            backgroundScope.launch { connection.onPreFling(Velocity(0f, 5000f)) }
            frames(MOVE_FRAMES)
            assertEquals("not lowered to the first snap", 320f, snapped.offset)

            snapped.dragBy(390f)
            connection.onTouchStart()
            connection.onPostScroll(Offset(0f, 10f), Offset.Zero, UserInput)
            backgroundScope.launch { connection.onPreFling(Velocity(0f, 5000f)) }
            frames(MOVE_FRAMES)

            assertEquals(emptyList<Float>(), settled)
            assertEquals(640f, snapped.offset)
        }

    @Test
    fun releaseAtTopKeepsRememberedSnap() =
        testScope.runTest {
            val snapped = heldAtTop()
            val connection = connect(snapped)
            connection.onTouchStart()
            connection.onPostScroll(Offset.Zero, Offset(0f, 8f), UserInput)
            connection.onPreScroll(Offset(0f, -8f), UserInput)

            assertEquals("the body keeps the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
            assertReturnsAfterTouch(snapped, connection)
        }

    @Test
    fun clearUpwardDragAdoptsTop() =
        testScope.runTest {
            val snapped = heldAtTop(offset = 9f)
            val connection = connect(snapped)
            connection.onTouchStart()
            connection.onPreScroll(Offset(0f, -9f), UserInput)
            assertEquals(0f, snapped.offset)

            assertEquals("the body keeps the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
            endTouch(snapped, connection)

            assertEquals(0f, snapped.restingOffset)
            assertTrue(snapped.isResting)
        }

    @Test
    fun scrolledBodyKeepsRememberedSnap() =
        testScope.runTest {
            val snapped = heldAtTop()
            val connection = connect(snapped)
            connection.onTouchStart()
            connection.onPostScroll(Offset(0f, -200f), Offset.Zero, UserInput)

            assertEquals("the body keeps the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
            assertReturnsAfterTouch(snapped, connection)
        }

    // 한 이벤트의 거리를 시트와 본문이 나눠 쓴다.
    @Test
    fun distanceUsedByBodyKeepsRememberedSnap() =
        testScope.runTest {
            val snapped = heldAtTop(offset = 5f)
            val connection = connect(snapped)
            connection.onTouchStart()

            assertEquals("the body gets the rest", Offset(0f, -5f), connection.onPreScroll(Offset(0f, -40f), UserInput))
            connection.onPostScroll(Offset(0f, -35f), Offset.Zero, UserInput)

            assertEquals("the body keeps the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
            assertReturnsAfterTouch(snapped, connection)
        }

    /** 기억한 자리는 320이고, 손가락이 닿은 채 키보드가 사라져 [offset]에 있는 시트. */
    private fun TestScope.heldAtTop(offset: Float = 0f): SheetDragState {
        val snapped = snappedDrag()
        snapped.step(up = true)
        frames(MOVE_FRAMES)
        snapped.onMeasured(1020f, 720f, SheetSnaps(listOf(940f, 620f, 300f), hasSnapPoints = true), isKeyboardVisible = true)
        frames(MOVE_FRAMES)
        snapped.onTouchStart()
        snapped.dragBy(offset)
        snapped.onMeasured(720f, 720f, SheetSnaps(listOf(640f, 320f, 0f), hasSnapPoints = true))
        assertEquals(offset, snapped.offset)
        return snapped
    }

    private fun TestScope.assertReturnsAfterTouch(
        snapped: SheetDragState,
        connection: SheetNestedScroll,
    ) {
        assertEquals(320f, snapped.restingOffset)
        endTouch(snapped, connection)
        assertEquals(emptyList<Float>(), settled)
        assertEquals(320f, snapped.offset)
    }

    private fun TestScope.endTouch(
        snapped: SheetDragState,
        connection: SheetNestedScroll,
    ) {
        connection.onTouchEnd()
        snapped.onTouchEnd()
        frames(MOVE_FRAMES)
    }

    private fun newDrag() =
        SheetDragState(
            scope = testScope.backgroundScope + clock,
            current = mutableIntStateOf(0),
            spec = { tween(durationMillis = 1000) },
            isVisible = { visible },
            canDismiss = { true },
            touchSlop = { 8f },
        )

    private fun snappedDrag() = newDrag().apply { onMeasured(720f, 720f, SheetSnaps(listOf(640f, 320f, 0f), hasSnapPoints = true)) }

    private fun connect(
        drag: SheetDragState,
        settle: suspend (Float, Boolean) -> Unit = { velocity, mayDismiss -> if (mayDismiss) settled += velocity else returns++ },
    ) = SheetNestedScroll(
        drag,
        canDrag = { enabled },
        canDismiss = { enabled },
        isVisible = { visible },
        settle = settle,
    )

    private fun TestScope.startReturning(from: Float) {
        drag.dragBy(from)
        backgroundScope.launch { drag.reset() }
        frames(3)
        assertTrue("returning", drag.isSettling && drag.offset > 0f)
    }

    private fun TestScope.frames(count: Int) {
        runCurrent()
        repeat(count) {
            frameTime += FRAME_NANOS
            clock.sendFrame(frameTime)
            runCurrent()
        }
    }

    private fun pre(
        y: Float,
        source: NestedScrollSource = UserInput,
    ) = connection.onPreScroll(Offset(0f, y), source)

    private fun post(
        consumed: Float,
        available: Float,
        source: NestedScrollSource = UserInput,
    ) = connection.onPostScroll(Offset(0f, consumed), Offset(0f, available), source)

    private companion object {
        const val FRAME_NANOS = 16_000_000L

        // 1초 모션이 끝나고도 남는 프레임 수.
        const val MOVE_FRAMES = 70
    }
}
