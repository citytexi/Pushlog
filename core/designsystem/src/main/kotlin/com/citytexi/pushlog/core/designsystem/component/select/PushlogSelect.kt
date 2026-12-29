package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.component.field.LocalPushlogFieldState

/**
 * 목록에서 값 하나를 고르는 입력. 누르면 같은 너비의 목록이 열리고, 항목을 고르면 [onValueChange]를 부르고 닫힌다.
 * 여러 값을 고를 때는 [PushlogMultiSelect]를 쓴다.
 *
 * [value]가 `null`이면 고르지 않은 상태라 [placeholder]가 보인다. [groups]에 없는 값도 그렇게 보이고, 바꾸거나 알리지 않는다.
 * [onValueChange]는 값이 바뀔 때만 불린다. 이미 고른 항목을 다시 누르면 알리지 않고 닫는다.
 * 콜백 안에서 [value]를 동기로 바꾼다. 저장이 끝난 뒤처럼 늦게 바꾸면 그사이에 옛 값이 보이고, 다음에 고른 값도 옛 값과 비교한다.
 *
 * `PushlogField`의 라벨이나 [contentDescription] 중 하나는 있어야 하고, 없으면 닫혀 있어도 예외를 던진다. 둘 다 있으면 [contentDescription]을 쓴다.
 *
 * 비활성이나 읽기 전용이면 열리지 않는다. 열려 있는 동안 그렇게 되면 목록은 남고 고르기만 막힌다.
 * 고른 항목에 아이콘이 있으면 [prefixIcon] 대신 그것이 보인다.
 *
 * 목록은 아래에 자리가 모자라면 위에 열리고, 양쪽 모두 모자라면 넓은 쪽에 맞춰 줄어든다. 그래도 좁으면 입력을 덮는다.
 * [modifier]로 준 padding은 목록의 너비에 들어가지 않는다.
 * 닫히는 동안에도 목록이 보이므로 닫으면서 [groups]를 비우지 않는다. 비우면 줄어드는 모습이 보인다.
 * [groups]가 상태가 아닌 목록이면 제자리에서 바꿔도 화면에 나타나지 않는다. 새 목록을 넘기거나 `mutableStateListOf`를 쓴다.
 */
@Composable
fun <T : Any> PushlogSelect(
    value: T?,
    onValueChange: (T) -> Unit,
    groups: List<PushlogSelectGroup<T>>,
    modifier: Modifier = Modifier,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    placeholder: String? = null,
    prefixIcon: Painter? = null,
    contentDescription: String? = null,
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    interactionSource: MutableInteractionSource? = null,
) {
    val selected = value?.let(groups::itemOf)
    SelectBase(
        selection = rememberSelectSelection(listOfNotNull(value), multiple = false) { onValueChange(it.single()) },
        groups = groups,
        shownText = selected?.label,
        modifier = modifier,
        size = size,
        placeholder = placeholder,
        prefixIcon = selected?.prefixIcon ?: prefixIcon,
        contentDescription = contentDescription,
        invalid = invalid,
        enabled = enabled,
        readOnly = readOnly,
        interactionSource = interactionSource,
    )
}
