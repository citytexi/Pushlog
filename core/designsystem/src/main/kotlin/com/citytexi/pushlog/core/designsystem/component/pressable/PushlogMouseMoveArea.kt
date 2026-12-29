package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.unit.IntSize

// 이보다 작은 차이는 배율이 있는 층의 좌표를 되돌릴 때 생기는 오차로 본다. 기준 자리를 바꾸지 않으므로 천천히 움직여도 쌓이면 넘는다.
private const val MIN_MOVE_PX = 0.5f

/**
 * 마우스가 실제로 움직였을 때만 이 영역 안의 자리를 [onMove]로 알린다. 입력을 소비하지 않는다.
 * 멈춘 마우스 아래에서 화면이 바뀌어도 Compose는 이벤트를 다시 보낸다. 그래서 직전과 같은 자리와 처음 본 자리는 알리지 않는다.
 * 이 영역이 옮겨지거나 배율이 바뀌면 멈춘 마우스도 영역 안의 좌표가 달라지므로, 움직였는지는 창의 좌표로 판단한다.
 * 자식이 소비한 이벤트는 자리만 기억한다.
 */
internal fun Modifier.pushlogMouseMoveArea(onMove: (Offset) -> Unit): Modifier = this then MouseMoveNode.Element(onMove)

private class MouseMoveNode(
    private var onMove: (Offset) -> Unit,
) : Modifier.Node(),
    PointerInputModifierNode {
    private var lastPositionInRoot: Offset? = null

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        // Main 단계는 자식이 먼저 받으므로 자식의 소비가 보인다.
        if (pass != PointerEventPass.Main || pointerEvent.type !in MOVE_TYPES) return
        val change = pointerEvent.changes.firstOrNull { it.type == PointerType.Mouse } ?: return
        val position = requireLayoutCoordinates().localToRoot(change.position)
        val previous = lastPositionInRoot
        val moved = previous != null && (position - previous).getDistance() >= MIN_MOVE_PX
        if (previous == null || moved) lastPositionInRoot = position
        if (moved && !change.isConsumed) onMove(change.position)
    }

    // 포인터 입력의 취소는 자리와 상관없어 기억을 지우지 않는다.
    override fun onCancelPointerInput() = Unit

    override fun onDetach() {
        lastPositionInRoot = null
    }

    data class Element(
        val onMove: (Offset) -> Unit,
    ) : ModifierNodeElement<MouseMoveNode>() {
        override fun create(): MouseMoveNode = MouseMoveNode(onMove)

        override fun update(node: MouseMoveNode) {
            node.onMove = onMove
        }
    }

    private companion object {
        val MOVE_TYPES = setOf(PointerEventType.Enter, PointerEventType.Move)
    }
}
