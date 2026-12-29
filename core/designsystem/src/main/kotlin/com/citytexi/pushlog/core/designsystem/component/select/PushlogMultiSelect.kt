package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.component.field.LocalPushlogFieldState

// 고른 항목의 라벨을 잇는 기본 구분자. SEED와 같다.
private const val LABEL_SEPARATOR = ", "

/**
 * 목록에서 값을 여럿 고르는 입력. 항목을 누를 때마다 고르거나 풀고, 목록은 열어 둔다.
 * 이름, 비활성과 읽기 전용, 목록의 자리, [groups]의 계약은 [PushlogSelect]와 같다.
 *
 * [values]는 고른 순서다. 고르면 끝에 더하고, 풀면 같은 값을 모두 뺀 목록을 [onValuesChange]로 알린다.
 * [groups]에 없는 값은 보이지 않지만 알리는 목록에는 남는다.
 * 콜백 안에서 [values]를 동기로 바꾼다. 늦게 바꾸면 그사이에 누른 항목이 옛 값에서 계산되어 앞서 고른 것이 사라진다.
 *
 * 닫힌 입력에는 고른 항목의 라벨을 `", "`로 이어 보인다. [formatValues]를 주면 그 결과를 보인다. 빈 문자열이면 빈 채로 둔다.
 * [formatValues]는 [groups]에 있는 항목만 고른 순서로 받고, 하나도 없으면 불리지 않고 [placeholder]가 보인다.
 * 조합 중에 불리므로 부수 효과를 두지 않는다.
 * [values]나 [groups]가 상태가 아닌 목록이면 제자리에서 바꿔도 문구가 바뀌지 않는다.
 *
 * 고른 값이 하나이고 그 항목에 아이콘이 있으면 [prefixIcon] 대신 그것이 보인다. [groups]에 없는 값도 개수에 넣는다.
 */
@Composable
fun <T : Any> PushlogMultiSelect(
    values: List<T>,
    onValuesChange: (List<T>) -> Unit,
    groups: List<PushlogSelectGroup<T>>,
    modifier: Modifier = Modifier,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    placeholder: String? = null,
    prefixIcon: Painter? = null,
    formatValues: ((List<PushlogSelectItem<T>>) -> String)? = null,
    contentDescription: String? = null,
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    interactionSource: MutableInteractionSource? = null,
) {
    // remember하지 않는다. 제자리에서 바뀐 목록이나 formatValues가 읽는 상태를 키로 알 수 없어 옛 문구가 남는다.
    val selected = values.mapNotNull(groups::itemOf)
    val shownText =
        selected.takeIf { it.isNotEmpty() }?.let { items ->
            formatValues?.invoke(items) ?: items.joinToString(LABEL_SEPARATOR) { it.label }
        }
    val onlyItem = selected.firstOrNull().takeIf { values.size == 1 }
    SelectBase(
        selection = rememberSelectSelection(values, multiple = true, onChange = onValuesChange),
        groups = groups,
        shownText = shownText,
        modifier = modifier,
        size = size,
        placeholder = placeholder,
        prefixIcon = onlyItem?.prefixIcon ?: prefixIcon,
        contentDescription = contentDescription,
        invalid = invalid,
        enabled = enabled,
        readOnly = readOnly,
        interactionSource = interactionSource,
    )
}
