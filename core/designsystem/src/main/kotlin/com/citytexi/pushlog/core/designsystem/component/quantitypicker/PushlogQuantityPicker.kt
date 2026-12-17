package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.field.LocalPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.PushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.ResetPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.pushlogFieldSemantics
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

// SEED quantity-picker.yaml 테두리 1px, invalid 2px, 구분선 두께 1px. 같은 크기의 토큰이 없다.
private val BorderWidth = 1.dp
private val InvalidBorderWidth = 2.dp
private val DividerWidth = 1.dp

/**
 * 정수 수량을 [step]씩 빼고 더하는 컨트롤. 값은 끌어올린 상태로 받고, 증감 결과는 [min]·[max]에서 잘린다.
 * `min <= max`, `step > 0`, `value in min..max`가 아니면 예외를 던진다. 범위 안 정수는 step 격자와 상관없이 모두 유효하다.
 *
 * [onRemove]를 주면 값이 [min]일 때 빼기 버튼이 삭제 버튼([removeLabel])으로 바뀌고, 누르면 [onRemove]만 불리고 값은 그대로다.
 * 빼기를 연달아 누르다 다음 탭이 바로 [onRemove]가 될 수 있으므로, 쓰는 화면은 되돌리기(스낵바)나 확인을 둔다.
 * 삭제 뒤 컴포넌트가 사라지면 포커스를 어디로 둘지는 쓰는 화면이 정한다.
 *
 * [loading]이 가리키는 버튼만 막히고 아이콘 자리에 진행 원이 뜬다. [readOnly]면 버튼이 포커스는 되지만 누름을 받지 않는다.
 * 읽기 전용임을 화면에서 알리는 것은 쓰는 쪽(field 설명 문구 등)이 맡는다.
 * 포커스된 버튼이 경계에 닿아 비활성이 되면 포커스를 반대쪽 버튼으로 옮긴다.
 * 너비를 [modifier]로 주면 버튼은 그대로이고 값 칸만 늘어난다. 주지 않으면 내용 너비다.
 * 묶음의 접근성 이름은 [contentDescription]이고, 값 글자는 바뀌면 [valueText] 결과가 읽힌다.
 */
@Composable
fun PushlogQuantityPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    size: PushlogQuantityPickerSize = PushlogQuantityPickerSize.MEDIUM,
    onRemove: (() -> Unit)? = null,
    loading: PushlogQuantityPickerLoading = PushlogQuantityPickerLoading.NONE,
    valueText: (Int) -> String = { it.toString() },
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    decrementLabel: String = stringResource(R.string.designsystem_quantity_decrement),
    incrementLabel: String = stringResource(R.string.designsystem_quantity_increment),
    removeLabel: String = stringResource(R.string.designsystem_quantity_remove),
) {
    requireQuantityArgs(value, min, max, step)
    val field = LocalPushlogFieldState.current
    val metrics = size.metrics()
    val decrementFocus = remember { FocusRequester() }
    val incrementFocus = remember { FocusRequester() }
    // 클릭 콜백에서만 읽어 recomposition을 일으키지 않는다.
    val decrementFocused = remember { mutableStateOf(false) }
    val incrementFocused = remember { mutableStateOf(false) }
    // 포커스를 가진 채 눌린 버튼의 반대쪽. 새 값이 반영된 뒤에야 반대쪽이 활성인지 알 수 있어 그때 옮긴다.
    val pendingFocus = remember { mutableStateOf<FocusRequester?>(null) }
    val showsRemove = quantityShowsRemove(value, min, onRemove != null)
    val decrementEnabled = enabled && (showsRemove || value > min)
    val incrementEnabled = enabled && value < max
    MovePendingFocus(pendingFocus, incrementFocus, decrementEnabled, incrementEnabled)
    ResetPushlogFieldState {
        Layout(
            content = {
                QuantityPickerButton(
                    icon = if (showsRemove) QuantityPickerIcon.TRASHCAN else QuantityPickerIcon.MINUS,
                    label = if (showsRemove) removeLabel else decrementLabel,
                    metrics = metrics,
                    enabled = decrementEnabled,
                    readOnly = readOnly,
                    loading = loading.decrement,
                    onClick = {
                        if (showsRemove) {
                            onRemove?.invoke()
                        } else {
                            if (decrementFocused.value) pendingFocus.value = incrementFocus
                            onValueChange(quantityDecrement(value, step, min))
                        }
                    },
                    modifier = Modifier.trackFocus(decrementFocus, decrementFocused),
                )
                Divider(metrics)
                QuantityValue(valueText(value), metrics, enabled)
                Divider(metrics)
                QuantityPickerButton(
                    icon = QuantityPickerIcon.PLUS,
                    label = incrementLabel,
                    metrics = metrics,
                    enabled = incrementEnabled,
                    readOnly = readOnly,
                    loading = loading.increment,
                    onClick = {
                        if (incrementFocused.value) pendingFocus.value = decrementFocus
                        onValueChange(quantityIncrement(value, step, max))
                    },
                    modifier = Modifier.trackFocus(incrementFocus, incrementFocused),
                )
            },
            modifier = modifier.quantityPickerRoot(field, invalid, contentDescription, metrics),
            measurePolicy = QuantityPickerMeasurePolicy,
        )
    }
}

