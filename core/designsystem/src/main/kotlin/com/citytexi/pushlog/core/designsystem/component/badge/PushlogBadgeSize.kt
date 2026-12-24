package com.citytexi.pushlog.core.designsystem.component.badge

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

enum class PushlogBadgeSize {
    LARGE,
    MEDIUM,
    ;

    @Composable
    internal fun metrics(): BadgeMetrics {
        val dimension = PushlogTheme.dimension
        val radius = PushlogTheme.radius
        return when (this) {
            LARGE -> BadgeMetrics(dimension.x6, dimension.x2, dimension.x1, dimension.x3Half, RoundedCornerShape(radius.r1Half))
            MEDIUM -> BadgeMetrics(dimension.x5, dimension.x1Half, dimension.x0Half, dimension.x3, RoundedCornerShape(radius.r1))
        }
    }

    @Composable
    internal fun labelStyle(variant: PushlogBadgeVariant): TextStyle {
        val typography = PushlogTheme.typography
        return when (this) {
            LARGE ->
                when (variant) {
                    PushlogBadgeVariant.WEAK -> typography.t2Medium
                    PushlogBadgeVariant.SOLID, PushlogBadgeVariant.OUTLINE -> typography.t2Bold
                }
            MEDIUM ->
                when (variant) {
                    PushlogBadgeVariant.WEAK -> typography.t1Medium
                    PushlogBadgeVariant.SOLID, PushlogBadgeVariant.OUTLINE -> typography.t1Bold
                }
        }
    }
}
