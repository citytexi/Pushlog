package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.citytexi.pushlog.core.designsystem.component.pressable.PressableGradient
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.toBrush

// SEED recipe callout.ts의 linear-gradient(88deg, …).
private const val GRADIENT_ANGLE = 88f

enum class PushlogCalloutTone {
    NEUTRAL,
    INFORMATIVE,
    POSITIVE,
    WARNING,
    CRITICAL,

    /** AI를 쓰는 기능을 나타낸다. */
    MAGIC,
    ;

    /** [gradient]가 있는 톤에서는 투명이다. */
    @Composable
    internal fun surfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            NEUTRAL -> bg.neutralWeak
            INFORMATIVE -> bg.informativeWeak
            POSITIVE -> bg.positiveWeak
            WARNING -> bg.warningWeak
            CRITICAL -> bg.criticalWeak
            MAGIC -> bg.transparent
        }
    }

    @Composable
    internal fun pressedSurfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            NEUTRAL -> bg.neutralWeakPressed
            INFORMATIVE -> bg.informativeWeakPressed
            POSITIVE -> bg.positiveWeakPressed
            WARNING -> bg.warningWeakPressed
            CRITICAL -> bg.criticalWeakPressed
            MAGIC -> bg.transparent
        }
    }

    @Composable
    internal fun contentColor(): Color {
        val fg = PushlogTheme.color.fg
        return when (this) {
            NEUTRAL, MAGIC -> fg.neutral
            INFORMATIVE -> fg.informativeContrast
            POSITIVE -> fg.positiveContrast
            WARNING -> fg.warningContrast
            CRITICAL -> fg.criticalContrast
        }
    }

    @Composable
    internal fun gradient(): PressableGradient? {
        val gradient = PushlogTheme.color.gradient
        return when (this) {
            NEUTRAL, INFORMATIVE, POSITIVE, WARNING, CRITICAL -> null
            MAGIC ->
                remember(gradient) {
                    PressableGradient(
                        brush = gradient.glowMagic.toBrush(GRADIENT_ANGLE),
                        pressedBrush = gradient.glowMagicPressed.toBrush(GRADIENT_ANGLE),
                    )
                }
        }
    }

    /** 눌리지 않은 배경. */
    @Composable
    internal fun surfaceBrush(): Brush = gradient()?.brush ?: SolidColor(surfaceColor())
}
