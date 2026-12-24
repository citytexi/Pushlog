package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** WCAG 대비. 두 색의 순서는 상관없다. */
internal fun contrastRatio(
    a: Color,
    b: Color,
): Double {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}
