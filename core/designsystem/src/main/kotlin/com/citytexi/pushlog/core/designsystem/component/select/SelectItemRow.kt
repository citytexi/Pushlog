package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import com.citytexi.pushlog.core.designsystem.component.checkbox.drawCheckIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogOptionArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressInsetBackground
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 항목 한 줄. [highlighted]와 [keyboardMove]는 [highlight]에서 목록이 읽어 준다. 줄이 직접 읽으면 강조가 옮겨 갈 때 모든 줄이 다시 조합된다.
 * [keyboardMove]는 키보드가 이 줄을 강조한 횟수 번호이고, 키보드 강조가 아니면 null이다.
 * 바뀔 때마다 줄이 보이게 스크롤하고 포커스를 받는다. 반대로 포커스를 먼저 받으면 강조가 따라온다.
 */
@Composable
internal fun <T : Any> SelectItemRow(
    index: Int,
    item: PushlogSelectItem<T>,
    selected: Boolean,
    highlighted: Boolean,
    keyboardMove: Int?,
    size: PushlogSelectSize,
    highlight: SelectHighlight,
    scroll: SelectListScroll,
    onPick: (PushlogSelectItem<T>) -> Unit,
) {
    val metrics = size.metrics()
    val dimension = PushlogTheme.dimension
    val source = remember { MutableInteractionSource() }
    val requester = remember { FocusRequester() }
    LaunchedEffect(keyboardMove, index) {
        if (keyboardMove == null) return@LaunchedEffect
        scroll.stop()
        // effect는 조합보다 늦게 돌고, 스크롤이 멈추기를 기다린다. 그사이 옮겨 간 강조를 이 줄의 포커스가 되돌리지 않게 다시 확인한다.
        if (highlight.byKeyboard && highlight.index == index) {
            scroll.reveal(index)
            requester.requestFocus()
        }
    }
    Row(
        modifier =
            Modifier
                .semantics { collectionItemInfo = CollectionItemInfo(rowIndex = index, rowSpan = 1, columnIndex = 0, columnSpan = 1) }
                .focusRequester(requester)
                .onFocusChanged {
                    // 마우스가 이미 강조한 줄이어도 휠로 가려져 있을 수 있어 키보드로 옮긴 것으로 바꾼다.
                    if (it.isFocused && (highlight.index != index || !highlight.byKeyboard)) highlight.moveByKeyboard(index)
                }.pushlogOptionArea(selected, source, item.enabled) { onPick(item) }
                .pushlogPressInsetBackground(
                    interactionSource = source,
                    pressedColor = PushlogTheme.color.bg.transparentPressed,
                    pressedInset = dimension.x2,
                    cornerRadius = PushlogTheme.radius.r3,
                    enabled = item.enabled,
                    highlighted = highlighted,
                ).pushlogPressScale(source, item.enabled)
                .padding(horizontal = dimension.x4, vertical = metrics.itemPaddingY),
        horizontalArrangement = Arrangement.spacedBy(metrics.itemGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = PushlogTheme.color.fg
        val contentColor = if (item.enabled) fg.neutral else fg.disabled
        item.prefixIcon?.let {
            Icon(painter = it, contentDescription = null, modifier = Modifier.size(metrics.itemPrefixIconSize), tint = contentColor)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimension.x0Half)) {
            Text(text = item.label, color = contentColor, style = metrics.itemLabelStyle)
            item.description?.let {
                Text(
                    text = it,
                    color = if (item.enabled) fg.neutralSubtle else fg.disabled,
                    style = metrics.itemDescriptionStyle,
                )
            }
        }
        if (selected) Canvas(Modifier.size(metrics.checkSize)) { drawCheckIcon(contentColor) }
    }
}
