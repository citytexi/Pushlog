package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogClickArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogFocusRing
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** 막대의 글자 버튼. 판정 영역은 44dp 이상이지만 배치에는 라벨 상자의 크기만 알려 한 줄 막대가 높아지지 않는다. */
@Composable
internal fun SnackbarActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    val overhangX = dimension.x2
    val overhangY = dimension.x2Half
    Box(
        modifier
            .overhang(horizontal = overhangX, vertical = overhangY)
            .pushlogClickArea(interactionSource, onClick)
            .padding(horizontal = overhangX, vertical = overhangY)
            .pushlogPressScale(interactionSource, enabled = true)
            .pushlogFocusRing(interactionSource, RoundedCornerShape(PushlogTheme.radius.r1))
            .heightIn(min = dimension.x6),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = color, style = PushlogTheme.typography.t4Bold, textAlign = TextAlign.Center)
    }
}
