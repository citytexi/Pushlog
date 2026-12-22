package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.snapshots.Snapshot

/**
 * [state]의 스크롤 컨테이너가 포커스를 받은 요소나 커서 줄을 보이게 할 때 아래쪽 흐림 띠([fogHeight]px)를 비운다.
 * 비우고 남은 자리보다 큰 요소는 위쪽을 맞춘다. 위쪽에는 포커스 고리가 잘리지 않게 [ringExtent]px를 비우되, 요소가 커서 자리가
 * 모자라면 남는 만큼만 비운다. 앞뒤로 남은 거리보다 멀리 요구하지 않는다.
 *
 * [state]의 지금 뷰포트로 묻는 물음만 고친다. 나머지는 [outer]의 답 그대로다. 이 확인이 걸러 내는 물음은 이렇다.
 * - 안쪽에 겹친 다른 스크롤 컨테이너. 컴포지션 로컬이라 함께 물려받는다. 크기로만 가려내므로, 물려받은 가로 줄의 너비가
 *   [state]의 뷰포트 높이와 1px까지 같으면 그 줄에도 띠만큼 비운다.
 * - 뷰포트가 줄어든 직후 줄기 전 크기로 묻는 것. 전에 보였는지 알아보는 물음이라 여기서 띠를 빼면 띠에 걸쳐 있던 칸을
 *   안 보이던 것으로 여겨 키보드 뒤에 남긴다.
 * - `stickyHeader`가 위에 붙어 있는 목록. 헤더 높이를 뺀 크기로 묻는데 그 높이가 공개되어 있지 않아, 요소가 띠에 덮일 수 있다.
 * - 뷰포트를 알 수 없는 종류의 [state].
 */
@OptIn(ExperimentalFoundationApi::class)
internal class FogBringIntoViewSpec(
    private val state: ScrollableState,
    val outer: BringIntoViewSpec,
    private val ringExtent: Float,
    private val fogHeight: () -> Float,
) : BringIntoViewSpec {
    // 재는 도중에도 불린다. 관찰하면 스크롤할 때마다 본문을 다시 잰다.
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float =
        Snapshot.withoutReadObservation {
            if (state.viewportHeight()?.toFloat() == containerSize) {
                distanceClearOfFog(offset, size, containerSize)
            } else {
                outer.calculateScrollDistance(offset, size, containerSize)
            }
        }

    private fun distanceClearOfFog(
        offset: Float,
        size: Float,
        viewport: Float,
    ): Float {
        val clearWithFog = viewport - fogHeight().coerceAtMost(viewport)
        val clear = if (state.canScrollForward) clearWithFog else viewport
        // 띠가 없는 끝에서도 띠가 있을 때의 자리로 정한다. 끝에서만 더 비우면 띠가 생기고 사라지며 두 자리를 오간다.
        val top = (clearWithFog - size).coerceIn(0f, ringExtent)
        val distance = if (size > clear && size <= viewport) offset else outer.calculateScrollDistance(offset - top, size, clear - top)
        return distance.coerceIn(-state.remainingScrollBack(), state.remainingScroll())
    }
}

/** 새 창은 부모 본문의 띠를 물려받지 않는다. */
@OptIn(ExperimentalFoundationApi::class)
internal tailrec fun BringIntoViewSpec.withoutFog(): BringIntoViewSpec = if (this is FogBringIntoViewSpec) outer.withoutFog() else this

/** 스크롤되는 영역의 높이. 종류를 모르는 상태면 null이다. */
internal fun ScrollableState.viewportHeight(): Int? =
    when (this) {
        is ScrollState -> viewportSize
        is LazyListState -> layoutInfo.viewportSize.height
        is LazyGridState -> layoutInfo.viewportSize.height
        is LazyStaggeredGridState -> layoutInfo.viewportSize.height
        else -> null
    }

/** 끝까지 남은 거리. 넘겨 요구하면 스크롤이 도중에 취소되고 기다리던 호출도 함께 취소된다. */
private fun ScrollableState.remainingScroll(): Float = if (this is ScrollState) (maxValue - value).toFloat() else Float.POSITIVE_INFINITY

private fun ScrollableState.remainingScrollBack(): Float =
    when {
        !canScrollBackward -> 0f
        this is ScrollState -> value.toFloat()
        this is LazyListState && firstVisibleItemIndex == 0 -> firstVisibleItemScrollOffset.toFloat()
        else -> Float.POSITIVE_INFINITY
    }
