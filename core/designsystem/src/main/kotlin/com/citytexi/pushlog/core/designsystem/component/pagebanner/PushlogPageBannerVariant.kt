package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import com.citytexi.pushlog.core.designsystem.component.pressable.PressableGradient
import com.citytexi.pushlog.core.designsystem.component.pressable.focusRingExtent
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.toBrush

// SEED recipe page-banner.ts의 linear-gradient(88deg, …).
private const val GRADIENT_ANGLE = 88f

/** 톤과 배경의 진하기를 합친 값. SEED가 쓰지 않는 [MAGIC]의 진한 배경은 고를 수 없다. */
enum class PushlogPageBannerVariant {
    NEUTRAL_WEAK,
    NEUTRAL_SOLID,
    INFORMATIVE_WEAK,
    INFORMATIVE_SOLID,
    POSITIVE_WEAK,
    POSITIVE_SOLID,
    WARNING_WEAK,
    WARNING_SOLID,
    CRITICAL_WEAK,
    CRITICAL_SOLID,
    MAGIC,
    ;

    /** [gradient]가 있는 variant에서는 투명이다. */
    @Composable
    internal fun surfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            NEUTRAL_WEAK -> bg.neutralWeak
            NEUTRAL_SOLID -> bg.neutralSolid
            INFORMATIVE_WEAK -> bg.informativeWeak
            INFORMATIVE_SOLID -> bg.informativeSolid
            POSITIVE_WEAK -> bg.positiveWeak
            POSITIVE_SOLID -> bg.positiveSolid
            WARNING_WEAK -> bg.warningWeak
            WARNING_SOLID -> bg.warningSolid
            CRITICAL_WEAK -> bg.criticalWeak
            CRITICAL_SOLID -> bg.criticalSolid
            MAGIC -> bg.transparent
        }
    }

    @Composable
    internal fun pressedSurfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            NEUTRAL_WEAK -> bg.neutralWeakPressed
            NEUTRAL_SOLID -> bg.neutralSolidPressed
            INFORMATIVE_WEAK -> bg.informativeWeakPressed
            INFORMATIVE_SOLID -> bg.informativeSolidPressed
            POSITIVE_WEAK -> bg.positiveWeakPressed
            POSITIVE_SOLID -> bg.positiveSolidPressed
            WARNING_WEAK -> bg.warningWeakPressed
            WARNING_SOLID -> bg.warningSolidPressed
            CRITICAL_WEAK -> bg.criticalWeakPressed
            CRITICAL_SOLID -> bg.criticalSolidPressed
            MAGIC -> bg.transparent
        }
    }

    @Composable
    internal fun contentColor(): Color {
        val fg = PushlogTheme.color.fg
        return when (this) {
            NEUTRAL_WEAK, MAGIC -> fg.neutral
            NEUTRAL_SOLID -> fg.onNeutralSolid
            INFORMATIVE_WEAK -> fg.informativeContrast
            INFORMATIVE_SOLID -> fg.onInformativeSolid
            POSITIVE_WEAK -> fg.positiveContrast
            POSITIVE_SOLID -> fg.onPositiveSolid
            WARNING_WEAK -> fg.warningContrast
            WARNING_SOLID -> fg.onWarningSolid
            CRITICAL_WEAK -> fg.criticalContrast
            CRITICAL_SOLID -> fg.onCriticalSolid
        }
    }

    @Composable
    internal fun gradient(): PressableGradient? {
        val gradient = PushlogTheme.color.gradient
        return when (this) {
            NEUTRAL_WEAK, INFORMATIVE_WEAK, POSITIVE_WEAK, WARNING_WEAK, CRITICAL_WEAK -> null
            NEUTRAL_SOLID, INFORMATIVE_SOLID, POSITIVE_SOLID, WARNING_SOLID, CRITICAL_SOLID -> null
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

    /** 배너 안쪽에 그리는 고리의 색. 진한 배경에서는 `stroke.focusRing`이 배경과 구분되지 않아 글자색을 쓴다. */
    @Composable
    internal fun focusRingColor(): Color =
        when (this) {
            NEUTRAL_SOLID, INFORMATIVE_SOLID, POSITIVE_SOLID, WARNING_SOLID, CRITICAL_SOLID -> contentColor()
            NEUTRAL_WEAK, INFORMATIVE_WEAK, POSITIVE_WEAK, WARNING_WEAK, CRITICAL_WEAK, MAGIC -> Color.Unspecified
        }

    /**
     * 배너 전체를 두르는 고리의 inset. 진한 배경에서는 고리가 글자색이라 화면 바탕과 같은 색일 수 있다.
     * 가장자리에 붙이면 바탕과 이어져 보이지 않으므로 띄워서 양쪽에 배너 배경을 남긴다.
     */
    @Composable
    internal fun rootFocusRingInset(): Dp {
        val dimension = PushlogTheme.dimension
        return when (this) {
            NEUTRAL_SOLID, INFORMATIVE_SOLID, POSITIVE_SOLID, WARNING_SOLID, CRITICAL_SOLID ->
                dimension.focusRingExtent + dimension.x0Half
            NEUTRAL_WEAK, INFORMATIVE_WEAK, POSITIVE_WEAK, WARNING_WEAK, CRITICAL_WEAK, MAGIC -> dimension.focusRingExtent
        }
    }
}
