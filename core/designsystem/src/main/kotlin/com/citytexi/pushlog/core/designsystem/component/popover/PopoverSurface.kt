package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayBody
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.shadow.pushlogShadow

/**
 * popover의 겉면. [onClose]는 닫기 버튼과 접근성 닫기 동작이 부른다.
 * 한 번에 하나만 가도록 [ModalLayerState.request]를 거친다.
 */
@Composable
internal fun PopoverSurface(
    state: ModalLayerState,
    paneTitle: String,
    onClose: () -> Unit,
    showCloseButton: Boolean,
    hasTitle: Boolean,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PushlogTheme.radius.r5)
    Box(
        modifier
            .overlayPane(state, paneTitle, onClose)
            .pushlogShadow(PushlogTheme.shadow.s3, shape)
            .background(PushlogTheme.color.bg.layerFloating, shape)
            // 막지 않으면 빈 곳을 누른 탭이 뒤의 바깥 탭 영역으로 새어 popover가 닫힌다.
            .pushlogTapPositionArea(enabled = true) {},
        propagateMinConstraints = true,
    ) {
        PopoverColumn(
            ime = WindowInsets.ime,
            header = header,
            body = body,
            footer = footer,
            footerPaddingTop = footerPaddingTop(),
            modifier =
                Modifier
                    .clip(shape)
                    // 묶지 않으면 스크린 리더가 제목과 같은 높이에 있는 닫기 버튼을 본문보다 먼저 읽는다.
                    .semantics { isTraversalGroup = true },
        )
        if (showCloseButton) {
            // 겉면이 넘기는 최소 너비를 버튼이 받지 않게 한 겹 둔다.
            Box(Modifier.matchParentSize()) {
                PopoverCloseButton(
                    onClick = { state.request(onClose) },
                    bodyStartsBelowIcon = !hasTitle,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

@Composable
internal fun PopoverBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,
    hasHeader: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fogHeight = PushlogTheme.dimension.x12
    OverlayBody(
        padding = padding,
        scrollableState = scrollableState,
        fogHeight = fogHeight,
        fogColor = PushlogTheme.color.bg.layerFloating,
        overflowPadding = fogHeight,
        dividerColor = if (hasHeader) PushlogTheme.color.stroke.neutralMuted else null,
        content = content,
    )
}

@Composable
internal fun PopoverFooter(content: @Composable ColumnScope.() -> Unit) {
    val dimension = PushlogTheme.dimension
    Column(
        Modifier.padding(start = dimension.x6, top = footerPaddingTop(), end = dimension.x6, bottom = dimension.x6),
        content = content,
    )
}

@Composable
@ReadOnlyComposable
private fun footerPaddingTop(): Dp = PushlogTheme.dimension.x4
