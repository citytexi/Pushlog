package com.citytexi.pushlog.core.designsystem.component.overlay

/** px. [minWidth]가 [maxWidth]보다 크면 [minWidth]를 쓴다. */
internal data class AnchorSizeLimits(
    val minWidth: Int,
    val maxWidth: Int,
    val maxHeight: Int,
    val minHeightWhenCramped: Int,
)
