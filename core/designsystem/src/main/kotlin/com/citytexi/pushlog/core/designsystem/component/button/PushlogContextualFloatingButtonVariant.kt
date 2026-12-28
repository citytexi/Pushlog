package com.citytexi.pushlog.core.designsystem.component.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import com.citytexi.pushlog.core.designsystem.theme.color.pushlogThemedColor

enum class PushlogContextualFloatingButtonVariant {
    SOLID,
    LAYER,
    ;

    @Composable
    internal fun surfaceColor(pressed: Boolean): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            SOLID -> if (pressed) bg.neutralSolidPressed else bg.neutralSolid
            LAYER -> if (pressed) bg.layerFloatingPressed else bg.layerFloating
        }
    }

    @Composable
    internal fun contentColor(enabled: Boolean): Color {
        val fg = PushlogTheme.color.fg
        if (!enabled) return fg.disabled
        return when (this) {
            SOLID -> fg.onNeutralSolid
            LAYER -> fg.neutral
        }
    }

    @Composable
    internal fun trackColor(): Color =
        when (this) {
            SOLID -> pushlogThemedColor(LightPalette.gray700, DarkPalette.gray700)
            LAYER -> pushlogThemedColor(LightPalette.gray500, DarkPalette.gray500)
        }
}
