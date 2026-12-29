package com.citytexi.pushlog.core.designsystem.component.icon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// 경로는 @karrotmarket/react-monochrome-icon 1.35.0(Apache-2.0)의 IconChevronDownSmallLine에서 옮겼다.
// 24x24 viewBox 기준의 채운 모양이다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
private const val CHEVRON_DOWN_SMALL_LINE_PATH =
    "M 6.294 9.291 C 6.686 8.902 7.319 8.903 7.709 9.294 L 11.985 13.588 L 16.297 9.326 " +
        "C 16.69 8.937 17.323 8.941 17.711 9.334 C 18.099 9.726 18.096 10.36 17.703 10.748 L 12.682 15.711 " +
        "C 12.291 16.098 11.659 16.096 11.271 15.706 L 6.291 10.706 C 5.902 10.314 5.903 9.681 6.294 9.291 Z"

private const val VIEWBOX = 24f

private val ChevronDownSmallLinePath =
    PathParser().parsePathString(CHEVRON_DOWN_SMALL_LINE_PATH).toPath().apply { fillType = PathFillType.EvenOdd }

/** 그리는 영역을 24x24 viewBox로 보고 아래를 향하는 작은 꺾쇠를 그린다. */
internal fun DrawScope.drawChevronDownSmallLineIcon(color: Color) {
    scale(size.width / VIEWBOX, size.height / VIEWBOX, pivot = Offset.Zero) { drawPath(ChevronDownSmallLinePath, color) }
}
