package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/** 휠 묶음이 열에 내려 주는 상태. */
internal data class WheelPickerGroupState(
    val size: PushlogWheelPickerSize,
    val enabled: Boolean,
    val readOnly: Boolean,
)

internal val LocalWheelPickerGroup: ProvidableCompositionLocal<WheelPickerGroupState> =
    compositionLocalOf { WheelPickerGroupState(PushlogWheelPickerSize.MEDIUM, enabled = true, readOnly = false) }
