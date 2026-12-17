package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement

/**
 * 누른 위치를 넘기는 탭 영역. 역할·눌림 표시·포커스·접근성 노드가 없다. 접근성 조작은 쓰는 컴포넌트의 노드(thumb, 휠 열)가 맡는다.
 * [onPress]는 손가락이 닿는 즉시 불린다(스크롤 컨테이너 안에서도 늦지 않다). 안에서 tryAwaitRelease로 뗌·취소를 기다릴 수 있다.
 * 터치 슬롭은 취소 조건이 아니다. 영역(확장된 터치 영역 포함) 밖으로 나가거나 다른 modifier(draggable 등)가 이동을 소비하면
 * 누름이 취소되고 [onTap]은 불리지 않는다. 그 밖에는 영역 안에서 움직였다 떼도 [onTap]이 불린다.
 * 누르는 동안 [enabled]가 바뀌면 [onPress] 코루틴이 CancellationException으로 취소되어 tryAwaitRelease 뒤 코드는 실행되지 않는다.
 * 노드가 떨어질 때도 누름은 취소로 끝나고 [onTap]은 불리지 않지만, tryAwaitRelease가 false를 돌려줄 수도 있다.
 * 어느 경우든 눌림 상태를 되돌려야 하면 try/finally를 쓴다.
 */
internal fun Modifier.pushlogTapPositionArea(
    enabled: Boolean,
    onPress: suspend PressGestureScope.(Offset) -> Unit = {},
    onTap: (Offset) -> Unit,
): Modifier = this then TapPositionAreaNode.Element(enabled, onPress, onTap)

// pointerInput(key)는 콜백을 키로 삼으면 바뀔 때 진행 중 제스처가 끊기고, 키를 고정하면 옛 콜백이 남는다.
// 그래서 노드가 콜백을 필드로 들고 제스처는 매번 필드를 읽는다. 입력 처리기는 enabled가 바뀔 때만 다시 시작한다.
private class TapPositionAreaNode(
    private var enabled: Boolean,
    private var onPress: suspend PressGestureScope.(Offset) -> Unit,
    private var onTap: (Offset) -> Unit,
) : DelegatingNode() {
    private val pointerInput =
        delegate(
            SuspendingPointerInputModifierNode {
                if (!enabled) return@SuspendingPointerInputModifierNode
                detectTapGestures(
                    onPress = { offset -> onPress.invoke(this, offset) },
                    onTap = { offset -> onTap.invoke(offset) },
                )
            },
        )

    fun update(
        enabled: Boolean,
        onPress: suspend PressGestureScope.(Offset) -> Unit,
        onTap: (Offset) -> Unit,
    ) {
        this.onPress = onPress
        this.onTap = onTap
        if (this.enabled != enabled) {
            this.enabled = enabled
            pointerInput.resetPointerInputHandler()
        }
    }

    data class Element(
        val enabled: Boolean,
        val onPress: suspend PressGestureScope.(Offset) -> Unit,
        val onTap: (Offset) -> Unit,
    ) : ModifierNodeElement<TapPositionAreaNode>() {
        override fun create(): TapPositionAreaNode = TapPositionAreaNode(enabled, onPress, onTap)

        override fun update(node: TapPositionAreaNode) = node.update(enabled, onPress, onTap)
    }
}
