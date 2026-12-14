package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

private val PreviewValueRange = 0f..100f
private val PreviewAllowedValues = listOf(0f, 25f, 50f, 100f)
private val PreviewTicks = listOf(0f, 1f, 2f, 3f, 4f)
private val PreviewMarkers = listOf(PushlogSliderMarker(0f, "0"), PushlogSliderMarker(2f, "2"), PushlogSliderMarker(4f, "4"))

/**
 * 시작·끝 두 thumb로 범위를 고르는 slider. 규칙은 [PushlogSlider]와 같고 다른 점만 적는다.
 * 누른 위치에 가까운 thumb(같으면 시작)가 움직인다. 두 thumb가 교차하면 정렬한 값으로 알리고 조작 중 thumb가 바뀐다.
 * step 모드에서 두 값 간격이 `minStepsBetweenThumbs * step`보다 좁아지는 갱신은 통째로 버린다(allowedValues·연속이면 검사하지 않는다).
 * thumb마다 이름이 필요하므로 [startThumbLabel]·[endThumbLabel]을 받는다. field 안이면 이름 앞에 field 라벨이 붙고("가격, 최소"),
 * field 설명·오류는 두 thumb 모두에 붙는다.
 * [valueIndicatorLabel]·[valueText]의 두 번째 인자는 thumb 위치(0 시작, 1 끝)다.
 */
@Composable
fun PushlogRangeSlider(
    values: ClosedFloatingPointRange<Float>,
    onValuesChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    startThumbLabel: String,
    endThumbLabel: String,
    modifier: Modifier = Modifier,
    minStepsBetweenThumbs: Int = 0,
    step: Float? = null,
    allowedValues: List<Float>? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    ticks: List<Float> = emptyList(),
    tickWeight: PushlogSliderTickWeight = PushlogSliderTickWeight.THIN,
    markers: List<PushlogSliderMarker> = emptyList(),
    showRange: Boolean = true,
    showValueIndicator: Boolean = true,
    valueIndicatorLabel: (Float, Int) -> String = { value, _ -> defaultSliderLabel(value, step) },
    valueText: ((Float, Int) -> String)? = null,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
) {
    val field = LocalPushlogFieldState.current
    val config =
        remember(valueRange, step, allowedValues, minStepsBetweenThumbs) {
            SliderConfig(valueRange, step, allowedValues, minStepsBetweenThumbs)
        }
    val details = field.spokenDetails()
    ResetPushlogFieldState {
        SliderLayout(
            values = listOf(values.start, values.endInclusive).sorted(),
            onValuesChange = { onValuesChange(it.first()..it.last()) },
            config = config,
            thumbNames = listOf(startThumbLabel, endThumbLabel).map { rangeThumbName(field.label, it) },
            onValueChangeFinished = onValueChangeFinished,
            ticks = ticks,
            tickWeight = tickWeight,
            markers = markers,
            showRange = showRange,
            showValueIndicator = showValueIndicator,
            indicatorLabel = valueIndicatorLabel,
            valueText = valueText,
            fieldDetails = details,
            errorMessage = field.errorMessage,
            invalid = field.invalid,
            enabled = enabled,
            readOnly = readOnly,
            modifier = modifier,
        )
    }
}

// field는 라벨을 접근성 트리에서 숨기고 안쪽 입력이 읽게 하므로, 두 thumb 이름 앞에 field 라벨을 붙인다.
private fun rangeThumbName(
    fieldLabel: String?,
    thumbLabel: String,
): String = listOfNotNull(fieldLabel, thumbLabel).joinToString(", ")

@PushlogPreview
@Composable
private fun PushlogRangeSliderModesPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x4)) {
            PreviewRangeSlider(values = 0.2f..0.7f, valueRange = 0f..1f)
            PreviewRangeSlider(values = 20f..60f, step = 10f)
            PreviewRangeSlider(values = 25f..100f, allowedValues = PreviewAllowedValues)
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderTicksMarkersPreview() {
    PushlogPreviewTheme {
        PreviewRangeSlider(values = 1f..3f, valueRange = 0f..4f, step = 1f, ticks = PreviewTicks, markers = PreviewMarkers)
    }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderStatesPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x4)) {
            PreviewRangeSlider(values = 20f..60f, enabled = false)
            PreviewRangeSlider(values = 20f..60f, readOnly = true)
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderFieldPreview() {
    PushlogPreviewTheme {
        PushlogField(label = "가격", description = "만 원 단위", invalid = true, errorMessage = "범위를 넓혀 주세요") {
            PreviewRangeSlider(values = 10f..20f, step = 10f)
        }
    }
}

@Composable
private fun PreviewRangeSlider(
    values: ClosedFloatingPointRange<Float>,
    valueRange: ClosedFloatingPointRange<Float> = PreviewValueRange,
    step: Float? = null,
    allowedValues: List<Float>? = null,
    ticks: List<Float> = emptyList(),
    markers: List<PushlogSliderMarker> = emptyList(),
    enabled: Boolean = true,
    readOnly: Boolean = false,
) {
    PushlogRangeSlider(
        values = values,
        onValuesChange = {},
        valueRange = valueRange,
        startThumbLabel = "최소",
        endThumbLabel = "최대",
        step = step,
        allowedValues = allowedValues,
        ticks = ticks,
        markers = markers,
        enabled = enabled,
        readOnly = readOnly,
    )
}
