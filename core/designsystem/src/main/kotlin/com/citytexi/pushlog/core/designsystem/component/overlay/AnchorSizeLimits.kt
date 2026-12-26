package com.citytexi.pushlog.core.designsystem.component.overlay

/**
 * px. [minWidth]가 [maxWidth]보다 크면 [minWidth]를 쓴다.
 * [minWidthWhenCramped]는 앵커 옆에 놓을 때만 쓴다. 옆 자리가 이보다 좁으면 앵커를 덮는다.
 */
internal data class AnchorSizeLimits(
    val minWidth: Int,
    val maxWidth: Int,
    val maxHeight: Int,
    val minHeightWhenCramped: Int,
    val minWidthWhenCramped: Int = 0,
)
