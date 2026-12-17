package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.field.LocalPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.field.ResetPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.spokenDetails
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import java.math.BigDecimal
import java.math.RoundingMode

// 연속 slider 말풍선 기본 서식의 소수 자릿수.
private const val CONTINUOUS_LABEL_SCALE = 2

private val PreviewAllowedValues = listOf(0f, 25f, 50f, 100f)
private val PreviewTicks = listOf(0f, 1f, 2f, 3f, 4f)
private val PreviewInnerTicks = listOf(1f, 2f, 3f)
private val PreviewMarkers = listOf(PushlogSliderMarker(0f, "0"), PushlogSliderMarker(2f, "2"), PushlogSliderMarker(4f, "4"))
private val PreviewWordMarkers = listOf(PushlogSliderMarker(0f, "작게"), PushlogSliderMarker(4f, "크게"))
private val PreviewEndMarkers = listOf(PushlogSliderMarker(0f, "0"), PushlogSliderMarker(100f, "100"))

/**
 * 값 하나를 끌거나 트랙을 눌러 고르는 slider. 값은 끌어올린 상태로 받는다.
 * [step]이 null이면 연속이고, [allowedValues]를 주면 [step]을 무시하고 그 값들만 고른다(clamp 없음).
 * [onValueChange]는 끄는 동안 여러 번, [onValueChangeFinished]는 조작이 끝나 값이 바뀌었을 때 한 번 불린다. 키 조작은 매번 확정한다.
 * 이름은 [contentDescription], 없으면 field 라벨이다. 둘 다 없거나 [valueRange]가 비었거나 `step <= 0`, 빈 [allowedValues]면 예외를 던진다.
 * [valueText]는 접근성 값 문구, [valueIndicatorLabel]은 말풍선 글자다(말풍선은 접근성 트리에 없다).
 * 말풍선은 slider 위로 겹쳐 그리므로 자르는 부모의 맨 위 가장자리에 붙이면 잘린다.
 */
@Composable
fun PushlogSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float? = null,
    allowedValues: List<Float>? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    ticks: List<Float> = emptyList(),
    tickWeight: PushlogSliderTickWeight = PushlogSliderTickWeight.THIN,
    markers: List<PushlogSliderMarker> = emptyList(),
    showRange: Boolean = true,
    showValueIndicator: Boolean = true,
    valueIndicatorLabel: (Float) -> String = { defaultSliderLabel(it, step) },
    valueText: ((Float) -> String)? = null,
    contentDescription: String? = null,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
) {
    val field = LocalPushlogFieldState.current
    val name = requireSliderName(contentDescription, field.label)
    val config = remember(valueRange, step, allowedValues) { SliderConfig(valueRange, step, allowedValues) }
    val details = field.spokenDetails()
    ResetPushlogFieldState {
        SliderLayout(
            values = listOf(value),
            onValuesChange = { onValueChange(it.first()) },
            config = config,
            thumbNames = listOf(name),
            onValueChangeFinished = onValueChangeFinished,
            ticks = ticks,
            tickWeight = tickWeight,
            markers = markers,
            showRange = showRange,
            showValueIndicator = showValueIndicator,
            indicatorLabel = { v, _ -> valueIndicatorLabel(v) },
            valueText = valueText?.let { text -> { v, _ -> text(v) } },
            fieldDetails = details,
            errorMessage = field.errorMessage,
            invalid = field.invalid,
            enabled = enabled,
            readOnly = readOnly,
            modifier = modifier,
        )
    }
}

/** 말풍선 기본 서식. [step] 소수 자릿수(연속이면 2자리)로 반올림하고 끝의 0을 뗀다. */
internal fun defaultSliderLabel(
    value: Float,
    step: Float?,
): String {
    val scale =
        step
            ?.toBigDecimal()
            ?.stripTrailingZeros()
            ?.scale()
            ?.coerceAtLeast(0) ?: CONTINUOUS_LABEL_SCALE
    return BigDecimal(value.toString())
        .setScale(scale, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}

@PushlogPreview
@Composable
private fun PushlogSliderModesPreview() {
    PushlogPreviewTheme {
        Column(Modifier.padding(top = PushlogTheme.dimension.x10), verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x4)) {
            PushlogSlider(value = 0.4f, onValueChange = {}, valueRange = 0f..1f, contentDescription = "연속")
            PushlogSlider(value = 30f, onValueChange = {}, valueRange = 0f..100f, step = 10f, contentDescription = "step")
            PushlogSlider(
                value = 50f,
                onValueChange = {},
                valueRange = 0f..100f,
                allowedValues = PreviewAllowedValues,
                contentDescription = "허용값",
            )
            PushlogSlider(value = 60f, onValueChange = {}, valueRange = 0f..100f, showRange = false, contentDescription = "범위 색 없음")
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogSliderTicksMarkersPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x4)) {
            PushlogSlider(
                value = 2f,
                onValueChange = {},
                valueRange = 0f..4f,
                step = 1f,
                ticks = PreviewTicks,
                markers = PreviewMarkers,
                contentDescription = "눈금",
            )
            PushlogSlider(
                value = 1f,
                onValueChange = {},
                valueRange = 0f..4f,
                step = 1f,
                ticks = PreviewInnerTicks,
                tickWeight = PushlogSliderTickWeight.THICK,
                markers = PreviewWordMarkers,
                contentDescription = "굵은 눈금",
            )
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogSliderStatesPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x4)) {
            PushlogSlider(value = 40f, onValueChange = {}, valueRange = 0f..100f, contentDescription = "비활성", enabled = false)
            PushlogSlider(
                value = 40f,
                onValueChange = {},
                valueRange = 0f..100f,
                markers = PreviewEndMarkers,
                contentDescription = "비활성 마커",
                enabled = false,
            )
            PushlogSlider(value = 40f, onValueChange = {}, valueRange = 0f..100f, contentDescription = "읽기 전용", readOnly = true)
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogSliderFieldPreview() {
    PushlogPreviewTheme {
        PushlogField(label = "음량", description = "0부터 100까지", invalid = true, errorMessage = "너무 커요") {
            PushlogSlider(value = 90f, onValueChange = {}, valueRange = 0f..100f, step = 1f)
        }
    }
}
