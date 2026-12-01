package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/** 크기별 값. 버튼은 [height] 정사각형으로 그리고 [touchSize] 정사각형으로 판정한다. */
internal class QuantityPickerMetrics(
    val height: Dp,
    val cornerRadius: Dp,
    val valuePaddingX: Dp,
    val valueTextStyle: TextStyle,
    val iconSize: Dp,
    val touchSize: Dp,
    val dividerHeight: Dp,
)
