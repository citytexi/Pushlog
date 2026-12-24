package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.runtime.Immutable

/**
 * 그라데이션의 정지점. 각도는 그리는 컴포넌트가 정한다.
 *
 * 정지점은 2개 이상이고 위치는 0~1의 오름차순(같은 위치 허용)이어야 한다.
 */
@Immutable
data class PushlogGradient(
    val stops: List<PushlogGradientStop>,
) {
    init {
        require(stops.size >= 2) { "gradient needs at least 2 stops" }
        require(stops.all { it.position in 0f..1f }) { "stop position must be in 0..1" }
        require(stops.zipWithNext().all { (previous, next) -> previous.position <= next.position }) {
            "stop positions must be ascending"
        }
    }
}
