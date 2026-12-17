package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

// 모션 시간 상수. SEED 정의(yaml)에는 없고 headless 소스의 상수다.
private const val MOTION_BASE_MILLIS = 220
private const val MOTION_PER_CELL_MILLIS = 40
private const val MOTION_MAX_MILLIS = 360
private const val DRAG_OVERSHOOT_CELLS = 0.5f

// 오프셋 단위는 "칸"이다. 오프셋 k는 k번째 물리 칸이 중앙에 온 상태다.
// 순환 열은 음수와 n 이상의 칸도 허용한다.

internal fun <T> requireWheelItems(
    items: List<T>,
    value: T,
) {
    require(items.isNotEmpty()) { "items must not be empty" }
    require(items.toSet().size == items.size) { "items must not contain duplicates" }
    require(value in items) { "value must be in items" }
}

internal fun wheelIndex(
    cell: Int,
    n: Int,
): Int = cell.mod(n)

/** 순환 열은 칸을 그대로 두고, 끝 있는 열은 `0..n-1`로 자른다. */
internal fun wheelClampCell(
    cell: Int,
    n: Int,
    loop: Boolean,
): Int = if (loop) cell else cell.coerceIn(0, n - 1)

/** [offset]을 가장 가까운 칸으로 반올림한 뒤 [wheelClampCell]을 적용한다. */
internal fun wheelSnapCell(
    offset: Float,
    n: Int,
    loop: Boolean,
): Int = wheelClampCell(offset.roundToInt(), n, loop)

/**
 * 순환 열에서 [current] 오프셋에 가장 가까운, 논리 [index]에 해당하는 칸.
 * 거리가 같으면 더 낮은 칸을 고른다. 끝 있는 열은 [index] 그대로다.
 */
internal fun wheelNearestCell(
    current: Float,
    index: Int,
    n: Int,
    loop: Boolean,
): Int {
    if (!loop) return index
    val turn = floor((current - index) / n).toInt()
    return (turn..turn + 1)
        .map { index + it * n }
        .minWith(compareBy<Int> { abs(it - current) }.thenBy { it })
}

/** 아래로 지난 칸이 +. 여러 바퀴를 돌아도 실제 지난 칸 수다. */
internal fun wheelStepDelta(
    fromCell: Int,
    toCell: Int,
): Int = toCell - fromCell

/** SEED headless: `min(360, 220 + 40 × 칸 수)` ms. 칸 수는 절댓값으로 본다. */
internal fun wheelMotionMillis(cells: Int): Int = min(MOTION_MAX_MILLIS, MOTION_BASE_MILLIS + MOTION_PER_CELL_MILLIS * abs(cells))

/**
 * 키가 가리키는 목표 칸.
 * Up은 -1, Down은 +1, Home은 논리 0, End는 논리 n-1이다.
 * 순환 열의 Up/Down은 칸만 ±1 하고(끝에서 다음이 처음), Home/End는 현재 칸 근처의 논리 0·n-1을 찾는다.
 * 끝 있는 열의 Up/Down은 `0..n-1`로 자른다.
 */
internal fun wheelKeyTarget(
    currentCell: Int,
    key: WheelKey,
    n: Int,
    loop: Boolean,
): Int =
    when (key) {
        WheelKey.UP -> wheelClampCell(currentCell - 1, n, loop)
        WheelKey.DOWN -> wheelClampCell(currentCell + 1, n, loop)
        WheelKey.HOME -> wheelNearestCell(currentCell.toFloat(), 0, n, loop)
        WheelKey.END -> wheelNearestCell(currentCell.toFloat(), n - 1, n, loop)
    }

/** 끝 있는 열을 끌 때 첫·마지막 칸에서 반 칸까지만 넘어간다(되튕김 없음). 순환 열은 그대로다. */
internal fun wheelClampDrag(
    offset: Float,
    n: Int,
    loop: Boolean,
): Float = if (loop) offset else offset.coerceIn(-DRAG_OVERSHOOT_CELLS, n - 1 + DRAG_OVERSHOOT_CELLS)

/** 정착 칸 [restCell]이 논리 [index] 자리이고 오프셋도 그 칸에 멈춰 있는가. */
internal fun wheelInSync(
    restCell: Int,
    offset: Float,
    index: Int,
    n: Int,
    loop: Boolean,
): Boolean = wheelNearestCell(restCell.toFloat(), index, n, loop) == restCell && offset == restCell.toFloat()
