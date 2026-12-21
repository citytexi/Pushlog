package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// 경로는 @karrotmarket/react-monochrome-icon 1.35.0(Apache-2.0)의 IconXmarkLine에서 옮겼다.
// 24x24 viewBox 기준의 채운 모양이다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
private const val XMARK_LINE_PATH =
    "M 20.707 4.707 C 21.098 4.317 21.098 3.683 20.707 3.293 C 20.317 2.902 19.683 2.902 19.293 3.293 " +
        "L 12 10.586 L 4.707 3.293 C 4.317 2.902 3.683 2.902 3.293 3.293 C 2.902 3.683 2.902 4.317 3.293 4.707 " +
        "L 10.586 12 L 3.293 19.293 C 2.902 19.683 2.902 20.317 3.293 20.707 C 3.683 21.098 4.317 21.098 4.707 20.707 " +
        "L 12 13.414 L 19.293 20.707 C 19.683 21.098 20.317 21.098 20.707 20.707 C 21.098 20.317 21.098 19.683 20.707 19.293 " +
        "L 13.414 12 L 20.707 4.707 Z"

private const val VIEWBOX = 24f

private val XmarkLinePath = PathParser().parsePathString(XMARK_LINE_PATH).toPath()

/** 그리는 영역을 24x24 viewBox로 보고 X를 채워 그린다. */
internal fun DrawScope.drawXmarkLineIcon(color: Color) {
    scale(size.width / VIEWBOX, size.height / VIEWBOX, pivot = Offset.Zero) { drawPath(XmarkLinePath, color) }
}
