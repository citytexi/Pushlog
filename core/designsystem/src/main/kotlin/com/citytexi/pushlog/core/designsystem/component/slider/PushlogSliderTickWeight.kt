package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED slider-tick.yaml `weight=thin` 폭 1px. 같은 크기의 토큰이 없다.
private val ThinTickWidth = 1.dp

/** slider 눈금 굵기. */
enum class PushlogSliderTickWeight {
    THIN,
    THICK,
    ;

    @Composable
    internal fun width(): Dp =
        when (this) {
            THIN -> ThinTickWidth
            THICK -> PushlogTheme.dimension.x1
        }
}
