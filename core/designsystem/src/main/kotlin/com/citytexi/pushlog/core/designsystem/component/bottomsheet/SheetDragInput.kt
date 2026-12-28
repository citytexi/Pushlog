package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTouchObserver
import kotlinx.coroutines.CoroutineScope

// SEED headless drawer의 닫힘 속도 0.4px/ms. 1초에 가는 거리로 적었다.
private val CloseVelocity = 400.dp

/**
 * 시트를 끄는 입력(시트 겉면, 손잡이, 본문 스크롤)을 [drag] 하나에 잇는다. 놓은 뒤의 판단도 셋이 같다.
 * 닫히는 중([isVisible]이 false)에는 어느 입력도 시트를 움직이지 않는다.
 */
@Stable
internal class SheetDragInput(
    val drag: SheetDragState,
    private val isVisible: () -> Boolean,
    private val canDrag: () -> Boolean,
    private val canDismiss: () -> Boolean,
    private val settle: suspend (velocity: Float, mayDismiss: Boolean) -> Unit,
) {
    private val bodyScroll = SheetNestedScroll(drag, { canDrag() && isVisible() }, canDismiss, isVisible, settle)
    private val draggableState = DraggableState { delta -> if (isVisible()) drag.dragBy(delta) }

    // 끄는 도중 끌기가 꺼져도 속도 0으로 불린다. 그때는 거리로 닫지 않는다.
    private val onDragStopped: suspend CoroutineScope.(Float) -> Unit = { velocity -> settle(velocity, canDismiss()) }

    /** 움직이는 층 바깥에 단다. 끌기가 꺼져도 떼지 않아야 끄는 도중 꺼졌을 때 시트가 중간에 남지 않는다. */
    fun surfaceModifier(): Modifier =
        Modifier
            .pushlogTouchObserver(bodyScroll::onTouchStart, bodyScroll::onTouchEnd)
            .nestedScroll(bodyScroll)
            .then(dragModifier())

    /** 시트 밖으로 나간 자식에 닿은 입력은 [surfaceModifier]까지 오지 않는다. 그런 자식에 따로 단다. */
    fun dragModifier(): Modifier =
        Modifier
            .pushlogTouchObserver(drag::onTouchStart, drag::onTouchEnd)
            .draggable(draggableState, Orientation.Vertical, enabled = canDrag(), onDragStopped = onDragStopped)
}

/**
 * [ModalLayerState]의 창 안에서 부른다. 끌기 상태가 창과 함께 사라져 다시 연 시트는 늘 첫 자리에서 시작한다.
 * 화면을 돌리면 지금 자리의 번호만 남는다.
 * 퇴장 중 다시 열리면 [moveSpec]으로 지금 자리에 돌아간다.
 */
@Composable
internal fun rememberSheetDragInput(
    layer: ModalLayerState,
    canDrag: Boolean,
    canDismiss: Boolean,
    moveSpec: AnimationSpec<Float>,
    onDismiss: () -> Unit,
): SheetDragInput {
    val scope = rememberCoroutineScope()
    val closeVelocity by rememberUpdatedState(with(LocalDensity.current) { CloseVelocity.toPx() })
    val currentTouchSlop by rememberUpdatedState(LocalViewConfiguration.current.touchSlop)
    val currentCanDrag by rememberUpdatedState(canDrag)
    val currentCanDismiss by rememberUpdatedState(canDismiss)
    val currentSpec by rememberUpdatedState(moveSpec)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val current = rememberSaveable { mutableIntStateOf(0) }
    val input =
        remember(layer) {
            // visible이 아니라 레이어에 묻는다. 부모가 닫혀 함께 닫히는 시트는 visible이 true로 남는다.
            val isVisible = { layer.acceptsInput }
            val drag = SheetDragState(scope, current, { currentSpec }, isVisible, { currentCanDismiss }, { currentTouchSlop })
            SheetDragInput(
                drag = drag,
                isVisible = isVisible,
                canDrag = { currentCanDrag },
                canDismiss = { currentCanDismiss },
                settle = { velocity, mayDismiss ->
                    drag.settle(velocity, closeVelocity, mayDismiss) { layer.request { currentOnDismiss() } }
                },
            )
        }
    val isOpen = layer.acceptsInput
    LaunchedEffect(input, isOpen) { if (isOpen) input.drag.reset() }
    return input
}
