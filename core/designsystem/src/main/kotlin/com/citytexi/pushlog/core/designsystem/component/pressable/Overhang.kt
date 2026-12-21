package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset

/**
 * 사방으로 [overhang]만큼 걸치게 놓는다. 부모에는 그만큼 작게 알려 그리는 위치는 그대로이고 판정 영역만 이웃 위로 겹친다.
 * 뒤에 판정 영역 크기를 준다.
 */
internal fun Modifier.overhang(overhang: Dp): Modifier =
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
