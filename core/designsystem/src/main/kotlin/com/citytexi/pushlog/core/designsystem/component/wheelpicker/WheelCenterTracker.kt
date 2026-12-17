package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * 중앙 칸을 따라가며 사용자 이동일 때만 지난 칸마다(건너뛴 칸 포함, 순서대로) 알린다.
 * snapshotFlow로 모으면 정착 직후 userMove가 꺼진 뒤에 수집돼 마지막 칸을 놓칠 수 있어, 오프셋을 바꾼 자리에서 바로 부른다.
 */
internal class WheelCenterTracker(
    initialCell: Int,
) {
    private var cell = initialCell

    fun update(
        offset: Float,
        input: WheelColumnInputs,
        notify: Boolean,
    ) {
        val center = wheelClampCell(offset.roundToInt(), input.n, input.loop)
        if (center == cell) return
        val callback = input.onCenterItemChange
        if (notify && callback != null) {
            val step = (center - cell).sign
            while (cell != center) {
                cell += step
                callback(wheelIndex(cell, input.n))
            }
        }
        cell = center
    }

    fun clamp(
        n: Int,
        loop: Boolean,
    ) {
        cell = wheelClampCell(cell, n, loop)
    }
}
