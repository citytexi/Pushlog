package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.citytexi.pushlog.core.designsystem.component.overlay.EnterScale
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED dialog·alert-dialog 정의의 입장 배율. 토큰이 없다.
private const val ENTER_SCALE = 1.3f

/**
 * 창 가운데에 놓이는 모달의 바탕. 창, 포커스, 닫기 요청, 겹침과 [onDismissRequest], [onExited]의 계약은 [ModalLayer]를 따른다.
 *
 * 너비는 내용과 상관없이 [DialogSizeLimits]의 식으로 정하고, 높이는 내용에 맞추되 창 높이의 [heightFraction]과 안전 영역을 넘지 않는다.
 * 키보드가 올라오면 겹친 만큼만 위로 밀고 그래도 모자라면 줄인다.
 *
 * [content]는 [overlayPane]을 단 묶음 하나를 둔다. 안전 영역과 키보드는 레이어가 이미 피했다.
 */
@Composable
internal fun DialogLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    maxWidth: Dp,
    widthFraction: Float,
    marginX: Dp,
    heightFraction: Float,
    content: @Composable (ModalLayerState) -> Unit,
) {
    ModalLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        motion = dialogMotion(),
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
    ) { state ->
        val enterScale = remember { EnterScale(ENTER_SCALE) }
        val safeArea = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val ime = WindowInsets.ime
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val window = IntSize(constraints.maxWidth, constraints.maxHeight)
                    // 창이 뜬 첫 조합에서는 inset이 모두 0이고, 키보드가 움직이는 동안에는 매 프레임 바뀐다. 배치에서만 읽는다.
                    val insets = insetsOf(safeArea)
                    val keyboard = ime.getBottom(this)
                    val limits = DialogSizeLimits(maxWidth.roundToPx(), widthFraction, marginX.roundToPx(), heightFraction)
                    val placeable = measurable.measure(dialogConstraints(window, insets, keyboard, limits))
                    val offset = dialogOffset(window, insets, keyboard, IntSize(placeable.width, placeable.height))
                    layout(window.width, window.height) { placeable.place(offset) }
                }
                // 위 배치 노드의 안쪽이라 크기가 내용과 같고 기준점이 내용의 가운데다.
                .graphicsLayer {
                    val scale = enterScale.next(state.progress, entering = state.acceptsInput)
                    scaleX = scale
                    scaleY = scale
                    alpha = state.progress
                }.consumeWindowInsets(WindowInsets.safeDrawing),
            propagateMinConstraints = true,
        ) { content(state) }
    }
}

/** 네 변에서 비우는 길이. */
private fun MeasureScope.insetsOf(safeArea: WindowInsets): IntRect =
    IntRect(
        left = safeArea.getLeft(this, layoutDirection),
        top = safeArea.getTop(this),
        right = safeArea.getRight(this, layoutDirection),
        bottom = safeArea.getBottom(this),
    )

@Composable
private fun dialogMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    return ModalMotion(
        scrimEnter = tween(duration.d2, easing = timing.enter),
        scrimExit = tween(duration.d2, easing = timing.exit),
        contentEnter = tween(duration.d4, easing = timing.enterExpressive),
        contentExit = tween(duration.d2, easing = timing.exit),
    )
}
