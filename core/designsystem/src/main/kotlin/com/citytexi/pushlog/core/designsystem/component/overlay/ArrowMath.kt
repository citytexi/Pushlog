package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/** [incoming]은 `Popup`이 준 제약. 몸통의 제약을 돌려준다. */
internal fun bodyConstraints(
    liftedAnchor: IntRect,
    boundary: IntRect,
    placement: PushlogPlacement,
    arrow: ArrowSpec,
    maxWidth: Int,
    minWidthWhenCramped: Int,
    incoming: Constraints,
): Constraints {
    val vertical = placement.isVertical
    val boundaryHeight = boundary.height.coerceAtLeast(0)
    // Constraints.Infinity에 화살표 높이를 더하면 넘치므로 먼저 자른다.
    val bodyMaxWidth = minOf(maxWidth, boundary.width.coerceAtLeast(0))
    val arrowWidth = if (vertical) 0 else arrow.height
    val arrowHeight = if (vertical) arrow.height else 0
    val window =
        anchorConstraints(
            anchor = liftedAnchor,
            boundary = boundary,
            placement = placement,
            gutter = arrow.gutter,
            limits =
                AnchorSizeLimits(
                    minWidth = if (vertical) arrow.minBodyLength else 0,
                    maxWidth = bodyMaxWidth + arrowWidth,
                    maxHeight = boundaryHeight,
                    minHeightWhenCramped = boundaryHeight,
                    minWidthWhenCramped = minOf(minWidthWhenCramped, bodyMaxWidth) + arrowWidth,
                ),
        )
    val width = (minOf(window.maxWidth, incoming.maxWidth) - arrowWidth).coerceAtLeast(0)
    val height = (minOf(window.maxHeight, incoming.maxHeight) - arrowHeight).coerceAtLeast(0)
    return Constraints(
        minWidth = minOf(window.minWidth, width),
        maxWidth = width,
        minHeight = if (vertical) 0 else minOf(arrow.minBodyLength, height),
        maxHeight = height,
    )
}

/**
 * 화면 여백, 모서리 여백, 앵커 가운데 순으로 지킨다.
 * [liftedAnchor]는 키보드 위로 올린 자리, [actualAnchor]는 키보드를 피하기 전의 원래 자리다. 잘린 부분도 포함한다.
 */
internal fun arrowPosition(
    actualAnchor: IntRect,
    liftedAnchor: IntRect,
    boundary: IntRect,
    body: IntSize,
    placement: PushlogPlacement,
    arrow: ArrowSpec,
    layoutDirection: LayoutDirection,
): ArrowPosition {
    val vertical = placement.isVertical
    val windowSize =
        if (vertical) {
            IntSize(body.width, body.height + arrow.height)
        } else {
            IntSize(body.width + arrow.height, body.height)
        }
    val window = anchorPosition(liftedAnchor, boundary, windowSize, placement, arrow.gutter, layoutDirection)
    val direction = window.arrowDirection(vertical)
    val along =
        placeAlong(
            bodyStart = if (vertical) window.offset.x else window.offset.y,
            bodyLength = if (vertical) body.width else body.height,
            anchor = liftedAnchor.along(vertical),
            boundary = boundary.along(vertical),
            arrow = arrow,
        )
    val offset =
        if (vertical) {
            IntOffset(along.bodyStart, window.offset.y)
        } else {
            IntOffset(window.offset.x, along.bodyStart)
        }
    val strip = stripRect(direction, body, arrow.height)
    val arrowRect = arrowRect(strip, vertical, along.arrowStart - along.bodyStart, arrow.width)
    val tip = arrowRect.tip(direction)
    return ArrowPosition(
        offset = offset,
        windowSize = windowSize,
        body = IntRect(bodyOffset(direction, arrow.height), body),
        strip = strip,
        arrow = arrowRect,
        tip = tip,
        direction = direction,
        isArrowVisible =
            reachesAnchor(direction, offset + tip, actualAnchor) &&
                (vertical || liftedAnchor.along(vertical).middle in actualAnchor.top.toFloat()..actualAnchor.bottom.toFloat()),
    )
}

