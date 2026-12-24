package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

enum class PushlogAlertDialogSecondaryVariant {
    WEAK,

    /** 배경 없이 글자만 보인다. 라벨이 짧아도 늘 주 버튼 아래에 놓인다. */
    GHOST,
    ;

    internal val alwaysStacks: Boolean
        get() =
            when (this) {
                WEAK -> false
                GHOST -> true
            }

    internal fun buttonVariant(): PushlogActionButtonVariant =
        when (this) {
            WEAK -> PushlogActionButtonVariant.NEUTRAL_WEAK
            GHOST -> PushlogActionButtonVariant.GHOST
        }

    @Composable
    internal fun contentColor(): Color =
        when (this) {
            WEAK -> buttonVariant().contentColor(enabled = true)
            GHOST -> PushlogTheme.color.fg.neutralMuted
        }

    /** 세로로 놓을 때 주 버튼과의 간격. */
    @Composable
    internal fun stackGap(): Dp =
        when (this) {
            WEAK -> PushlogTheme.dimension.x2
            GHOST -> PushlogTheme.dimension.x4 - bleedY()
        }

    /** 위아래 간격에서 빼는 길이. 배경이 없으면 버튼의 안쪽 여백도 간격으로 보인다. SEED `bleedY="asPadding"`. */
    @Composable
    internal fun bleedY(): Dp =
        when (this) {
            WEAK -> 0.dp
            GHOST -> AlertDialogButtonSize.metrics().paddingY
        }
}
