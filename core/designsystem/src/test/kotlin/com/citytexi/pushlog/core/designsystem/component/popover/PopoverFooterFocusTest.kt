package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 낮은 창에서 키보드에 밀려난 푸터의 포커스. 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w640dp-h360dp-mdpi")
class PopoverFooterFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var inputModeManager: InputModeManager? = null
    private var footerText by mutableStateOf("")

    @Test
    fun hiddenFooterIsSkipped() {
        show { FooterButton() }
        focusBodyField()
        keyboard(HIDES_FOOTER)
        press(Key.Tab)
        closeButton().assertIsFocused()
        keyboard(0)
        focusBodyField()
        press(Key.Tab)
        node(FOOTER).assertIsFocused()
    }

    // 푸터 위 여백 16dp 가운데 9dp만 보인다. 버튼은 보이지 않는다.
    @Test
    fun footerShowingOnlyItsPaddingIsSkipped() {
        show { FooterButton() }
        focusBodyField()
        keyboard(180)
        press(Key.Tab)
        closeButton().assertIsFocused()
    }

    @Test
    fun partlyVisibleFooterStaysReachable() {
        show { FooterButton() }
        focusBodyField()
        keyboard(150)
        press(Key.Tab)
        node(FOOTER).assertIsFocused()
    }

    @Test
    fun footerFieldThatOpenedKeyboardKeepsFocusUntilItLeaves() {
        show { BasicTextField(footerText, { footerText = it }, Modifier.testTag(FOOTER).fillMaxWidth().height(44.dp), singleLine = true) }
        node(FOOTER).requestFocus()
        keyboard(HIDES_FOOTER)
        node(FOOTER).assertIsFocused()
        node(FOOTER).performTextInput("글")
        composeRule.waitForIdle()
        assertEquals("글", footerText)
        composeRule.onNode(isDialog()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        composeRule.waitForIdle()
        node(BODY).assertIsFocused()
        press(Key.Tab)
        closeButton().assertIsFocused()
    }

    private fun show(footer: @Composable () -> Unit) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(y = 160.dp).fillMaxWidth().height(40.dp)) {
                        PushlogPopover(true, {}, title = "제목", footer = { footer() }) {
                            inputModeManager = LocalInputModeManager.current
                            BasicTextField("", {}, Modifier.testTag(BODY).fillMaxWidth().height(48.dp), singleLine = true)
                        }
                    }
                }
            }
        }
        composeRule.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
        keyboard(0)
    }

    @Composable
    private fun FooterButton() = PushlogActionButton("확인", {}, Modifier.testTag(FOOTER).fillMaxWidth().height(44.dp))

    private fun focusBodyField() {
        node(BODY).requestFocus()
        composeRule.waitForIdle()
    }

    private fun keyboard(height: Int) = composeRule.dispatchInsets(statusBar = 24, navigationBar = 0, ime = height)

    private fun press(key: Key) {
        composeRule.onNode(isDialog()).performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun closeButton() = composeRule.onNodeWithContentDescription("닫기")

    private fun node(tag: String) = composeRule.onNodeWithTag(tag)

    private companion object {
        const val BODY = "body"
        const val FOOTER = "footer"
        const val HIDES_FOOTER = 200
    }
}
