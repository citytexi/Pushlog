package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.runtime.Immutable

/** 간격 없이 이어 붙여 한 덩어리로 보이는 항목들. [items]가 비면 그리지 않고 간격도 만들지 않는다. */
@Immutable
data class PushlogMenuSheetGroup(
    val items: List<PushlogMenuSheetItem>,
)
