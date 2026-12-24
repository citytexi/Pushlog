package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.component.icon.drawChevronRightLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.PressScaleScope
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.component.pressable.focusRingExtent
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 전체가 버튼 하나인 페이지 안내. 끝에 꺾쇠가 늘 있다. 누르면 배경은 두고 내용만 준다.
 *
 * 너비는 부모를 채우고 높이는 글이 정한다. [modifier]로 더 큰 높이를 주는 것은 받치지 않는다.
 * [prefixIcon]은 글자색으로 칠하고 읽히지 않는다. 채운(Fill) 모양을 권한다.
 * 나중에 나타나도 스스로 읽어 주지 않는다. 안내해야 하면 화면이 맡는다.
 *
 * [contentWindowInsets]는 좌우만 쓴다. 배경은 받은 너비를 다 칠하고 내용만 그만큼 안쪽에 놓는다.
 * 화면 폭에 놓을 때는 `WindowInsets.systemBars.union(WindowInsets.displayCutout)`을 넘긴다.
 * `safeDrawing`은 키보드가 움직이는 동안 여백을 프레임마다 다시 재게 한다.
 * 부모가 inset을 소비했다고 알리지 않고 이미 여백을 주었다면 여백이 두 번 들어간다.
 */
@Composable
fun PushlogActionablePageBanner(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PushlogPageBannerVariant = PushlogPageBannerVariant.NEUTRAL_WEAK,
    title: String? = null,
    prefixIcon: Painter? = null,
    contentWindowInsets: WindowInsets = WindowInsets(0),
    interactionSource: MutableInteractionSource? = null,
) {
    val dimension = PushlogTheme.dimension
    val contentColor = variant.contentColor()
    PushlogPressableSurface(
        color = variant.surfaceColor(),
        pressedColor = variant.pressedSurfaceColor(),
        shape = RectangleShape,
        enabled = true,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        scaleScope = PressScaleScope.CONTENT,
        focusRingInset = dimension.focusRingExtent,
        focusRingColor = variant.focusRingColor(),
        gradient = variant.gradient(),
        interactionSource = interactionSource,
    ) {
        PageBannerContent(description, title, prefixIcon, variant, contentWindowInsets) {
            Canvas(Modifier.size(dimension.x4)) { drawChevronRightLineIcon(contentColor) }
        }
    }
}
