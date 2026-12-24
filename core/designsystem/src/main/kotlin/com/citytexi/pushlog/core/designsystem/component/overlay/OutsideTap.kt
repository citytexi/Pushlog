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

/**
 * 좌표가 지워진 이벤트와 앵커 안의 탭이면 false.
 *
 * - 다른 앱의 창(키보드 등)을 누르면 좌표와 압력이 모두 0으로 지워져 온다. 화면이 돌아가 있으면 [rawX], [rawY]가 다른 모서리로 옮겨지므로 [pressure]로 가린다.
 * - TalkBack 같은 접근성 서비스가 뒤 화면을 클릭하면 시스템이 좌표 (0, 0), 압력 1인 이벤트를 만들어 보낸다. 앵커를 클릭한 것과 구분할 수 없어 모두 버린다.
 */
internal fun isOutsideTap(
    rawX: Float,
    rawY: Float,
    pressure: Float,
    anchorArea: Rect?,
): Boolean {
    val cleared = pressure == 0f || (rawX == 0f && rawY == 0f)
    val onAnchor = anchorArea?.contains(Offset(rawX, rawY)) == true
    return !cleared && !onAnchor
}
