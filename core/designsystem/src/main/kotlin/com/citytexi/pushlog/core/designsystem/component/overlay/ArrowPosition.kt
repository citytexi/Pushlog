package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * [offset]은 창의 왼쪽 위(부른 창 좌표). [body], [strip], [arrow], [tip]은 창 안의 좌표.
 * 이미 화면 방향이므로 `placeRelative`가 아니라 `place`로 놓는다.
 */
internal data class ArrowPosition(
    val offset: IntOffset,
    val windowSize: IntSize,
    val body: IntRect,
    val strip: IntRect,
    val arrow: IntRect,
    val tip: IntOffset,
    val direction: ArrowDirection,
    val isArrowVisible: Boolean,
)
