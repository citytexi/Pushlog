package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED wheel-picker.yaml (기준 커밋 5f25880e93fe6f6eedba6f3842805cd8f6f352d1)의 크기 값. 토큰에 없어 상수로 둔다.
private val SmallHeight = 180.dp
private val SmallItemHeight = 36.dp
private val SmallFogMaxHeight = 108.dp
private val MediumHeight = 220.dp
private val MediumItemHeight = 44.dp
private val MediumFogMaxHeight = 132.dp

/** 휠 피커 크기. 묶음 높이, 항목 높이, 안개 높이, 글자 스타일이 함께 정해진다. */
enum class PushlogWheelPickerSize {
    SMALL,
    MEDIUM,
    ;

    @Composable
    internal fun metrics(): WheelPickerMetrics {
        val typography = PushlogTheme.typography
        return when (this) {
            SMALL -> WheelPickerMetrics(SmallHeight, SmallItemHeight, SmallFogMaxHeight, typography.t7Medium)
            MEDIUM -> WheelPickerMetrics(MediumHeight, MediumItemHeight, MediumFogMaxHeight, typography.t10Medium)
        }
    }
}
