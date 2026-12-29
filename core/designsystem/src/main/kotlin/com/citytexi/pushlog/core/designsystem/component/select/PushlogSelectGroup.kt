package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Immutable

/** select 목록의 묶음. 묶음 사이에는 구분선이 선다. [items]가 비면 [label]과 구분선까지 그리지 않는다. */
@Immutable
data class PushlogSelectGroup<T : Any>(
    val items: List<PushlogSelectItem<T>>,
    val label: String? = null,
)
