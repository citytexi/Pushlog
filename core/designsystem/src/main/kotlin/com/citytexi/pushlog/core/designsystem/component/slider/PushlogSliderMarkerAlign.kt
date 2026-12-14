package com.citytexi.pushlog.core.designsystem.component.slider

/**
 * 마커 라벨을 값 위치에 맞추는 방향. 시작·끝은 레이아웃 방향을 따른다.
 * [AUTO]는 값이 범위 시작이면 [START], 끝이면 [END], 나머지는 [CENTER]다.
 */
enum class PushlogSliderMarkerAlign {
    START,
    CENTER,
    END,
    AUTO,
}
