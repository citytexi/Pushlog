package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** quantity-picker 버튼 아이콘. */
internal enum class QuantityPickerIcon {
    MINUS,
    PLUS,
    TRASHCAN,
}

/** 그리는 영역 전체에 [icon]을 [color]로 그린다. */
internal fun DrawScope.draw(
    icon: QuantityPickerIcon,
    color: Color,
) {
    when (icon) {
        QuantityPickerIcon.MINUS -> drawMinusIcon(color)
        QuantityPickerIcon.PLUS -> drawPlusIcon(color)
        QuantityPickerIcon.TRASHCAN -> drawTrashcanIcon(color)
    }
}
