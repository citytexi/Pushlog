package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density

private const val MAX_COUNT = 99

/** 보여 줄 것이 없는 0 이하는 null이다. */
internal fun notificationBadgeText(count: Int): String? =
    when {
        count <= 0 -> null
        count <= MAX_COUNT -> count.toString()
        else -> "$MAX_COUNT+"
    }

/**
 * 글자 크기 설정과 관계없이 1배로 잰다(SEED notification-badge.yaml의 `t1-static`).
 * 방향을 고정하지 않으면 RTL에서 `99+`가 `+99`로 보인다.
 */
internal fun TextMeasurer.measureNotificationBadgeText(
    text: String,
    style: TextStyle,
    density: Density,
): TextLayoutResult =
    measure(
        text = text,
        style = style.copy(textDirection = TextDirection.Ltr),
        maxLines = 1,
        density = Density(density.density, fontScale = 1f),
    )
