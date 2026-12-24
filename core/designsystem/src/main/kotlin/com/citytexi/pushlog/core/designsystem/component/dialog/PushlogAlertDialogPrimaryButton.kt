package com.citytexi.pushlog.core.designsystem.component.dialog

/** [PushlogAlertDialog]의 주 버튼. [onClick] 안에서 alert의 `visible`을 동기로 `false`로 바꾼다. */
data class PushlogAlertDialogPrimaryButton(
    val label: String,
    val onClick: () -> Unit,
    val variant: PushlogAlertDialogPrimaryVariant = PushlogAlertDialogPrimaryVariant.NEUTRAL,
)
