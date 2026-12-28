package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize

/**
 * [blocked]가 `true`를 돌려주면 Initial 단계에서 모든 포인터 입력을 소비한다. 자식이 받던 누름과 끌기도 그 자리에서 취소된다.
 * [blocked]는 포인터 이벤트가 올 때마다 읽으므로 값이 바뀌어도 재조합이 필요 없다.
 * 막는 동안 누른 채 이벤트가 온 손짓은 막힘이 풀린 뒤에도 손가락을 모두 뗄 때까지 막는다.
 * 막지 않을 때도 이 영역에 닿은 입력은 뒤에 겹친 형제에게 가지 않는다.
 */
internal fun Modifier.pushlogInputBlocker(blocked: () -> Boolean): Modifier = this then InputBlockerNode.Element(blocked)

private class InputBlockerNode(
    private var blocked: () -> Boolean,
) : Modifier.Node(),
    PointerInputModifierNode {
    private var ignoresUntilLifted = false

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (pass != PointerEventPass.Initial) return
        if (!blocked() && !ignoresUntilLifted) return
        pointerEvent.changes.forEach { it.consume() }
        // 떼는 이벤트까지 소비한 뒤에 풀린다. 마우스는 떼도 포인터가 남으므로 포인터의 수가 아니라 눌림을 본다.
        ignoresUntilLifted = pointerEvent.changes.any { it.pressed }
    }

    override fun onCancelPointerInput() {
        ignoresUntilLifted = false
    }

    data class Element(
        val blocked: () -> Boolean,
    ) : ModifierNodeElement<InputBlockerNode>() {
        override fun create(): InputBlockerNode = InputBlockerNode(blocked)

        override fun update(node: InputBlockerNode) {
            node.blocked = blocked
        }
    }
}
