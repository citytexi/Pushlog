package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import kotlin.math.roundToInt

/**
 * 열의 글자만 그린다. 띠, 안개, 배경은 묶음이 그린다.
 *
 * [offset]은 칸 단위이고 그리기 단계에서만 읽어야 한다. 중앙 칸 위아래 `보이는 칸 / 2 + 1`개만 그리고,
 * 끝 있는 열([loop]가 false)은 `0..n-1` 밖의 칸을 건너뛴다.
 * 같은 글자를 띠 안쪽에는 [insideColor], 띠 바깥 위아래에는 [outsideColor]로 두 번 그려 띠 경계에서 색이 갈린다.
 * 글자는 열 너비에서 [paddingXPx]씩 뺀 폭 안에서 가로 가운데, 칸 안에서 세로 가운데에 놓는다.
 */
internal fun DrawScope.drawWheelColumn(
    offset: Float,
    n: Int,
    loop: Boolean,
    itemHeightPx: Float,
    layout: (index: Int) -> TextLayoutResult,
    insideColor: Color,
    outsideColor: Color,
    paddingXPx: Float,
) {
    val visible = (size.height / itemHeightPx).toInt()
    val reach = visible / 2 + 1
    val center = offset.roundToInt()
    val bandTop = (size.height - itemHeightPx) / 2f
    val bandBottom = bandTop + itemHeightPx
    val innerWidth = size.width - paddingXPx * 2f
    for (cell in (center - reach)..(center + reach)) {
        if (!loop && cell !in 0 until n) continue
        val text = layout(wheelIndex(cell, n))
        val cellTop = bandTop + (cell - offset) * itemHeightPx
        val topLeft =
            Offset(
                x = paddingXPx + (innerWidth - text.size.width) / 2f,
                y = cellTop + (itemHeightPx - text.size.height) / 2f,
            )
        clipRect(top = bandTop, bottom = bandBottom) {
            drawText(text, color = insideColor, topLeft = topLeft)
        }
        clipRect(top = 0f, bottom = bandTop) {
            drawText(text, color = outsideColor, topLeft = topLeft)
        }
        clipRect(top = bandBottom, bottom = size.height) {
            drawText(text, color = outsideColor, topLeft = topLeft)
        }
    }
}

/** 위·아래 가장자리에서 [color]가 투명으로 옅어지는 세로 그라데이션을 그린다. */
internal fun DrawScope.drawWheelFog(
    color: Color,
    fogHeightPx: Float,
) {
    val clear = color.copy(alpha = 0f)
    drawRect(
        brush = Brush.verticalGradient(0f to color, 1f to clear, startY = 0f, endY = fogHeightPx),
        size =
            androidx.compose.ui.geometry
                .Size(size.width, fogHeightPx),
    )
    val bottomTop = size.height - fogHeightPx
    drawRect(
        brush = Brush.verticalGradient(0f to clear, 1f to color, startY = bottomTop, endY = size.height),
        topLeft = Offset(0f, bottomTop),
        size =
            androidx.compose.ui.geometry
                .Size(size.width, fogHeightPx),
    )
}
