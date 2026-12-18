package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlin.math.roundToInt

/**
 * 휠 열 본체. [PushlogWheelPickerColumn]은 [WheelValueChangeBehavior.INSTANT]로, time-picker 오전·오후 열은
 * [WheelValueChangeBehavior.SMOOTH]로 부른다.
 *
 * 항목은 composable이 아니라 그리기 단계에서 글자로 그린다. 오프셋은 그리기 람다와 엔진 코루틴에서만 읽으므로
 * 스크롤 중 recomposition이 없다. 접근성 값(stateDescription, 범위 정보)은 받은 `value`를 따른다.
 * 정착 뒤 엔진이 화면을 `value` 자리로 맞추므로, 멈춰 있을 때 이 값이 그려진 중앙 항목과 같다.
 */
@Composable
internal fun <T> RowScope.WheelColumn(
    items: List<T>,
    value: T,
    onValueChange: (T, Int) -> Unit,
    contentDescription: String,
    modifier: Modifier,
    itemLabel: (T) -> String,
    valueText: (T) -> String,
    loop: Boolean,
    onCenterItemChange: ((Int, T) -> Unit)?,
    enabled: Boolean,
    readOnly: Boolean,
    valueChangeBehavior: WheelValueChangeBehavior,
) {
    requireWheelItems(items, value)
    val n = items.size
    val index = items.indexOf(value)
    val stateText = valueText(value)
    val metrics = LocalWheelPickerGroup.current.size.metrics()
    val itemHeightPx = with(LocalDensity.current) { metrics.itemHeight.toPx() }
    val paddingPx = with(LocalDensity.current) { PushlogTheme.dimension.x4.toPx() }
    val state =
        rememberWheelColumnState(
            WheelColumnInputs(
                n = n,
                loop = loop,
                valueIndex = index,
                itemHeightPx = itemHeightPx,
                behavior = valueChangeBehavior,
                interactive = enabled && !readOnly,
                reduceMotion = ReduceMotion.flow(LocalContext.current).collectAsState(),
                decay = rememberSplineBasedDecay(),
                scope = rememberCoroutineScope(),
                onValueChange = { i, delta -> onValueChange(items[i], delta) },
                onCenterItemChange = onCenterItemChange?.let { callback -> { i -> callback(i, items[i]) } },
            ),
        )
    val measurer = rememberTextMeasurer()
    val style = metrics.textStyle
    // 라벨 글자를 키로 캐시한다. items·itemLabel이 바뀌면 새 람다가 그리기를 다시 하고, 바뀐 글자만 새로 잰다.
    val cache = remember(measurer, style) { HashMap<String, TextLayoutResult>() }
    val layout: (Int) -> TextLayoutResult = { i ->
        val label = itemLabel(items[i])
        cache.getOrPut(label) { measurer.measure(label, style) }
    }
    val colors = PushlogTheme.color
    val inside = if (enabled) colors.fg.neutral else colors.fg.disabled
    val outside = colors.fg.disabled
    Spacer(
        Modifier
            .weight(1f)
            .then(modifier)
            .fillMaxHeight()
            .wheelInput(state, enabled, readOnly)
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = stateText
                progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat(), 0f..(n - 1).toFloat(), steps = (n - 2).coerceAtLeast(0))
                if (enabled && !readOnly) {
                    setProgress { target ->
                        setWheelProgress(state, target)
                        true
                    }
                }
                if (!enabled) disabled()
            }.drawBehind { drawWheelColumn(state.offset.value, n, loop, itemHeightPx, layout, inside, outside, paddingPx) },
    )
}

