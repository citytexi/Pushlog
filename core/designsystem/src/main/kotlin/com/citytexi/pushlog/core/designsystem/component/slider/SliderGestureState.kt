package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// SEED react-headless slider: 트랙을 150ms 누르고 있으면 그 위치로 점프한다. 같은 값의 토큰이 없다.
private const val LONG_PRESS_JUMP_MILLIS = 150L

/**
 * slider 하나의 누름·끌기 상태와 처리. thumb 확대, 말풍선, 확정 시점이 모두 이 상태를 본다.
 * 탭 영역은 콜백이 바뀌어도 진행 중 제스처를 다시 시작하지 않으므로, 최신 값·콜백은 [inputs]에서 읽는다.
 * 모든 x는 트랙 왼쪽 기준 px이다(RTL은 [sliderCenterX]가 미러링한다).
 */
@Stable
internal class SliderGestureState(
    initialFractions: List<Float>,
) {
    var activeThumb: Int by mutableIntStateOf(-1)

    /** 손가락이 닿아 있는 동안. 끌기로 이어지면 끌기가 끝날 때까지 유지한다. */
    var pressed: Boolean by mutableStateOf(false)
    var dragging: Boolean by mutableStateOf(false)

    /** 150ms 점프 뒤 누르고 있는 동안. 말풍선은 끌기와 같은 상태로 본다. */
    var longPressJumped: Boolean by mutableStateOf(false)

    /** 끌기·누름 중 손가락이 정한 값. 부모가 값을 늦게 돌려줘도 thumb가 손가락을 따르게 한다. 끝나면 null. */
    var localValues: List<Float>? by mutableStateOf(null)
    var focusedThumb: Int by mutableIntStateOf(-1)
    var widthPx: Int by mutableIntStateOf(0)

    /** thumb마다 표시 위치(fraction). 그리기·배치 람다에서만 읽는다. */
    val positions: List<Animatable<Float, AnimationVector1D>> = initialFractions.map { Animatable(it) }

    /** 값 이동 애니메이션 중이면 끌기를 슬롭 없이 시작해, 누르면 움직임이 멈추고 손가락을 따른다. */
    val animating: Boolean get() = positions.any { it.isRunning }

    /** 최신 값과 콜백. 컴포지션이 끝날 때마다 새로 넣는다. */
    var inputs: SliderInputs? = null

    // 조작 시작 때 값. 끝날 때 이 값과 다르면 확정한다.
    private var startValues: List<Float>? = null
    private var pressOnThumb = false
    private var grabOffset = 0f
    private var dragX = 0f

    fun displayed(): List<Float> = localValues ?: inputs?.values.orEmpty()

    suspend fun press(
        scope: PressGestureScope,
        offset: Offset,
    ) {
        val input = inputs ?: return
        val centers = sliderCenters(displayed(), input, widthPx)
        val active = nearestThumb(centers, offset.x)
        activeThumb = active
        pressed = true
        startValues = displayed()
        pressOnThumb = thumbHit(centers[active], offset.x, input.halfHitPx)
        grabOffset = if (pressOnThumb) offset.x - centers[active] else 0f
        try {
            if (pressOnThumb) {
                scope.tryAwaitRelease()
            } else {
                coroutineScope {
                    val timer =
                        launch {
                            delay(LONG_PRESS_JUMP_MILLIS)
                            moveTo(sliderValueAt(offset.x, input, widthPx))
                            longPressJumped = true
                        }
                    scope.tryAwaitRelease()
                    timer.cancel()
                }
            }
        } finally {
            // 뗐거나, 점프 뒤 세로 스크롤로 취소됐거나, 코루틴이 취소됐다(enabled 변경 등). 점프한 값은 이미 알렸으므로
            // 어느 쪽이든 확정을 한 번 보낸다. 끌기로 이어졌으면 끌기가 끝날 때 확정한다.
            // 끌기 때문에 취소됐을 때 dragging이 이미 true여야 확정·초기화가 끌기 쪽에 넘어간다. 이는 draggable의 onDragStarted가
            // 이 코루틴의 재개보다 먼저 실행되는 Foundation 디스패치 순서에 기댄다. 순서가 바뀌면 `longPressJumpsAt150ms`(확정 1회)가 깨진다.
            if (!dragging) {
                if (longPressJumped) commitIfChanged()
                endGesture()
            }
        }
    }

    /** 트랙 탭 점프와 확정. thumb 판정 안 탭과 150ms 점프 뒤 뗌은 점프하지 않는다(뗌 확정은 [press]가 한다). */
    fun tap(offset: Offset) {
        val input = inputs
        if (input == null || longPressJumped) return
        // 탭 영역은 onPress 코루틴보다 onTap을 먼저 부를 수 있어(빠른 탭) 누름 상태에 기대지 않고 여기서 다시 판정한다.
        val centers = sliderCenters(displayed(), input, widthPx)
        val active = nearestThumb(centers, offset.x)
        if (!thumbHit(centers[active], offset.x, input.halfHitPx)) {
            activeThumb = active
            val start = displayed()
            moveTo(sliderValueAt(offset.x, input, widthPx))
            if (displayed() != start) input.onValueChangeFinished?.invoke()
        }
    }

    fun dragStarted(startX: Float) {
        val input = inputs ?: return
        if (!pressed) {
            // 값이 움직이는 중이라 슬롭 없이 시작해 누름이 오지 않았다.
            activeThumb = nearestThumb(sliderCenters(displayed(), input, widthPx), startX)
            startValues = displayed()
            grabOffset = 0f
        }
        pressed = true
        dragging = true
        dragX = startX - grabOffset
    }

    fun drag(delta: Float) {
        val input = inputs ?: return
        dragX += delta
        moveTo(sliderValueAt(dragX, input, widthPx))
    }

    fun dragStopped() {
        commitIfChanged()
        endGesture()
    }

    /**
     * 조작 도중 slider가 컴포지션을 떠났다. 누름 코루틴은 취소되고 draggable은 끌기 끝을 알리지 않으므로 여기서 마무리한다.
     * 값을 이미 알렸으면 확정을 한 번 보내, 확정 때 저장하는 부모가 마지막 값을 잃지 않게 한다.
     */
    fun abandon() {
        commitIfChanged()
        endGesture()
    }

    /** 키·접근성 조작. 매번 확정한다. */
    fun set(
        index: Int,
        target: Float,
    ) {
        val input = inputs ?: return
        val next = input.config.update(displayed(), index, target) ?: return
        input.onValuesChange(next)
        input.onValueChangeFinished?.invoke()
    }

    // 정렬로 순서가 바뀌면 조작 중 thumb를 옮긴 값을 가진 쪽으로 바꿔, 손가락이 계속 같은 값을 움직이게 한다.
    private fun moveTo(raw: Float) {
        val input = inputs ?: return
        val active = activeThumb.coerceIn(0, positions.lastIndex)
        val next = input.config.update(displayed(), active, raw) ?: return
        val moved = input.config.normalize(raw)
        if (next[active] != moved) activeThumb = next.indexOf(moved).takeIf { it >= 0 } ?: active
        localValues = next
        input.onValuesChange(next)
    }

    private fun commitIfChanged() {
        val start = startValues ?: return
        startValues = null
        if (displayed() != start) inputs?.onValueChangeFinished?.invoke()
    }

    private fun endGesture() {
        pressed = false
        dragging = false
        longPressJumped = false
        localValues = null
        startValues = null
        pressOnThumb = false
    }
}

private fun sliderCenters(
    values: List<Float>,
    input: SliderInputs,
    widthPx: Int,
): List<Float> = values.map { sliderCenterX(sliderFraction(it, input.config.valueRange), widthPx.toFloat(), input.thumbPx, input.rtl) }

private fun sliderValueAt(
    x: Float,
    input: SliderInputs,
    widthPx: Int,
): Float = sliderValueAt(x, widthPx.toFloat(), input.thumbPx, input.config.valueRange, input.rtl)