@Composable
private fun Modifier.quantityPickerRoot(
    field: PushlogFieldState,
    invalid: Boolean,
    contentDescription: String,
    metrics: QuantityPickerMetrics,
): Modifier {
    val color = PushlogTheme.color
    val shape = RoundedCornerShape(metrics.cornerRadius)
    return pushlogFieldSemantics(field, invalid, contentDescription)
        .heightIn(min = metrics.height)
        .background(color.bg.layerDefault, shape)
        .border(
            width = if (invalid) InvalidBorderWidth else BorderWidth,
            color = if (invalid) color.stroke.criticalSolid else color.stroke.neutralWeak,
            shape = shape,
        )
}

// 값이 바뀌면 TalkBack이 새 글자를 읽는다. 칸을 넘으면 한 줄 말줄임이다.
@Composable
private fun QuantityValue(
    text: String,
    metrics: QuantityPickerMetrics,
    enabled: Boolean,
) {
    val fg = PushlogTheme.color.fg
    Text(
        text = text,
        modifier =
            Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = metrics.valuePaddingX),
        color = if (enabled) fg.neutral else fg.disabled,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = metrics.valueTextStyle,
    )
}

/**
 * 새 값이 반영된 뒤 [pendingFocus]를 처리한다. 눌린 버튼이 비활성이 됐고 반대쪽이 활성일 때만 반대쪽으로 옮긴다.
 * 부모가 값을 거부해 눌린 버튼이 아직 활성이면 옮기지 않는다. 삭제 버튼으로 바뀐 것도 활성이라 포커스가 그대로 남는다.
 */
@Composable
private fun MovePendingFocus(
    pendingFocus: MutableState<FocusRequester?>,
    incrementFocus: FocusRequester,
    decrementEnabled: Boolean,
    incrementEnabled: Boolean,
) {
    val pending = pendingFocus.value
    SideEffect {
        if (pending != null) {
            val fromDecrement = pending === incrementFocus
            val pressedDisabled = if (fromDecrement) !decrementEnabled else !incrementEnabled
            val targetEnabled = if (fromDecrement) incrementEnabled else decrementEnabled
            if (pressedDisabled && targetEnabled) pending.requestFocus()
            pendingFocus.value = null
        }
    }
}

private fun Modifier.trackFocus(
    requester: FocusRequester,
    focused: MutableState<Boolean>,
): Modifier = focusRequester(requester).onFocusChanged { focused.value = it.isFocused }

@Composable
private fun Divider(metrics: QuantityPickerMetrics) {
    Spacer(Modifier.size(DividerWidth, metrics.dividerHeight).background(PushlogTheme.color.stroke.neutralSubtle))
}

