package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// SEED headless wheel-picker의 easeOutCubic. 정의(yaml)에 모션 곡선이 없다.
private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

/**
 * 휠 열 하나의 스크롤 엔진 상태. 오프셋 단위는 칸이고(스펙 §6.4), 그리기 단계와 코루틴에서만 읽는다.
 *
 * [offset]을 바꾸는 일(끌기 snapTo, fling·칸 맞춤·탭·키·접근성 이동, 바깥 값 이동)은 모두 [launchMotion]으로
 * 직렬화한다. 새 이동은 앞 이동 코루틴을 취소하고 끝날 때까지 기다린 뒤 시작한다(cancel-and-replace).
 * 그래서 취소된 이동의 정착 처리(알림·되돌림)는 실행되지 않고, 이동끼리 경합하지 않는다.
 * 끌기는 제스처 하나에 코루틴 하나다. delta마다 코루틴을 띄우지 않고, 최신 끌기 위치만 남기는 채널로 넘긴다.
 *
 * `@Stable`을 붙이지 않는다. [inputs]·[userMove] 같은 일반 필드가 바뀌어도 컴포지션에 알리지 않아 계약을 어긴다.
 * 인스턴스는 `remember`로 하나만 만들고 바뀌지 않으므로 안정성 지정 없이도 불필요한 recomposition이 없다.
 */
