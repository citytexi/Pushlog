package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize

/**
 * 이 영역에 첫 손가락이 닿은 것과 마지막 손가락이 떨어진 것을 알린다. 스타일러스도 손가락으로 세고 마우스는 세지 않는다.
 * 입력을 소비하지 않으므로 자식과 같은 요소의 다른 제스처는 그대로 동작한다.
 * 다만 이 영역에 닿은 입력은 뒤에 겹친 형제에게 가지 않는다.
 *
 * Initial 단계에서 부르므로 자식은 같은 이벤트를 그 뒤에 처리한다. [onTouchEnd]는 자식 스크롤이 마지막 이동과 fling을 처리하기 전에 온다.
 * 터치가 취소되거나 도중에 이 modifier가 사라져도 [onTouchEnd]를 한 번 부른다.
 */
internal fun Modifier.pushlogTouchObserver(
    onTouchStart: () -> Unit,
    onTouchEnd: () -> Unit,
): Modifier = this then TouchObserverNode.Element(onTouchStart, onTouchEnd)

private class TouchObserverNode(
    private var onTouchStart: () -> Unit,
    private var onTouchEnd: () -> Unit,
) : Modifier.Node(),
    PointerInputModifierNode {
    private var isTouching = false

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (pass != PointerEventPass.Initial) return
        val touches = pointerEvent.changes.filter { it.type != PointerType.Mouse }
        if (touches.isNotEmpty()) update(touches.any { it.pressed })
    }

    override fun onCancelPointerInput() = update(false)

    override fun onDetach() = update(false)

    private fun update(touching: Boolean) {
        if (isTouching == touching) return
        isTouching = touching
        if (touching) onTouchStart() else onTouchEnd()
    }

    data class Element(
        val onTouchStart: () -> Unit,
        val onTouchEnd: () -> Unit,
    ) : ModifierNodeElement<TouchObserverNode>() {
        override fun create(): TouchObserverNode = TouchObserverNode(onTouchStart, onTouchEnd)

        override fun update(node: TouchObserverNode) {
            node.onTouchStart = onTouchStart
            node.onTouchEnd = onTouchEnd
        }
    }
}
