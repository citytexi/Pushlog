package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// SEED slider.yaml control 높이 26px. 같은 크기의 토큰이 없다.
private val ControlHeight = 26.dp

/**
 * 단일·범위 slider가 같이 쓰는 본체. [values]는 thumb마다 값(1개 또는 2개)이고 정렬돼 있다.
 * 누름·탭은 탭 영역, 끌기는 가로 `draggable`(슬롭 뒤)이 받는다. 탭 영역이 바깥이어야 끌기가 먼저 이동을 소비해 누름이 취소된다.
 * 말풍선은 control 위로 겹쳐 그리므로 이 노드와 조상은 자르지 않아야 한다.
 */
@Composable
internal fun SliderLayout(
    values: List<Float>,
    onValuesChange: (List<Float>) -> Unit,
    config: SliderConfig,
    thumbNames: List<String>,
    onValueChangeFinished: (() -> Unit)?,
    ticks: List<Float>,
    tickWeight: PushlogSliderTickWeight,
    markers: List<PushlogSliderMarker>,
    showRange: Boolean,
    showValueIndicator: Boolean,
    indicatorLabel: (Float, Int) -> String,
    valueText: ((Float, Int) -> String)?,
    fieldDetails: String?,
    errorMessage: String?,
    invalid: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    val gesture = remember(values.size) { SliderGestureState(values.map { sliderFraction(it, config.valueRange) }) }
    val reduceMotion = ReduceMotion.flow(LocalContext.current).collectAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val thumbSize = PushlogTheme.dimension.x5
    val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }
    val halfHitPx = with(LocalDensity.current) { max(thumbSize, LocalViewConfiguration.current.minimumTouchTargetSize.width).toPx() / 2 }
    val inputs = SliderInputs(values, config, onValuesChange, onValueChangeFinished, thumbPx, halfHitPx, rtl)
    SideEffect { gesture.inputs = inputs }
    DisposableEffect(gesture) { onDispose { gesture.abandon() } }
    SyncPositions(gesture, rememberUpdatedState(values), config.valueRange, reduceMotion)
    val colors = sliderColors(enabled)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x0Half)) {
        Box(Modifier.sliderControl(gesture, enabled && !readOnly)) {
            val tickWidthPx = with(LocalDensity.current) { tickWeight.width().toPx() }
            SliderTrack(gesture, config.valueRange, ticks, tickWidthPx, showRange, colors, thumbPx, rtl, Modifier.align(Alignment.Center))
            val displayed = gesture.localValues ?: values
            displayed.forEachIndexed { index, value ->
                SliderThumb(
                    index = index,
                    gesture = gesture,
                    config = config,
                    value = value,
                    accessibility =
                        SliderThumbSemantics(
                            name = thumbNames[index],
                            stateText = thumbStateText(valueText?.invoke(value, index), indicatorLabel(value, index), fieldDetails),
                            errorMessage = if (invalid) errorMessage.orEmpty() else null,
                        ),
                    color = colors.thumb,
                    thumbPx = thumbPx,
                    rtl = rtl,
                    reduceMotion = reduceMotion.value,
                    enabled = enabled,
                    readOnly = readOnly,
                    modifier = Modifier.align(AbsoluteAlignment.CenterLeft),
                )
            }
            val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
            displayed.forEachIndexed { index, value ->
                SliderValueIndicator(
                    visible = showValueIndicator && enabled && indicatorWanted(gesture, index, keyboard),
                    label = indicatorLabel(value, index),
                    centerX = { sliderCenterX(gesture.positions[index].value, gesture.widthPx.toFloat(), thumbPx, rtl) },
                    trackWidthPx = gesture.widthPx,
                    reduceMotion = reduceMotion.value,
                    modifier = Modifier.align(AbsoluteAlignment.CenterLeft),
                )
            }
        }
        if (markers.isNotEmpty()) {
            SliderMarkers(markers, config.valueRange, thumbPx, colors.marker, Modifier.fillMaxWidth())
        }
    }
}

// 탭 영역이 바깥이어야 안쪽 draggable이 먼저 이동을 소비하고, 그러면 탭 영역의 누름이 취소된다.
@Composable
private fun Modifier.sliderControl(
    gesture: SliderGestureState,
    interactive: Boolean,
): Modifier =
    fillMaxWidth()
        .height(ControlHeight)
        .onSizeChanged { gesture.widthPx = it.width }
        .pushlogTapPositionArea(interactive, onPress = { gesture.press(this, it) }, onTap = gesture::tap)
        .draggable(
            state = rememberDraggableState(gesture::drag),
            orientation = Orientation.Horizontal,
            enabled = interactive,
            startDragImmediately = gesture.animating,
            onDragStarted = { gesture.dragStarted(it.x) },
            onDragStopped = { gesture.dragStopped() },
        )

