package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private val TopOnly = listOf(0f)

/**
 * 시트를 끌어 내린 거리와 지금 자리. 입장·퇴장 진행값은 갖지 않는다.
 *
 * [current]는 시트가 마지막으로 향한 자리의 번호다. 옮기기 시작할 때 바뀌고, 이 상태만 번호를 갖는다.
 *
 * 닫기 답을 기다리고 자리로 옮기는 일은 [scope]에서 한다. 시트와 함께 사라지는 scope를 준다. 끌기 modifier의 것이면 끌기를 끌 때 시트가 중간에 남는다.
 * [scope]의 프레임 시계로 움직이므로 rememberCoroutineScope로 만든 것이어야 한다.
 *
 * 손가락이 닿아 있는 동안에는 키보드 때문에 할 이동을 미룬다. 그래서 끌 수 있는 영역마다 [onTouchStart]와 [onTouchEnd]를 불러야 한다.
 * [touchSlop]은 미룬 뒤 이만큼까지 끌었으면 자리를 고른 것으로 보지 않는 거리(px)다.
 */
@Stable
internal class SheetDragState(
    val scope: CoroutineScope,
    private val current: MutableIntState,
    private val spec: () -> AnimationSpec<Float>,
    private val isVisible: () -> Boolean,
    private val canDismiss: () -> Boolean,
    private val touchSlop: () -> Float,
) {
    private var height = Float.NaN
    private var visibleHeight by mutableFloatStateOf(0f)
    private var snaps by mutableStateOf(SheetSnaps(TopOnly))
    private var isKeyboardVisible by mutableStateOf(false)
    private var position by mutableFloatStateOf(0f)

    // 키보드가 나타난 뒤 시트가 가장 높이 올라간 오프셋. 0에서 닫는 거리를 재면 아직 올라가던 시트를 잡았다 놓기만 해도 닫힌다.
    private var raisedOffset = 0f

    private val settling = SheetSettling(scope)

    // touchedAreas와 deferredDrag는 측정 중에 읽고 쓰므로 스냅샷 상태로 두지 않는다.
    private var touchedAreas = 0
    private var touchEndWait: Job? = null

    // 키보드 때문에 할 이동을 미룬 뒤로 끈 거리. 미룬 것이 없으면 null이다. 이미 맨 위인 시트를 위로 끈 것도 자리를 고른 것이라 움직인 거리로 재지 않는다.
    private var deferredDrag: Float? = null

    /** 포커스를 받은 요소가 지금 자리에서 가려지는지. 시트의 내용을 아는 노드가 붙어 있는 동안만 있다. */
    var hidesFocus: (() -> Boolean)? = null

    private val isMeasured: Boolean get() = !height.isNaN()

    // 복원한 번호는 처음 재기 전까지 목록의 범위 밖일 수 있다.
    private val currentIndex: Int get() = current.intValue.coerceIn(snaps.offsets.indices)

    // 놓을 때 고를 자리. 키보드가 있으면 자리는 하나이고, 그 오프셋은 닫는 거리를 재는 데만 쓴다.
    private val releaseOffsets: List<Float>
        get() =
            when {
                !snaps.hasSnapPoints || !isKeyboardVisible -> snaps.offsets
                else -> listOf(raisedOffset)
            }
    private val followsKeyboard: Boolean get() = isVisible() && !settling.isAwaitingAnswer
    private val isAtRest: Boolean get() = abs(offset - restingOffset) <= SNAP_EPSILON

    // 마우스는 닿은 영역으로 세지 않는다. 멈춰 있을 자리를 벗어난 채 옮기는 중이 아니면 끌려 있는 것이다.
    private val isHeld: Boolean get() = touchedAreas > 0 || !(isAtRest || isSettling)
    private val snapAbove: Int? get() = if (isKeyboardVisible) null else nextSnap(snaps.offsets, currentIndex, up = true)
    private val snapBelow: Int? get() = if (isKeyboardVisible) null else nextSnap(snaps.offsets, currentIndex, up = false)

    /** 아래가 +이고 0은 다 펼친 자리. 재기 전에는 0이다. 매 프레임 바뀌므로 배치·그리기에서만 읽는다. */
    var offset: Float
        get() = position
        private set(value) {
            position = value
            raisedOffset = minOf(raisedOffset, value)
        }

    /** scrim의 진하기(0~1). 그리기에서만 읽는다. */
    val scrimFade: Float get() = sheetScrimFade(offset, snaps.offsets, snaps.fadeFrom, visibleHeight)

    /** 끌거나 옮기지 않을 때 시트가 있을 오프셋. */
    val restingOffset: Float get() = if (isKeyboardVisible) 0f else snaps.offsets[currentIndex]

    /** 닫기 답을 기다리거나 자리로 옮기는 일이 아직 끝나지 않았으면 true. */
    val isSettling: Boolean get() = settling.isActive

    val isResting: Boolean get() = !isSettling && isAtRest

    /** 키보드가 사라진 뒤 분명히 끌지 않아, 놓은 위치가 아니라 기억한 자리로 돌아갈 시트면 true. */
    val keepsRememberedSnap: Boolean get() = !isKeyboardVisible && deferredDrag?.let { abs(it) <= touchSlop() } == true

    val canExpand: Boolean by derivedStateOf { snapAbove != null }
    val canCollapse: Boolean by derivedStateOf { snapBelow != null }

    /**
     * 멈춰 있으면 새 높이의 같은 자리로 모션 없이 옮기고, 끌려 있으면 그 위치를 지킨다.
     * 자리가 있는 시트는 키보드가 나타나거나 사라진 측정에서만 이동을 시작한다. 사라졌을 때 [hidesFocus]이면 최대 자리에 남는다.
     * 손가락이 닿아 있거나 끌려 있으면 그 이동을 미룬다.
     * 측정 중에 불러도 끌 때마다 다시 측정되지 않도록 여기서 읽는 값은 관찰하지 않는다.
     */
    fun onMeasured(
        height: Float,
        visibleHeight: Float,
        snaps: SheetSnaps = SheetSnaps(TopOnly),
        isKeyboardVisible: Boolean = false,
    ) {
        Snapshot.withoutReadObservation {
            val wasAtRest = isAtRest
            val wasHeld = isHeld
            val growth = height - this.height
            val keyboardChanged = isMeasured && snaps.hasSnapPoints && isKeyboardVisible != this.isKeyboardVisible
            current.intValue = snaps.indexAfter(if (isMeasured) this.snaps else null, current.intValue)
            this.height = height
            this.visibleHeight = visibleHeight
            this.snaps = snaps
            this.isKeyboardVisible = isKeyboardVisible

            val needsMove = keyboardChanged && followsKeyboard
            val movesToRest = needsMove && !wasHeld
            val next =
                when {
                    // 시트는 창 바닥에 붙어 있다. 커진 만큼 더 내려야 화면의 위치가 그대로다.
                    movesToRest -> offset + growth
                    wasAtRest && !keyboardChanged -> restingOffset
                    else -> offset
                }
            offset = next.coerceIn(0f, height)
            if (keyboardChanged) raisedOffset = offset
            if (movesToRest) {
                startMove(returnsToSnap = !isKeyboardVisible)
            } else if (needsMove) {
                // 멈추지 않으면 이동이 새 목표를 따라 손가락 밑에서 이어진다.
                settling.stop()
                deferredDrag = 0f
            }
        }
    }

    /** 끌 수 있는 영역 하나에 첫 손가락이 닿을 때 부른다. */
    fun onTouchStart() {
        touchedAreas++
        touchEndWait?.cancel()
    }

    /**
     * 그 영역의 마지막 손가락이 떨어지거나 터치가 취소되면 부른다. 닿은 영역이 없어지면 미룬 이동을 시작한다.
     *
     * 자식의 마지막 이동과 놓기, 손잡이의 탭은 이 신호보다 늦게 온다. 두 프레임을 기다려 그쪽이 먼저 자리를 정하게 한다.
     */
    fun onTouchEnd() {
        touchedAreas--
        if (touchedAreas > 0) return
        touchEndWait =
            scope.launch {
                repeat(2) { withFrameNanos {} }
                val hasMove = keepsRememberedSnap || (isKeyboardVisible && deferredDrag != null)
                if (hasMove && isVisible() && !isSettling) startMove(returnsToSnap = !isKeyboardVisible)
                // 시작하지 않았어도 지운다. 남기면 다음 터치에서 끈 거리에 더해진다.
                deferredDrag = null
            }
    }

    /** 실제로 움직인 양을 돌려준다. 끝나지 않은 이동이나 기다림이 있으면 멈춘다. */
    fun dragBy(delta: Float): Float {
        if (!isMeasured) return 0f
        if (settling.isReturningToSnap) deferredDrag = 0f
        settling.stop()
        deferredDrag = deferredDrag?.plus(delta)
        val previous = offset
        // 끄는 도중 닫기가 막혀 이미 첫 자리 아래에 있으면 거기서 더 내려가지만 않게 한다.
        val lowest = if (canDismiss()) height else maxOf(previous, releaseOffsets.first())
        offset = (previous + delta).coerceIn(0f, lowest)
        return offset - previous
    }

    /**
     * 놓은 위치와 속도로 자리를 정해 옮긴다. 닫을 만큼 끌었으면 [requestDismiss]를 부르고, 두 프레임 뒤에도 보이면 지금 자리로 돌린다.
     * [mayDismiss]가 false이거나 끌어서 닫을 수 없으면 닫는 대신 첫 자리로 옮긴다.
     * 닫지도 튕기지도 않았고 [keepsRememberedSnap]이면 놓은 위치 대신 기억한 자리로 돌린다.
     * 요청이 전달됐는지는 보지 않는다. 이미 닫히는 중이면 놓은 자리에 둔다.
     * 끝까지 기다리지만, 부른 쪽이 취소돼도 시트는 마저 움직인다.
     */
    suspend fun settle(
        velocity: Float,
        velocityThreshold: Float,
        mayDismiss: Boolean = true,
        requestDismiss: () -> Unit,
    ) {
        if (!isMeasured || !isVisible()) return
        if (settling.isReturningToSnap) deferredDrag = 0f
        // 아직 올리지 않은 시트에서 재면 닫는 거리가 0에 가까워 조금만 내려도 닫힌다. 다 올라간 시트와 같은 거리를 쓴다.
        // sheetReleaseTarget은 보이는 높이에서 첫 자리의 오프셋을 뺀다. 미리 더해 상쇄한다.
        val firstSnapOffset = if (isKeyboardVisible && deferredDrag != null) releaseOffsets.first() else 0f
        val target = sheetReleaseTarget(offset, velocity, releaseOffsets, visibleHeight + firstSnapOffset, velocityThreshold)
        val closes = target == SHEET_CLOSED && mayDismiss && canDismiss()
        val returnsToSnap = !closes && abs(velocity) <= velocityThreshold && keepsRememberedSnap
        when {
            closes -> requestDismiss()
            !returnsToSnap -> select(target.coerceAtLeast(0))
        }
        startMove(returnsToSnap, awaitsAnswer = closes).join()
    }

    /** 지금 자리로 돌린다. 부른 쪽이 취소돼도 마저 움직이고, 시트가 닫히기 시작하면 그 자리에 멈춘다. */
    suspend fun reset() {
        if (isMeasured) startMove().join()
    }

    /** 끌어서 오프셋 0에 멈춘 시트의 최대 자리를 지금 자리로 적는다. 시트는 움직이지 않는다. */
    fun adoptTop() {
        deferredDrag = null
        select(snaps.offsets.lastIndex)
    }

    /** 한 칸 옮기기 시작한다. 옮기는 중이면 향하던 자리에서 센다. 옮길 자리가 없거나 닫히는 중이면 false. */
    fun step(up: Boolean): Boolean {
        val target = if (up) snapAbove else snapBelow
        if (target == null || !isMeasured || !isVisible()) return false
        select(target)
        startMove()
        return true
    }

    /** 최대 자리로 옮기는 작업. 이미 최대 자리이거나 키보드가 있거나 닫히는 중이면 null. */
    fun expandFully(): Job? {
        if (!canExpand || !isMeasured || !isVisible()) return null
        adoptTop()
        return startMove()
    }

    // 겹친 자리로는 번호를 바꾸지 않는다. 바꾸면 창이 다시 커졌을 때 원래 자리를 잃는다.
    private fun select(index: Int) {
        if (isKeyboardVisible) return
        val offsets = snaps.offsets
        if (abs(offsets[index] - offsets[currentIndex]) > SNAP_EPSILON) current.intValue = index
    }

    /**
     * 멈춰 있을 오프셋으로 옮긴다. 미룬 이동은 이 이동이 대신한다.
     * [returnsToSnap]은 키보드가 사라져 기억한 자리로 가는 이동, [awaitsAnswer]는 닫기 답을 기다린 뒤에 옮기는 이동이다.
     */
    private fun startMove(
        returnsToSnap: Boolean = false,
        awaitsAnswer: Boolean = false,
    ): Job {
        deferredDrag = null
        return settling.start(returnsToSnap) {
            if (awaitsAnswer) settling.awaitAnswer()
            if (returnsToSnap) {
                // 측정 중에 시작한다. 내용이 새 높이로 놓인 뒤에 물어야 한다.
                withFrameNanos {}
                if (hidesFocus?.invoke() == true) adoptTop()
            }
            val start = offset
            if (start == restingOffset) return@start
            // 키보드가 움직이면 자리의 오프셋이 프레임마다 바뀐다. 진행값으로 이으면 그때마다 다시 시작하지 않아도 된다.
            AnimationState(0f).animateTo(1f, spec()) {
                if (isVisible()) {
                    // 목표를 지나치는 곡선이어도 시트 아래에 빈틈이 보이지 않게 한다.
                    offset = lerp(start, restingOffset, value).coerceIn(0f, height)
                } else {
                    // 퇴장 모션과 겹치면 닫히는 시트가 올라갔다 내려간다.
                    cancelAnimation()
                }
            }
        }
    }
}
