package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// SEED dialog 정의의 크기별 최대 너비. 토큰이 없다.
private val MediumMaxWidth = 480.dp
private val LargeMaxWidth = 800.dp

/** dialog의 최대 너비. 창이 좁으면 둘 다 창 너비의 90%라 같아진다. */
enum class PushlogDialogSize {
    /** 480dp. */
    MEDIUM,

    /** 800dp. */
    LARGE,
    ;

    internal fun maxWidth(): Dp =
        when (this) {
            MEDIUM -> MediumMaxWidth
            LARGE -> LargeMaxWidth
        }
}
