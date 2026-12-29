package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/** 앞쪽은 트리거, `groupLabel`부터는 목록의 값이다. [iconSize]는 트리거의 앞 아이콘과 화살표다. */
internal class SelectMetrics(
    val minHeight: Dp,
    val paddingX: Dp,
    val gap: Dp,
    val cornerRadius: Dp,
    val textStyle: TextStyle,
    val iconSize: Dp,
    val groupLabelPaddingY: Dp,
    val groupLabelStyle: TextStyle,
    val itemPaddingY: Dp,
    val itemGap: Dp,
    val itemPrefixIconSize: Dp,
    val itemLabelStyle: TextStyle,
    val itemDescriptionStyle: TextStyle,
    val checkSize: Dp,
)
