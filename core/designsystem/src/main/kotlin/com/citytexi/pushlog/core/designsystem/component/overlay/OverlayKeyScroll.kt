package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// 방향키 한 번에 움직이는 거리. SEED에는 없는 값이고 브라우저와 같다.
private val ArrowStep = 40.dp

// 띠는 본문의 4분의 1을 넘지 않는다(cappedFogHeight). 영역이 본문과 같으면 띠를 뺀 높이가 늘 이 이상이다.
private const val MIN_PAGE_FRACTION = 0.75f

/**
 * [overlayPane]이 받은 키로 [state]를 움직이게 한다. 스크롤 컨테이너는 안에 포커스가 있을 때만 키를 받아, 글만 있으면 키보드로 넘길 수 없다.
 * 포커스를 받는 자리를 더하지 않으므로 Tab 순서는 그대로다. [fogHeight]는 아래쪽 흐림 띠의 높이다.
 */
internal fun Modifier.overlayKeyScroll(
    state: ScrollableState,
    fogHeight: Dp,
): Modifier = this then KeyScrollNode.Element(state, fogHeight)

/**
 * 이 노드 안의 [overlayKeyScroll]을 [event]로 움직인다. 앞으로는 위에 있는 것부터, 뒤로는 아래에 있는 것부터 끝까지 움직인다.
 *
 * 방향키는 [paneFocused]일 때만 쓴다. 안의 요소에 포커스가 있으면 요소 사이를 옮겨 다니는 키다.
 * 아래 방향키는 포커스를 받을 요소가 있는 내용이면 스크롤하지 않고 그 안으로 들어간다. 긴 목록을 다 넘겨야 첫 줄을 고르는 일이 없게 한다.
 */
internal fun DelegatableNode.scrollByKey(
    event: KeyEvent,
    paneFocused: Boolean,
): Boolean {
    val hasModifier = event.isCtrlPressed || event.isAltPressed || event.isShiftPressed || event.isMetaPressed
    if (event.type != KeyEventType.KeyDown || hasModifier) return false
    return when (event.key) {
        Key.PageDown -> keyScrollNodes().any { it.scrollForward(it.page()) }
        Key.PageUp -> keyScrollNodes().asReversed().any { it.scrollBackward(it.page()) }
        Key.DirectionDown -> paneFocused && keyScrollNodes().any { it.requestFocus() || it.scrollForward(it.arrowStep()) }
        Key.DirectionUp -> paneFocused && keyScrollNodes().asReversed().any { it.scrollBackward(it.arrowStep()) }
        else -> false
    }
}

private fun DelegatableNode.keyScrollNodes(): List<KeyScrollNode> =
    buildList {
        traverseDescendants(KeyScrollNode.TraverseKey) {
            if (it is KeyScrollNode) add(it)
            TraversableNode.Companion.TraverseDescendantsAction.SkipSubtreeAndContinueTraversal
        }
    }

private class KeyScrollNode(
    private var state: ScrollableState,
    private var fogHeight: Dp,
) : Modifier.Node(),
    TraversableNode,
    FocusRequesterModifierNode {
    override val traverseKey: Any = TraverseKey

    /**
     * 띠에 가려 읽지 못한 줄이 다음 쪽에 다시 나오도록 띠만큼 덜 넘긴다. 띠의 높이는 본문이 정하지만 넘기는 거리는 스크롤되는 영역으로 잰다.
     * 목록 위에 고정된 내용이 있으면 둘이 다르다. 띠가 그 영역을 거의 덮으면 키를 눌러도 움직이지 않는 것처럼 보여,
     * [ArrowStep]과 영역의 4분의 3 가운데 작은 쪽보다 덜 넘기지 않는다. 이때는 띠에 가렸던 줄을 지나칠 수 있다.
     */
    fun page(): Float {
        val height = requireLayoutCoordinates().size.height.toFloat()
        val viewport = state.viewportHeight()?.toFloat() ?: height
        val density = requireDensity()
        val clear = viewport - density.cappedFogHeight(fogHeight, height)
        return maxOf(clear, minOf(with(density) { ArrowStep.toPx() }, viewport * MIN_PAGE_FRACTION))
    }

    fun arrowStep(): Float = minOf(with(requireDensity()) { ArrowStep.toPx() }, page())

    fun scrollForward(distance: Float): Boolean = state.canScrollForward && scroll(distance)

    fun scrollBackward(distance: Float): Boolean = state.canScrollBackward && scroll(-distance)

    private fun scroll(distance: Float): Boolean {
        coroutineScope.launch { state.scroll(MutatePriority.UserInput) { scrollBy(distance) } }
        return true
    }

    data class Element(
        val state: ScrollableState,
        val fogHeight: Dp,
    ) : ModifierNodeElement<KeyScrollNode>() {
        override fun create(): KeyScrollNode = KeyScrollNode(state, fogHeight)

        override fun update(node: KeyScrollNode) {
            node.state = state
            node.fogHeight = fogHeight
        }
    }

    companion object TraverseKey
}
