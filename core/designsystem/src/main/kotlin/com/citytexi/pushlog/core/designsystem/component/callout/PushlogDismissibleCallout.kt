package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import com.citytexi.pushlog.core.designsystem.component.dismissbutton.DismissButton
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 끝에 닫기 버튼이 있는 안내. 스스로 숨지 않으니 [onDismissRequest]를 받은 쪽이 숨긴다.
 * [onDismissRequest]는 숨길 때까지 여러 번 불릴 수 있다. 퇴장 애니메이션 중에 다시 눌러도 불린다.
 *
 * 너비는 부모를 채우고 높이는 글이 정한다. [modifier]로 더 큰 높이를 주는 것은 받치지 않는다.
 * [prefixIcon]은 글자색으로 칠하고 읽히지 않는다. 채운(Fill) 모양을 권한다.
 * 나중에 나타나도 스스로 읽어 주지 않는다. 안내해야 하면 화면이 맡는다.
 */
@Composable
fun PushlogDismissibleCallout(
    description: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    link: PushlogCalloutLink? = null,
) {
    val radius = PushlogTheme.radius
    val contentColor = tone.contentColor()
    CalloutContent(
        description = description,
        title = title,
        prefixIcon = prefixIcon,
        contentColor = contentColor,
        // 닫기 버튼의 고리가 끝 가장자리 밖으로 나가므로 clip하지 않는다.
        modifier =
            modifier.background(
                brush = tone.gradient()?.brush ?: SolidColor(tone.surfaceColor()),
                shape = RoundedCornerShape(radius.r2Half),
            ),
        link = link,
    ) {
        DismissButton(onClick = onDismissRequest, iconColor = contentColor, focusRingShape = RoundedCornerShape(radius.r2))
    }
}
