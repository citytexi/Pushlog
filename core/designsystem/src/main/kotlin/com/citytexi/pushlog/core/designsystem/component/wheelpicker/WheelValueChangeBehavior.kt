package com.citytexi.pushlog.core.designsystem.component.wheelpicker

/** 바깥에서 값이 바뀌었을 때 열이 움직이는 방식. */
internal enum class WheelValueChangeBehavior {
    /** 곧바로 옮긴다. */
    INSTANT,

    /** 모션으로 옮긴다. */
    SMOOTH,
}
