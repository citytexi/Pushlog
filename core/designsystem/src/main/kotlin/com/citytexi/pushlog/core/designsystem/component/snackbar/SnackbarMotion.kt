package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.citytexi.pushlog.core.designsystem.theme.motion.PushlogMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 호스트가 지금 그리는 항목과 입장·퇴장 진행값. [state]의 현재 항목이 바뀌어도 그리던 것의 퇴장을 마친 뒤에 다음 것을 그린다. */
@Stable
internal class SnackbarMotion(
    private val state: PushlogSnackbarHostState,
) {
    private val animatable = Animatable(0f)

    /** 퇴장이 끝날 때까지 남으므로 [PushlogSnackbarHostState.current]와 다를 수 있다. */
    var shownItem: SnackbarItem? by mutableStateOf(null)
        private set

    /** 0이면 숨음, 1이면 다 나타남. 매 프레임 바뀌므로 그리기에서만 읽는다. */
    val progress: Float get() = animatable.value

    /** 취소될 때까지 항목을 하나씩 입장시키고 퇴장시킨다. [tokens]와 [reduceMotion]은 모션을 시작할 때마다 읽는다. */
    suspend fun run(
        tokens: () -> PushlogMotion,
        reduceMotion: () -> Boolean,
    ) {
        while (true) {
            val item = snapshotFlow { state.current }.filterNotNull().first()
            shownItem = item
            coroutineScope {
                val entering = launch { enter(tokens(), reduceMotion()) }
                snapshotFlow { state.current }.first { it !== item }
                entering.cancel()
            }
            exit(tokens(), reduceMotion())
            shownItem = null
        }
    }

    private suspend fun enter(
        tokens: PushlogMotion,
        reduceMotion: Boolean,
    ) {
        if (reduceMotion) {
            animatable.snapTo(1f)
        } else {
            // 막대를 처음 조합하는 긴 프레임만큼 모션의 앞부분이 건너뛰어지지 않게 그 프레임을 보낸 뒤 시작한다.
            withFrameNanos {}
            animatable.animateTo(1f, tween(tokens.duration.d3, easing = tokens.timingFunction.enter))
        }
    }

    private suspend fun exit(
        tokens: PushlogMotion,
        reduceMotion: Boolean,
    ) {
        when {
            // 나타나기 전에 끝난 항목이다. 보이지 않는 막대가 퇴장 시간만큼 자리를 차지하지 않게 한다.
            animatable.value == 0f -> Unit
            reduceMotion -> animatable.snapTo(0f)
            else -> animatable.animateTo(0f, tween(tokens.duration.d2, easing = tokens.timingFunction.exit))
        }
    }
}
