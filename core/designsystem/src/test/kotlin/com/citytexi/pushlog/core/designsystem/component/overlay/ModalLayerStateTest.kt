package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.animation.core.snap
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModalLayerStateTest {
    private val state = ModalLayerState(initiallyShown = false)

    // 창의 조합이 닫힘을 보지 못하고 지나가면 exit도 enter도 다시 돌지 않는다. 이때 막힌 채 남으면 안 된다.
    @Test
    fun reopeningBeforeExitRunsStaysEntered() =
        runBlocking(SteppingClock()) {
            state.open()
            state.enter(NoMotion, reduceMotion = false)
            state.beginExit()
            state.open()
            assertTrue(state.isEntered)
        }

    @Test
    fun exitEndsEnteredUntilNextEnter() =
        runBlocking(SteppingClock()) {
            state.open()
            assertFalse(state.isEntered)
            state.enter(NoMotion, reduceMotion = false)
            state.beginExit()
            state.exit(NoMotion, reduceMotion = false)
            assertFalse(state.isEntered)
            state.open()
            state.enter(NoMotion, reduceMotion = false)
            assertTrue(state.isEntered)
        }

    /** 기다리지 않고 부를 때마다 한 프레임씩 가는 시계. */
    private class SteppingClock : MonotonicFrameClock {
        private var now = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            now += FRAME_NANOS
            return onFrame(now)
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
        val NoMotion = ModalMotion(scrimEnter = snap(), scrimExit = snap(), contentEnter = snap(), contentExit = snap())
    }
}
