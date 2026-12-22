package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset

/** [offset]은 레이어 좌표의 왼쪽 위. [origin]은 내용 안에서 모션의 기준점(0..1). [placement]는 뒤집힌 뒤의 값. */
internal data class AnchorPosition(
    val offset: IntOffset,
    val placement: PushlogPlacement,
    val origin: TransformOrigin,
)
