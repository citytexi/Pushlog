package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette

/** 막대 바탕(`bg.neutralSolid`) 위에 얹는 버튼과 아이콘의 색. */
@Immutable
internal class SnackbarAccentColors(
    val action: Color,
    val positive: Color,
    val critical: Color,
)

// SEED의 버튼 색은 fg.brand지만 forest는 bg.neutralSolid 위에서 4.5:1이 안 되어 더 밝은 단계를 쓴다.
internal val LightSnackbarAccentColors =
    SnackbarAccentColors(
        action = LightPalette.forest500,
        positive = LightPalette.green600,
        critical = LightPalette.red600,
    )

internal val DarkSnackbarAccentColors =
    SnackbarAccentColors(
        action = DarkPalette.forest400,
        positive = DarkPalette.green600,
        critical = DarkPalette.red600,
    )

@Composable
internal fun themedSnackbarAccentColors(): SnackbarAccentColors {
    val light = LightSnackbarAccentColors
    val dark = DarkSnackbarAccentColors
    return SnackbarAccentColors(
        action = pushlogThemedColor(light.action, dark.action),
        positive = pushlogThemedColor(light.positive, dark.positive),
        critical = pushlogThemedColor(light.critical, dark.critical),
    )
}
