package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.runtime.Immutable

/**
 * 한 번의 측정에서 나온 자리들. [offsets]는 번호 순서(오프셋이 큰 것부터)이고 하나 이상이다.
 *
 * [hasSnapPoints]가 false인 시트는 키보드가 나타나고 사라질 때 모션 없이 높이만 따라간다.
 */
@Immutable
internal data class SheetSnaps(
    val offsets: List<Float>,
    val fadeFrom: Int = 0,
    val hasSnapPoints: Boolean = false,
) {
    /** 자리가 [previous]에서 이 목록으로 바뀐 뒤의 번호. 처음 재는 것이면 [previous]는 null이다. */
    fun indexAfter(
        previous: SheetSnaps?,
        index: Int,
    ): Int {
        // 자리가 새로 생기면 최대 자리에 둔다. 다 보이던 내용이 갑자기 가려지지 않는다.
        val gainsSnapPoints = hasSnapPoints && previous?.hasSnapPoints == false
        return if (gainsSnapPoints) offsets.lastIndex else index.coerceIn(offsets.indices)
    }
}
