package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class PushlogGradientColors(
    val shimmerNeutral: PushlogGradient,
    val shimmerMagic: PushlogGradient,
    val glowMagic: PushlogGradient,
    val glowMagicPressed: PushlogGradient,
)

private const val SHIMMER_MIDDLE_START = 0.46f
private const val SHIMMER_MIDDLE_END = 0.54f
private const val GLOW_MIDDLE = 0.8f

/** 값 출처는 SEED `packages/rootage/gradient.yaml`. */
internal val LightPushlogGradientColors =
    PushlogGradientColors(
        shimmerNeutral = shimmer(Color(0xABFFFFFF)),
        shimmerMagic = shimmer(Color(0xCCFFF9F5)),
        glowMagic = glow(Color(0xFFFEF6F7), Color(0xFFFEF0E7), Color(0xFFF9F7F5)),
        glowMagicPressed = glow(Color(0xFFFBF0F2), Color(0xFFFFE8DB), Color(0xFFF5F2EF)),
    )

internal val DarkPushlogGradientColors =
    PushlogGradientColors(
        shimmerNeutral = shimmer(Color(0x1AFFFFFF)),
        shimmerMagic = shimmer(Color(0x1AFFF9F5)),
        glowMagic = glow(Color(0xFF2D252D), Color(0xFF3A312B), Color(0xFF333232)),
        glowMagicPressed = glow(Color(0xFF3E333E), Color(0xFF51453E), Color(0xFF434242)),
    )

private fun shimmer(middle: Color): PushlogGradient {
    val edge = middle.copy(alpha = 0f)
    return PushlogGradient(
        listOf(
            PushlogGradientStop(0f, edge),
            PushlogGradientStop(SHIMMER_MIDDLE_START, middle),
            PushlogGradientStop(SHIMMER_MIDDLE_END, middle),
            PushlogGradientStop(1f, edge),
        ),
    )
}

private fun glow(
    start: Color,
    middle: Color,
    end: Color,
) = PushlogGradient(
    listOf(
        PushlogGradientStop(0f, start),
        PushlogGradientStop(GLOW_MIDDLE, middle),
        PushlogGradientStop(1f, end),
    ),
)
