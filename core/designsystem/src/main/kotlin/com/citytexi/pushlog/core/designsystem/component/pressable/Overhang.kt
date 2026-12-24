package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset

/**
 * 사방으로 [overhang]만큼 걸치게 놓는다. 부모에는 그만큼 작게 알려 그리는 위치는 그대로이고 판정 영역만 이웃 위로 겹친다.
 * 뒤에 판정 영역 크기를 준다.
 */
internal fun Modifier.overhang(overhang: Dp): Modifier = overhang(horizontal = overhang, vertical = overhang)

/** 좌우로 [horizontal], 위아래로 [vertical]만큼 걸치게 놓는다. */
internal fun Modifier.overhang(
    horizontal: Dp,
    vertical: Dp,
): Modifier =
    if (horizontal.value <= 0f && vertical.value <= 0f) {
        this
    } else {
        layout { measurable, constraints ->
            val extraX = horizontal.roundToPx().coerceAtLeast(0)
            val extraY = vertical.roundToPx().coerceAtLeast(0)
            val placeable = measurable.measure(constraints.offset(horizontal = extraX * 2, vertical = extraY * 2))
            val width = (placeable.width - extraX * 2).coerceAtLeast(0)
            val height = (placeable.height - extraY * 2).coerceAtLeast(0)
            layout(width, height) { placeable.place(-extraX, -extraY) }
        }
    }
