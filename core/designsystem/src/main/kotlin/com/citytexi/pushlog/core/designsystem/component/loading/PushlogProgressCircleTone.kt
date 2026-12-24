package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette

/** 진행 원의 색 계열. */
enum class PushlogProgressCircleTone {
    NEUTRAL,
    BRAND,

    /** 테마와 무관한 흰색. 어두운 배경 위에 쓴다. */
    STATIC_WHITE,
    ;

    @Composable
    internal fun trackColor(): Color =
        when (this) {
            NEUTRAL -> pushlogThemedColor(LightPalette.gray200, DarkPalette.gray200)
            BRAND -> pushlogThemedColor(LightPalette.forest200, DarkPalette.forest200)
            STATIC_WHITE -> pushlogThemedColor(LightPalette.staticWhiteAlpha300, DarkPalette.staticWhiteAlpha300)
        }

    @Composable
    internal fun rangeColor(): Color =
        when (this) {
            NEUTRAL -> pushlogThemedColor(LightPalette.gray500, DarkPalette.gray500)
            BRAND -> PushlogTheme.color.bg.brandSolid
            STATIC_WHITE -> pushlogThemedColor(LightPalette.staticWhite, DarkPalette.staticWhite)
        }
}
