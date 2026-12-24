package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * [content]에 알림 배지를 붙인다. 자리는 [attach]와 배지가 숫자인지 점인지로 정한다.
 *
 * - [badge]에는 [PushlogNotificationBadge]만 넣는다. 다른 것은 숫자 배지의 자리에 놓인다.
 * - 점과 숫자는 `if`로 바로 바꾼다. 둘이 겹치는 전환은 자리가 어긋난 채 끝날 수 있다(`Crossfade`, 크기가 변하는 `AnimatedVisibility` 둘).
 *   서서히 바꾸려면 `fadeIn`과 `fadeOut`만 쓴 `AnimatedVisibility` 둘을 [badge]에 나란히 둔다.
 * - 부모에는 [content]의 크기만 알리고 배지는 그 밖으로 나간다. 조상이 자기 경계로 자르면(`clip`, 스크롤 컨테이너) 배지도 잘린다.
 *   끝 쪽 형제와 겹치지 않게 호출하는 쪽이 자리를 비운다.
 * - 배지는 접근성 트리에서 숨으므로 [content]의 이름에 알림 수를 넣는다.
 */
@Composable
fun PushlogNotificationBadgeBox(
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    attach: PushlogNotificationBadgeAttach = PushlogNotificationBadgeAttach.ICON,
    content: @Composable () -> Unit,
) {
    val dimension = PushlogTheme.dimension
    // 정렬선을 layout에 직접 넘기지 않는다. 기준선 없는 앵커의 Unspecified가 옆 글자의 기준선까지 망가뜨린다.
    Layout(contents = listOf(content, badge), modifier = modifier) { (anchorMeasurables, badgeMeasurables), constraints ->
        val anchors = anchorMeasurables.map { it.measure(constraints) }
        val badges = badgeMeasurables.map { it.measure(Constraints()) }
        val width = anchors.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = anchors.maxOfOrNull { it.height } ?: constraints.minHeight
        layout(width, height) {
            anchors.forEach { it.placeRelative(0, 0) }
            badges.forEach {
                val isDot = it[NotificationBadgeDotLine] != AlignmentLine.Unspecified
                it.placeRelative(attach.badgeOffset(this@Layout, dimension, width, it.height, isDot))
            }
        }
    }
}
