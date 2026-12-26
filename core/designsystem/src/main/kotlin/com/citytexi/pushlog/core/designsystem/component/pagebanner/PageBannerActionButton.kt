package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.pressable.focusRingExtent
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogClickArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogFocusRing
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.typography.rememberLineHeight

/** 배너의 글자 버튼. 판정 영역은 한 줄일 때 40dp 높이지만 배치에는 글자 크기만 알려 한 줄 배너가 높아지지 않는다. */
@Composable
internal fun PageBannerActionButton(
    action: PushlogPageBannerAction,
    color: Color,
    focusRingColor: Color,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    val style = PushlogTheme.typography.t3Bold
    val overhang = ((dimension.x10 - rememberLineHeight(style)) / 2).coerceAtLeast(0.dp)
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .overhang(overhang)
            .pushlogClickArea(source, action.onClick)
            .pushlogPressScale(source, enabled = true)
            // SEED의 기준 모양은 네모지만 pushlogFocusRing은 각진 모서리를 각진 채로 넓힌다. 가장 작은 둥근 모서리를 쓴다.
            .pushlogFocusRing(source, RoundedCornerShape(PushlogTheme.radius.r0Half), dimension.focusRingExtent, focusRingColor)
            .padding(overhang),
    ) {
        Text(action.text, color = color, style = style)
    }
}
