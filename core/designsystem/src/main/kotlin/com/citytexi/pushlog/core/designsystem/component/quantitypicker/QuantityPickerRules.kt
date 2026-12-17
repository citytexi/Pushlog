package com.citytexi.pushlog.core.designsystem.component.quantitypicker

/** 인자를 검증한다. 입력값이 로그에 남지 않도록 메시지에는 값을 넣지 않는다. */
internal fun requireQuantityArgs(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
) {
    require(min <= max) { "min must be <= max" }
    require(step > 0) { "step must be > 0" }
    require(value in min..max) { "value must be in min..max" }
}

/**
 * [step]만큼 올리되 [max]를 넘지 않는다. Long으로 계산해 Int 범위를 넘쳐도 안전하다.
 * `step > 0`을 전제한다. 음수 step이면 결과가 Int 아래로 넘쳐 `toInt()`가 값을 뒤집으므로 [requireQuantityArgs]를 먼저 거친다.
 */
internal fun quantityIncrement(
    value: Int,
    step: Int,
    max: Int,
): Int = minOf(value.toLong() + step, max.toLong()).toInt()

/**
 * [step]만큼 내리되 [min] 밑으로 가지 않는다. Long으로 계산해 Int 범위를 넘쳐도 안전하다.
 * `step > 0`을 전제한다. 음수 step이면 결과가 Int 위로 넘쳐 `toInt()`가 값을 뒤집으므로 [requireQuantityArgs]를 먼저 거친다.
 */
internal fun quantityDecrement(
    value: Int,
    step: Int,
    min: Int,
): Int = maxOf(value.toLong() - step, min.toLong()).toInt()

/** 삭제 가능한 컨트롤이 최솟값에 있을 때만 빼기 대신 삭제 아이콘을 보인다. */
internal fun quantityShowsRemove(
    value: Int,
    min: Int,
    removable: Boolean,
): Boolean = removable && value == min