/** 부른 창 좌표. */
private class AlongPlacement(
    val bodyStart: Int,
    val arrowStart: Int,
)

/** 화살표가 놓이는 변을 따라, 화살표가 앵커 가운데에 닿도록 몸통을 밀고 남는 차이는 화살표가 진다. */
private fun placeAlong(
    bodyStart: Int,
    bodyLength: Int,
    anchor: IntRange,
    boundary: IntRange,
    arrow: ArrowSpec,
): AlongPlacement {
    val padding = minOf(arrow.cornerPadding.toFloat(), (bodyLength - arrow.width) / 2f).coerceAtLeast(0f).roundToInt()
    val desired = (anchor.middle - arrow.width / 2f).roundToInt()
    val lastStart = bodyLength - padding - arrow.width
    val shiftedBody =
        shift(
            position = bodyStart + desired - clamp(desired, bodyStart + padding, bodyStart + lastStart),
            size = bodyLength,
            boundary = boundary,
            attached = (anchor.first - bodyLength)..anchor.last,
        )
    return AlongPlacement(
        bodyStart = shiftedBody,
        arrowStart = clamp(desired, shiftedBody + padding, shiftedBody + lastStart),
    )
}

/** 몸통이 화살표보다 짧거나 반올림이 겹치면 [max]가 [min]보다 작다. `coerceIn`은 이때 예외를 던진다. */
private fun clamp(
    value: Int,
    min: Int,
    max: Int,
): Int = value.coerceIn(min, maxOf(min, max))

private fun IntRect.along(vertical: Boolean): IntRange = if (vertical) left..right else top..bottom

private val IntRange.middle: Float get() = (first + last) / 2f

/** [AnchorPosition.origin]은 앵커 쪽 변이다. placement와 달리 이미 화면 방향이다. */
private fun AnchorPosition.arrowDirection(vertical: Boolean): ArrowDirection =
    if (vertical) {
        if (origin.pivotFractionY == 1f) ArrowDirection.DOWN else ArrowDirection.UP
    } else {
        if (origin.pivotFractionX == 1f) ArrowDirection.RIGHT else ArrowDirection.LEFT
    }

private fun bodyOffset(
    direction: ArrowDirection,
    stripHeight: Int,
): IntOffset =
    when (direction) {
        ArrowDirection.UP -> IntOffset(0, stripHeight)
        ArrowDirection.LEFT -> IntOffset(stripHeight, 0)
        ArrowDirection.DOWN, ArrowDirection.RIGHT -> IntOffset.Zero
    }

private fun stripRect(
    direction: ArrowDirection,
    body: IntSize,
    height: Int,
): IntRect =
    when (direction) {
        ArrowDirection.UP -> IntRect(0, 0, body.width, height)
        ArrowDirection.DOWN -> IntRect(0, body.height, body.width, body.height + height)
        ArrowDirection.LEFT -> IntRect(0, 0, height, body.height)
        ArrowDirection.RIGHT -> IntRect(body.width, 0, body.width + height, body.height)
    }

private fun arrowRect(
    strip: IntRect,
    vertical: Boolean,
    start: Int,
    width: Int,
): IntRect =
    if (vertical) {
        strip.copy(left = start, right = start + width)
    } else {
        strip.copy(top = start, bottom = start + width)
    }

private fun IntRect.tip(direction: ArrowDirection): IntOffset =
    when (direction) {
        ArrowDirection.UP -> topCenter
        ArrowDirection.DOWN -> bottomCenter
        ArrowDirection.LEFT -> centerLeft
        ArrowDirection.RIGHT -> centerRight
    }

/** [tip]이 앵커의 반대편 끝을 지나치지 않았는지. */
private fun reachesAnchor(
    direction: ArrowDirection,
    tip: IntOffset,
    anchor: IntRect,
): Boolean =
    when (direction) {
        ArrowDirection.UP -> tip.y >= anchor.top
        ArrowDirection.DOWN -> tip.y <= anchor.bottom
        ArrowDirection.LEFT -> tip.x >= anchor.left
        ArrowDirection.RIGHT -> tip.x <= anchor.right
    }
