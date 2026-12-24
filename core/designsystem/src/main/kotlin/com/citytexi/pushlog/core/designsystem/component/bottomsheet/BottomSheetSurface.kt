package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayBody
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED bottom-sheet 정의의 maxWidth. 토큰이 없다.
private val MaxWidth = 480.dp

/**
 * 창 아래쪽 가운데에 놓이는 시트의 겉면. 끌린 거리와 [state]의 진행값만큼 아래로 내려가 있다.
 * [snapPoints]를 주면 높이는 내용과 상관없이 가장 높은 자리의 높이다. [fadeFromIndex]는 그 목록의 번호다.
 * 위쪽 모서리는 [cornerRadius]만큼 둥글다. [handleTouchBottom]은 [BottomSheetHandle]의 `touchBottom`이다.
 * [onClose]는 닫기 버튼과 접근성 닫기 동작이 부른다. 한 번에 하나만 가도록 [ModalLayerState.request]를 거친다.
 */
@Composable
internal fun BottomSheetSurface(
    state: ModalLayerState,
    dragInput: SheetDragInput,
    paneTitle: String,
    onClose: () -> Unit,
    showHandle: Boolean,
    showCloseButton: Boolean,
    snapPoints: List<PushlogSheetSnapPoint>?,
    fadeFromIndex: Int,
    cornerRadius: Dp,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    handleTouchBottom: Dp? = null,
) {
    val drag = dragInput.drag
    val shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    Box(
        Modifier
            .sheetPlacement(WindowInsets.safeDrawing, WindowInsets.ime, snapPoints, fadeFromIndex, drag::onMeasured)
            // 좌우와 위쪽은 이미 피했다. 내용이 안전 영역 여백을 스스로 줘도 두 번 들어가지 않게 한다.
            .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            // 아래 층은 끄는 동안 움직인다. 그 안에 달면 손가락 좌표가 시트를 따라 움직인다.
            .then(dragInput.surfaceModifier())
            .graphicsLayer { translationY = drag.offset + (1f - state.progress) * (size.height - drag.offset) }
            .then(modifier)
            .sheetExpandKeys(drag)
            .overlayPane(state, paneTitle, onClose)
            .sheetReveal(drag, WindowInsets.navigationBars)
            // 손잡이의 터치 영역이 시트 위로 나가므로 여기서는 자르지 않는다.
            .background(PushlogTheme.color.bg.layerFloating, shape),
    ) {
        BottomSheetColumn(
            ime = WindowInsets.ime.only(WindowInsetsSides.Bottom),
            navigationBar = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
            header = header,
            body = body,
            footer = footer,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (snapPoints != null) Modifier.fillMaxHeight() else Modifier)
                    .clip(shape)
                    // 묶지 않으면 스크린 리더가 제목과 같은 높이에 있는 닫기 버튼을 본문보다 먼저 읽는다.
                    .semantics { isTraversalGroup = true },
        )
        if (showHandle) {
            BottomSheetHandle(
                drag = drag,
                onDismiss = { state.request(onClose) },
                dragModifier = dragInput.dragModifier(),
                modifier = Modifier.align(Alignment.TopCenter),
                touchBottom = handleTouchBottom,
            )
        }
        if (showCloseButton) {
            BottomSheetCloseButton(
                onClick = { state.request(onClose) },
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = PushlogTheme.dimension.x6, end = PushlogTheme.dimension.x4),
            )
        }
    }
}

@Composable
internal fun BottomSheetBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,
    content: @Composable ColumnScope.() -> Unit,
) {
    OverlayBody(
        padding = padding,
        scrollableState = scrollableState,
        fogHeight = PushlogTheme.dimension.x5,
        fogColor = PushlogTheme.color.bg.layerFloating,
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

@Composable
internal fun BottomSheetFooter(content: @Composable ColumnScope.() -> Unit) {
    val dimension = PushlogTheme.dimension
    val gutter = dimension.spacingX.globalGutter
    Column(
        Modifier.fillMaxWidth().padding(start = gutter, top = dimension.x3, end = gutter, bottom = dimension.x4),
        content = content,
    )
}

/**
 * 창 전체를 차지하고 시트를 아래쪽에, 좌우는 [safeArea] 안에서 가운데에 놓는다.
 * 창이 뜬 첫 조합에서는 inset이 모두 0이라 배치 단계에서 읽는다.
 * [onMeasured]에는 시트의 높이, 그 가운데 키보드에 가리지 않은 높이, 자리들, 키보드가 있는지를 넘긴다.
 */
private fun Modifier.sheetPlacement(
    safeArea: WindowInsets,
    ime: WindowInsets,
    snapPoints: List<PushlogSheetSnapPoint>?,
    fadeFromIndex: Int,
    onMeasured: (height: Float, visibleHeight: Float, snaps: SheetSnaps, isKeyboardVisible: Boolean) -> Unit,
): Modifier =
    layout { measurable, constraints ->
        val left = safeArea.getLeft(this, layoutDirection)
        val safeWidth = (constraints.maxWidth - left - safeArea.getRight(this, layoutDirection)).coerceAtLeast(0)
        val width = minOf(MaxWidth.roundToPx(), safeWidth)
        val imeBottom = ime.getBottom(this)
        val windowHeight = constraints.maxHeight
        val topInset = safeArea.getTop(this)
        val snapHeights = snapPoints?.map { snapHeight(it, windowHeight, sheetMaxHeight(windowHeight, topInset, imeBottom = 0), this) }
        val sheetConstraints =
            if (snapHeights == null) {
                val maxHeight = sheetMaxHeight(windowHeight, topInset, imeBottom).coerceAtLeast(0)
                Constraints(minWidth = width, maxWidth = width, maxHeight = maxHeight)
            } else {
                Constraints.fixed(width, snapSheetHeight(snapHeights.max(), windowHeight, topInset, imeBottom).coerceAtLeast(0))
            }
        val placeable = measurable.measure(sheetConstraints)
        val snaps = if (snapHeights == null) SheetSnaps(listOf(0f)) else sheetSnaps(snapHeights, placeable.height, fadeFromIndex)
        onMeasured(placeable.height.toFloat(), (placeable.height - imeBottom).coerceAtLeast(0).toFloat(), snaps, imeBottom > 0)
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(left + (safeWidth - width) / 2, constraints.maxHeight - placeable.height)
        }
    }
