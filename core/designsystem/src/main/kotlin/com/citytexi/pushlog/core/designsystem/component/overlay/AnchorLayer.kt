package com.citytexi.pushlog.core.designsystem.component.overlay

import android.view.View
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp

/**
 * 앵커에 붙는 오버레이의 바탕. 창, 포커스, 닫기 요청, 겹침은 [ModalLayer]와 같고 scrim은 그리지 않는다.
 * [onDismissRequest]와 [onExited]의 계약도 [ModalLayer]를 따른다.
 *
 * 앵커는 이 함수를 부른 자리의 부모 레이아웃이다. 앵커와 함께 `Box`에 둔다. 창이 있는 동안 부모의 자식이 하나 늘어난다.
 *
 * [placement] 쪽에 [gutter]만큼 띄워 놓고, 안전 영역에서 [overflowPadding]만큼 안쪽을 넘으면 뒤집거나 민다.
 * [width]와 [maxHeight]는 남은 자리가 모자라면 줄어든다.
 * 단, [AnchorWidth.MatchAnchor]의 너비는 앵커 옆에 놓여도 그 자리에 맞춰 줄지 않고 안전 영역까지만 준다. 옆이 좁으면 앵커를 덮는다.
 * 앵커 양쪽이 모두 좁으면 앵커 위로 겹쳐서라도 [minHeightWhenCramped]만큼의 높이를 지킨다. 안전 영역이 더 낮으면 그 높이까지다.
 * 입장할 때 앵커 쪽을 기준으로 [hiddenScale]에서 1까지 커지며 나타난다.
 *
 * [content]는 [overlayPane]을 단 묶음 하나를 둔다. 안전 영역은 레이어가 이미 피했다.
 */
@Composable
internal fun AnchorLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    placement: PushlogPlacement,
    gutter: Dp,
    overflowPadding: Dp,
    width: AnchorWidth,
    maxHeight: Dp,
    minHeightWhenCramped: Dp,
    motion: ModalMotion,
    hiddenScale: Float,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    content: @Composable (ModalLayerState) -> Unit,
) {
    val anchorState = remember { AnchorLayerState() }
    ModalLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        motion = motion,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
        showScrim = false,
        hostContent = { AnchorProbe(anchorState) },
    ) { state ->
        val safeArea = WindowInsets.safeDrawing
        val safeAreaWithoutKeyboard = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        Box(
            Modifier
                // 아래 배치와 한 노드에 두면 안 된다. 앵커를 몰라 내용을 놓지 않은 노드에는 위치가 오지 않아 끝내 놓이지 못한다.
                .onGloballyPositioned { anchorState.onLayerPositioned(it.positionOnScreen()) }
                .fillMaxSize()
                // 투명도가 있는 층은 자기 크기로 자른다. 내용이 아니라 창 전체 크기에 걸어야 그림자가 남는다.
                .graphicsLayer {
                    val scale = lerp(hiddenScale, 1f, state.progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = state.progress
                    transformOrigin = anchorState.motionOrigin
                },
        ) {
            Box(
                Modifier
                    .layout { measurable, constraints ->
                        val window = IntSize(constraints.maxWidth, constraints.maxHeight)
                        // 앵커를 알기 전에는 재지도 않는다. 마지막보다 높은 자리로 한 번이라도 재면 본문의 스크롤 상태가 낮아지고 돌아오지 않는다.
                        val anchorInLayer = anchorState.anchor ?: return@layout layout(window.width, window.height) {}
                        val boundary = safeBoundary(window, safeArea, overflowPadding, this, layoutDirection)
                        val bottomWithoutKeyboard =
                            safeBoundary(window, safeAreaWithoutKeyboard, overflowPadding, this, layoutDirection).bottom
                        val anchor = anchorAboveKeyboard(anchorInLayer, boundary, bottomWithoutKeyboard)
                        val gutterPx = gutter.roundToPx()
                        val limits = sizeLimits(anchor, width, maxHeight, minHeightWhenCramped)
                        val placeable = measurable.measure(anchorConstraints(anchor, boundary, placement, gutterPx, limits))
                        val size = IntSize(placeable.width, placeable.height)
                        val position = anchorPosition(anchor, boundary, size, placement, gutterPx, layoutDirection)
                        anchorState.motionOrigin = position.originIn(window, size)
                        layout(window.width, window.height) { placeable.place(position.offset) }
                    }.consumeWindowInsets(safeArea),
                propagateMinConstraints = true,
            ) { content(state) }
        }
    }
}

/** 부모 레이아웃의 자리를 화면 좌표로 알린다. 크기가 0이라 부모의 크기를 바꾸지 않는다. */
@Composable
private fun AnchorProbe(state: AnchorLayerState) {
    val hostView = LocalView.current
    // 이 노드는 창과 함께 사라진다.
    DisposableEffect(state) { onDispose { state.forget() } }
    LaunchedEffect(state, hostView) { state.followHostWindow(hostView) }
    Layout(
        Modifier.onGloballyPositioned { probe -> probe.parentLayoutCoordinates?.let(state::onAnchorPositioned) },
    ) { _, _ -> layout(0, 0) {} }
}

/** 창이 모션 없이 밀리면 알려 주는 콜백이 없어 매 프레임 창의 자리를 본다. */
private suspend fun AnchorLayerState.followHostWindow(hostView: View) {
    val location = IntArray(2)
    var last: IntOffset? = null
    while (true) {
        withInfiniteAnimationFrameNanos {
            hostView.getLocationOnScreen(location)
            val current = IntOffset(location[0], location[1])
            if (current != last) {
                last = current
                remeasureAnchor()
            }
        }
    }
}

private fun Density.sizeLimits(
    anchor: IntRect,
    width: AnchorWidth,
    maxHeight: Dp,
    minHeightWhenCramped: Dp,
): AnchorSizeLimits {
    val (minWidth, maxWidth) =
        when (width) {
            is AnchorWidth.Range -> width.min.roundToPx() to width.max.roundToPx()
            AnchorWidth.MatchAnchor -> anchor.width to anchor.width
        }
    return AnchorSizeLimits(minWidth, maxWidth, maxHeight.roundToPx(), minHeightWhenCramped.roundToPx())
}

/** 내용 안의 기준점을 [window] 전체의 비율로 바꾼다. */
private fun AnchorPosition.originIn(
    window: IntSize,
    content: IntSize,
): TransformOrigin {
    val size = window.toSize()
    return TransformOrigin(
        pivotFractionX = (offset.x + content.width * origin.pivotFractionX) / size.width,
        pivotFractionY = (offset.y + content.height * origin.pivotFractionY) / size.height,
    )
}
