package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.component.loading.PushlogProgressCircle
import com.citytexi.pushlog.core.designsystem.component.pressable.PressScaleScope
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressIndication
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette

/**
 * quantity-picker의 빼기·더하기·삭제 버튼. [metrics]의 height 정사각형으로 그리고 touchSize 정사각형으로 판정한다.
 * 판정 영역이 더 크면 이웃에게는 그리는 크기로 알려 넓어진 영역만 이웃 위로 겹친다.
 * 우선순위는 `enabled = false` > [readOnly] > [loading]이다. 읽기 전용은 활성 색 그대로 포커스만 된다.
 * 눌림 상태를 다른 버튼과 나누지 않도록 interactionSource를 버튼마다 따로 둔다.
 */
@Composable
internal fun QuantityPickerButton(
    icon: QuantityPickerIcon,
    label: String,
    metrics: QuantityPickerMetrics,
    enabled: Boolean,
    readOnly: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val color = PushlogTheme.color
    val shape = RoundedCornerShape(metrics.cornerRadius)
    val showsLoading = loading && enabled && !readOnly
    PushlogPressableSurface(
        color = color.bg.transparent,
        pressedColor = color.bg.transparent,
        shape = shape,
        enabled = enabled,
        onClick = onClick,
        modifier =
            modifier
                .overhang((metrics.touchSize - metrics.height) / 2)
                .size(metrics.touchSize)
                .semantics { contentDescription = label },
        loading = showsLoading,
        readOnly = readOnly,
        scaleScope = PressScaleScope.SELF,
        interactionSource = source,
    ) {
        Box(
            modifier =
                Modifier.size(metrics.height).pushlogPressIndication(
                    interactionSource = source,
                    color = if (showsLoading) color.bg.transparentPressed else color.bg.transparent,
                    pressedColor = color.bg.transparentPressed,
                    shape = shape,
                    enabled = enabled && !readOnly,
                    scale = false,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (showsLoading) {
                PushlogProgressCircle(
                    size = metrics.iconSize,
                    trackColor = pushlogThemedColor(LightPalette.gray500, DarkPalette.gray500),
                    rangeColor = color.fg.neutral,
                )
            } else {
                val iconColor = if (enabled) color.fg.neutral else color.fg.disabled
                Canvas(Modifier.size(metrics.iconSize)) { draw(icon, iconColor) }
            }
        }
    }
}

/**
 * 사방으로 [overhang]만큼 걸치게 놓는다. 부모에는 그만큼 작게 알려 그리는 위치는 그대로이고 판정 영역만 이웃 위로 겹친다.
 * `PushlogInputButton`의 지우기 버튼과 같은 방식이다.
 */
private fun Modifier.overhang(overhang: Dp): Modifier =
    if (overhang.value <= 0f) {
        this
    } else {
        layout { measurable, constraints ->
            val extra = overhang.roundToPx()
            val placeable = measurable.measure(constraints.offset(horizontal = extra * 2, vertical = extra * 2))
            val width = (placeable.width - extra * 2).coerceAtLeast(0)
            val height = (placeable.height - extra * 2).coerceAtLeast(0)
            layout(width, height) { placeable.place(-extra, -extra) }
        }
    }
