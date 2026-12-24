package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.citytexi.pushlog.core.designsystem.component.icon.drawCheckmarkCircleIcon
import com.citytexi.pushlog.core.designsystem.component.icon.drawExclamationCircleIcon

/** 스낵바의 종류. 아이콘은 스크린 리더가 읽지 않으므로 성공과 실패의 뜻은 메시지에도 담는다. */
enum class PushlogSnackbarVariant {
    DEFAULT,
    POSITIVE,
    CRITICAL,
    ;

    /** null이면 아이콘을 두지 않는다. */
    internal fun iconColor(accents: SnackbarAccentColors): Color? =
        when (this) {
            DEFAULT -> null
            POSITIVE -> accents.positive
            CRITICAL -> accents.critical
        }

    internal fun drawIcon(
        scope: DrawScope,
        color: Color,
    ) {
        when (this) {
            DEFAULT -> Unit
            POSITIVE -> scope.drawCheckmarkCircleIcon(color)
            CRITICAL -> scope.drawExclamationCircleIcon(color)
        }
    }
}
