package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlin.math.roundToInt

// SEED slider-thumb.yaml `pressed.scale` 1.2. 같은 값의 토큰이 없다.
private const val PRESSED_SCALE = 1.2f

// SEED react-headless slider: Shift와 함께 누르거나 PageUp·PageDown이면 10칸.
private const val BIG_STEP_MULTIPLIER = 10

/**
 * thumb 하나. 위치는 [SliderGestureState.positions]를 배치 람다에서만 읽는다. 부모 왼쪽 끝 기준으로 놓는다(RTL도 절대 좌표).
 * 터치는 포커스를 옮기지 않는다(focusable은 터치로 포커스되지 않는다). 키는 KeyDown만 처리한다.
 */
@Composable
internal fun SliderThumb(
    index: Int,
    gesture: SliderGestureState,
    config: SliderConfig,
    value: Float,
    accessibility: SliderThumbSemantics,
    color: Color,
    thumbPx: Float,
    rtl: Boolean,
    reduceMotion: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = PushlogTheme.motion
    val interactive = enabled && !readOnly
    val scaled = interactive && (gesture.pressed || gesture.dragging) && gesture.activeThumb == index
    val scale =
        animateFloatAsState(
            targetValue = if (scaled) PRESSED_SCALE else 1f,
            animationSpec = if (reduceMotion) snap() else tween(motion.duration.d3, easing = motion.timingFunction.easing),
            label = "thumbScale",
        )
    Box(
        modifier
            .absoluteOffset {
                val center = sliderCenterX(gesture.positions[index].value, gesture.widthPx.toFloat(), thumbPx, rtl)
                IntOffset((center - thumbPx / 2).roundToInt(), 0)
            }.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }.semantics {
                contentDescription = accessibility.name
                accessibility.stateText?.let { stateDescription = it }
                progressBarRangeInfo = ProgressBarRangeInfo(value, config.valueRange, config.accessibilitySteps)
                if (interactive) {
                    setProgress { requested ->
                        gesture.set(index, config.accessibilityTarget(value, requested))
                        true
                    }
                }
                if (!enabled) disabled()
                accessibility.errorMessage?.let { error(it) }
            }.onFocusChanged {
                if (it.isFocused) {
                    gesture.focusedThumb = index
                } else if (gesture.focusedThumb == index) {
                    gesture.focusedThumb = -1
                }
            }.onKeyEvent { event -> handleKey(event, index, gesture, config, value, rtl, interactive) }
            .focusable(enabled)
            .size(PushlogTheme.dimension.x5)
            .background(color, CircleShape),
    )
}

// Home은 첫 thumb를 시작값, End는 마지막 thumb를 끝값으로 옮긴다. 읽기 전용이면 소비만 한다.
private fun handleKey(
    event: KeyEvent,
    index: Int,
    gesture: SliderGestureState,
    config: SliderConfig,
    value: Float,
    rtl: Boolean,
    interactive: Boolean,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val direction = keyDirection(event.key, rtl)
    val move: Pair<Int, Float>? =
        when {
            direction != null -> index to config.keyTarget(value, direction, if (event.isShiftPressed) BIG_STEP_MULTIPLIER else 1)
            event.key == Key.PageUp -> index to config.keyTarget(value, 1, BIG_STEP_MULTIPLIER)
            event.key == Key.PageDown -> index to config.keyTarget(value, -1, BIG_STEP_MULTIPLIER)
            event.key == Key.MoveHome -> 0 to (config.allowedValues?.min() ?: config.valueRange.start)
            event.key == Key.MoveEnd -> gesture.positions.lastIndex to (config.allowedValues?.max() ?: config.valueRange.endInclusive)
            else -> null
        }
    if (move != null && interactive) gesture.set(move.first, move.second)
    return move != null
}

// ←·↓ 감소, →·↑ 증가. RTL이면 둘 다 반대다(SEED).
private fun keyDirection(
    key: Key,
    rtl: Boolean,
): Int? {
    val ltr =
        when (key) {
            Key.DirectionLeft, Key.DirectionDown -> -1
            Key.DirectionRight, Key.DirectionUp -> 1
            else -> return null
        }
    return if (rtl) -ltr else ltr
}
