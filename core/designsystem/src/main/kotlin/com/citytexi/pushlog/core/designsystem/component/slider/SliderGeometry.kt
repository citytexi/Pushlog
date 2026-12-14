package com.citytexi.pushlog.core.designsystem.component.slider

import kotlin.math.abs

// 모든 x는 px이고 트랙 왼쪽 끝이 0이다. RTL은 미러링한 값을 돌려준다.

internal fun sliderFraction(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
): Float = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)

/**
 * thumb 중심 x. thumb 전체가 트랙 안에 머물도록 반지름만큼 안쪽으로 보정한다(SEED `getThumbInBoundsOffset`).
 * 보정이 들어가 중심은 `thumbPx / 2`부터 `widthPx - thumbPx / 2`까지 움직인다.
 */
internal fun sliderCenterX(
    fraction: Float,
    widthPx: Float,
    thumbPx: Float,
    rtl: Boolean,
): Float {
    val ltr = fraction * widthPx + (thumbPx / 2 - fraction * thumbPx)
    return if (rtl) widthPx - ltr else ltr
}

/** [sliderCenterX]의 역함수. 범위 밖 x는 끝값으로 자른다. 정규화하지 않은 값이다. */
internal fun sliderValueAt(
    x: Float,
    widthPx: Float,
    thumbPx: Float,
    range: ClosedFloatingPointRange<Float>,
    rtl: Boolean,
): Float {
    val travel = widthPx - thumbPx
    if (travel <= 0f) return range.start
    val ltrX = if (rtl) widthPx - x else x
    val fraction = ((ltrX - thumbPx / 2) / travel).coerceIn(0f, 1f)
    return range.start + fraction * (range.endInclusive - range.start)
}

/** [x]에 가장 가까운 thumb 위치. 거리가 같으면 앞쪽이다(SEED `getClosestValueIndex`). */
internal fun nearestThumb(
    centersX: List<Float>,
    x: Float,
): Int {
    var best = 0
    for (index in centersX.indices) {
        if (abs(centersX[index] - x) < abs(centersX[best] - x)) best = index
    }
    return best
}

internal fun thumbHit(
    centerX: Float,
    x: Float,
    halfHitPx: Float,
): Boolean = abs(x - centerX) <= halfHitPx
