package com.citytexi.pushlog.core.designsystem.component.skeleton

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogGradient

/** skeleton의 색 계열. */
enum class PushlogSkeletonTone {
    NEUTRAL,
    MAGIC,
    ;

    @Composable
    internal fun baseColor(): Color =
        when (this) {
            // bg.neutralWeak는 다크에서 gray300이라 SEED의 gray200과 다르다.
            NEUTRAL -> pushlogThemedColor(LightPalette.gray200, DarkPalette.gray200)
            MAGIC -> PushlogTheme.color.bg.magicWeak
        }

    @Composable
    internal fun shimmer(): PushlogGradient =
        when (this) {
            NEUTRAL -> PushlogTheme.color.gradient.shimmerNeutral
            MAGIC -> PushlogTheme.color.gradient.shimmerMagic
        }
}
