package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** 닫기 요청의 답을 기다리거나 자리로 옮기는 작업. 한 번에 하나만 돈다. */
internal class SheetSettling(
    private val scope: CoroutineScope,
) {
    private var job: Job? = null

    val isActive: Boolean get() = job?.isActive == true

    var isAwaitingAnswer = false
        private set

    private var returnsToSnap = false

    /** 키보드가 사라져 기억한 자리로 돌아가는 작업이 돌고 있으면 true. */
    val isReturningToSnap: Boolean get() = isActive && returnsToSnap

    /** 앞의 작업을 멈추고 시작한다. 멈춘 작업을 join으로 기다리던 쪽은 취소되지 않고 정상으로 끝난다. */
    fun start(
        returnsToSnap: Boolean = false,
        block: suspend CoroutineScope.() -> Unit,
    ): Job {
        stop()
        this.returnsToSnap = returnsToSnap
        return scope.launch(start = CoroutineStart.UNDISPATCHED, block = block).also { job = it }
    }

    fun stop() {
        job?.cancel()
        job = null
        isAwaitingAnswer = false
        returnsToSnap = false
    }

    /** [start]의 블록 안에서 부른다. 돌아온 뒤에는 닫기 요청으로 바뀐 visible을 읽을 수 있다. */
    suspend fun awaitAnswer() {
        isAwaitingAnswer = true
        // 프레임 콜백은 그 프레임의 recomposition보다 먼저 깨어난다. 한 번만 기다리면 요청 전의 visible을 읽는다.
        repeat(2) { withFrameNanos {} }
        isAwaitingAnswer = false
    }
}