/**
 * 자식 순서: 빼기 버튼, 구분선, 값 칸, 구분선, 더하기 버튼. RTL이면 `placeRelative`가 순서를 뒤집는다.
 * 값 칸은 내용 너비이되 최소 너비 제약이 있으면 남는 너비를 모두 받는다. 높이는 자식 중 최대이고 모두 세로 가운데다.
 * 최대 너비가 버튼 둘과 구분선 둘의 합보다 좁으면 값 칸은 0이 되고 두 버튼이 남는 너비를 반씩 나눠 줄어든다.
 * 버튼을 겹치거나 경계 밖에 두면 한쪽 탭을 다른 쪽이 가로채거나 잘린 버튼이 눌리지 않는다.
 */
private val QuantityPickerMeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val dividers = listOf(measurables[1], measurables[3]).map { it.measure(loose) }
        val buttonConstraints = buttonConstraints(loose, dividers.sumOf { it.width })
        val decrement = measurables[0].measure(buttonConstraints)
        val increment = measurables[4].measure(buttonConstraints)
        val fixed = decrement.width + increment.width + dividers.sumOf { it.width }
        val value = measureValue(measurables[2], constraints, fixed)
        val children = listOf(decrement, dividers[0], value, dividers[1], increment)
        val width = constraints.constrainWidth(children.sumOf { it.width })
        val height = constraints.constrainHeight(children.maxOf { it.height })
        layout(width, height) {
            var x = 0
            children.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
        }
    }

private fun buttonConstraints(
    loose: Constraints,
    dividersWidth: Int,
): Constraints =
    if (loose.hasBoundedWidth) {
        loose.copy(maxWidth = ((loose.maxWidth - dividersWidth) / 2).coerceAtLeast(0))
    } else {
        loose
    }

private fun measureValue(
    measurable: Measurable,
    constraints: Constraints,
    fixed: Int,
): Placeable {
    val maxWidth = if (constraints.hasBoundedWidth) (constraints.maxWidth - fixed).coerceAtLeast(0) else Constraints.Infinity
    val minWidth = (constraints.minWidth - fixed).coerceIn(0, maxWidth)
    return measurable.measure(Constraints(minWidth = minWidth, maxWidth = maxWidth, maxHeight = constraints.maxHeight))
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerSizesPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
            PushlogQuantityPickerSize.entries.forEach {
                PushlogQuantityPicker(value = 2, onValueChange = {}, min = 0, max = 5, contentDescription = "수량", size = it)
            }
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerStatesPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
            PushlogQuantityPicker(value = 2, onValueChange = {}, min = 0, max = 5, contentDescription = "기본")
            PushlogQuantityPicker(value = 0, onValueChange = {}, min = 0, max = 5, contentDescription = "최솟값")
            PushlogQuantityPicker(value = 5, onValueChange = {}, min = 0, max = 5, contentDescription = "최댓값")
            PushlogQuantityPicker(value = 2, onValueChange = {}, min = 0, max = 5, contentDescription = "오류", invalid = true)
            PushlogQuantityPicker(value = 2, onValueChange = {}, min = 0, max = 5, contentDescription = "비활성", enabled = false)
            PushlogQuantityPicker(value = 2, onValueChange = {}, min = 0, max = 5, contentDescription = "읽기 전용", readOnly = true)
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerRemoveLoadingPreview() {
    PushlogPreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
            PushlogQuantityPicker(value = 1, onValueChange = {}, min = 1, max = 5, contentDescription = "삭제", onRemove = {})
            PushlogQuantityPicker(
                value = 2,
                onValueChange = {},
                min = 0,
                max = 5,
                contentDescription = "로딩",
                loading = PushlogQuantityPickerLoading.INCREMENT,
            )
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerFillPreview() {
    PushlogPreviewTheme {
        PushlogQuantityPicker(
            value = 12,
            onValueChange = {},
            min = 0,
            max = 99,
            contentDescription = "수량",
            modifier = Modifier.fillMaxWidth(),
            valueText = { "${it}개" },
        )
    }
}
