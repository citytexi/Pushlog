package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.unit.Density
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal const val SHEET_CLOSED = -1

/** 오프셋의 차이가 이 값 이하인 자리는 같은 자리다. */
internal const val SNAP_EPSILON = 0.5f

// SEED headless drawer의 닫힘 기준.
private const val CLOSE_FRACTION = 0.25f

// SEED bottom-sheet 정의의 maxHeightFraction.
private const val MAX_HEIGHT_FRACTION = 0.9f

/** 자리의 높이(px). [maxHeight]는 키보드가 없을 때의 [sheetMaxHeight]다. */
internal fun snapHeight(
    point: PushlogSheetSnapPoint,
    windowHeight: Int,
    maxHeight: Int,
    density: Density,
): Int {
    val height =
        when (point) {
            is PushlogSheetSnapPoint.Fraction -> (point.value * windowHeight).roundToInt()
            is PushlogSheetSnapPoint.Height -> with(density) { point.value.roundToPx() }
        }
    return height.coerceAtMost(maxHeight).coerceAtLeast(0)
}

/** 높이가 낮은 것부터 늘어놓은 원래 인덱스. 같은 높이는 준 순서를 지킨다. */
internal fun snapOrder(heights: List<Int>): List<Int> = heights.indices.sortedBy { heights[it] }

/** 자리가 있는 시트의 높이(px). 가장 높은 자리의 높이 [tallest]에 키보드만큼 더한다. */
internal fun snapSheetHeight(
    tallest: Int,
    windowHeight: Int,
    topInset: Int,
    imeBottom: Int,
): Int = min(tallest + imeBottom, windowHeight - topInset)

/** 준 순서의 [heights]를 번호 순서로 늘어놓은 자리들. [fadeFromIndex]는 준 순서의 번호다. */
internal fun sheetSnaps(
    heights: List<Int>,
    sheetHeight: Int,
    fadeFromIndex: Int,
): SheetSnaps {
    val order = snapOrder(heights)
    return SheetSnaps(
        offsets = order.map { (sheetHeight - heights[it]).toFloat() },
        fadeFrom = order.indexOf(fadeFromIndex),
        hasSnapPoints = true,
    )
}

/**
 * 닫힘이면 [SHEET_CLOSED], 아니면 [offsets]의 번호. 오프셋은 아래가 +이고 0은 다 펼친 자리다.
 *
 * [offsets]는 번호 순서(오프셋이 큰 것부터)다. 모두 같은 자리면 자리가 하나인 규칙을 따른다.
 */
internal fun sheetReleaseTarget(
    offset: Float,
    velocity: Float,
    offsets: List<Float>,
    visibleHeight: Float,
    velocityThreshold: Float,
): Int {
    val isSingle = offsets.first() - offsets.last() <= SNAP_EPSILON
    return when {
        velocity > velocityThreshold -> {
            // 오프셋이 큰 것부터라 뒤에서 찾아야 가장 가까운 아래 자리다. 없으면 -1, 곧 SHEET_CLOSED다.
            if (isSingle) SHEET_CLOSED else offsets.indexOfLast { it > offset + SNAP_EPSILON }
        }
        velocity < -velocityThreshold && !isSingle -> {
            offsets.indexOfFirst { it < offset - SNAP_EPSILON }.takeIf { it >= 0 } ?: offsets.lastIndex
        }
        isPulledToClose(offset, offsets.first(), visibleHeight) -> SHEET_CLOSED
        else -> offsets.indices.minBy { abs(offsets[it] - offset) }
    }
}

/** [from]보다 위([up])나 아래에서 오프셋이 다른 가장 가까운 번호. 없으면 null. */
internal fun nextSnap(
    offsets: List<Float>,
    from: Int,
    up: Boolean,
): Int? {
    val candidates = if (up) from + 1..offsets.lastIndex else from - 1 downTo 0
    return candidates.firstOrNull { abs(offsets[it] - offsets[from]) > SNAP_EPSILON }
}

/** scrim의 진하기(0~1). 1이면 다 어둡다. [fadeFrom] 자리에서 바로 아래 자리까지 내려가며 옅어진다. */
internal fun sheetScrimFade(
    offset: Float,
    offsets: List<Float>,
    fadeFrom: Int,
    visibleHeight: Float,
): Float {
    val start = offsets[fadeFrom]
    val end = nextSnap(offsets, fadeFrom, up = false)?.let { offsets[it] } ?: visibleHeight
    return when {
        offset <= start -> 1f
        end <= start -> 0f
        else -> 1f - ((offset - start) / (end - start)).coerceIn(0f, 1f)
    }
}

/** 키보드 높이를 포함한 시트의 최대 높이(px). 시트 배경이 키보드 뒤까지 이어진다. */
internal fun sheetMaxHeight(
    windowHeight: Int,
    topInset: Int,
    imeBottom: Int,
): Int = min((MAX_HEIGHT_FRACTION * windowHeight).roundToInt() + imeBottom, windowHeight - topInset)

// 첫 자리에서 거의 내려가지 않은 시트는 기준 높이가 0이어도 천천히 놓아서는 닫지 않는다.
private fun isPulledToClose(
    offset: Float,
    firstSnap: Float,
    visibleHeight: Float,
): Boolean {
    val pulled = offset - firstSnap
    return pulled > SNAP_EPSILON && pulled > CLOSE_FRACTION * max(visibleHeight - firstSnap, 0f)
}
