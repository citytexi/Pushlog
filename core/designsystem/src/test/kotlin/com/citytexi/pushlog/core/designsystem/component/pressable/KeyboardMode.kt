package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager

/** 늘 키보드 입력 방식인 관리자. 포커스 고리는 키보드 입력일 때만 보인다. */
internal object KeyboardMode : InputModeManager {
    override val inputMode = InputMode.Keyboard

    override fun requestInputMode(inputMode: InputMode): Boolean = false
}
