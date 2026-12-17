package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 휠 피커 묶음. [content]에 [PushlogWheelPickerColumn]을 늘어놓으면 열이 폭을 고르게 나눠 갖는다.
 * 묶음이 배경, 가운데 선택 띠, 위아래 안개를 그리고 열은 글자만 그린다.
 * 묶음 안에서는 시스템 글자 크기 설정을 무시한다(항목 높이가 고정이라 글자가 커지면 잘린다). 큰 글자 사용자에게는 TalkBack 값 문구로 보완한다.
 * [enabled]·[readOnly]는 열의 기본값이고, 열 인자가 덮어쓴다.
 */
@Composable
fun PushlogWheelPicker(
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: PushlogWheelPickerSize = PushlogWheelPickerSize.MEDIUM,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val metrics = size.metrics()
    val density = LocalDensity.current
    val group = remember(size, enabled, readOnly) { WheelPickerGroupState(size, enabled, readOnly) }
    val colors = PushlogTheme.color
    val band = colors.bg.neutralWeak
    val fog = colors.bg.layerFloating
    val insetPx = with(density) { PushlogTheme.dimension.x4.toPx() }
    val radiusPx = with(density) { PushlogTheme.radius.r2.toPx() }
    val itemHeightPx = with(density) { metrics.itemHeight.toPx() }
    val fogHeightPx = with(density) { metrics.fogHeight.toPx() }
    CompositionLocalProvider(
        LocalWheelPickerGroup provides group,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Row(
            modifier
                .height(metrics.height)
                .background(fog)
                .semantics { this.contentDescription = contentDescription }
                .drawWithContent {
                    drawBand(band, insetPx, itemHeightPx, radiusPx)
                    drawContent()
                    drawWheelFog(fog, fogHeightPx)
                },
            content = content,
        )
    }
}

// 선택 띠. 가운데 한 칸 높이, 좌우 [insetPx] 안쪽.
private fun DrawScope.drawBand(
    color: Color,
    insetPx: Float,
    itemHeightPx: Float,
    radiusPx: Float,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(insetPx, (size.height - itemHeightPx) / 2f),
        size = Size(size.width - insetPx * 2f, itemHeightPx),
        cornerRadius = CornerRadius(radiusPx),
    )
}
