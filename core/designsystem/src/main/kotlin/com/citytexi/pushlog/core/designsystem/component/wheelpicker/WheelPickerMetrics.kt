package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// SEED wheel-picker.yaml (기준 커밋 5f25880e93fe6f6eedba6f3842805cd8f6f352d1)의 크기 값. 토큰에 없어 상수로 둔다.
internal val SmallHeight = 180.dp
internal val SmallItemHeight = 36.dp
internal val SmallFogMaxHeight = 108.dp
internal val MediumHeight = 220.dp
internal val MediumItemHeight = 44.dp
internal val MediumFogMaxHeight = 132.dp

/** 안개 높이가 묶음 높이에서 차지하는 최대 비율. SEED wheel-picker.yaml. */
internal const val FOG_HEIGHT_FRACTION = 0.4f

/** 크기별 휠 치수. 안개 높이는 `min(fogMaxHeight, height * 0.4)`다. */
internal class WheelPickerMetrics(
    val height: Dp,
    val itemHeight: Dp,
    val fogMaxHeight: Dp,
    val textStyle: TextStyle,
) {
    val fogHeight: Dp get() = minOf(fogMaxHeight, height * FOG_HEIGHT_FRACTION)
}
