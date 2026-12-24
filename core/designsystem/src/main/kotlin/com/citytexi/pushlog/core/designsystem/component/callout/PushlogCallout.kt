package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 화면 안에 놓는 읽기만 하는 안내. 전체를 누르게 하려면 [PushlogActionableCallout], 닫게 하려면 [PushlogDismissibleCallout]을 쓴다.
 *
 * 너비는 부모를 채우고 높이는 글이 정한다. [modifier]로 더 큰 높이를 주는 것은 받치지 않는다.
 * [prefixIcon]은 글자색으로 칠하고 읽히지 않는다. 채운(Fill) 모양을 권한다.
 * 나중에 나타나도 스스로 읽어 주지 않는다. 안내해야 하면 화면이 맡는다.
 */
@Composable
fun PushlogCallout(
    description: String,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    link: PushlogCalloutLink? = null,
) {
    CalloutContent(
        description = description,
        title = title,
        prefixIcon = prefixIcon,
        contentColor = tone.contentColor(),
        modifier =
            modifier.background(
                brush = tone.gradient()?.brush ?: SolidColor(tone.surfaceColor()),
                shape = RoundedCornerShape(PushlogTheme.radius.r2Half),
            ),
        link = link,
    )
}