// 엔진 상태와 최신 입력, 바깥 값·항목 수 변화를 엔진에 넘기는 효과.
@Composable
private fun rememberWheelColumnState(inputs: WheelColumnInputs): WheelColumnState {
    val state = remember { WheelColumnState(inputs.valueIndex) }
    SideEffect { state.inputs = inputs }
    // 효과 코루틴이 SideEffect보다 먼저 돌 수 있어, 수집할 때도 최신 입력을 넣는다.
    val latest = rememberUpdatedState(inputs)
    LaunchedEffect(state) {
        snapshotFlow { latest.value.valueIndex }.collect {
            state.inputs = latest.value
            state.valueChanged(it)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { latest.value.n }.collect {
            state.inputs = latest.value
            state.itemsCountChanged(it)
        }
    }
    return state
}

// 탭 영역이 바깥이어야 안쪽 draggable이 먼저 이동을 소비하고, 그러면 탭 영역의 누름이 취소된다.
// onKeyEvent는 focusable보다 바깥이어야 포커스된 이 노드의 키를 받는다.
// 실제로 옮긴 키만 소비한다. 읽기 전용 열이나 끝 있는 열의 끝에서는 키를 넘겨 D-pad 포커스 이동이 막히지 않는다.
@Composable
private fun Modifier.wheelInput(
    state: WheelColumnState,
    enabled: Boolean,
    readOnly: Boolean,
): Modifier {
    val interactive = enabled && !readOnly
    return onSizeChanged { state.heightPx = it.height.toFloat() }
        .clipToBounds()
        .pushlogTapPositionArea(interactive, onTap = { tapWheel(state, it.y) })
        .draggable(
            state = rememberDraggableState { state.dragBy(-it / state.inputs.itemHeightPx) },
            orientation = Orientation.Vertical,
            enabled = interactive,
            startDragImmediately = state.moving,
            onDragStarted = { state.startDrag() },
            onDragStopped = { velocity -> state.endDrag { offset -> flingCell(offset, velocity, state.inputs) } },
        ).onKeyEvent { event ->
            val key = wheelKeyOf(event) ?: return@onKeyEvent false
            interactive && pressWheelKey(state, key, repeat = event.nativeKeyEvent.repeatCount > 0)
        }.focusable(enabled)
}

// 감속은 px로 구한다. 칸 단위 속도를 넣으면 감속 거리가 밀도·항목 높이와 어긋난다.
private fun flingCell(
    offset: Float,
    velocityPx: Float,
    input: WheelColumnInputs,
): Int {
    val px = input.itemHeightPx
    val decay: DecayAnimationSpec<Float> = input.decay
    val target = decay.calculateTargetValue(offset * px, -velocityPx) / px
    return wheelSnapCell(target, input.n, input.loop)
}

// [y]는 열 노드 기준 탭 위치(px)다. 끝 있는 열의 빈 자리(범위 밖 칸)는 무시한다.
private fun tapWheel(
    state: WheelColumnState,
    y: Float,
) {
    val input = state.inputs
    val diff = ((y - state.heightPx / 2f) / input.itemHeightPx).roundToInt()
    val target = state.currentTarget + diff
    if (diff == 0 || (!input.loop && target !in 0 until input.n)) return
    state.moveTo(target, instant = false)
}

// 정착 전 연속 입력은 마지막 목표에서 누적한다. 누르고 있어 반복되면 즉시 옮긴다. 옮겼는지 돌려준다.
private fun pressWheelKey(
    state: WheelColumnState,
    key: WheelKey,
    repeat: Boolean,
): Boolean {
    val input = state.inputs
    val base = state.currentTarget
    val target = wheelKeyTarget(base, key, input.n, input.loop)
    if (target == base) return false
    state.moveTo(target, instant = repeat)
    return true
}

// 키·탭처럼 진행 중 이동의 목표에서 가까운 칸을 고른다. 움직이는 오프셋을 기준으로 하면 순환 열에서 다른 바퀴를 고를 수 있다.
private fun setWheelProgress(
    state: WheelColumnState,
    progress: Float,
) {
    val input = state.inputs
    val index = progress.roundToInt().coerceIn(0, input.n - 1)
    state.moveTo(wheelNearestCell(state.currentTarget.toFloat(), index, input.n, input.loop), instant = false)
}

// ↑↓ Home End만 받는다.
private fun wheelKeyOf(event: KeyEvent): WheelKey? {
    if (event.type != KeyEventType.KeyDown) return null
    return when (event.key) {
        Key.DirectionUp -> WheelKey.UP
        Key.DirectionDown -> WheelKey.DOWN
        Key.MoveHome -> WheelKey.HOME
        Key.MoveEnd -> WheelKey.END
        else -> null
    }
}
