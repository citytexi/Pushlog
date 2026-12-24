package com.citytexi.pushlog.core.designsystem.component.dialog

/**
 * px. 너비는 `min(maxWidth, widthFraction × W - 2 × marginX)`이고 `W`는 좌우 안전 영역을 뺀 창 너비다.
 * [heightFraction]은 안전 영역을 빼지 않은 창 전체 높이에 곱한다.
 */
internal class DialogSizeLimits(
    val maxWidth: Int,
    val widthFraction: Float,
    val marginX: Int,
    val heightFraction: Float,
)
