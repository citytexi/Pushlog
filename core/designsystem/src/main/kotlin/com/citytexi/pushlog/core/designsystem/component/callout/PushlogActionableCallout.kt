package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.component.icon.drawChevronRightLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 전체가 버튼 하나인 안내. 끝에 꺾쇠가 늘 있다.
 *
 * 너비는 부모를 채우고 높이는 글이 정한다. [modifier]로 더 큰 높이를 주는 것은 받치지 않는다.
 * [prefixIcon]은 글자색으로 칠하고 읽히지 않는다. 채운(Fill) 모양을 권한다.
 * 나중에 나타나도 스스로 읽어 주지 않는다. 안내해야 하면 화면이 맡는다.
 */
@Composable
fun PushlogActionableCallout(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val contentColor = tone.contentColor()
    PushlogPressableSurface(
        color = tone.surfaceColor(),
        pressedColor = tone.pressedSurfaceColor(),
        shape = RoundedCornerShape(PushlogTheme.radius.r2Half),
        enabled = true,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        gradient = tone.gradient(),
        interactionSource = interactionSource,
    ) {
        CalloutContent(description, title, prefixIcon, contentColor) {
            Canvas(Modifier.size(PushlogTheme.dimension.x4)) { drawChevronRightLineIcon(contentColor) }
        }
    }
}
