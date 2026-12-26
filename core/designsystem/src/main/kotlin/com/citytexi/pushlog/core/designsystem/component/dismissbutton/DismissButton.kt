package com.citytexi.pushlog.core.designsystem.component.dismissbutton

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.icon.drawXmarkLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogClickArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogFocusRing
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressIndication
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 화면 안에 놓는 안내를 닫는 버튼. 배치에는 아이콘 크기만 알리고 판정 영역과 눌림 배경은 둘레로 넘친다.
 * 넘친 만큼 이웃을 덮으므로 앞 간격은 부르는 쪽이 준다.
 * 고리는 [focusRingShape]를 [focusRingInset]만큼 줄인 자리의 바깥에 그린다. [focusRingColor]를 지정하지 않으면 `stroke.focusRing`이다.
 */
@Composable
internal fun DismissButton(
    onClick: () -> Unit,
    iconColor: Color,
    focusRingShape: Shape,
    modifier: Modifier = Modifier,
    focusRingInset: Dp = 0.dp,
    focusRingColor: Color = Color.Unspecified,
) {
    val dimension = PushlogTheme.dimension
    val bg = PushlogTheme.color.bg
    val label = stringResource(R.string.designsystem_close)
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .overhang((dimension.x10 - dimension.x4) / 2)
            .size(dimension.x10)
            .pushlogClickArea(source, onClick)
            .semantics { contentDescription = label }
            .pushlogPressScale(source, enabled = true)
            .pushlogFocusRing(source, focusRingShape, focusRingInset, focusRingColor)
            .pushlogPressIndication(
                interactionSource = source,
                color = bg.transparent,
                pressedColor = bg.transparentPressed,
                shape = RoundedCornerShape(PushlogTheme.radius.r2),
                enabled = true,
                scale = false,
                focusRing = false,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(dimension.x4)) { drawXmarkLineIcon(iconColor) }
    }
}
