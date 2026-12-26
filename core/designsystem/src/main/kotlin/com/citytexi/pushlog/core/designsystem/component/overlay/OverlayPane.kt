package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.focusable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusPropertiesModifierNode
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * 오버레이의 내용 묶음. 열리면 포커스를 받고, 스크린 리더에 [paneTitle]로 읽히고, 접근성 닫기 동작이 [onDismiss]를 부른다.
 * 안의 요소가 먼저 포커스를 잡았으면 뺏지 않는다. Page 키와 방향키로 안의 [overlayKeyScroll]을 움직인다.
 * 퇴장이 시작되면 포커스를 묶음으로 옮겨 글자 입력을 끝내고, 키 입력과 닫기 동작을 받지 않는다.
 * 그 뒤 안의 요소가 요청하는 포커스는 거절한다. 이 modifier보다 바깥에 `focusProperties`의 `onEnter`를 두면 그것이 덮어써서 거절이 사라진다.
 */
internal fun Modifier.overlayPane(
    state: ModalLayerState,
    paneTitle: String,
    onDismiss: () -> Unit,
): Modifier =
    this
        .semantics {
            this.paneTitle = paneTitle
            isTraversalGroup = true
            dismiss { state.request(onDismiss) }
        }.onPreviewKeyEvent { !state.acceptsInput }
        .then(PaneFocusNode.Element(state))
        .focusable()

private class PaneFocusNode(
    private var state: ModalLayerState,
) : Modifier.Node(),
    FocusEventModifierNode,
    FocusPropertiesModifierNode,
    FocusRequesterModifierNode,
    KeyInputModifierNode {
    private var hasFocus = false
    private var isFocused = false

    override fun onAttach() {
        coroutineScope.launch {
            // 내용이 열리자마자 스스로 잡는 포커스가 먼저 자리 잡게 한 프레임 기다린다.
            withFrameNanos {}
            // 기다리는 사이 창이 사라졌을 수 있다. 떨어진 노드에서 부르면 예외가 난다.
            if (isAttached && !hasFocus) requestFocus()
            // 소프트 키보드 글자는 키 이벤트로 오지 않아 onPreviewKeyEvent가 막지 못한다. 포커스를 옮기면 입력 세션이 끝난다.
            snapshotFlow { state.acceptsInput }.filter { !it }.collect { if (isAttached) requestFocus() }
        }
    }

    override fun onFocusEvent(focusState: FocusState) {
        hasFocus = focusState.hasFocus
        isFocused = focusState.isFocused
    }

    override fun applyFocusProperties(focusProperties: FocusProperties) {
        // 요청이 온 순간의 값으로 판단하도록 람다 안에서 읽는다.
        focusProperties.onEnter = { if (!state.acceptsInput) cancelFocusChange() }
    }

    override fun onPreKeyEvent(event: KeyEvent): Boolean = false

    // 안의 요소가 쓰지 않은 키만 여기까지 온다.
    override fun onKeyEvent(event: KeyEvent): Boolean = scrollByKey(event, paneFocused = isFocused)

    data class Element(
        val state: ModalLayerState,
    ) : ModifierNodeElement<PaneFocusNode>() {
        override fun create(): PaneFocusNode = PaneFocusNode(state)

        override fun update(node: PaneFocusNode) {
            node.state = state
        }
    }
}
