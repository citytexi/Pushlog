package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/** 안개 높이가 묶음 높이에서 차지하는 최대 비율. SEED wheel-picker.yaml. */
private const val FOG_HEIGHT_FRACTION = 0.4f

/** 크기별 휠 치수. 안개 높이는 `min(fogMaxHeight, height * 0.4)`다. */
@Immutable
internal class WheelPickerMetrics(
    val height: Dp,
    val itemHeight: Dp,
    val fogMaxHeight: Dp,
    val textStyle: TextStyle,
) {
    val fogHeight: Dp get() = minOf(fogMaxHeight, height * FOG_HEIGHT_FRACTION)
}
