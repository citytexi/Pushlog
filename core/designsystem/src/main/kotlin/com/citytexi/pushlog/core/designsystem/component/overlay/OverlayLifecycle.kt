package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * 창 종류와 상관없는 오버레이의 수명. [window]는 창이 있어야 하는 동안만 조합된다.
 * 호출하는 쪽과의 계약은 [ModalLayer]의 KDoc과 같다.
 * 퇴장 중의 입력은 [window]가 [ignoreInputUnless]로 막는다.
 */
@Composable
internal fun OverlayLifecycle(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    onExited: (() -> Unit)?,
    hostContent: @Composable () -> Unit = {},
    window: @Composable (state: ModalLayerState, visible: Boolean, onRequest: (PushlogDismissReason) -> Unit) -> Unit,
) {
    val parent = LocalModalLayer.current
    val effectiveVisible = visible && parent?.isRequestedOpen != false
    val state = remember { ModalLayerState(initiallyShown = effectiveVisible) }
    // 적기만 한다. 여기서 다시 읽으면 다음 프레임에 필요 없는 조합이 생긴다.
    state.parent = parent
    state.visible = visible
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    // 창을 없애는 조합에서 콜백이 바뀌어도 새 것을 부르도록 창과 함께 사라지지 않는 자리에 둔다.
    val currentOnExited = rememberUpdatedState(onExited)

    SideEffect { if (effectiveVisible) state.open() else state.beginExit() }
    val closedByParent = visible && !effectiveVisible
    DisposableEffect(closedByParent) {
        // Compose는 부모를 먼저 조합하므로 보통은 위의 판단과 같다. 순서가 뒤집혀 부모의 지난 요청을 본 경우에 대비해 다시 확인한다.
        if (closedByParent && parent?.isRequestedOpen == false) currentOnDismissRequest(PushlogDismissReason.PARENT_CLOSED)
        onDispose {}
    }

    // effectiveVisible이 바뀐 조합에서 바로 창을 만든다. isShown만 보면 한 프레임 늦다.
    if (effectiveVisible || state.isShown) {
        // 정리는 선언의 역순이다. window보다 먼저 선언해야 onExited가 창이 사라진 뒤에 불린다.
        WindowRemovedEffect(state, parent, currentOnExited)
        RequestHandledEffect(state)
        hostContent()
        window(state, effectiveVisible) { reason -> state.request { currentOnDismissRequest(reason) } }
    }
}

/** 부모는 등록이 풀릴 때까지 창을 남긴다. 그래서 등록은 [onExited]를 부른 뒤에 푼다. */
@Composable
private fun WindowRemovedEffect(
    state: ModalLayerState,
    parent: ModalLayerState?,
    onExited: State<(() -> Unit)?>,
) {
    DisposableEffect(state, parent) {
        parent?.addChild()
        onDispose {
            // 창이 남아 있어야 할 때 사라졌으면 화면이 조합에서 빠진 것이다.
            if (!state.isShown) onExited.value?.invoke()
            parent?.removeChild()
        }
    }
}

/** 요청으로 바뀐 [OverlayLifecycle]의 visible과 같은 조합에서 끝나므로, 받아들인 요청이면 이미 퇴장 중이다. */
@Composable
private fun RequestHandledEffect(state: ModalLayerState) {
    val sent = state.isRequestSent
    SideEffect { if (sent) state.onRequestHandled() }
}
