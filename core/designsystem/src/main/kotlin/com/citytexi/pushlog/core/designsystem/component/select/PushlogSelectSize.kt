package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED select-item.yaml: LARGE 항목의 앞 아이콘. 같은 크기의 간격 토큰이 없다.
private val LargeItemPrefixIconSize = 22.dp

/** select의 크기. SEED는 [MEDIUM]을 데스크톱용으로 적는다. */
enum class PushlogSelectSize {
    LARGE,
    MEDIUM,
    ;

    @Composable
    internal fun metrics(): SelectMetrics {
        val dimension = PushlogTheme.dimension
        val radius = PushlogTheme.radius
        val typography = PushlogTheme.typography
        return when (this) {
            LARGE ->
                SelectMetrics(
                    minHeight = dimension.x13,
                    paddingX = dimension.x4,
                    gap = dimension.x2Half,
                    cornerRadius = radius.r3,
                    textStyle = typography.t5Regular,
                    iconSize = dimension.x5,
                    groupLabelPaddingY = dimension.x2Half,
                    groupLabelStyle = typography.t4Medium,
                    itemPaddingY = dimension.x3,
                    itemGap = dimension.x3,
                    itemPrefixIconSize = LargeItemPrefixIconSize,
                    itemLabelStyle = typography.t5Regular,
                    itemDescriptionStyle = typography.t3Regular,
                    checkSize = dimension.x3Half,
                )
            MEDIUM ->
                SelectMetrics(
                    minHeight = dimension.x10,
                    paddingX = dimension.x3Half,
                    gap = dimension.x2,
                    cornerRadius = radius.r2,
                    textStyle = typography.t4Regular,
                    iconSize = dimension.x4,
                    groupLabelPaddingY = dimension.x2,
                    groupLabelStyle = typography.t3Regular,
                    itemPaddingY = dimension.x2Half,
                    itemGap = dimension.x2,
                    itemPrefixIconSize = dimension.x4Half,
                    itemLabelStyle = typography.t4Regular,
                    itemDescriptionStyle = typography.t2Regular,
                    checkSize = dimension.x3,
                )
        }
    }
}
