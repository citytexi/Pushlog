package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/**
 * select 목록의 항목 하나. [prefixIcon]은 스크린 리더가 읽지 않는다.
 *
 * [value]는 `==`로 비교하고 목록 전체에서 겹치지 않아야 한다. 겹쳐도 예외는 없지만 둘 다 고른 것으로 보이고,
 * 닫힌 입력에는 앞 항목이 보인다. "없음"이 답인 입력은 그 답을 뜻하는 항목을 목록에 둔다. 고른 값이 `null`이면
 * 고르지 않은 상태다.
 */
@Immutable
data class PushlogSelectItem<T : Any>(
    val value: T,
    val label: String,
    val description: String? = null,
    val prefixIcon: Painter? = null,
    val enabled: Boolean = true,
)
