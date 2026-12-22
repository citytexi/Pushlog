package com.citytexi.pushlog.core.designsystem.component.overlay

/** 앵커를 기준으로 오버레이가 놓이는 방향과 정렬. 자리가 모자라면 반대로 뒤집힌다. */
enum class PushlogPlacement {
    TOP,
    TOP_START,
    TOP_END,
    BOTTOM,
    BOTTOM_START,
    BOTTOM_END,
    START,
    START_TOP,
    START_BOTTOM,
    END,
    END_TOP,
    END_BOTTOM,
}
