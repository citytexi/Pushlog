package com.citytexi.pushlog.core.designsystem.component.dialog

/** [PushlogAlertDialog]의 보조 버튼. [onClick] 안에서 alert의 `visible`을 동기로 `false`로 바꾼다. */
data class PushlogAlertDialogSecondaryButton(
    val label: String,
    val onClick: () -> Unit,
    val variant: PushlogAlertDialogSecondaryVariant = PushlogAlertDialogSecondaryVariant.WEAK,
)
