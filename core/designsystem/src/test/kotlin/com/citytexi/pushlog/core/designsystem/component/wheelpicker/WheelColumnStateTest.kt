package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WheelColumnStateTest {
    private val changes = mutableListOf<Pair<Int, Int>>()
    private val centers = mutableListOf<Int>()

    // 앞 이동의 취소가 끝나길 기다리는 끌기 놓기를 items 변경의 resync가 대신해도 조작 표시가 남지 않는다.
    @Test
    fun resyncReplacingPendingReleaseClearsInteraction() =
        runTest {
            // 프레임을 보내지 않는 시계라 애니메이션은 첫 프레임에서 멈춰 있다.
            val scope = CoroutineScope(backgroundScope.coroutineContext + BroadcastFrameClock())
            val state = WheelColumnState(initialCell = 30)
            state.inputs = inputs(scope, n = 31, valueIndex = 30)
            state.itemsCountChanged(31)

            state.moveTo(25, instant = false)
            state.startDrag()
            state.dragBy(0.3f)
            state.endDrag { 29 }
            state.inputs = inputs(scope, n = 28, valueIndex = 27)
            state.itemsCountChanged(28)
            runCurrent()

            assertFalse("interacting stuck", state.interacting)
            assertFalse("userMove stuck", state.userMove)
            assertEquals(27f, state.offset.value)

            state.inputs = inputs(scope, n = 28, valueIndex = 10)
            state.valueChanged(10)
            runCurrent()

            assertEquals("external value followed", 10f, state.offset.value)
            assertEquals("external move is not a user move", emptyList<Int>(), centers)
            assertEquals(emptyList<Pair<Int, Int>>(), changes)
        }

    // 끌기 delta가 프레임 없이 여러 번 와도 제스처 코루틴 하나가 마지막 위치를 따라간다.
    @Test
    fun dragDeltasFollowLatestPosition() =
        runTest {
            val scope = CoroutineScope(backgroundScope.coroutineContext + BroadcastFrameClock())
            val state = WheelColumnState(initialCell = 10)
            state.inputs = inputs(scope, n = 31, valueIndex = 10)
            state.itemsCountChanged(31)

            state.startDrag()
            repeat(4) { state.dragBy(0.25f) }
            runCurrent()

            assertEquals(11f, state.offset.value, 0.0001f)
            assertEquals(emptyList<Pair<Int, Int>>(), changes)
        }

    private fun inputs(
        scope: CoroutineScope,
        n: Int,
        valueIndex: Int,
    ) = WheelColumnInputs(
        n = n,
        loop = false,
        valueIndex = valueIndex,
        itemHeightPx = 100f,
        behavior = WheelValueChangeBehavior.INSTANT,
        interactive = true,
        reduceMotion = mutableStateOf(false),
        decay = exponentialDecay(),
        scope = scope,
        onValueChange = { i, delta -> changes += i to delta },
        onCenterItemChange = { centers += it },
    )
}
