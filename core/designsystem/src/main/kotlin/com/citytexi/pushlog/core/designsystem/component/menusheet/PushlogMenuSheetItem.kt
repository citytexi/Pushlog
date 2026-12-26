package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/**
 * [PushlogMenuSheet]의 항목 하나. 시트는 [onClick]만 부르고 닫지 않는다. 닫으려면 그 안에서 `visible`을 동기로 `false`로 바꾼다.
 * [prefixIcon]은 [tone]의 색으로 칠하고 스크린 리더가 읽지 않는다. [description]은 아이콘이 있는 메뉴에만 쓴다.
 */
@Immutable
data class PushlogMenuSheetItem(
    val label: String,
    val onClick: () -> Unit,
    val description: String? = null,
    val prefixIcon: Painter? = null,
    val tone: PushlogMenuSheetTone = PushlogMenuSheetTone.NEUTRAL,
)
