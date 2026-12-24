package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class PushlogGradientColors(
    val shimmerNeutral: PushlogGradient,
    val shimmerMagic: PushlogGradient,
)

private const val SHIMMER_MIDDLE_START = 0.46f
private const val SHIMMER_MIDDLE_END = 0.54f

/** 값 출처는 SEED `packages/rootage/gradient.yaml`. */
internal val LightPushlogGradientColors =
    PushlogGradientColors(
        shimmerNeutral = shimmer(Color(0xABFFFFFF)),
        shimmerMagic = shimmer(Color(0xCCFFF9F5)),
    )

internal val DarkPushlogGradientColors =
    PushlogGradientColors(
        shimmerNeutral = shimmer(Color(0x1AFFFFFF)),
        shimmerMagic = shimmer(Color(0x1AFFF9F5)),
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
