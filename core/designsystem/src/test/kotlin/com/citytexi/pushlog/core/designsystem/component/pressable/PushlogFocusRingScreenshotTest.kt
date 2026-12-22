package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant
import com.citytexi.pushlog.core.designsystem.component.checkbox.PushlogCheckbox
import com.citytexi.pushlog.core.designsystem.component.chip.PushlogChip
import com.citytexi.pushlog.core.designsystem.component.inputbutton.PushlogInputButton
import com.citytexi.pushlog.core.designsystem.component.radio.PushlogRadiomark
import com.citytexi.pushlog.core.designsystem.component.selectbox.PushlogSelectBox
import com.citytexi.pushlog.core.designsystem.component.selectbox.PushlogSelectBoxType
import com.citytexi.pushlog.core.designsystem.component.switches.PushlogSwitch
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 포커스는 프리뷰로 그릴 수 없어 상태를 넣고 직접 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogFocusRingScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()

    @Test
    fun ringsLight() = capture("focus_ring_light", darkTheme = false)

    @Test
    fun ringsDark() = capture("focus_ring_dark", darkTheme = true)

    private fun capture(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) { Focused() }
            }
        }
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Composable
    private fun Focused() {
        Column(
            Modifier.background(PushlogTheme.color.bg.layerDefault).padding(16.dp).width(320.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PushlogActionButtonVariant.entries.take(2).forEach {
                    PushlogActionButton("버튼", {}, variant = it, interactionSource = source)
                }
                PushlogChip(text = "칩", onClick = {}, interactionSource = source)
            }
            PushlogInputButton("입력 버튼", {}, interactionSource = source)
            PushlogCheckbox(ToggleableState.On, {}, label = "체크박스", interactionSource = source)
            PushlogRadiomark(selected = true, interactionSource = source)
            PushlogSwitch(true, {}, label = "스위치", interactionSource = source)
            PushlogSelectBox(true, {}, PushlogSelectBoxType.MULTIPLE, label = "선택 상자", interactionSource = source)
        }
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }
}
