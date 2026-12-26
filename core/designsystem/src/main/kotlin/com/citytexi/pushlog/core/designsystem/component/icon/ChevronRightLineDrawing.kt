package com.citytexi.pushlog.core.designsystem.component.icon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.LayoutDirection

// 경로는 @karrotmarket/react-monochrome-icon 1.35.0(Apache-2.0)의 IconChevronRightLine에서 옮겼다.
// 24x24 viewBox 기준의 채운 모양이다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
private const val CHEVRON_RIGHT_LINE_PATH =
    "M 8.276 2.761 C 7.895 3.16 7.91 3.793 8.31 4.174 L 16.55 12.022 L 8.31 19.869 " +
        "C 7.91 20.25 7.895 20.883 8.276 21.283 C 8.657 21.683 9.29 21.698 9.69 21.317 L 18.69 12.746 " +
        "C 18.888 12.558 19 12.296 19 12.022 C 19 11.749 18.888 11.487 18.69 11.298 L 9.69 2.726 " +
        "C 9.29 2.345 8.657 2.361 8.276 2.761 Z"

private const val VIEWBOX = 24f

private val ChevronRightLinePath =
    PathParser().parsePathString(CHEVRON_RIGHT_LINE_PATH).toPath().apply { fillType = PathFillType.EvenOdd }

/** 그리는 영역을 24x24 viewBox로 보고 읽는 방향의 끝을 향하는 꺾쇠를 그린다. RTL에서는 좌우를 뒤집는다. */
internal fun DrawScope.drawChevronRightLineIcon(color: Color) {
    val direction = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    scale(direction, 1f) {
        scale(size.width / VIEWBOX, size.height / VIEWBOX, pivot = Offset.Zero) { drawPath(ChevronRightLinePath, color) }
    }
}
