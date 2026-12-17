package com.citytexi.pushlog.core.designsystem.component.slider

/** [SliderGestureState]가 제스처 중에 읽는 최신 값과 콜백. 컴포지션마다 새로 만들어 넘긴다. */
internal class SliderInputs(
    val values: List<Float>,
    val config: SliderConfig,
    val onValuesChange: (List<Float>) -> Unit,
    val onValueChangeFinished: (() -> Unit)?,
    val thumbPx: Float,
    val halfHitPx: Float,
    val rtl: Boolean,
)
