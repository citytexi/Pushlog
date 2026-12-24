package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** 앵커의 보이는 부분을 각 축 [minSize]까지 가운데 기준으로 넓힌다. 보이는 부분이 없으면 null. */
internal fun anchorTapArea(
    visibleAnchor: Rect,
    minSize: Float,
): Rect? {
    if (visibleAnchor.isEmpty) return null
    val growX = ((minSize - visibleAnchor.width) / 2).coerceAtLeast(0f)
    val growY = ((minSize - visibleAnchor.height) / 2).coerceAtLeast(0f)
    return Rect(
        left = visibleAnchor.left - growX,
        top = visibleAnchor.top - growY,
        right = visibleAnchor.right + growX,
        bottom = visibleAnchor.bottom + growY,
    )
}

/** 좌표가 지워진 이벤트와 앵커 안의 탭이면 false. 다른 앱의 창(키보드 등)을 누르면 좌표가 (0, 0)으로 지워져 온다. */
internal fun isOutsideTap(
    rawX: Float,
    rawY: Float,
    anchorArea: Rect?,
): Boolean {
    val cleared = rawX == 0f && rawY == 0f
    val onAnchor = anchorArea?.contains(Offset(rawX, rawY)) == true
    return !cleared && !onAnchor
}
