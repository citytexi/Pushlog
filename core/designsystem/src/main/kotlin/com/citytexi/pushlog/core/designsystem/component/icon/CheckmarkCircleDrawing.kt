package com.citytexi.pushlog.core.designsystem.component.icon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// 경로는 @karrotmarket/react-monochrome-icon 1.35.0(Apache-2.0)의 IconCheckmarkCircleFill에서 옮겼다.
// 24x24 viewBox 기준의 채운 모양이다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
private const val CHECKMARK_PATH =
    "M 1 12 C 1 5.925 5.925 1 12 1 C 18.075 1 23 5.925 23 12 C 23 18.075 18.075 23 12 23 " +
        "C 5.925 23 1 18.075 1 12 Z M 16.786 9.619 C 17.127 9.185 17.053 8.556 16.619 8.214 " +
        "C 16.185 7.873 15.556 7.947 15.214 8.381 L 10.953 13.793 L 8.722 11.466 " +
        "C 8.34 11.067 7.707 11.054 7.308 11.436 C 6.909 11.818 6.896 12.451 7.278 12.85 " +
        "L 10.305 16.008 C 10.505 16.217 10.787 16.329 11.076 16.315 " +
        "C 11.365 16.301 11.634 16.162 11.813 15.934 L 16.786 9.619 Z"

private const val VIEWBOX = 24f

// 원 안의 체크를 구멍으로 뚫는 모양이라 EvenOdd로 채운다.
private val CheckmarkCirclePath =
    PathParser().parsePathString(CHECKMARK_PATH).toPath().apply { fillType = PathFillType.EvenOdd }

/** 그리는 영역을 24x24 viewBox로 보고 체크 원을 채워 그린다. */
internal fun DrawScope.drawCheckmarkCircleIcon(color: Color) {
    scale(size.width / VIEWBOX, size.height / VIEWBOX, pivot = Offset.Zero) { drawPath(CheckmarkCirclePath, color) }
}
