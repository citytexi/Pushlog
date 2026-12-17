package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth

/**
 * 자식 순서: 빼기 버튼, 구분선, 값 칸, 구분선, 더하기 버튼. RTL이면 `placeRelative`가 순서를 뒤집는다.
 * 값 칸은 내용 너비이되 최소 너비 제약이 있으면 남는 너비를 모두 받는다. 높이는 자식 중 최대이고 모두 세로 가운데다.
 * 최대 너비가 버튼 둘과 구분선 둘의 합보다 좁으면 값 칸은 0이 되고 두 버튼이 남는 너비를 반씩 나눠 줄어든다.
 * 버튼을 겹치거나 경계 밖에 두면 한쪽 탭을 다른 쪽이 가로채거나 잘린 버튼이 눌리지 않는다.
 */
internal val QuantityPickerMeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val dividers = listOf(measurables[1], measurables[3]).map { it.measure(loose) }
        val buttonConstraints = buttonConstraints(loose, dividers.sumOf { it.width })
        val decrement = measurables[0].measure(buttonConstraints)
        val increment = measurables[4].measure(buttonConstraints)
        val fixed = decrement.width + increment.width + dividers.sumOf { it.width }
        val value = measureValue(measurables[2], constraints, fixed)
        val children = listOf(decrement, dividers[0], value, dividers[1], increment)
        val width = constraints.constrainWidth(children.sumOf { it.width })
        val height = constraints.constrainHeight(children.maxOf { it.height })
        layout(width, height) {
            var x = 0
            children.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
        }
    }

private fun buttonConstraints(
    loose: Constraints,
    dividersWidth: Int,
): Constraints =
    if (loose.hasBoundedWidth) {
        loose.copy(maxWidth = ((loose.maxWidth - dividersWidth) / 2).coerceAtLeast(0))
    } else {
        loose
    }

private fun measureValue(
    measurable: Measurable,
    constraints: Constraints,
    fixed: Int,
): Placeable {
    val maxWidth = if (constraints.hasBoundedWidth) (constraints.maxWidth - fixed).coerceAtLeast(0) else Constraints.Infinity
    val minWidth = (constraints.minWidth - fixed).coerceIn(0, maxWidth)
    return measurable.measure(Constraints(minWidth = minWidth, maxWidth = maxWidth, maxHeight = constraints.maxHeight))
}
