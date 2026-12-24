package com.citytexi.pushlog.core.designsystem.component.overlay

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogInputBlocker
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea

// 앵커의 판정 영역이 앵커보다 넓을 수 있어 바깥 탭에서 이만큼은 뺀다. SEED에 없는 값이다.
private val MinAnchorTapSize = 48.dp

/**
 * 앵커를 화살표로 가리키며 포커스를 받지 않는 `Popup` 창. 뒤로 가기는 뒤 화면이 받고, 바깥 탭은 [PushlogDismissReason.OUTSIDE]를 보내면서 뒤 화면에도 전달된다.
 * [onDismissRequest]와 [onExited]의 계약은 [ModalLayer]를 따른다. 앵커를 누른 것과 다른 앱의 창을 누른 것은 바깥 탭이 아니다.
 *
 * 앵커는 이 함수를 부른 자리의 부모 레이아웃이다. 앵커와 함께 `Box`에 둔다. 창이 있는 동안 부모의 자식이 둘 늘어난다.
 * 다른 `Popup` 안에서는 자리가 틀어진다.
 *
 * [maxWidth]와 [minWidthWhenCramped]는 화살표를 뺀 [body]의 너비다. 앵커 옆이 [minWidthWhenCramped]보다 좁거나 높이가 모자라면 앵커를 덮는다.
 * [drawArrow]는 화살표 크기의 노드에서 불린다. 가리킬 앵커가 없는 자리면 부르지 않는다.
 * 입장할 때 화살표 끝을 기준으로 [hiddenScale]에서 1까지 커지고, 퇴장할 때는 투명도만 바뀐다.
 */
@Composable
internal fun PopupLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    placement: PushlogPlacement,
    arrow: ArrowMetrics,
    overflowPadding: Dp,
    maxWidth: Dp,
    minWidthWhenCramped: Dp,
    motion: ModalMotion,
    hiddenScale: Float,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    drawArrow: DrawScope.(ArrowDirection) -> Unit,
    body: @Composable (ModalLayerState) -> Unit,
) {
    val popupState = remember { PopupLayerState() }
    OverlayLifecycle(
        visible = visible,
        onDismissRequest = onDismissRequest,
        onExited = onExited,
        hostContent = { HostProbe(popupState) },
    ) { state, effectiveVisible, onRequest ->
        val geometry =
            PopupGeometry(
                state = popupState,
                density = LocalDensity.current,
                layoutDirection = LocalLayoutDirection.current,
                safeArea = WindowInsets.safeDrawing,
                safeAreaWithoutKeyboard = WindowInsets.systemBars.union(WindowInsets.displayCutout),
                placement = placement,
                arrow = arrow,
                overflowPadding = overflowPadding,
                maxWidth = maxWidth,
                minWidthWhenCramped = minWidthWhenCramped,
            )
        PopupWindow(
            state = state,
            popupState = popupState,
            geometry = geometry,
            visible = effectiveVisible,
            motion = motion,
            hiddenScale = hiddenScale,
            onOutsideTap = { if (dismissOnOutsideTap) onRequest(PushlogDismissReason.OUTSIDE) },
            drawArrow = drawArrow,
            body = body,
        )
    }
}

@Composable
private fun PopupWindow(
    state: ModalLayerState,
    popupState: PopupLayerState,
    geometry: PopupGeometry,
    visible: Boolean,
    motion: ModalMotion,
    hiddenScale: Float,
    onOutsideTap: () -> Unit,
    drawArrow: DrawScope.(ArrowDirection) -> Unit,
    body: @Composable (ModalLayerState) -> Unit,
) {
    val locals = currentOverlayLocals()
    val currentOnOutsideTap by rememberUpdatedState(onOutsideTap)
    val currentDensity by rememberUpdatedState(LocalDensity.current)
    val filter =
        remember(popupState) {
            OutsideTouchFilter {
                popupState.visibleAnchorOnScreen()?.let { anchorTapArea(it, with(currentDensity) { MinAnchorTapSize.toPx() }) }
            }
        }
    val dismissFromOutside = remember { { currentOnOutsideTap() } }
    Popup(popupPositionProvider = geometry, onDismissRequest = dismissFromOutside, properties = UnfocusableProperties) {
        PopupTouchEffect(popupState, filter)
        OverlayWindowContent(state, visible, motion, locals) {
            val enterScale = remember { EnterScale(hiddenScale) }
            PopupContent(
                popupState = popupState,
                geometry = geometry,
                modifier =
                    Modifier
                        .ignoreInputUnless(state.acceptsInput)
                        .graphicsLayer {
                            val scale = enterScale.next(state.progress, entering = state.acceptsInput)
                            scaleX = scale
                            scaleY = scale
                            alpha = state.progress
                            transformOrigin = popupState.motionOrigin
                        },
                body = { body(state) },
                strip = { Box(Modifier.pushlogTapPositionArea(enabled = state.acceptsInput, onTap = { currentOnOutsideTap() })) },
                arrow = {
                    Box(
                        Modifier.drawBehind {
                            val position = popupState.position ?: return@drawBehind
                            if (position.isArrowVisible) drawArrow(position.direction)
                        },
                    )
                },
            )
        }
    }
}

