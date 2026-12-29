package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/** 목록에서 항목의 자리와 스크롤. [revealed]는 맞출 항목을 이미 한 번 보이게 했는지이고, 화면을 다시 만들어도 남는다. */
@Stable
internal class SelectListScroll(
    val state: ScrollState,
    revealed: Boolean,
) {
    var revealed = revealed
        private set

    // 재는 동안 적고 배치와 입력에서 읽는다. 상태로 두면 재는 동안 쓴 값이 다시 재게 한다.
    private val items = mutableMapOf<Int, ItemBounds>()
    private var margin = 0

    fun clearItems() = items.clear()

    /** 항목의 자리. 스크롤 내용의 좌표이고 위쪽 여백을 넣은 값이다. */
    fun recordItem(
        index: Int,
        top: Int,
        bottom: Int,
    ) {
        items[index] = ItemBounds(top, bottom)
    }

    /** 목록에서 보이는 자리 [viewportY]에 있는 항목의 순번. */
    fun itemAt(viewportY: Float): Int? {
        // 누른 채 목록 밖으로 끌면 자리가 뷰포트를 벗어나 가려진 줄을 가리킨다.
        if (viewportY < 0 || viewportY >= state.viewportSize) return null
        val y = viewportY + state.value
        return items.entries.firstOrNull { (_, bounds) -> y >= bounds.top && y < bounds.bottom }?.key
    }

    /** [index]를 모션 없이 보이게 한다. 아직 재지 않았으면 아무것도 하지 않고 첫 측정에 맡긴다. */
    fun reveal(index: Int) {
        val bounds = items[index] ?: return
        val target = revealedScroll(bounds.top, bounds.bottom, margin, state.value, state.viewportSize, state.maxValue)
        state.dispatchRawDelta((target - state.value).toFloat())
    }

    /** 돌고 있는 스크롤을 멈춘다. 남은 관성이 [reveal]로 옮긴 줄을 다시 밀어내지 않게 한다. */
    suspend fun stop() {
        // 끌기나 휠보다 낮은 우선순위로 부르면 멈추지 못하고 부른 쪽이 취소된다.
        state.stopScroll(MutatePriority.PreventUserInput)
    }

    fun isFullyVisible(index: Int): Boolean {
        val bounds = items[index] ?: return false
        return bounds.top >= state.value && bounds.bottom <= state.value + state.viewportSize
    }

    /** 안쪽을 잰 뒤 놓기 전에 부른다. [index]는 맞출 항목, [wasVisible]은 재기 전에 그 항목이 다 보였는지다. */
    fun onMeasured(
        index: Int?,
        margin: Int,
        previousViewport: Int,
        wasVisible: Boolean,
    ) {
        this.margin = margin
        // 항목을 나중에 불러오는 목록은 항목이 온 뒤에 맞춘다.
        if (items.isEmpty()) return
        val hiddenByShrink = wasVisible && state.viewportSize < previousViewport
        if (!revealed || hiddenByShrink) index?.let(::reveal)
        revealed = true
    }

    private class ItemBounds(
        val top: Int,
        val bottom: Int,
    )
}

/** [restoresScroll]이 거짓이면 저장된 자리가 있어도 버리고 처음부터 시작한다. 처음 조합할 때의 값만 본다. */
@Composable
internal fun rememberSelectListScroll(restoresScroll: Boolean): SelectListScroll =
    rememberSaveable(saver = selectListScrollSaver(restoresScroll)) { SelectListScroll(ScrollState(0), revealed = false) }

/** 아직 맞추지 않은 목록은 항목이 없어 스크롤도 0이다. 저장하지 않으면 처음 상태로 돌아온다. */
private fun selectListScrollSaver(restoresScroll: Boolean): Saver<SelectListScroll, Int> =
    Saver(
        save = { scroll -> scroll.state.value.takeIf { scroll.revealed } },
        restore = { value -> if (restoresScroll) SelectListScroll(ScrollState(value), revealed = true) else null },
    )

/**
 * 맞출 항목 [target]이 보이게 [scroll]의 값을 옮긴다. `verticalScroll` 바로 바깥에 둔다.
 * 스크롤 컨테이너는 재면서 끝 값을 정하고 놓을 때 값을 읽는다. 그 사이에 옮겨야 첫 프레임부터 맞는 자리에 그려진다.
 */
internal fun Modifier.selectListReveal(
    scroll: SelectListScroll,
    margin: Dp,
    target: () -> Int?,
): Modifier =
    layout { measurable, constraints ->
        // 관찰하면 스크롤하거나 강조를 옮길 때마다 목록을 다시 잰다.
        val index = Snapshot.withoutReadObservation { target() }
        val previousViewport = Snapshot.withoutReadObservation { scroll.state.viewportSize }
        val wasVisible = Snapshot.withoutReadObservation { index != null && scroll.isFullyVisible(index) }
        val placeable = measurable.measure(constraints)
        Snapshot.withoutReadObservation { scroll.onMeasured(index, margin.roundToPx(), previousViewport, wasVisible) }
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** 이미 보이면 [scroll] 그대로다. 아니면 가까운 쪽 끝에 [margin]을 두고 맞춘 값이다. */
internal fun revealedScroll(
    top: Int,
    bottom: Int,
    margin: Int,
    scroll: Int,
    viewport: Int,
    maxScroll: Int,
): Int {
    val start = top - margin
    val end = bottom + margin
    val target =
        when {
            start < scroll || end - start > viewport -> start
            end > scroll + viewport -> end - viewport
            else -> scroll
        }
    return target.coerceIn(0, maxScroll)
}
