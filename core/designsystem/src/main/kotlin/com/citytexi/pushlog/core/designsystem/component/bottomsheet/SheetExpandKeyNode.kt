package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.ModifierNodeElement

/**
 * 낮은 자리에서 Page Down과 아래 방향키가 본문을 스크롤하기 전에 시트를 펼치게 한다. 펼치는 동안 온 키는 버린다.
 * `overlayPane`이 키로 하는 스크롤은 nested scroll을 거치지 않으므로 pane 바로 바깥에 달아 먼저 받는다.
 */
internal fun Modifier.sheetExpandKeys(drag: SheetDragState): Modifier = this then SheetExpandKeyNode.Element(drag)

private class SheetExpandKeyNode(
    drag: SheetDragState,
) : Modifier.Node(),
    FocusEventModifierNode,
    KeyInputModifierNode {
    private var expansion = SheetExpansion(drag)
    private var isPaneFocused = false

    fun update(drag: SheetDragState) {
        expansion = SheetExpansion(drag)
    }

    override fun onFocusEvent(focusState: FocusState) {
        isPaneFocused = focusState.isFocused
    }

    override fun onPreKeyEvent(event: KeyEvent): Boolean = event.scrollsDown() && expansion.absorb()

    override fun onKeyEvent(event: KeyEvent): Boolean = false

    private fun KeyEvent.scrollsDown(): Boolean {
        val hasModifier = isCtrlPressed || isAltPressed || isShiftPressed || isMetaPressed
        if (type != KeyEventType.KeyDown || hasModifier) return false
        // 안의 요소에 포커스가 있으면 방향키는 요소 사이를 옮겨 다니는 키다.
        return key == Key.PageDown || (key == Key.DirectionDown && isPaneFocused)
    }

    data class Element(
        val drag: SheetDragState,
    ) : ModifierNodeElement<SheetExpandKeyNode>() {
        override fun create(): SheetExpandKeyNode = SheetExpandKeyNode(drag)

        override fun update(node: SheetExpandKeyNode) = node.update(drag)
    }
}
