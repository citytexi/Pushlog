package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.snapshots.Snapshot

/**
 * 포커스를 받은 요소나 커서 줄을 보이게 할 때 아래쪽 흐림 띠([fogHeight]px)를 비운다. 나머지는 [outer]를 따른다.
 *
 * 비우고 남은 자리보다 큰 요소는 위쪽을 맞춘다. 띠가 없을 때는 [outer]와 같다.
 *
 * 스크롤 컨테이너는 뷰포트가 줄어든 직후 줄기 전 크기로도 묻는다. 전에 보였는지 알아보는 물음이라 여기서 띠를 빼면
 * 띠에 걸쳐 있던 칸을 안 보이던 것으로 여겨 키보드 뒤에 남긴다. 그래서 [state]의 지금 뷰포트로 물을 때만 띠를 뺀다.
 * 안쪽에 겹친 다른 스크롤 컨테이너도 이 확인에서 걸러진다. 뷰포트를 알 수 없는 종류의 [state]에는 띠를 비우지 않는다.
 */
internal class FogBringIntoViewSpec(
    private val state: ScrollableState,
    private val outer: BringIntoViewSpec,
    private val fogHeight: () -> Float,
) : BringIntoViewSpec {
    // 재는 도중에도 불린다. 관찰하면 스크롤할 때마다 본문을 다시 잰다.
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float =
        Snapshot.withoutReadObservation {
            val clear = containerSize - coveredHeight(containerSize)
            when {
                clear == containerSize -> outer.calculateScrollDistance(offset, size, containerSize)
                size > clear && size <= containerSize -> offset
                else -> outer.calculateScrollDistance(offset, size, clear)
            }.coerceAtMost(state.remainingScroll())
        }

    private fun coveredHeight(containerSize: Float): Float =
        if (state.canScrollForward && state.viewportHeight()?.toFloat() == containerSize) {
            fogHeight().coerceAtMost(containerSize)
        } else {
            0f
        }
}

private fun ScrollableState.viewportHeight(): Int? =
    when (this) {
        is ScrollState -> viewportSize
        is LazyListState -> layoutInfo.viewportSize.height
        is LazyGridState -> layoutInfo.viewportSize.height
        is LazyStaggeredGridState -> layoutInfo.viewportSize.height
        else -> null
    }

/** 끝까지 남은 거리. 넘겨 요구하면 스크롤이 도중에 취소되고 기다리던 호출도 함께 취소된다. */
private fun ScrollableState.remainingScroll(): Float = if (this is ScrollState) (maxValue - value).toFloat() else Float.POSITIVE_INFINITY
