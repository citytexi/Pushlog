package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.SideEffect
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.UserInput
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SheetNestedScrollTest {
    private val clock = BroadcastFrameClock()
    private var frameTime = 0L
    private val drag = SheetDragState().apply { onMeasured(height = 1000f, visibleHeight = 1000f) }
    private val settled = mutableListOf<Float>()
    private var returns = 0
    private var enabled = true
    private val connection =
        SheetNestedScroll(
            drag,
            enabled = { enabled },
            settle = { settled += it },
            returnToOpen = { returns++ },
        )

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
        runTest {
            assertEquals(Offset.Zero, post(consumed = 0f, available = 800f))
            assertEquals(Offset.Zero, post(consumed = 10f, available = 0f))
            assertEquals(0f, drag.offset)

            connection.onTouchStart()
            assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))
            endTouch()
            frames(2)

            assertEquals("touch is over", Offset.Zero, post(consumed = 0f, available = 20f))
            assertEquals(Offset.Zero, pre(-20f))
            assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, 900f)))
            assertEquals(20f, drag.offset)
        }

    @Test
    fun recordLivesExactlyOneTouch() =
        runTest {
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
        runTest {
            connection.onTouchStart()
            endTouch()
            assertEquals(Offset(0f, 30f), post(consumed = 0f, available = 30f))
            assertEquals(Velocity(5f, 900f), connection.onPreFling(Velocity(5f, 900f)))
            frames(3)

            assertEquals(listOf(900f), settled)
        }

    @Test
    fun touchEndWithoutFlingSettlesAfterTwoFrames() =
        runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            endTouch()
            frames(1)
            assertEquals(emptyList<Float>(), settled)
            frames(1)

            assertEquals(listOf(0f), settled)
        }

    // 한 스크롤이 놓인 뒤 같은 터치의 다른 스크롤이 시트를 다시 끌다 사라진 경우다.
    @Test
    fun sheetMovedAgainAfterSettleIsSettledAtTouchEnd() =
        runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            connection.onPreFling(Velocity(0f, 100f))
            post(consumed = 0f, available = 30f)
            endTouch()
            frames(2)

            assertEquals(listOf(100f, 0f), settled)
        }

    @Test
    fun touchEndLeavesStrandedSheetToNextTouch() =
        runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            endTouch()
            frames(1)
            connection.onTouchStart()
            frames(3)
            assertEquals(emptyList<Float>(), settled)
            assertEquals("new touch still moves the sheet", Offset(0f, 5f), post(consumed = 0f, available = 5f))

            endTouch()
            frames(2)
            assertEquals(listOf(0f), settled)
        }

    @Test
    fun cancelledTouchEndClosesTouch() =
        runTest {
            connection.onTouchStart()
            endTouch().cancel()
            runCurrent()

            assertEquals(Offset.Zero, post(consumed = 0f, available = 30f))
        }

    // 되돌아가는 시트를 두고 본문만 스크롤하거나 가볍게 누른 손짓은 닫기 요청으로 이어지지 않는다.
    @Test
    fun touchDuringReturnLeavesReturningSheetAlone() =
        runTest {
            startReturning(from = 600f)
            connection.onTouchStart()
            post(consumed = 10f, available = 0f)
            assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, 5000f)))
            endTouch()
            frames(3)

            assertTrue("still returning", drag.isSettling)
            assertEquals(emptyList<Float>(), settled)
            assertEquals(0, returns)
        }

    // 본문을 스크롤한 뒤 위로 되밀어 복귀를 멈춘 손짓. 거리도 속도도 닫기로 보지 않는다.
    @Test
    fun bodyScrollThatStoppedReturnGoesBackToOpen() =
        runTest {
            startReturning(from = 600f)
            connection.onTouchStart()
            post(consumed = 10f, available = 0f)
            pre(-10f)

            assertEquals(Velocity(0f, 5000f), connection.onPreFling(Velocity(0f, 5000f)))
            endTouch()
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

    // 끄는 도중 꺼져도 시트가 중간에 멈춰 있으면 안 된다.
    @Test
    fun sheetMovedBeforeDisablingStillSettles() =
        runTest {
            connection.onTouchStart()
            post(consumed = 0f, available = 30f)
            enabled = false

            connection.onPreFling(Velocity.Zero)

            assertEquals(listOf(0f), settled)
        }

    private fun TestScope.startReturning(from: Float) {
        drag.dragBy(from)
        backgroundScope.launch(clock) { drag.reset(tween(durationMillis = 1000)) }
        frames(3)
        assertTrue("returning", drag.isSettling && drag.offset > 0f)
    }

    private fun TestScope.endTouch(): Job = backgroundScope.launch(clock) { connection.onTouchEnd() }.also { runCurrent() }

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
    }
}
