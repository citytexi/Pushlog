package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.shadow.pushlogShadow

/** 목록 오버레이의 겉면. 접근성 닫기 동작이 [onDismiss]를 부르고, [ModalLayerState.request]를 거쳐 한 번만 간다. */
@Composable
internal fun OverlayListPanel(
    state: ModalLayerState,
    paneTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(PushlogTheme.radius.r5)
    Box(
        modifier
            .overlayPane(state, paneTitle, onDismiss)
            // 배경보다 먼저 걸어야 그림자가 배경 뒤에 그려진다.
            .pushlogShadow(PushlogTheme.shadow.s3, shape)
            .background(PushlogTheme.color.bg.layerFloating, shape)
            // 막지 않으면 빈 곳을 누른 탭이 뒤의 바깥 탭 영역으로 새어 목록이 닫힌다.
            .pushlogTapPositionArea(enabled = true) {},
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                // 자르지 않으면 안의 줄이 둥근 모서리 밖으로 나온다.
                .clip(shape)
                .semantics { isTraversalGroup = true },
            propagateMinConstraints = true,
        ) { content() }
    }
}
