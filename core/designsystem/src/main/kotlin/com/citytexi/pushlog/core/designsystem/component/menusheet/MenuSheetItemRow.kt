package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.pressable.FocusRingPosition
import com.citytexi.pushlog.core.designsystem.component.pressable.PressScaleScope
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED menu-sheet-item 정의의 아이콘 크기와 구분선 두께. 토큰이 없다.
private val IconSize = 22.dp
private val DividerWidth = 1.dp

/**
 * 메뉴 항목 한 줄. 그룹의 [isFirst]와 [isLast] 항목이 바깥쪽 모서리를 스스로 둥글게 자르므로 그룹은 자르지 않는다.
 * [alignStart]가 `false`면 라벨과 설명을 가운데로 맞춘다. 시트의 모든 항목이 같은 값을 받는다.
 */
@Composable
internal fun MenuSheetItemRow(
    item: PushlogMenuSheetItem,
    alignStart: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource? = null,
) {
    val dimension = PushlogTheme.dimension
    val top = if (isFirst) PushlogTheme.radius.r4 else 0.dp
    val bottom = if (isLast) PushlogTheme.radius.r4 else 0.dp
    val contentColor = item.tone.contentColor()
    PushlogPressableSurface(
        color = PushlogTheme.color.bg.neutralWeak,
        pressedColor = PushlogTheme.color.bg.neutralWeakPressed,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom),
        enabled = true,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = dimension.x13),
        scaleScope = PressScaleScope.CONTENT,
        focusRingPosition = FocusRingPosition.INSIDE,
        bottomDivider = if (isLast) null else BorderStroke(DividerWidth, PushlogTheme.color.stroke.neutralMuted),
        interactionSource = interactionSource,
    ) {
        Row(
            // 너비를 채우지 않으면 표면이 내용을 가운데에 놓는다.
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimension.x4, vertical = dimension.x3Half),
            horizontalArrangement = Arrangement.spacedBy(dimension.x3Half),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.prefixIcon != null) {
                Icon(painter = item.prefixIcon, contentDescription = null, modifier = Modifier.size(IconSize), tint = contentColor)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimension.x0Half),
                horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                val textAlign = if (alignStart) startTextAlign() else TextAlign.Center
                Text(
                    text = item.label,
                    color = contentColor,
                    textAlign = textAlign,
                    style = PushlogTheme.typography.t5Regular,
                )
                if (item.description != null) {
                    Text(
                        text = item.description,
                        color = PushlogTheme.color.fg.neutralSubtle,
                        textAlign = textAlign,
                        style = PushlogTheme.typography.t3Medium,
                    )
                }
            }
        }
    }
}

// TextAlign.Start는 화면이 아니라 글자의 방향을 따른다. 오른쪽에서 시작하는 화면에서 줄바꿈된 한글이 왼쪽에 붙는다.
@Composable
private fun startTextAlign(): TextAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left