/** 몸통과 띠는 겹치지 않는다. 띠를 몸통 뒤에 깔면 몸통의 빈 곳을 누른 탭이 바깥 탭이 된다. */
@Composable
private fun PopupContent(
    popupState: PopupLayerState,
    geometry: PopupGeometry,
    modifier: Modifier,
    body: @Composable () -> Unit,
    strip: @Composable () -> Unit,
    arrow: @Composable () -> Unit,
) {
    Layout(
        content = {
            // 띠는 48dp보다 얇아 판정이 몸통 쪽으로 넓어진다. 몸통이 입력을 직접 받아야 띠 옆을 누른 탭이 바깥 탭이 되지 않는다.
            Box(Modifier.pushlogInputBlocker(blocked = false), propagateMinConstraints = true) { body() }
            strip()
            arrow()
        },
        modifier = modifier,
    ) { (bodyMeasurable, stripMeasurable, arrowMeasurable), constraints ->
        // 앵커를 알기 전에는 재지도 않는다. 옛 자리나 빈 자리로 재면 본문의 스크롤 상태가 어긋난다.
        val bodyConstraints = geometry.bodyConstraints(constraints) ?: return@Layout layout(0, 0) {}
        val bodyPlaceable = bodyMeasurable.measure(bodyConstraints)
        val position =
            geometry.position(IntSize(bodyPlaceable.width, bodyPlaceable.height)) ?: return@Layout layout(0, 0) {}
        popupState.position = position
        val stripPlaceable = stripMeasurable.measure(Constraints.fixed(position.strip.width, position.strip.height))
        val arrowPlaceable = arrowMeasurable.measure(Constraints.fixed(position.arrow.width, position.arrow.height))
        layout(position.windowSize.width, position.windowSize.height) {
            bodyPlaceable.place(position.body.topLeft)
            stripPlaceable.place(position.strip.topLeft)
            arrowPlaceable.place(position.arrow.topLeft)
        }
    }
}

/** 부모 레이아웃의 자리와 부른 창의 크기를 알린다. 크기가 0이라 부모의 크기를 바꾸지 않는다. */
@Composable
internal fun HostProbe(state: PopupLayerState) {
    val hostView = LocalView.current
    // 이 노드는 창과 함께 사라진다.
    DisposableEffect(state, hostView) {
        val root = hostView.rootView
        // 앵커가 그대로여도 창 크기가 바뀌면 따라가야 한다.
        val listener = View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ -> state.onHostResized(view.size) }
        state.onHostResized(root.size)
        root.addOnLayoutChangeListener(listener)
        onDispose {
            root.removeOnLayoutChangeListener(listener)
            state.forget()
        }
    }
    Layout(
        Modifier.onGloballyPositioned { probe ->
            probe.parentLayoutCoordinates?.let { anchor ->
                state.onAnchorPositioned(anchor, anchor.enclosingBounds { localToWindow(it) }.roundToIntRect())
            }
        },
    ) { _, _ -> layout(0, 0) {} }
}

private val View.size: IntSize get() = IntSize(width, height)

private val UnfocusableProperties =
    PopupProperties(
        focusable = false,
        // 포커스를 받지 않아도 API 33부터는 뒤로 가기 콜백을 등록한다.
        dismissOnBackPress = false,
        dismissOnClickOutside = true,
        // true면 이 창 위에서 시작한 뒤로 가기 제스처를 막을 수 있다.
        excludeFromSystemGesture = false,
        // 시스템이 창을 밀지 않게 한다. 안전 영역은 직접 뺀다.
        clippingEnabled = false,
    )
