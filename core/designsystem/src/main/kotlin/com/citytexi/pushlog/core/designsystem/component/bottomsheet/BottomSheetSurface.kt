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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayBody
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED bottom-sheet 정의의 maxWidth. 토큰이 없다.
private val MaxWidth = 480.dp

/**
 * 창 아래쪽 가운데에 놓이는 시트의 겉면. [state]의 진행값만큼 아래로 내려가 있다.
 * [onClose]는 닫기 버튼과 접근성 닫기 동작이 부른다. 한 번에 하나만 가도록 [ModalLayerState.request]를 거친다.
 */
@Composable
internal fun BottomSheetSurface(
    state: ModalLayerState,
    paneTitle: String,
    onClose: () -> Unit,
    showHandle: Boolean,
    showCloseButton: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val radius = PushlogTheme.radius.r6
    val shape = RoundedCornerShape(topStart = radius, topEnd = radius)
    Box(
        Modifier
            .sheetPlacement(safeArea = WindowInsets.safeDrawing, ime = WindowInsets.ime)
            // 좌우와 위쪽은 이미 피했다. 내용이 안전 영역 여백을 스스로 줘도 두 번 들어가지 않게 한다.
            .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .graphicsLayer { translationY = (1f - state.progress) * size.height }
            .then(modifier)
            .overlayPane(state, paneTitle, onClose)
            // 빈 곳을 누른 탭이 뒤의 scrim으로 새면 시트가 닫힌다.
            .pushlogTapPositionArea(enabled = true) {}
            // 손잡이의 터치 영역이 시트 위로 나가므로 여기서는 자르지 않는다.
            .background(PushlogTheme.color.bg.layerFloating, shape),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom))
                // 묶지 않으면 스크린 리더가 제목과 같은 높이에 있는 닫기 버튼을 본문보다 먼저 읽는다.
                .semantics { isTraversalGroup = true },
            content = content,
        )
        if (showHandle) {
            BottomSheetHandle(onDismiss = { state.request(onClose) }, modifier = Modifier.align(Alignment.TopCenter))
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
internal fun ColumnScope.BottomSheetBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,
    content: @Composable ColumnScope.() -> Unit,
) {
    OverlayBody(
        padding = padding,
        scrollableState = scrollableState,
        fogHeight = PushlogTheme.dimension.x5,
        fogColor = PushlogTheme.color.bg.layerFloating,
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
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
 */
private fun Modifier.sheetPlacement(
    safeArea: WindowInsets,
    ime: WindowInsets,
): Modifier =
    layout { measurable, constraints ->
        val left = safeArea.getLeft(this, layoutDirection)
        val safeWidth = (constraints.maxWidth - left - safeArea.getRight(this, layoutDirection)).coerceAtLeast(0)
        val width = minOf(MaxWidth.roundToPx(), safeWidth)
        val maxHeight = sheetMaxHeight(constraints.maxHeight, safeArea.getTop(this), ime.getBottom(this)).coerceAtLeast(0)
        val placeable = measurable.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = maxHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(left + (safeWidth - width) / 2, constraints.maxHeight - placeable.height)
        }
    }
