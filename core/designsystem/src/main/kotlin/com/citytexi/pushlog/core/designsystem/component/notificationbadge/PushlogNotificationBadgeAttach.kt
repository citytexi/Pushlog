package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.dimension.PushlogDimension

// SEED notification-badge.yaml: size=small의 iconAttachedInsetEnd, iconAttachedInsetTop. 같은 크기의 토큰이 없다.
private val DotIconInset = 7.dp

enum class PushlogNotificationBadgeAttach {
    /** 아이콘의 끝 쪽 위 모서리에 겹친다. */
    ICON,

    /** 글자의 끝 옆에 붙인다. */
    TEXT,
    ;

    /** 앵커의 시작 쪽 위 모서리에서 배지의 시작 쪽 위 모서리까지. SEED의 `iconAttachedInsetTop`은 배지 아래 변까지의 거리다. */
    internal fun badgeOffset(
        density: Density,
        dimension: PushlogDimension,
        anchorWidth: Int,
        badgeHeight: Int,
        isDot: Boolean,
    ): IntOffset =
        with(density) {
            when (this@PushlogNotificationBadgeAttach) {
                ICON -> {
                    val insetEnd = if (isDot) DotIconInset else dimension.x2
                    val insetTop = if (isDot) DotIconInset else dimension.x3Half
                    IntOffset(anchorWidth - insetEnd.roundToPx(), insetTop.roundToPx() - badgeHeight)
                }
                TEXT -> IntOffset(anchorWidth + dimension.x0Half.roundToPx(), 0)
            }
        }
}
