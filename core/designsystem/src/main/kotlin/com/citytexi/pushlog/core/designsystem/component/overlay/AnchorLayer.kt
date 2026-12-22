package com.citytexi.pushlog.core.designsystem.component.overlay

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp

// 앵커 양쪽이 모두 좁을 때 앵커 위로 겹쳐서라도 지키는 높이. 글자 크기 1배 기준이다. SEED에는 없는 값이다.
private val MinHeightWhenCramped = 240.dp

/**
 * 앵커에 붙는 오버레이의 바탕. 창, 포커스, 닫기 요청, 겹침은 [ModalLayer]와 같고 scrim은 그리지 않는다.
 * [onDismissRequest]와 [onExited]의 계약도 [ModalLayer]를 따른다.
 *
 * 앵커는 이 함수를 부른 자리의 부모 레이아웃이다. 앵커와 함께 `Box`에 둔다. 창이 있는 동안 부모의 자식이 하나 늘어난다.
 *
 * [placement] 쪽에 [gutter]만큼 띄워 놓고, 안전 영역에서 [overflowPadding]만큼 안쪽을 넘으면 뒤집거나 민다.
 * [minWidth]와 [maxHeight]는 남은 자리가 모자라면 줄어든다.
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
    minWidth: Dp,
    maxWidth: Dp,
    maxHeight: Dp,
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
                        val boundary = safeBoundary(window, safeArea, overflowPadding)
                        val bottomWithoutKeyboard = safeBoundary(window, safeAreaWithoutKeyboard, overflowPadding).bottom
                        val anchor = anchorAboveKeyboard(anchorInLayer, boundary, bottomWithoutKeyboard)
                        val gutterPx = gutter.roundToPx()
                        val limits =
                            AnchorSizeLimits(
                                minWidth = minWidth.roundToPx(),
                                maxWidth = maxWidth.roundToPx(),
                                maxHeight = maxHeight.roundToPx(),
                                // 큰 글자에서도 헤더와 푸터 사이에 본문이 남게 글자와 함께 키운다.
                                minHeightWhenCramped = (MinHeightWhenCramped * fontScale.coerceAtLeast(1f)).roundToPx(),
                            )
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
    // 이 노드는 창과 함께 사라진다.
    DisposableEffect(state) { onDispose { state.forget() } }
    Layout(
        Modifier.onGloballyPositioned { probe -> probe.parentLayoutCoordinates?.let { state.onAnchorPositioned(it.boundsOnScreen()) } },
    ) { _, _ -> layout(0, 0) {} }
}

/** 잘린 부분까지 포함한 자리. 스크롤로 일부만 보여도 앵커의 크기는 그대로다. */
private fun LayoutCoordinates.boundsOnScreen(): Rect =
    Rect(topLeft = localToScreen(Offset.Zero), bottomRight = localToScreen(Offset(size.width.toFloat(), size.height.toFloat())))

/** 창이 뜬 첫 조합에서는 inset이 모두 0이라 배치 단계에서 부른다. */
private fun MeasureScope.safeBoundary(
    window: IntSize,
    safeArea: WindowInsets,
    padding: Dp,
): IntRect {
    val paddingPx = padding.roundToPx()
    return IntRect(
        left = safeArea.getLeft(this, layoutDirection) + paddingPx,
        top = safeArea.getTop(this) + paddingPx,
        right = window.width - safeArea.getRight(this, layoutDirection) - paddingPx,
        bottom = window.height - safeArea.getBottom(this) - paddingPx,
    )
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
