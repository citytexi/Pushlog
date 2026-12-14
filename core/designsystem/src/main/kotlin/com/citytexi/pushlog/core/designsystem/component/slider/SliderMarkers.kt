package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlin.math.roundToInt

/**
 * slider 아래 마커 줄. 폭은 트랙과 같아야 하고 높이는 가장 큰 라벨이다(큰 글자에서 늘어난다).
 * 라벨은 한 줄이고 잘리지 않는다. 이웃 마커와 겹치는지는 쓰는 쪽이 마커 수로 조절한다.
 * 값이 범위 양 끝과 정확히 같으면 thumb 보정 없이 트랙 끝에 붙인다(SEED `getMarkerProps`).
 * RTL은 `placeRelative`가 위치와 정렬을 함께 미러링한다. 접근성 트리에서 숨긴다(SEED `aria-hidden`).
 */
@Composable
internal fun SliderMarkers(
    markers: List<PushlogSliderMarker>,
    range: ClosedFloatingPointRange<Float>,
    thumbPx: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val style = PushlogTheme.typography.t3Regular
    Layout(
        content = {
            markers.forEach {
                Text(text = it.label, color = color, style = style, maxLines = 1, softWrap = false)
            }
        },
        modifier = modifier.clearAndSetSemantics {},
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = constraints.constrainWidth(if (constraints.hasBoundedWidth) constraints.maxWidth else 0)
        val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: 0)
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val marker = markers[index]
                val anchor = markerAnchorX(marker.value, range, width.toFloat(), thumbPx)
                val left =
                    when (marker.resolvedAlign(range)) {
                        PushlogSliderMarkerAlign.START -> anchor
                        PushlogSliderMarkerAlign.END -> anchor - placeable.width
                        PushlogSliderMarkerAlign.CENTER,
                        PushlogSliderMarkerAlign.AUTO,
                        -> anchor - placeable.width / 2f
                    }
                placeable.placeRelative(left.roundToInt(), 0)
            }
        }
    }
}

private fun markerAnchorX(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    widthPx: Float,
    thumbPx: Float,
): Float =
    when (value) {
        range.start -> 0f
        range.endInclusive -> widthPx
        else -> sliderCenterX(sliderFraction(value, range), widthPx, thumbPx, rtl = false)
    }

private fun PushlogSliderMarker.resolvedAlign(range: ClosedFloatingPointRange<Float>): PushlogSliderMarkerAlign =
    when (align) {
        PushlogSliderMarkerAlign.AUTO ->
            when (value) {
                range.start -> PushlogSliderMarkerAlign.START
                range.endInclusive -> PushlogSliderMarkerAlign.END
                else -> PushlogSliderMarkerAlign.CENTER
            }
        PushlogSliderMarkerAlign.START,
        PushlogSliderMarkerAlign.CENTER,
        PushlogSliderMarkerAlign.END,
        -> align
    }
