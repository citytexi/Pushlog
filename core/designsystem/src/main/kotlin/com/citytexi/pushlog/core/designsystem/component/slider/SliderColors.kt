package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** 활성·비활성에 따라 고른 slider 색. */
@Immutable
internal class SliderColors(
    val track: Color,
    val range: Color,
    val thumb: Color,
    val tick: Color,
    val marker: Color,
)