// 끄는 중이거나 150ms 점프 뒤 누르고 있는 thumb, 키보드 모드에서 포커스된 thumb에 말풍선을 띄운다(터치 포커스는 제외).
private fun indicatorWanted(
    gesture: SliderGestureState,
    index: Int,
    keyboard: Boolean,
): Boolean {
    val held = (gesture.dragging || gesture.longPressJumped) && gesture.activeThumb == index
    return held || (keyboard && gesture.focusedThumb == index)
}

/**
 * thumb 상태 설명. 값 문구도 field 설명도 없으면 null이라 Compose 기본 퍼센트 읽기가 남는다.
 * 하나라도 있으면 상태 설명이 기본 읽기를 덮으므로 값([valueText], 없으면 말풍선 글자)을 앞에 넣고 field 설명을 뒤에 잇는다.
 */
private fun thumbStateText(
    valueText: String?,
    indicatorLabel: String,
    fieldDetails: String?,
): String? {
    if (valueText == null && fieldDetails.isNullOrEmpty()) return null
    return listOfNotNull(valueText ?: indicatorLabel, fieldDetails).filter { it.isNotEmpty() }.joinToString(", ")
}

// 트랙 크기 노드. thumb 위치는 그리기 람다에서만 읽어 위치가 바뀌어도 다시 그리기만 한다.
@Composable
private fun SliderTrack(
    gesture: SliderGestureState,
    range: ClosedFloatingPointRange<Float>,
    ticks: List<Float>,
    tickWidthPx: Float,
    showRange: Boolean,
    colors: SliderColors,
    thumbPx: Float,
    rtl: Boolean,
    modifier: Modifier,
) {
    Spacer(
        modifier
            .fillMaxWidth()
            .height(PushlogTheme.dimension.x1)
            .drawBehind {
                val centers = gesture.positions.map { sliderCenterX(it.value, size.width, thumbPx, rtl) }
                // 단일 slider의 범위 색은 트랙 시작 끝에서 thumb 중심까지다.
                val start =
                    if (centers.size > 1) {
                        centers.first()
                    } else if (rtl) {
                        size.width
                    } else {
                        0f
                    }
                drawSliderTrack(
                    trackColor = colors.track,
                    rangeColor = colors.range,
                    ticks = ticks,
                    tickColor = colors.tick,
                    tickWidthPx = tickWidthPx,
                    rangeStartX = start,
                    rangeEndX = centers.last(),
                    showRange = showRange,
                    range = range,
                    thumbPx = thumbPx,
                    rtl = rtl,
                )
            },
    )
}

/**
 * 표시 값이 바뀌면 thumb 위치를 옮긴다. 끌기 중이거나 "애니메이션 삭제"면 바로, 탭·150ms 점프·키·바깥 변경은 `d3` `easing`이다.
 * 말풍선과 범위 색이 이 위치를 그대로 따르므로 셋이 어긋나지 않는다.
 */
@Composable
private fun SyncPositions(
    gesture: SliderGestureState,
    values: State<List<Float>>,
    range: ClosedFloatingPointRange<Float>,
    reduceMotion: State<Boolean>,
) {
    val motion = PushlogTheme.motion
    val spec = tween<Float>(motion.duration.d3, easing = motion.timingFunction.easing)
    LaunchedEffect(gesture, range) {
        snapshotFlow { (gesture.localValues ?: values.value).map { sliderFraction(it, range) } }
            .collectLatest { targets ->
                coroutineScope {
                    targets.forEachIndexed { index, target ->
                        val position = gesture.positions.getOrNull(index) ?: return@forEachIndexed
                        launch {
                            if (gesture.dragging || reduceMotion.value) position.snapTo(target) else position.animateTo(target, spec)
                        }
                    }
                }
            }
    }
}

@Composable
private fun sliderColors(enabled: Boolean): SliderColors {
    val color = PushlogTheme.color
    return if (enabled) {
        SliderColors(
            track = pushlogThemedColor(LightPalette.gray400, DarkPalette.gray400),
            range = color.fg.neutral,
            thumb = color.bg.neutralSolid,
            tick = color.fg.onNeutralSolid,
            marker = color.fg.neutralMuted,
        )
    } else {
        SliderColors(
            track = color.bg.disabled,
            range = color.fg.disabled,
            thumb = color.fg.disabled,
            tick = color.fg.onNeutralSolid,
            marker = color.fg.disabled,
        )
    }
}
