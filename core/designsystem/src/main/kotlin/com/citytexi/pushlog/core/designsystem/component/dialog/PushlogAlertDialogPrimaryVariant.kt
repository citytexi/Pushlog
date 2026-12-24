package com.citytexi.pushlog.core.designsystem.component.dialog

import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant

enum class PushlogAlertDialogPrimaryVariant {
    NEUTRAL,
    BRAND,

    /** 무언가를 잃는 동작에만 쓴다. */
    CRITICAL,
    ;

    internal fun buttonVariant(): PushlogActionButtonVariant =
        when (this) {
            NEUTRAL -> PushlogActionButtonVariant.NEUTRAL_SOLID
            BRAND -> PushlogActionButtonVariant.BRAND_SOLID
            CRITICAL -> PushlogActionButtonVariant.CRITICAL_SOLID
        }
}
