package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.icon.drawXmarkLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogClickArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressIndication
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED popover-close-button·dialog-close-button 정의의 아이콘 크기. 토큰이 없다.
private val IconSize = 22.dp

/**
 * 겉면의 위쪽 끝 모서리에 맞춰 놓는다. 여백은 아이콘 자리를 기준으로 스스로 준다. [iconTop]은 겉면 위에서 아이콘까지의 거리다.
 *
 * 판정 영역은 눌림 배경과 같은 SEED 자리다. [bodyStartsBelowIcon]이면 아이콘 아래 끝에서 끝나고 위로 48dp를 채운다.
 * 이때 SEED 자리를 쓰면 [OverlayCloseButtonSpace] 바로 아래에서 시작하는 본문을 덮는다. 눌림 배경은 옮기지 않는다.
 */
@Composable
internal fun OverlayCloseButton(
    onClick: () -> Unit,
    iconTop: Dp,
    bodyStartsBelowIcon: Boolean,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    val color = PushlogTheme.color
    val label = stringResource(R.string.designsystem_close)
    val source = remember { MutableInteractionSource() }
    val pressedOverhang = (dimension.x13 - IconSize) / 2
    val touchTop = if (bodyStartsBelowIcon) iconTop + IconSize - dimension.x12 else iconTop - pressedOverhang
    val touchHeight = if (bodyStartsBelowIcon) dimension.x12 else dimension.x13
    Box(
        modifier
            .padding(top = touchTop, end = dimension.x6 - pressedOverhang)
            .size(width = dimension.x13, height = touchHeight)
            .pushlogClickArea(source, onClick)
            .semantics { contentDescription = label },
        contentAlignment = if (bodyStartsBelowIcon) Alignment.BottomCenter else Alignment.Center,
    ) {
        Box(
            Modifier
                .overhang(pressedOverhang)
                .size(dimension.x13)
                .pushlogPressIndication(
                    interactionSource = source,
                    color = color.bg.transparent,
                    pressedColor = color.bg.transparentPressed,
                    shape = RoundedCornerShape(PushlogTheme.radius.r3),
                    enabled = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(IconSize)) { drawXmarkLineIcon(color.fg.neutralSubtle) }
        }
    }
}

/**
 * 제목이 없을 때 본문이 닫기 버튼의 아이콘과 겹치지 않게 비우는 자리.
 * SEED의 빈 헤더는 아이콘과 겹쳐서 아이콘 아래 끝까지 비운다.
 */
@Composable
internal fun OverlayCloseButtonSpace(iconTop: Dp) = Spacer(Modifier.height(iconTop + IconSize))
