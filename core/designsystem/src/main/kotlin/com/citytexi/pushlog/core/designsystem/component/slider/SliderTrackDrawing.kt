package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.max
import kotlin.math.min

/**
 * 트랙, 범위 색, 눈금을 그린다. 그리는 영역이 트랙 자체다(높이 = 트랙 두께, 모서리 full).
 * [rangeStartX]·[rangeEndX]는 트랙 왼쪽 기준 px이고 순서는 상관없다. 호출하는 쪽이 thumb 위치 상태를
 * 그리기 람다 안에서 읽어 넘기면 위치가 바뀌어도 recomposition 없이 다시 그린다.
 * 눈금은 [sliderCenterX]와 같은 보정으로 놓고 범위·step 검사는 하지 않는다(SEED 그대로).
 */
internal fun DrawScope.drawSliderTrack(
    trackColor: Color,
    rangeColor: Color,
    ticks: List<Float>,
    tickColor: Color,
    tickWidthPx: Float,
    rangeStartX: Float,
    rangeEndX: Float,
    showRange: Boolean,
    range: ClosedFloatingPointRange<Float>,
    thumbPx: Float,
    rtl: Boolean,
) {
    val corner = CornerRadius(size.height / 2)
    drawRoundRect(color = trackColor, cornerRadius = corner)
    if (showRange) {
        val left = min(rangeStartX, rangeEndX).coerceIn(0f, size.width)
        val right = max(rangeStartX, rangeEndX).coerceIn(0f, size.width)
        if (right > left) {
            drawRoundRect(
                color = rangeColor,
                topLeft = Offset(left, 0f),
                size = Size(right - left, size.height),
                cornerRadius = corner,
            )
        }
    }
    ticks.forEach { tick ->
        val x = sliderCenterX(sliderFraction(tick, range), size.width, thumbPx, rtl)
        drawRect(
            color = tickColor,
            topLeft = Offset(x - tickWidthPx / 2, 0f),
            size = Size(tickWidthPx, size.height),
        )
    }
}
