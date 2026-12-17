package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.runtime.Composable
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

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
