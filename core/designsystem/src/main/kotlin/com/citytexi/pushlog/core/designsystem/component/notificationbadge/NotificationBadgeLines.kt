package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.ui.layout.VerticalAlignmentLine

/** 점 배지만 내보내는 정렬선. 값은 쓰지 않고, 있는지로 숫자와 점을 가른다. */
internal val NotificationBadgeDotLine = VerticalAlignmentLine(::minOf)

/**
 * 숫자 배지가 내보내는 정렬선. 자리를 정할 때 읽지 않는다.
 *
 * 새로 생긴 노드에 정렬선이 하나도 없으면 Compose가 조상에 알리지 않는다. 그러면 배지를 감싼 레이아웃에
 * 이전 점의 [NotificationBadgeDotLine]이 남아, 점에서 바뀐 숫자가 점의 자리에 놓인다.
 */
internal val NotificationBadgeCountLine = VerticalAlignmentLine(::minOf)
