package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 새 알림이 있다는 것만 알리는 점.
 *
 * 접근성 트리에서 숨는다. 붙은 요소의 이름에 "새 알림 있음"처럼 넣는다.
 * 앵커에 붙는 자리는 [PushlogNotificationBadgeBox]가 정한다.
 */
@Composable
fun PushlogNotificationBadge(modifier: Modifier = Modifier) {
    val size = PushlogTheme.dimension.x1Half
    Layout(
        modifier =
            modifier
                .clearAndSetSemantics {}
                .background(PushlogTheme.color.bg.brandSolid, PushlogTheme.radius.full),
    ) { _, constraints ->
        layout(
            width = constraints.constrainWidth(size.roundToPx()),
            height = constraints.constrainHeight(size.roundToPx()),
            alignmentLines = mapOf(NotificationBadgeDotLine to 0),
        ) {}
    }
}

/**
 * 새 알림 수를 보여 주는 배지. 100부터는 `99+`다.
 *
 * [count]가 0 이하면 아무것도 그리지 않고 [modifier]도 적용되지 않는다. 음수를 넘긴 실수도 드러나지 않는다.
 * 접근성 트리에서 숨는다. 붙은 요소의 이름에 "새 알림 3개"처럼 넣는다.
 * 앵커에 붙는 자리는 [PushlogNotificationBadgeBox]가 정한다.
 */
@Composable
fun PushlogNotificationBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val text = notificationBadgeText(count) ?: return
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = PushlogTheme.typography.t1Bold
    val label = remember(text, measurer, style, density) { measurer.measureNotificationBadgeText(text, style, density) }
    val labelColor = PushlogTheme.color.fg.onBrandSolid
    val minSize = PushlogTheme.dimension.x4Half
    val paddingX = PushlogTheme.dimension.x1
    // Text를 쓰면 글자 기준선이 앵커 쪽으로 올라가 줄 맞춤을 바꾼다. 그래서 직접 그린다.
    Layout(
        modifier =
            modifier
                .clearAndSetSemantics {}
                .background(PushlogTheme.color.bg.brandSolid, PushlogTheme.radius.full)
                .drawBehind {
                    val topLeft = Offset((size.width - label.size.width) / 2, (size.height - label.size.height) / 2)
                    drawText(label, color = labelColor, topLeft = topLeft)
                },
    ) { _, constraints ->
        val width = maxOf(minSize.roundToPx(), label.size.width + paddingX.roundToPx() * 2)
        val height = maxOf(minSize.roundToPx(), label.size.height)
        layout(
            width = constraints.constrainWidth(width),
            height = constraints.constrainHeight(height),
            alignmentLines = mapOf(NotificationBadgeCountLine to 0),
        ) {}
    }
}
