package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED quantity-picker-button.yaml 아이콘 크기 16/18/22px. 같은 크기의 토큰이 없다.
private val SmallIconSize = 16.dp
private val MediumIconSize = 18.dp
private val LargeIconSize = 22.dp

// 버튼 판정 영역의 최솟값(2026-11-13 action 스펙 §6.6). small(36dp)만 이보다 작다.
private val MinTouchSize = 40.dp

enum class PushlogQuantityPickerSize {
    SMALL,
    MEDIUM,
    LARGE,
    ;

    @Composable
    internal fun metrics(): QuantityPickerMetrics {
        val dimension = PushlogTheme.dimension
        val radius = PushlogTheme.radius
        val typography = PushlogTheme.typography
        return when (this) {
            SMALL -> sized(dimension.x9, radius.r2, typography.t5Medium, SmallIconSize)
            MEDIUM -> sized(dimension.x10, radius.r2, typography.t5Medium, MediumIconSize)
            LARGE -> sized(dimension.x13, radius.r3, typography.t6Medium, LargeIconSize)
        }
    }

    @Composable
    private fun sized(
        height: Dp,
        cornerRadius: Dp,
        valueTextStyle: TextStyle,
        iconSize: Dp,
    ): QuantityPickerMetrics {
        val dimension = PushlogTheme.dimension
        return QuantityPickerMetrics(
            height = height,
            cornerRadius = cornerRadius,
            valuePaddingX = dimension.x2,
            valueTextStyle = valueTextStyle,
            iconSize = iconSize,
            touchSize = maxOf(height, MinTouchSize),
            dividerHeight = dimension.x4,
        )
    }
}
