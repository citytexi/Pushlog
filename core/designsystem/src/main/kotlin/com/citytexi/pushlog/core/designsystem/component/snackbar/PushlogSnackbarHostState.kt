package com.citytexi.pushlog.core.designsystem.component.snackbar

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * 스낵바를 띄우고 차례를 정하는 상태. 화면에서 `remember { PushlogSnackbarHostState() }`로 만든다.
 *
 * 호스트는 하나만 붙인다. 둘을 붙이면 같은 막대가 둘 그려지고 남은 시간이 어긋난다.
 *
 * [show]를 부른 코루틴이 살아 있으면 앱이 백그라운드에 있어도 보이던 스낵바의 시간은 간다.
 */
@Stable
class PushlogSnackbarHostState internal constructor(
    /** 표시 시간의 경과를 재는 시계. `delay`와 같은 속도로 가야 한다. */
    internal val uptimeMillis: () -> Long,
) {
    constructor() : this(SystemClock::uptimeMillis)

    // current와 queue는 이 잠금 안에서만 바꾼다. 항목의 result는 잠금을 푼 뒤에 끝낸다.
    // 디스패처에 따라 show를 부른 쪽의 다음 코드가 complete 안에서 그대로 실행되기 때문이다.
    private val lock = Any()
    private val queue = ArrayDeque<SnackbarItem>()

    internal var current: SnackbarItem? by mutableStateOf(null)
        private set

    /**
     * 스낵바를 띄우고 끝날 때까지 기다린다. 어느 스레드에서 불러도 된다.
     *
     * 결과의 뜻은 다음과 같다.
     * - [PushlogSnackbarResult.ACTION_PERFORMED]: 버튼을 눌렀다.
     * - [PushlogSnackbarResult.TIMED_OUT]: 버튼을 누르지 않고 끝났다. 접근성 동작으로 닫은 것도 들어간다.
     * - [PushlogSnackbarResult.REPLACED]: 뒤에 온 즉시 교체에 밀려났다. 한 번도 보이지 않은 호출도 받는다.
     *   [PushlogSnackbarStrategy.QUEUED]로 기다리던 호출도 뒤에 온 즉시 교체가 버린다.
     *
     * 결과는 막대가 화면에서 사라지기 전에 온다. 부른 코루틴을 취소하면 막대도 사라진다. 호스트가 없으면
     * 붙을 때까지 기다린다.
     *
     * 한 코루틴에서 잇달아 부르면 앞의 것이 끝나야 다음을 부르므로 교체되지 않는다. 이벤트를 차례로 처리하는
     * 수집 코드 안에서 바로 부르면 뒤의 이벤트도 기다린다. 교체되게 하려면 [show]마다 코루틴을 띄운다.
     *
     * 화면이 멈추면(STOP) 취소되는 코루틴에서 부르면 앱이 백그라운드로 갈 때 막대가 사라지고 결과를 받지 못한다.
     * 코루틴은 `rememberCoroutineScope()`처럼 화면이 멈춰도 취소되지 않는 scope에서 띄운다.
     *
     * @param actionLabel `null`이거나 빈칸뿐이면 버튼을 그리지 않는다.
     */
    suspend fun show(
        message: String,
        actionLabel: String? = null,
        variant: PushlogSnackbarVariant = PushlogSnackbarVariant.DEFAULT,
        strategy: PushlogSnackbarStrategy = PushlogSnackbarStrategy.IMMEDIATE,
    ): PushlogSnackbarResult {
        // 이미 취소된 호출이 보이던 막대를 교체하면 안 된다.
        currentCoroutineContext().ensureActive()
        val item = SnackbarItem(message, actionLabel?.takeIf { it.isNotBlank() }, variant)
        return try {
            add(item, strategy).forEach { it.result.complete(PushlogSnackbarResult.REPLACED) }
            item.result.await()
        } finally {
            remove(item)
        }
    }

    /**
     * [item]이 아직 현재 항목일 때만 [result]로 끝내고 다음 항목으로 넘어간다.
     *
     * @return 이 호출이 결과를 정했는지. 다른 [finish], 교체, 취소가 먼저 [item]을 끝냈으면 `false`다.
     */
    internal fun finish(
        item: SnackbarItem,
        result: PushlogSnackbarResult,
    ): Boolean {
        val finished =
            synchronized(lock) {
                (current === item).also { if (it) current = queue.removeFirstOrNull() }
            }
        if (finished) item.result.complete(result)
        return finished
    }

    /** [item]을 넣고, 그 때문에 밀려난 항목을 돌려준다. */
    private fun add(
        item: SnackbarItem,
        strategy: PushlogSnackbarStrategy,
    ): List<SnackbarItem> {
        synchronized(lock) {
            val shown = current
            if (shown == null) {
                current = item
                return emptyList()
            }
            return when (strategy) {
                PushlogSnackbarStrategy.IMMEDIATE -> {
                    val replaced = listOf(shown) + queue
                    queue.clear()
                    current = item
                    replaced
                }

                PushlogSnackbarStrategy.QUEUED -> {
                    queue.addLast(item)
                    emptyList()
                }
            }
        }
    }

    /** 취소된 호출의 항목을 뺀다. 이미 끝난 항목이면 아무 일도 하지 않는다. */
    private fun remove(item: SnackbarItem) {
        synchronized(lock) {
            if (current === item) {
                current = queue.removeFirstOrNull()
            } else {
                queue.remove(item)
            }
        }
    }
}
