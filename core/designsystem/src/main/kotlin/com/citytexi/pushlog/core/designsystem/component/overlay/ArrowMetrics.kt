package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/** [cornerPadding]은 화살표와 몸통 모서리 사이의 최소 거리, [gutter]는 화살표 끝과 앵커 사이의 거리다. */
internal data class ArrowMetrics(
    val width: Dp,
    val height: Dp,
    val cornerPadding: Dp,
    val gutter: Dp,
)

internal fun ArrowMetrics.toSpec(density: Density): ArrowSpec =
    with(density) {
        ArrowSpec(width.roundToPx(), height.roundToPx(), cornerPadding.roundToPx(), gutter.roundToPx())
    }
