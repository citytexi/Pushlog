package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 내용을 재는 제약. 최소 너비와 최대 너비가 같다.
 * [safeArea]는 네 변에서 비우는 길이(좌표가 아니다)이고 [keyboard]는 창 아래 끝에서 잰 키보드 높이다.
 */
internal fun dialogConstraints(
    window: IntSize,
    safeArea: IntRect,
    keyboard: Int,
    limits: DialogSizeLimits,
): Constraints {
    val available = window.width - safeArea.left - safeArea.right
    val width = minOf(limits.maxWidth, (available * limits.widthFraction).roundToInt() - 2 * limits.marginX)
    val height = window.height - verticalMargin(safeArea) - bottomSpace(safeArea, keyboard)
    val maxHeight = minOf((window.height * limits.heightFraction).roundToInt(), height)
    return Constraints.fixedWidth(width.coerceAtLeast(0)).copy(maxHeight = maxHeight.coerceAtLeast(0))
}

/** 가로는 안전 영역의 가운데, 세로는 창의 가운데다. 키보드와 겹치면 겹친 만큼만 올린다. 인자는 [dialogConstraints]와 같다. */
internal fun dialogOffset(
    window: IntSize,
    safeArea: IntRect,
    keyboard: Int,
    size: IntSize,
): IntOffset {
    val available = window.width - safeArea.left - safeArea.right
    val lowestTop = window.height - bottomSpace(safeArea, keyboard) - size.height
    return IntOffset(
        x = safeArea.left + (available - size.width) / 2,
        y = minOf((window.height - size.height) / 2, lowestTop),
    )
}

/** 창의 가운데에 놓은 채 위아래 안전 영역을 모두 피하도록 큰 쪽을 양쪽에 쓴다. */
private fun verticalMargin(safeArea: IntRect): Int = maxOf(safeArea.top, safeArea.bottom)

private fun bottomSpace(
    safeArea: IntRect,
    keyboard: Int,
): Int = maxOf(verticalMargin(safeArea), keyboard)
