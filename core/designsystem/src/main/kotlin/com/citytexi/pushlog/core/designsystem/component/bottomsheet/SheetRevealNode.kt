package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView

/**
 * 안의 요소가 포커스를 받거나 커서가 움직였는데 지금 자리에서 창 밖이나 [navigationBar] 뒤에 있으면 시트를 펼친다.
 *
 * `overlayPane` 바로 안쪽에 단다. 바깥에 달면 시트가 열리며 pane이 잡는 포커스에도 펼쳐진다.
 */
internal fun Modifier.sheetReveal(
    drag: SheetDragState,
    navigationBar: WindowInsets,
): Modifier = this then SheetRevealNode.Element(drag, navigationBar)

private class SheetRevealNode(
    private var drag: SheetDragState,
    private var navigationBar: WindowInsets,
) : Modifier.Node(),
    BringIntoViewModifierNode,
    FocusEventModifierNode {
    // 마지막 요청. 부를 때마다 그때의 배치로 답한다. 키보드가 사라지면 요소의 자리가 바뀌므로 사각형을 적어 두지 않는다.
    private var focusedBounds: (() -> Rect?)? = null

    override fun onAttach() {
        drag.hidesFocus = ::hidesFocus
    }

    override fun onDetach() {
        drag.hidesFocus = null
        focusedBounds = null
    }

    fun update(
        drag: SheetDragState,
        navigationBar: WindowInsets,
    ) {
        this.drag.hidesFocus = null
        this.drag = drag
        this.navigationBar = navigationBar
        drag.hidesFocus = ::hidesFocus
    }

    override fun onFocusEvent(focusState: FocusState) {
        if (!focusState.hasFocus) focusedBounds = null
    }

    override suspend fun bringIntoView(
        childCoordinates: LayoutCoordinates,
        boundsProvider: () -> Rect?,
    ) {
        val bounds = { localBounds(childCoordinates, boundsProvider) }
        focusedBounds = bounds
        if (hidesFocus()) drag.expandFully()?.join()
        bringIntoView(bounds)
    }

    private fun localBounds(
        child: LayoutCoordinates,
        boundsProvider: () -> Rect?,
    ): Rect? {
        if (!isAttached || !child.isAttached) return null
        return boundsProvider()?.translate(requireLayoutCoordinates().localBoundingBoxOf(child, clipBounds = false).topLeft)
    }

    // 이 노드는 끌린 만큼 옮기는 층의 안쪽이라 좌표에 끌린 거리가 없다. 옮기는 중이어도 향하는 자리로 정해진다.
    private fun hidesFocus(): Boolean {
        val bounds = focusedBounds?.invoke() ?: return false
        val visibleBottom = requireLayoutCoordinates().size.height - drag.restingOffset - navigationBar.getBottom(requireDensity())
        return bounds.bottom - visibleBottom > SNAP_EPSILON
    }

    data class Element(
        val drag: SheetDragState,
        val navigationBar: WindowInsets,
    ) : ModifierNodeElement<SheetRevealNode>() {
        override fun create(): SheetRevealNode = SheetRevealNode(drag, navigationBar)

        override fun update(node: SheetRevealNode) = node.update(drag, navigationBar)
    }
}
