package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

/** 앵커 레이어 내용의 너비. 어느 쪽이든 안전 영역보다 넓어지지 않는다. */
@Immutable
internal sealed interface AnchorWidth {
    /** 내용에 맞추되 이 범위를 벗어나지 않는다. [min]이 [max]보다 크면 [min]이다. */
    data class Range(
        val min: Dp,
        val max: Dp,
    ) : AnchorWidth

    /** 앵커 전체의 너비와 같다. 확대하거나 돌린 앵커는 화면에 그려진 크기로 재고, 스크롤로 잘린 부분도 넣는다. 열려 있는 동안 앵커의 너비가 바뀌면 따라간다. */
    data object MatchAnchor : AnchorWidth
}
