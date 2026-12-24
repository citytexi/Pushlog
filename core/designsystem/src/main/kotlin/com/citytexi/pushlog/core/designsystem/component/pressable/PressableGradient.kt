package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush

/** 표면의 그라데이션 배경. 눌리면 전환 없이 [pressedBrush]로 바뀐다. 재조합마다 새로 만들지 않게 `remember`로 갖는다. */
@Immutable
internal data class PressableGradient(
    val brush: Brush,
    val pressedBrush: Brush,
)
