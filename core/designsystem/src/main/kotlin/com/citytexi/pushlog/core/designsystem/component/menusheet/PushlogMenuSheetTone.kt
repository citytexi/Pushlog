package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** 메뉴 항목의 강조. [CRITICAL]은 삭제처럼 되돌리기 어려운 동작에 쓴다. */
enum class PushlogMenuSheetTone {
    NEUTRAL,
    CRITICAL,
    ;

    /** 라벨과 아이콘의 색. */
    @Composable
    internal fun contentColor(): Color =
        when (this) {
            NEUTRAL -> PushlogTheme.color.fg.neutral
            CRITICAL -> PushlogTheme.color.fg.critical
        }
}
