package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter

/**
 * 페이지 위쪽에 놓는 읽기만 하는 안내. 전체를 누르게 하려면 [PushlogActionablePageBanner], 닫게 하려면 [PushlogDismissiblePageBanner]를 쓴다.
 * [action]은 글과 한 줄에 들어가면 끝에, 아니면 아래 줄에 놓인다.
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
fun PushlogPageBanner(
    description: String,
    modifier: Modifier = Modifier,
    variant: PushlogPageBannerVariant = PushlogPageBannerVariant.NEUTRAL_WEAK,
    title: String? = null,
    prefixIcon: Painter? = null,
    action: PushlogPageBannerAction? = null,
    contentWindowInsets: WindowInsets = WindowInsets(0),
) {
    PageBannerContent(
        description = description,
        title = title,
        prefixIcon = prefixIcon,
        variant = variant,
        contentWindowInsets = contentWindowInsets,
        modifier = modifier.background(variant.surfaceBrush()),
        action = action,
    )
}
