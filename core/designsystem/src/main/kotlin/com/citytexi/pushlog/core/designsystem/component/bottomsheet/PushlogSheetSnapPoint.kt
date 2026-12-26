package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

/** 시트가 멈추는 높이 하나. */
@Immutable
sealed interface PushlogSheetSnapPoint {
    /** 창 높이의 비율. 0 초과 1 이하. */
    data class Fraction(
        val value: Float,
    ) : PushlogSheetSnapPoint

    /** 0 초과의 높이. */
    data class Height(
        val value: Dp,
    ) : PushlogSheetSnapPoint
}
