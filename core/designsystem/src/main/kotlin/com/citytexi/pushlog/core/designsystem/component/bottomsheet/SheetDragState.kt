package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 시트를 끌어 내린 거리. 입장·퇴장 진행값은 갖지 않는다.
 *
 * 닫기 답을 기다리고 되돌아가는 일은 [scope]에서 한다. 시트와 함께 사라지는 scope를 준다. 끌기 modifier의 것이면 끌기를 끌 때 시트가 중간에 남는다.
 * [scope]의 프레임 시계로 움직이므로 rememberCoroutineScope로 만든 것이어야 한다.
 */
@Stable
internal class SheetDragState(
    val scope: CoroutineScope,
    private val openOffsets: (sheetHeight: Float) -> List<Float> = { listOf(0f) },
) {
    private val anchored = AnchoredDraggableState(initialValue = 0)
    private var measuredOpenOffsets = emptyList<Float>()
    private var visibleHeight by mutableFloatStateOf(0f)

    // 닫기 요청의 답을 기다리는 중이거나 되돌아가는 중인 작업.
    private var settling: Job? = null

    private val isMeasured: Boolean get() = !anchored.offset.isNaN()

    /** [settle]이나 [reset]이 아직 끝나지 않았으면 true. */
    val isSettling: Boolean get() = settling?.isActive == true

    /** 아래가 +이고 0은 다 펼친 자리. 재기 전에는 0이다. 매 프레임 바뀌므로 배치·그리기에서만 읽는다. */
    val offset: Float get() = anchored.offset.let { if (it.isNaN()) 0f else it }

    /** 보이는 높이 가운데 끌어 내린 비율(0~1). 그리기에서만 읽는다. */
    val dragFraction: Float get() = if (visibleHeight > 0f) (offset / visibleHeight).coerceIn(0f, 1f) else 0f

    /**
     * 열림 자리에 멈춰 있으면 새 높이의 같은 자리로 옮기고, 끌려 있으면 그 위치를 지킨다.
     * 측정 중에 불러도 끌 때마다 다시 측정되지 않도록 여기서 읽는 값은 관찰하지 않는다.
     */
    fun onMeasured(
        height: Float,
        visibleHeight: Float,
    ) = Snapshot.withoutReadObservation {
        this.visibleHeight = visibleHeight
        measuredOpenOffsets = openOffsets(height)
        val restingAt = anchored.settledValue
        val previous = anchored.offset
        val isDragged = isMeasured && previous != anchored.anchors.positionOf(restingAt)
        val anchors =
            DraggableAnchors {
                SHEET_CLOSED at height
                measuredOpenOffsets.forEachIndexed { index, position -> index at position }
            }
        // updateAnchors는 움직이는 애니메이션이 없으면 끌고 있던 시트도 열림 자리로 옮긴다.
        anchored.updateAnchors(anchors, newTarget = restingAt)
        if (isDragged) anchored.dispatchRawDelta(previous - anchored.offset)
    }

    /** 실제로 움직인 양을 돌려준다. 끝나지 않은 [settle]·[reset]이 있으면 멈춘다. */
    fun dragBy(delta: Float): Float {
        if (!isMeasured) return 0f
        stopSettling()
        return anchored.dispatchRawDelta(delta)
    }

    /**
     * 닫을 만큼 끌었으면 [requestDismiss]를 부르고, 두 프레임 뒤에도 [isVisible]이면 제자리로 돌린다.
     * 요청이 전달됐는지는 보지 않는다. 이미 닫히는 중이면 놓은 자리에 둔다.
     * 끝까지 기다리지만, 부른 쪽이 취소돼도 시트는 마저 움직인다.
     */
    suspend fun settle(
        velocity: Float,
        velocityThreshold: Float,
        spec: AnimationSpec<Float>,
        isVisible: () -> Boolean,
        requestDismiss: () -> Unit,
    ) {
        if (!isMeasured || !isVisible()) return
        val target = sheetReleaseTarget(offset, velocity, measuredOpenOffsets, visibleHeight, velocityThreshold)
        if (target != SHEET_CLOSED) {
            settleWith { animateTo(target, spec, isVisible) }
            return
        }
        requestDismiss()
        settleWith {
            // 프레임 콜백은 그 프레임의 recomposition보다 먼저 깨어난다. 한 번만 기다리면 요청 전의 visible을 읽는다.
            repeat(2) { withFrameNanos {} }
            if (isVisible()) animateTo(anchored.settledValue, spec, isVisible)
        }
    }

    /** 첫 번째 열림 자리로 돌린다. 부른 쪽이 취소돼도 마저 움직이고, [isVisible]이 false가 되면 그 자리에 멈춘다. */
    suspend fun reset(
        spec: AnimationSpec<Float>,
        isVisible: () -> Boolean,
    ) {
        if (isMeasured) settleWith { animateTo(0, spec, isVisible) }
    }

    /** [dragBy]가 [block]을 멈추면 부른 쪽은 취소되지 않고 정상으로 끝난다. */
    private suspend fun settleWith(block: suspend CoroutineScope.() -> Unit) {
        stopSettling()
        val job = scope.launch(start = CoroutineStart.UNDISPATCHED, block = block)
        settling = job
        job.join()
    }

    private fun stopSettling() {
        settling?.cancel()
        settling = null
    }

    // AnchoredDraggableState.animateTo는 끝나는 순간 취소되면 취소를 삼키고 목표 자리로 옮겨, 막 시작한 끌기를 덮을 수 있다.
    private suspend fun animateTo(
        target: Int,
        spec: AnimationSpec<Float>,
        isVisible: () -> Boolean,
    ) = anchored.anchoredDrag { anchors ->
        val end = anchors.positionOf(target)
        if (anchored.offset != end) {
            AnimationState(anchored.offset).animateTo(end, spec) {
                if (isVisible()) {
                    // 목표를 지나치는 곡선이어도 시트 아래에 빈틈이 보이지 않게 한다.
                    dragTo(value.coerceIn(anchors.minPosition(), anchors.maxPosition()), velocity)
                } else {
                    // 퇴장 모션과 겹치면 닫히는 시트가 올라갔다 내려간다.
                    cancelAnimation()
                }
            }
        }
    }
}
