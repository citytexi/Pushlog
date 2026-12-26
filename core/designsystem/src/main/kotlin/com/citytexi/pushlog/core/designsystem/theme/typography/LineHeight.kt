package com.citytexi.pushlog.core.designsystem.theme.typography

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp

// 글자 한 줄 높이를 잴 때 쓰는 글자.
private const val LINE_PROBE = "가"

/** 큰 글꼴 배율은 비선형이라 줄 높이 sp를 dp로 바꾸면 실제 줄과 어긋난다. 한 줄을 재서 쓴다. */
@Composable
internal fun rememberLineHeight(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, style, density) {
        with(density) {
            measurer
                .measure(LINE_PROBE, style)
                .size.height
                .toDp()
        }
    }
}
