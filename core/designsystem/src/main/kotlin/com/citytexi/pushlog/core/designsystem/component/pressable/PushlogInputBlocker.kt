package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize

/**
 * [blocked]이면 Initial 단계에서 모든 포인터 입력을 소비한다. 자식이 받던 누름과 끌기도 그 자리에서 취소된다.
 * 막지 않을 때도 이 영역에 닿은 입력은 뒤에 겹친 형제에게 가지 않는다.
 */
internal fun Modifier.pushlogInputBlocker(blocked: Boolean): Modifier = this then InputBlockerNode.Element(blocked)

private class InputBlockerNode(
    private var blocked: Boolean,
) : Modifier.Node(),
    PointerInputModifierNode {
    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (blocked && pass == PointerEventPass.Initial) pointerEvent.changes.forEach { it.consume() }
    }

    override fun onCancelPointerInput() = Unit

    data class Element(
        val blocked: Boolean,
    ) : ModifierNodeElement<InputBlockerNode>() {
        override fun create(): InputBlockerNode = InputBlockerNode(blocked)

        override fun update(node: InputBlockerNode) {
            node.blocked = blocked
        }
    }
}
