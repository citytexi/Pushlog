package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Modifier

/**
 * 목록에서 고르는 항목의 탭 영역. 시각 효과가 없다.
 * 역할을 주지 않는다. `Role.RadioButton`이면 Compose가 고른 항목의 접근성 클릭을 빼서, 다시 눌러 해제하거나 닫을 수 없다.
 */
internal fun Modifier.pushlogOptionArea(
    selected: Boolean,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    onClick: () -> Unit,
): Modifier =
    selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        role = null,
        onClick = onClick,
    )
