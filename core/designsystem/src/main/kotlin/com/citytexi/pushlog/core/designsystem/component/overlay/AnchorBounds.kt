package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize

/** 창이 뜬 첫 조합에서는 inset이 모두 0이라 배치 단계에서 부른다. */
internal fun safeBoundary(
    window: IntSize,
    safeArea: WindowInsets,
    padding: Dp,
    density: Density,
    layoutDirection: LayoutDirection,
): IntRect {
    val paddingPx = with(density) { padding.roundToPx() }
    return IntRect(
        left = safeArea.getLeft(density, layoutDirection) + paddingPx,
        top = safeArea.getTop(density) + paddingPx,
        right = window.width - safeArea.getRight(density, layoutDirection) - paddingPx,
        bottom = window.height - safeArea.getBottom(density) - paddingPx,
    )
}

/** 네 모서리를 [transform]으로 옮긴 뒤 모두 감싸는 사각형. */
internal fun LayoutCoordinates.enclosingBounds(transform: LayoutCoordinates.(Offset) -> Offset): Rect {
    val bounds = size.toSize().toRect()
    val topLeft = transform(bounds.topLeft)
    val topRight = transform(bounds.topRight)
    val bottomLeft = transform(bounds.bottomLeft)
    val bottomRight = transform(bounds.bottomRight)
    return Rect(
        left = minOf(topLeft.x, topRight.x, bottomLeft.x, bottomRight.x),
        top = minOf(topLeft.y, topRight.y, bottomLeft.y, bottomRight.y),
        right = maxOf(topLeft.x, topRight.x, bottomLeft.x, bottomRight.x),
        bottom = maxOf(topLeft.y, topRight.y, bottomLeft.y, bottomRight.y),
    )
}
