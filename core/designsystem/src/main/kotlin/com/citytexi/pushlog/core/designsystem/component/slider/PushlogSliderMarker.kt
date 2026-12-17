package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.runtime.Immutable

/**
 * slider 아래에 [value] 위치로 놓는 글자. 접근성 트리에 나오지 않으므로 의미가 있는 글자는 `valueText`로도 준다.
 */
@Immutable
data class PushlogSliderMarker(
    val value: Float,
    val label: String,
    val align: PushlogSliderMarkerAlign = PushlogSliderMarkerAlign.AUTO,
)
