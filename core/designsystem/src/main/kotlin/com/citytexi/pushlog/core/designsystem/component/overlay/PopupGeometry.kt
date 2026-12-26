package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * 내용의 배치와 창의 자리를 같은 식으로 계산한다. 좌표는 모두 부른 창 기준 px다.
 * inset은 부른 창의 것이다. `Popup` 안에서 읽으면 0일 수 있다. 매 프레임 바뀔 수 있어 배치 단계에서 부른다.
 */
internal data class PopupGeometry(
    private val state: PopupLayerState,
    private val density: Density,
    private val layoutDirection: LayoutDirection,
    private val safeArea: WindowInsets,
    private val safeAreaWithoutKeyboard: WindowInsets,
    private val placement: PushlogPlacement,
    private val arrow: ArrowMetrics,
    private val overflowPadding: Dp,
    private val maxWidth: Dp,
    private val minWidthWhenCramped: Dp,
) : PopupPositionProvider {
    /** 몸통의 제약. 앵커나 창 크기를 모르면 null. */
    fun bodyConstraints(incoming: Constraints): Constraints? {
        val bounds = bounds() ?: return null
        return bodyConstraints(
            liftedAnchor = bounds.liftedAnchor,
            boundary = bounds.boundary,
            placement = placement,
            arrow = arrow.toSpec(density),
            maxWidth = with(density) { maxWidth.roundToPx() },
            minWidthWhenCramped = with(density) { minWidthWhenCramped.roundToPx() },
            incoming = incoming,
        )
    }

    /** 앵커나 창 크기를 모르면 null. */
    fun position(body: IntSize): ArrowPosition? {
        val bounds = bounds() ?: return null
        return arrowPosition(
            actualAnchor = bounds.actualAnchor,
            liftedAnchor = bounds.liftedAnchor,
            boundary = bounds.boundary,
            body = body,
            placement = placement,
            arrow = arrow.toSpec(density),
            layoutDirection = layoutDirection,
        )
    }

    /** `Popup`의 `windowSize`는 부른 창이 아니라 화면의 크기라 쓰지 않는다. */
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        // 내용을 아직 재지 못해 크기가 0이어도 불린다.
        if (popupContentSize == IntSize.Zero) return IntOffset.Zero
        // `Popup`은 창이 밀린 것을 매 프레임 살펴 여기로 알린다. 내용의 배치도 같은 앵커를 읽어야 뒤집기와 화살표가 맞는다.
        state.remeasureAnchor()
        val strip = arrow.toSpec(density).height
        val body =
            if (placement.isVertical) {
                IntSize(popupContentSize.width, (popupContentSize.height - strip).coerceAtLeast(0))
            } else {
                IntSize((popupContentSize.width - strip).coerceAtLeast(0), popupContentSize.height)
            }
        return position(body)?.offset ?: IntOffset.Zero
    }

    private fun bounds(): Bounds? {
        val anchor = state.anchor
        val window = state.hostSize
        if (anchor == null || window == null) return null
        val boundary = safeBoundary(window, safeArea, overflowPadding, density, layoutDirection)
        val bottomWithoutKeyboard =
            safeBoundary(window, safeAreaWithoutKeyboard, overflowPadding, density, layoutDirection).bottom
        return Bounds(anchor, anchorAboveKeyboard(anchor, boundary, bottomWithoutKeyboard), boundary)
    }

    private class Bounds(
        val actualAnchor: IntRect,
        val liftedAnchor: IntRect,
        val boundary: IntRect,
    )
}