internal class WheelColumnState(
    initialCell: Int,
) {
    val offset: Animatable<Float, AnimationVector1D> = Animatable(initialCell.toFloat())

    /** 끌기·fling·이동 애니메이션 중. 이때 받은 바깥 값은 정착 뒤에 맞춘다. */
    var interacting: Boolean by mutableStateOf(false)

    /** 움직이는 중이면 끌기를 슬롭 없이 시작해, 누르면 바로 멈춘다. */
    val moving: Boolean get() = offset.isRunning

    var lastReceivedIndex: Int = initialCell

    /** 지금 이동이 사용자 조작에서 시작됐는가. 정착 알림과 중앙 항목 알림이 본다. */
    var userMove: Boolean = false

    lateinit var inputs: WheelColumnInputs

    /** 열 높이(px). 항목 탭 위치를 칸 차이로 바꿀 때 쓴다. */
    var heightPx: Float = 0f

    /** 진행 중 이동의 목표, 없으면 지금 칸. 정착 전 연속 키 입력이 여기서 누적한다. */
    val currentTarget: Int get() = targetCell ?: wheelSnapCell(offset.value, inputs.n, inputs.loop)

    // 마지막 정착 칸(바깥 값 이동이면 그 목표). stepDelta는 여기서부터 센 물리 칸 차이다.
    private var restCell = initialCell
    private var targetCell: Int? = null
    private var dragging = false
    private var dragCell = 0f
    private var dragCells: Channel<Float>? = null
    private val center = WheelCenterTracker(initialCell)
    private var knownCount = -1
    private var motion: Job? = null

    /** 끌기를 시작한다. 진행 중 이동을 멈추고, 제스처 동안 끌기 위치를 따라가는 코루틴 하나를 띄운다. */
    fun startDrag() {
        dragging = true
        interacting = true
        userMove = true
        targetCell = null
        dragCell = offset.value
        val cells = Channel<Float>(Channel.CONFLATED)
        dragCells = cells
        launchMotion { for (cell in cells) runTo(cell, animate = false) }
    }

    /** 오프셋을 [cells]칸 옮긴다. 손가락이 위로 가면 +다. */
    fun dragBy(cells: Float) {
        if (!dragging) return
        dragCell = wheelClampDrag(dragCell + cells, inputs.n, inputs.loop)
        dragCells?.trySend(dragCell)
    }

    /** 끌기를 놓았다. [flingTarget]은 마지막 끌기 위치에서 감속 목표 칸을 구한다. */
    fun endDrag(flingTarget: (offset: Float) -> Int) {
        if (!dragging) return
        dragging = false
        dragCells?.close()
        dragCells = null
        launchMotion {
            // 끌기 코루틴이 아직 따라가지 못한 마지막 위치부터 감속한다.
            runTo(dragCell, animate = false)
            val cell = flingTarget(offset.value)
            runTo(cell.toFloat(), animate = true)
            settle(cell)
        }
    }

    /**
     * [target] 칸으로 가서 정착한다. [instant]면 모션 없이 옮긴다.
     * [user]는 사용자 조작(탭·키·접근성)인가다. items 변경으로 목표를 다시 자를 때는 원래 이동의 값을 넘긴다.
     */
    fun moveTo(
        target: Int,
        instant: Boolean,
        user: Boolean = true,
    ) {
        userMove = user
        interacting = true
        targetCell = target
        launchMotion {
            runTo(target.toFloat(), animate = !instant)
            settle(target)
        }
    }

    /** 바깥 `value`가 바뀌었다. 조작 중이면 정착 뒤 [resync]가 맞춘다. */
    fun valueChanged(index: Int) {
        lastReceivedIndex = index
        val input = inputs
        if (interacting || dragging || wheelInSync(restCell, offset.value, index, input.n, input.loop)) return
        launchMotion { resync() }
    }

    /** 항목 수가 바뀌었다(예: 31일 → 28일). 진행 중 목표·끌기 위치를 새 범위로 자른다. */
    fun itemsCountChanged(n: Int) {
        if (n == knownCount) return
        val first = knownCount < 0
        knownCount = n
        if (first) return
        val loop = inputs.loop
        center.clamp(n, loop)
        val target = targetCell
        when {
            dragging -> {
                dragCell = wheelClampDrag(dragCell, n, loop)
                dragCells?.trySend(dragCell)
            }
            target == null -> launchMotion { resync() }
            wheelClampCell(target, n, loop) != target -> moveTo(wheelClampCell(target, n, loop), instant = false, user = userMove)
        }
    }

    // "애니메이션 삭제"면 animate여도 바로 옮긴다.
    private suspend fun runTo(
        cell: Float,
        animate: Boolean,
    ) {
        if (animate && !inputs.reduceMotion.value) {
            targetCell = cell.roundToInt()
            val cells = (cell - offset.value).roundToInt()
            offset.animateTo(cell, tween(wheelMotionMillis(cells), easing = EaseOutCubic)) {
                center.update(value, inputs, userMove)
            }
        } else {
            offset.snapTo(cell)
            center.update(offset.value, inputs, userMove)
        }
    }

    /**
     * 칸 맞춤이 끝났다. 사용자 이동이고 중앙 값이 마지막으로 받은 값과 다르면 한 번 알린다.
     * 부모가 다음 프레임까지 값을 바꾸지 않으면(거부) [resync]가 `value` 자리로 되돌린다.
     * 이동 도중 열이 조작할 수 없게 됐으면(disabled·readOnly) 알리지 않고 `value` 자리로 돌아간다.
     */
    private suspend fun settle(cell: Int) {
        val input = inputs
        val settled = wheelClampCell(cell, input.n, input.loop)
        targetCell = null
        if (offset.value != settled.toFloat()) runTo(settled.toFloat(), animate = false)
        interacting = false
        val start = restCell
        restCell = settled
        if (userMove) {
            userMove = false
            val index = wheelIndex(settled, input.n)
            if (input.interactive && index != lastReceivedIndex) input.onValueChange(index, wheelStepDelta(start, settled))
            withFrameNanos {}
        }
        resync()
    }

    /**
     * 화면을 최신 `value` 자리로 맞춘다. 알리지 않는다. 움직이는 동안 값이 또 바뀌면 다시 맞춘다.
     *
     * 사용자 이동이 아니므로 시작할 때 조작 표시를 내린다. 정착하지 못하고 취소된 이동(예: 앞 이동이 끝나길
     * 기다리던 끌기 놓기를 items 변경이 대신한 경우)이 표시를 켜 둔 채 남으면, 그 뒤 바깥 값을 모두 무시하고
     * 바깥 이동을 사용자 이동으로 알리게 된다.
     */
    private suspend fun resync() {
        userMove = false
        interacting = false
        while (true) {
            val input = inputs
            if (wheelInSync(restCell, offset.value, input.valueIndex, input.n, input.loop)) return
            val target = wheelNearestCell(offset.value, input.valueIndex, input.n, input.loop)
            restCell = target
            when (input.behavior) {
                WheelValueChangeBehavior.INSTANT -> runTo(target.toFloat(), animate = false)
                WheelValueChangeBehavior.SMOOTH -> {
                    interacting = true
                    runTo(target.toFloat(), animate = true)
                    targetCell = null
                    interacting = false
                }
            }
        }
    }

    private fun launchMotion(block: suspend () -> Unit) {
        val previous = motion
        motion =
            inputs.scope.launch(start = CoroutineStart.UNDISPATCHED) {
                previous?.cancelAndJoin()
                block()
            }
    }
}
