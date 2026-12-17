package com.citytexi.pushlog.core.designsystem.component.timepicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPicker
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPickerSize
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.WheelColumn
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.WheelValueChangeBehavior
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import java.time.LocalTime

private const val HOURS_PER_HALF_DAY = 12
private const val PREVIEW_HOUR = 9
private const val PREVIEW_MINUTE = 30

private val Hours = (1..HOURS_PER_HALF_DAY).toList()
private val Periods = listOf(TimePeriod.AM, TimePeriod.PM)

/**
 * 12시간제 시간 선택. [PushlogWheelPicker](medium) 위에 오전·오후, 시(1~12, 순환), 분(순환) 열을 둔다.
 *
 * 시 열은 24시간 다이얼이라 11시에서 한 칸 내리면 12시가 되고 오전·오후 열이 따라 움직인다.
 * 분 열은 순환해도 시를 바꾸지 않는다(10:55에서 00으로 가면 10:00).
 *
 * [value]의 분이 [minuteStep] 배수가 아니면 정규화한 값을 보여 주고, 그 값으로 [onValueChange]를 한 번 부른다.
 * 부모가 받아들이지 않아도 같은 [value]·[minuteStep]에는 다시 부르지 않는다. 초와 나노초는 버린다.
 *
 * [onValueChange]는 휠이 정착해 값이 확정될 때만 불린다. 계약은 [PushlogWheelPicker] 열과 같다:
 * 콜백 안에서 상태를 동기로 바꾼다.
 */
@Composable
fun PushlogTimePicker(
    value: LocalTime,
    onValueChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    minuteStep: PushlogMinuteStep = PushlogMinuteStep.FIVE,
    enabled: Boolean = true,
    contentDescription: String = stringResource(R.string.designsystem_time_picker),
    periodLabel: String = stringResource(R.string.designsystem_time_picker_period),
    hourLabel: String = stringResource(R.string.designsystem_time_picker_hour),
    minuteLabel: String = stringResource(R.string.designsystem_time_picker_minute),
) {
    val shown = normalizeTime(value, minuteStep)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value, minuteStep) {
        if (shown != value.withSecond(0).withNano(0)) latestOnValueChange(shown)
    }
    val am = stringResource(R.string.designsystem_time_picker_am)
    val pm = stringResource(R.string.designsystem_time_picker_pm)
    val minutes = remember(minuteStep) { minuteItems(minuteStep) }
    PushlogWheelPicker(contentDescription, modifier, size = PushlogWheelPickerSize.MEDIUM, enabled = enabled) {
        WheelColumn(
            items = Periods,
            value = timePeriod(shown),
            onValueChange = { period, _ -> onValueChange(applyPeriod(shown, period)) },
            contentDescription = periodLabel,
            modifier = Modifier,
            itemLabel = { if (it == TimePeriod.AM) am else pm },
            valueText = { if (it == TimePeriod.AM) am else pm },
            loop = false,
            onCenterItemChange = null,
            enabled = enabled,
            readOnly = false,
            valueChangeBehavior = WheelValueChangeBehavior.SMOOTH,
        )
        WheelColumn(
            items = Hours,
            value = displayHour(shown),
            onValueChange = { _, delta -> onValueChange(applyHourDelta(shown, delta)) },
            contentDescription = hourLabel,
            modifier = Modifier,
            itemLabel = { it.toString() },
            valueText = { it.toString() },
            loop = true,
            onCenterItemChange = null,
            enabled = enabled,
            readOnly = false,
            valueChangeBehavior = WheelValueChangeBehavior.INSTANT,
        )
        WheelColumn(
            items = minutes,
            value = shown.minute,
            onValueChange = { minute, _ -> onValueChange(applyMinute(shown, minute)) },
            contentDescription = minuteLabel,
            modifier = Modifier,
            itemLabel = ::twoDigits,
            valueText = ::twoDigits,
            loop = true,
            onCenterItemChange = null,
            enabled = enabled,
            readOnly = false,
            valueChangeBehavior = WheelValueChangeBehavior.INSTANT,
        )
    }
}

private fun twoDigits(minute: Int): String = minute.toString().padStart(2, '0')

@PushlogPreview
@Composable
private fun PushlogTimePickerDefaultPreview() {
    PushlogPreviewTheme {
        var time by remember { mutableStateOf(LocalTime.of(PREVIEW_HOUR, PREVIEW_MINUTE)) }
        PushlogTimePicker(value = time, onValueChange = { time = it })
    }
}

@PushlogPreview
@Composable
private fun PushlogTimePickerStepPreview() {
    PushlogPreviewTheme {
        var time by remember { mutableStateOf(LocalTime.of(PREVIEW_HOUR, PREVIEW_MINUTE)) }
        PushlogTimePicker(value = time, onValueChange = { time = it }, minuteStep = PushlogMinuteStep.THIRTY)
    }
}

@PushlogPreview
@Composable
private fun PushlogTimePickerDisabledPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
            PushlogTimePicker(value = LocalTime.of(PREVIEW_HOUR, PREVIEW_MINUTE), onValueChange = {}, enabled = false)
        }
    }
}
