package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

// 경로는 @karrotmarket/react-monochrome-icon 1.35.0(Apache-2.0)의 IconMinusLine, IconPlusLine,
// IconTrashcanLine에서 옮겼다. 24x24 viewBox 기준의 채운 모양이다. 출처 고지는 licenses/seed-design-NOTICE에 있다.
private const val MINUS_PATH =
    "M 4 13 H 20 C 20.55 13 21 12.55 21 12 C 21 11.45 20.55 11 20 11 H 4 C 3.45 11 3 11.45 3 12 " +
        "C 3 12.55 3.45 13 4 13 Z"

private const val PLUS_PATH =
    "M 4 13 H 11 V 20 C 11 20.55 11.45 21 12 21 C 12.55 21 13 20.55 13 20 V 13 H 20 " +
        "C 20.55 13 21 12.55 21 12 C 21 11.45 20.55 11 20 11 H 13 V 4 C 13 3.45 12.55 3 12 3 " +
        "C 11.45 3 11 3.45 11 4 V 11 H 4 C 3.45 11 3 11.45 3 12 C 3 12.55 3.45 13 4 13 Z"

private const val TRASHCAN_LEFT_BAR_PATH =
    "M 10.555 10.488 C 10.555 9.936 10.107 9.488 9.555 9.488 C 9.002 9.488 8.555 9.936 8.555 10.488 " +
        "V 16.488 C 8.555 17.041 9.002 17.488 9.555 17.488 C 10.107 17.488 10.555 17.041 10.555 16.488 " +
        "V 10.488 Z"

private const val TRASHCAN_RIGHT_BAR_PATH =
    "M 14.488 9.488 C 15.041 9.488 15.488 9.936 15.488 10.488 V 16.488 C 15.488 17.041 15.041 17.488 14.488 17.488 " +
        "C 13.936 17.488 13.488 17.041 13.488 16.488 V 10.488 C 13.488 9.936 13.936 9.488 14.488 9.488 Z"

private const val TRASHCAN_BODY_PATH =
    "M 7.546 4.5 L 8.112 2.919 C 8.525 1.768 9.615 1 10.838 1 H 13.162 C 14.385 1 15.475 1.768 15.888 2.919 " +
        "L 16.454 4.5 H 21.027 C 21.58 4.5 22.027 4.948 22.027 5.5 C 22.027 6.052 21.58 6.5 21.027 6.5 " +
        "H 20.725 L 20.012 19.647 C 19.95 20.789 19.209 21.853 18.03 22.19 " +
        "C 14.274 23.262 9.907 23.279 6.038 22.188 C 4.854 21.854 4.104 20.788 4.042 19.638 L 3.33 6.5 " +
        "H 3.027 C 2.475 6.5 2.027 6.052 2.027 5.5 C 2.027 4.948 2.475 4.5 3.027 4.5 H 7.546 Z " +
        "M 9.995 3.593 C 10.123 3.237 10.46 3 10.838 3 H 13.162 C 13.54 3 13.877 3.237 14.005 3.593 " +
        "L 14.33 4.5 H 9.67 L 9.995 3.593 Z " +
        "M 6.039 19.53 L 5.333 6.5 H 18.722 L 18.015 19.539 C 17.995 19.913 17.762 20.186 17.481 20.267 " +
        "C 14.084 21.236 10.095 21.254 6.581 20.263 C 6.295 20.182 6.06 19.905 6.039 19.53 Z"

private const val VIEWBOX = 24f

private val MinusPath = PathParser().parsePathString(MINUS_PATH).toPath()
private val PlusPath = PathParser().parsePathString(PLUS_PATH).toPath()
private val TrashcanLeftBarPath = PathParser().parsePathString(TRASHCAN_LEFT_BAR_PATH).toPath()
private val TrashcanRightBarPath = PathParser().parsePathString(TRASHCAN_RIGHT_BAR_PATH).toPath()

// 통 몸통 안쪽을 구멍으로 뚫는 모양이라 EvenOdd로 채운다.
private val TrashcanBodyPath =
    PathParser().parsePathString(TRASHCAN_BODY_PATH).toPath().apply { fillType = PathFillType.EvenOdd }

/** 그리는 영역을 24x24 viewBox로 보고 빼기 아이콘을 채워 그린다. */
internal fun DrawScope.drawMinusIcon(color: Color) {
    scale(size.width / VIEWBOX, pivot = Offset.Zero) { drawPath(MinusPath, color) }
}

/** 그리는 영역을 24x24 viewBox로 보고 더하기 아이콘을 채워 그린다. */
internal fun DrawScope.drawPlusIcon(color: Color) {
    scale(size.width / VIEWBOX, pivot = Offset.Zero) { drawPath(PlusPath, color) }
}

/** 그리는 영역을 24x24 viewBox로 보고 휴지통 아이콘을 채워 그린다. */
internal fun DrawScope.drawTrashcanIcon(color: Color) {
    scale(size.width / VIEWBOX, pivot = Offset.Zero) {
        drawPath(TrashcanLeftBarPath, color)
        drawPath(TrashcanRightBarPath, color)
        drawPath(TrashcanBodyPath, color)
    }
}
