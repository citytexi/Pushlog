package com.citytexi.pushlog.core.designsystem.component.badge

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette

enum class PushlogBadgeTone {
    NEUTRAL,
    BRAND,
    INFORMATIVE,
    POSITIVE,
    WARNING,
    CRITICAL,
    ;

    @Composable
    internal fun surfaceColor(variant: PushlogBadgeVariant): Color =
        when (variant) {
            PushlogBadgeVariant.SOLID -> solidSurfaceColor()
            PushlogBadgeVariant.OUTLINE -> Color.Transparent
            PushlogBadgeVariant.WEAK -> weakSurfaceColor()
        }

    @Composable
    internal fun contentColor(variant: PushlogBadgeVariant): Color =
        when (variant) {
            PushlogBadgeVariant.SOLID -> solidContentColor()
            PushlogBadgeVariant.OUTLINE -> outlineContentColor()
            PushlogBadgeVariant.WEAK -> weakContentColor()
        }

    @Composable
    internal fun borderColor(variant: PushlogBadgeVariant): Color =
        when (variant) {
            PushlogBadgeVariant.OUTLINE -> outlineBorderColor()
            PushlogBadgeVariant.SOLID, PushlogBadgeVariant.WEAK -> Color.Transparent
        }

    @Composable
    private fun solidSurfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            // SEED badge.yaml은 여기서만 팔레트를 바로 쓴다. bg.neutralSolidMuted는 다크 값이 다르다.
            NEUTRAL -> pushlogThemedColor(LightPalette.gray800, DarkPalette.gray800)
            BRAND -> bg.brandSolid
            INFORMATIVE -> bg.informativeSolid
            POSITIVE -> bg.positiveSolid
            WARNING -> bg.warningSolid
            CRITICAL -> bg.criticalSolid
        }
    }

    @Composable
    private fun weakSurfaceColor(): Color {
        val bg = PushlogTheme.color.bg
        return when (this) {
            NEUTRAL -> bg.neutralWeak
            BRAND -> bg.brandWeak
            INFORMATIVE -> bg.informativeWeak
            POSITIVE -> bg.positiveWeak
            WARNING -> bg.warningWeak
            CRITICAL -> bg.criticalWeak
        }
    }

    @Composable
    private fun solidContentColor(): Color {
        val fg = PushlogTheme.color.fg
        return when (this) {
            NEUTRAL -> fg.onNeutralSolid
            BRAND -> fg.onBrandSolid
            INFORMATIVE -> fg.onInformativeSolid
            POSITIVE -> fg.onPositiveSolid
            WARNING -> fg.onWarningSolid
            CRITICAL -> fg.onCriticalSolid
        }
    }

    @Composable
    private fun outlineContentColor(): Color {
        val fg = PushlogTheme.color.fg
        return when (this) {
            NEUTRAL -> fg.neutralMuted
            BRAND -> fg.brand
            INFORMATIVE -> fg.informative
            POSITIVE -> fg.positive
            WARNING -> fg.warning
            CRITICAL -> fg.critical
        }
    }

    @Composable
    private fun weakContentColor(): Color {
        val fg = PushlogTheme.color.fg
        return when (this) {
            NEUTRAL -> fg.neutralMuted
            BRAND -> fg.brandContrast
            INFORMATIVE -> fg.informativeContrast
            POSITIVE -> fg.positiveContrast
            WARNING -> fg.warningContrast
            CRITICAL -> fg.criticalContrast
        }
    }

    @Composable
    private fun outlineBorderColor(): Color {
        val stroke = PushlogTheme.color.stroke
        return when (this) {
            NEUTRAL -> stroke.neutralWeak
            BRAND -> stroke.brandWeak
            INFORMATIVE -> stroke.informativeWeak
            POSITIVE -> stroke.positiveWeak
            WARNING -> stroke.warningWeak
            CRITICAL -> stroke.criticalWeak
        }
    }
}
