package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * [PushlogWheelPicker] 안의 열 하나. 끌기·fling·항목 탭·키·TalkBack 조절로 값을 고른다.
 *
 * 칸 맞춤이 끝나 중앙 값이 [value]와 다르면 [onValueChange]를 한 번 부른다. stepDelta는 정착 전후 물리 칸 차이(아래가 +)이고
 * 순환 열([loop])에서 항목 수보다 클 수 있다. 바깥에서 [value]를 바꿔 움직인 이동은 알리지 않는다.
 *
 * 계약: [onValueChange] 안에서 상태를 동기로 바꾼다(`mutableStateOf`, `MutableStateFlow.update`). 다음 프레임까지
 * [value]가 그대로면 거부로 보고 열을 [value] 자리로 되돌린다. DataStore 저장처럼 비동기로 돌아오는 값을 바로 넘기지 않는다.
 *
 * [items]는 비지 않고 중복이 없어야 하며 [value]를 포함해야 한다. 의존 열은 같은 recomposition에서 새 [items]와 유효한 [value]를 함께 넘긴다.
 * [onCenterItemChange]는 사용자 조작으로 중앙 항목이 지날 때마다(햅틱용) 순서대로 불린다.
 * [itemLabel]은 그려지는 글자, [valueText]는 TalkBack 값 문구다.
 */
@Composable
fun <T> RowScope.PushlogWheelPickerColumn(
    items: List<T>,
    value: T,
    onValueChange: (value: T, stepDelta: Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    itemLabel: (T) -> String = { it.toString() },
    valueText: (T) -> String = itemLabel,
    loop: Boolean = false,
    onCenterItemChange: ((index: Int, value: T) -> Unit)? = null,
    enabled: Boolean = LocalWheelPickerGroup.current.enabled,
    readOnly: Boolean = LocalWheelPickerGroup.current.readOnly,
) {
    WheelColumn(
        items = items,
        value = value,
        onValueChange = onValueChange,
        contentDescription = contentDescription,
        modifier = modifier,
        itemLabel = itemLabel,
        valueText = valueText,
        loop = loop,
        onCenterItemChange = onCenterItemChange,
        enabled = enabled,
        readOnly = readOnly,
        valueChangeBehavior = WheelValueChangeBehavior.INSTANT,
    )
}
