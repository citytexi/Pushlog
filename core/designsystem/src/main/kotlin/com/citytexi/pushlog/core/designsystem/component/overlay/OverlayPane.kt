package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.focusable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch

/**
 * 오버레이의 내용 묶음. 열리면 포커스를 받고, 스크린 리더에 [paneTitle]로 읽히고, 접근성 닫기 동작이 [onDismiss]를 부른다.
 * 안의 요소가 먼저 포커스를 잡았으면 뺏지 않는다. 퇴장 중에는 키 입력과 닫기 동작을 받지 않는다.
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
            dismiss {
                if (state.acceptsInput) onDismiss()
                state.acceptsInput
            }
        }.onPreviewKeyEvent { !state.acceptsInput }
        .then(PaneFocusNode.Element)
        .focusable()

private class PaneFocusNode :
    Modifier.Node(),
    FocusEventModifierNode,
    FocusRequesterModifierNode {
    private var hasFocus = false

    override fun onAttach() {
        coroutineScope.launch {
            // 내용이 열리자마자 스스로 잡는 포커스가 먼저 자리 잡게 한 프레임 기다린다.
            withFrameNanos {}
            if (!hasFocus) requestFocus()
        }
    }

    override fun onFocusEvent(focusState: FocusState) {
        hasFocus = focusState.hasFocus
    }

    data object Element : ModifierNodeElement<PaneFocusNode>() {
        override fun create(): PaneFocusNode = PaneFocusNode()

        override fun update(node: PaneFocusNode) = Unit
    }
}
