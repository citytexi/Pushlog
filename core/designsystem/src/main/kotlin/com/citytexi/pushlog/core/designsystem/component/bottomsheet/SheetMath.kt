package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

internal const val SHEET_CLOSED = -1

// SEED headless drawer의 닫힘 기준.
private const val CLOSE_FRACTION = 0.25f

// SEED bottom-sheet 정의의 maxHeightFraction.
private const val MAX_HEIGHT_FRACTION = 0.9f

/** 닫힘이면 [SHEET_CLOSED], 아니면 [openOffsets]의 인덱스. 오프셋은 아래가 +이고 0은 다 펼친 자리다. */
internal fun sheetReleaseTarget(
    offset: Float,
    velocity: Float,
    openOffsets: List<Float>,
    visibleHeight: Float,
    velocityThreshold: Float,
): Int {
    val pulledPastOpen = offset - openOffsets.max()
    if (velocity > velocityThreshold || pulledPastOpen > CLOSE_FRACTION * visibleHeight) return SHEET_CLOSED
    return openOffsets.indices.minBy { abs(openOffsets[it] - offset) }
}

/** 키보드 높이를 포함한 시트의 최대 높이(px). 시트 배경이 키보드 뒤까지 이어진다. */
internal fun sheetMaxHeight(
    windowHeight: Int,
    topInset: Int,
    imeBottom: Int,
): Int = min((MAX_HEIGHT_FRACTION * windowHeight).roundToInt() + imeBottom, windowHeight - topInset)
