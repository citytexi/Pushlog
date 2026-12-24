package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.citytexi.pushlog.core.designsystem.component.overlay.ArrowDirection

// 입장 배율이 1이 아닐 때 화살표와 몸통 사이에 틈이 보이지 않게 겹치는 길이(px). SEED에는 없는 값이다.
private const val BODY_OVERLAP = 1f

/**
 * 아래를 가리키는 화살표. 회전의 중심인 (0, 0)이 [size]의 가운데다. 밑변만 몸통 쪽으로 [BODY_OVERLAP]만큼 더 길다.
 *
 * 경로는 SEED Design(Apache-2.0)의 getHelpBubbleArrowTipPath에서 옮겼다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
 */
internal fun helpBubbleArrowPath(
    size: Size,
    tipRadius: Float,
): Path {
    val right = size.width / 2
    val bottom = size.height / 2
    return Path().apply {
        moveTo(-right, -bottom - BODY_OVERLAP)
        lineTo(right, -bottom - BODY_OVERLAP)
        lineTo(right, -bottom)
        lineTo(tipRadius, bottom - tipRadius)
        quadraticTo(0f, bottom, -tipRadius, bottom - tipRadius)
        lineTo(-right, -bottom)
        close()
    }
}

/** [path]는 [helpBubbleArrowPath]의 것이다. 그리는 영역은 [direction]으로 돌린 화살표의 크기다. */
internal fun DrawScope.drawHelpBubbleArrow(
    path: Path,
    direction: ArrowDirection,
    color: Color,
) {
    translate(center.x, center.y) {
        rotate(direction.degreesFromDown, pivot = Offset.Zero) { drawPath(path, color) }
    }
}

private val ArrowDirection.degreesFromDown: Float
    get() =
        when (this) {
            ArrowDirection.DOWN -> 0f
            ArrowDirection.LEFT -> 90f
            ArrowDirection.UP -> 180f
            ArrowDirection.RIGHT -> 270f
        }
