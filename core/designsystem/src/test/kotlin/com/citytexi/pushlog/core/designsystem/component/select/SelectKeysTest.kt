package com.citytexi.pushlog.core.designsystem.component.select

import android.view.KeyEvent.ACTION_DOWN
import android.view.KeyEvent.ACTION_UP
import android.view.KeyEvent.KEYCODE_DPAD_DOWN
import android.view.KeyEvent.KEYCODE_ENTER
import android.view.KeyEvent.KEYCODE_MOVE_END
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 입력 방식은 늘 키보드다. 키보드가 만든 강조는 그 줄의 포커스로 본다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectKeysTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var values by mutableStateOf(emptyList<Int>())
    private var items by mutableStateOf(numberedItems(5))
    private var enabled by mutableStateOf(true)
    private var readOnly by mutableStateOf(false)
    private var letterKeyboard = true
    private val changes = mutableListOf<List<Int>>()
    private lateinit var inputModeManager: InputModeManager

    private val next get() = composeRule.onNodeWithText(NEXT)

    @Test
    fun enterAndSpaceOpenWithHighlight() {
        items = numberedItems(5, disabled = setOf(0))
        show()
        listOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.Spacebar).forEach { key ->
            values = emptyList()
            openWith(key)
            assertHighlighted(1)
            composeRule.pressBack()

            values = listOf(3)
            openWith(key)
            assertHighlighted(3)
            composeRule.pressBack()
        }
        assertEquals(emptyList<List<Int>>(), changes)
    }

    @Test
    fun arrowOpensOnlyFromLetterKeyboard() {
        values = listOf(2)
        show()
        listOf(Key.DirectionDown, Key.DirectionUp).forEach { key ->
            openWith(key)
            assertHighlighted(2)
            composeRule.pressBack()
        }

        letterKeyboard = false
        composeRule.selectTrigger().press(Key.DirectionDown)
        composeRule.assertSelectWindows(0)
        next.assertIsFocused()
    }

    @Test
    fun keyWithoutDeviceIsNotFromLetterKeyboard() {
        assertFalse(isFromLetterKeyboard(KeyEvent(android.view.KeyEvent(ACTION_DOWN, KEYCODE_DPAD_DOWN))))
    }

    @Test
    fun disabledTriggerIgnoresKeys() {
        show()
        listOf<(Boolean) -> Unit>({ enabled = !it }, { readOnly = it }).forEach { block ->
            listOf(Key.Enter, Key.DirectionDown).forEach { key ->
                composeRule.selectTrigger().requestFocus()
                block(true)
                composeRule.waitForIdle()
                // 표면이 바뀌면 포커스를 잃는다. 읽기 전용은 다시 받을 수 있고 비활성은 받지 못한다.
                if (readOnly) composeRule.selectTrigger().requestFocus()
                composeRule.selectTrigger().press(key)
                composeRule.assertSelectWindows(0)
                if (readOnly && key == Key.DirectionDown) next.assertIsFocused()

                block(false)
                composeRule.waitForIdle()
                openWith(key)
                composeRule.pressBack()
            }
        }
    }

    @Test
    fun pointerOpenHasNoHighlight() {
        values = listOf(1)
        show()
        openWithPointer()
        assertNoHighlight()
        composeRule.pressBack()

        composeRule.selectTrigger().requestFocus()
        composeRule.selectTrigger().performKeyInput { keyDown(Key.Enter) }
        openWithPointer()
        assertNoHighlight()
        composeRule.selectTrigger().performKeyInput { keyUp(Key.Enter) }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertNoHighlight()
        composeRule.pressBack()

        composeRule.selectTrigger().requestFocus()
        composeRule.selectTrigger().performKeyInput { keyDown(Key.Enter) }
        next.requestFocus()
        composeRule.selectTrigger().performKeyInput { keyUp(Key.Enter) }
        openWithPointer()
        assertNoHighlight()
        assertEquals(InputMode.Keyboard, inputModeManager.inputMode)
    }

    // 안쪽이 키로 클릭을 만들지 않는 자리에서 본다. 트리거에서는 두 가지 지우기가 서로를 가린다.
    @Test
    fun openKeyForgetsUnusedKeyUpAndFocusLoss() {
        val openKey = TriggerOpenKey()
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        composeRule.setContent {
            Column {
                Box(Modifier.selectTriggerKeys(openKey, { false }, { false }, {}, {})) {
                    Box(Modifier.testTag(TARGET).size(10.dp).focusable())
                }
                Box(Modifier.testTag(NEXT).size(10.dp).focusable())
            }
        }
        val target = composeRule.onNodeWithTag(TARGET)
        val up = KeyEvent(android.view.KeyEvent(ACTION_UP, KEYCODE_ENTER))
        target.requestFocus()
        target.press(Key.Enter)
        assertFalse("unused key up", openKey.takeClick())

        // 대조군: 포커스를 잃지 않으면 뗌이 클릭을 만든다.
        target.performKeyInput { keyDown(Key.Enter) }
        composeRule.runOnIdle { openKey.onPreview(up) }
        assertTrue(openKey.takeClick())
        target.performKeyInput { keyUp(Key.Enter) }

        target.performKeyInput { keyDown(Key.Enter) }
        composeRule.onNodeWithTag(NEXT).requestFocus()
        composeRule.runOnIdle { openKey.onPreview(up) }
        assertFalse("focus loss", openKey.takeClick())
    }

    @Test
    fun accessibilityOpenHasNoHighlight() {
        values = listOf(1)
        show()
        composeRule.selectTrigger().requestFocus()
        composeRule.selectTrigger().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertNoHighlight()
    }

    @Test
    fun arrowsWrapAndSkipDisabled() {
        items = numberedItems(5, disabled = setOf(0, 2))
        show()
        openWithPointer()
        listOf(
            Key.DirectionDown to 1,
            Key.DirectionDown to 3,
            Key.DirectionDown to 4,
            Key.DirectionDown to 1,
            Key.DirectionUp to 4,
            Key.DirectionUp to 3,
        ).forEach { (key, expected) ->
            composeRule.selectPane().press(key)
            assertHighlighted(expected)
        }
        composeRule.pressBack()

        values = listOf(3)
        openWithPointer()
        composeRule.selectPane().press(Key.DirectionUp)
        assertHighlighted(3)
    }

    // 다시 조합되기 전에 온 두 번째 키는 첫 키가 옮긴 자리에서 이어져야 한다.
    @Test
    fun twoArrowsInOneFrameMoveTwice() {
        show()
        openWith(Key.Enter)
        composeRule.runOnUiThread {
            repeat(2) {
                latestDialog().dispatchKeyEvent(android.view.KeyEvent(ACTION_DOWN, KEYCODE_DPAD_DOWN))
                latestDialog().dispatchKeyEvent(android.view.KeyEvent(ACTION_UP, KEYCODE_DPAD_DOWN))
            }
        }
        composeRule.waitForIdle()
        assertHighlighted(2)
    }

    @Test
    fun homeAndEnd() {
        items = numberedItems(5, disabled = setOf(0, 4))
        show()
        openWithPointer()
        composeRule.selectPane().press(Key.MoveEnd)
        assertHighlighted(3)
        composeRule.selectPane().press(Key.MoveHome)
        assertHighlighted(1)
    }

    // 강조가 생기면 Enter가 닫지 않는다. 비활성 줄은 포커스를 받지 않아 포커스로는 알 수 없다.
    @Test
    fun allDisabledMakesNoHighlight() {
        items = numberedItems(3, disabled = setOf(0, 1, 2))
        values = listOf(1)
        show()
        listOf(Key.DirectionDown, Key.DirectionUp, Key.MoveHome, Key.MoveEnd).forEach { key ->
            openWithPointer()
            composeRule.selectPane().press(key)
            composeRule.selectPane().press(Key.Enter)
            assertClosedWith()
        }
    }

    @Test
    fun enterPicksOnKeyUp() {
        show()
        listOf(Key.Enter, Key.Spacebar).forEach { key ->
            changes.clear()
            values = emptyList()
            openWith(Key.Enter)
            composeRule.selectPane().performKeyInput {
                keyDown(key)
                advanceEventTime(HOLD_MILLIS)
            }
            composeRule.waitForIdle()
            assertEquals(emptyList<List<Int>>(), changes)
            composeRule.assertSelectWindows(1)
            composeRule.selectPane().performKeyInput { keyUp(key) }
            assertClosedWith(listOf(0))
        }
    }

    // 트리거에서 누르기 시작한 키의 반복과 뗌이 목록으로 와도 고르거나 닫지 않는다.
    @Test
    fun keyHeldSinceBeforeOpenDoesNothing() {
        show()
        openWithPointer()
        composeRule.runOnUiThread {
            latestDialog().dispatchKeyEvent(android.view.KeyEvent(0, 0, ACTION_DOWN, KEYCODE_ENTER, 1))
            latestDialog().dispatchKeyEvent(android.view.KeyEvent(ACTION_UP, KEYCODE_ENTER))
        }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        composeRule.selectPane().press(Key.Enter)
        assertClosedWith()
    }

    @Test
    fun enterWithoutHighlightCloses() {
        values = listOf(1)
        show()
        listOf(Key.Enter, Key.Spacebar).forEach { key ->
            openWithPointer()
            composeRule.selectPane().press(key)
            assertClosedWith()
        }
    }

    @Test
    fun enterOnDisabledHighlightDoesNothing() {
        items = numberedItems(5, disabled = setOf(1))
        values = listOf(1)
        show()
        openWith(Key.Enter)
        composeRule.selectPane().press(Key.Enter)
        assertEquals(emptyList<List<Int>>(), changes)
        composeRule.assertSelectWindows(1)
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(2)
    }

    @Test
    fun keysAndMouseOnOpenDisabledSelect() = assertOpenBlockedSelect { enabled = !it }

    @Test
    fun keysAndMouseOnOpenReadOnlySelect() = assertOpenBlockedSelect { readOnly = it }

    /** 떠 있는 채 막히면 강조는 옮겨 가고 고르기만 막힌다. [block]은 막는 상태를 켜거나 끈다. */
    private fun assertOpenBlockedSelect(block: (Boolean) -> Unit) {
        show()
        openWith(Key.Enter)
        block(true)
        composeRule.waitForIdle()
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(1)
        listOf(Key.Enter, Key.Spacebar).forEach { key ->
            composeRule.selectPane().press(key)
            composeRule.assertSelectWindows(1)
            assertEquals(emptyList<List<Int>>(), changes)
        }
        // 처음 본 자리는 이동으로 세지 않는다.
        listOf(0, 3).forEach { index ->
            composeRule.selectOption(index).performMouseInput { moveTo(center) }
            composeRule.waitForIdle()
        }
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(4)
        composeRule.pressBack()

        listOf(Key.Enter, Key.Spacebar).forEach { key ->
            block(false)
            openWithPointer()
            block(true)
            composeRule.waitForIdle()
            composeRule.selectPane().press(key)
            assertClosedWith()
        }
    }

    @Test
    fun enterAfterItemsShrinkCloses() {
        show()
        openWith(Key.Enter)
        composeRule.selectPane().press(Key.MoveEnd)
        assertHighlighted(4)
        items = numberedItems(1)
        composeRule.waitForIdle()
        composeRule.selectPane().press(Key.Enter)
        assertClosedWith()
    }

    // 범위를 벗어난 순번을 그대로 감으면 처음 자리를 건너뛴다.
    @Test
    fun arrowAfterItemsShrinkStartsOver() {
        show()
        openWith(Key.Enter)
        composeRule.selectPane().press(Key.MoveEnd)
        items = numberedItems(3)
        composeRule.waitForIdle()
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(0)
    }

    @Test
    fun multiSelectKeepsHighlightAfterToggle() {
        show(multiple = true)
        openWith(Key.Enter)
        composeRule.selectPane().press(Key.DirectionDown)
        composeRule.selectPane().press(Key.Spacebar)
        assertHighlighted(1)
        composeRule.selectPane().press(Key.Spacebar)
        assertHighlighted(1)
        assertEquals(listOf(listOf(1), emptyList()), changes)
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(2)
    }

    @Test
    fun tabMovesHighlight() {
        show()
        openWith(Key.Enter)
        composeRule.selectPane().press(Key.Tab)
        assertHighlighted(1)
        composeRule.selectPane().press(Key.Enter)
        assertClosedWith(listOf(1))
    }

    @Test
    fun triggerConsumesArrowsWhileOpen() {
        letterKeyboard = false
        show()
        openWith(Key.Enter)
        listOf(Key.DirectionDown to 1, Key.MoveEnd to 4, Key.MoveHome to 0, Key.DirectionUp to 4).forEach { (key, expected) ->
            composeRule.selectTrigger().press(key)
            assertHighlighted(expected)
            next.assertIsNotFocused()
        }
        composeRule.selectTrigger().press(Key.Enter)
        composeRule.selectTrigger().press(Key.Spacebar)
        composeRule.assertSelectWindows(1)
        assertEquals(emptyList<List<Int>>(), changes)
    }

    /** 닫기 요청과 같은 프레임에 온 키가 옮긴 강조는 다음에 열 때 남아 있으면 안 된다. */
    @Test
    fun highlightMovedWhileClosingIsForgotten() {
        show()
        openWith(Key.Enter)
        composeRule.runOnUiThread {
            val events = listOf(android.view.KeyEvent.KEYCODE_ESCAPE, KEYCODE_DPAD_DOWN)
            events.forEach { code ->
                latestDialog().dispatchKeyEvent(android.view.KeyEvent(ACTION_DOWN, code))
                latestDialog().dispatchKeyEvent(android.view.KeyEvent(ACTION_UP, code))
            }
        }
        assertClosedWith()
        openWithPointer()
        assertNoHighlight()
    }

    // 닫힘이 조합되기 전에 온 키로 다시 열리면 고른 뒤에도 목록이 남는다.
    @Test
    fun arrowAfterPickDoesNotReopen() {
        show()
        openWith(Key.Enter)
        val pick = composeRule.selectOption(1).clickAction()
        composeRule.runOnUiThread(closeThenPressOnTrigger(KEYCODE_DPAD_DOWN) { pick() })
        assertClosedWith(listOf(1))
    }

    @Test
    fun arrowAfterBackDoesNotReopen() {
        show()
        openWith(Key.Enter)
        composeRule.runOnUiThread(closeThenPressOnTrigger(KEYCODE_DPAD_DOWN) { sendBack() })
        assertClosedWith()
    }

    // 퇴장 중에는 강조를 직접 볼 수 없다. 강조가 생기면 그 줄로 스크롤하므로, 같은 창을 다시 열어 스크롤 자리로 본다.
    @Test
    fun keyAfterCloseRequestDoesNotMoveHighlight() {
        items = numberedItems(LONG_LIST)
        show()
        val reopen = composeRule.selectTrigger().clickAction()
        openWith(Key.Enter)
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow(closeThenPressOnTrigger(KEYCODE_MOVE_END) { sendBack() })
        composeRule.mainClock.advanceTimeBy(EXITING_MILLIS)
        composeRule.assertSelectWindows(1)
        composeRule.changeNow { reopen() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(0f, composeRule.scrollValue())

        // 대조군: 닫기를 요청하지 않았으면 같은 키가 끝까지 스크롤한다.
        composeRule.runOnUiThread(closeThenPressOnTrigger(KEYCODE_MOVE_END) {})
        composeRule.waitForIdle()
        assertTrue(composeRule.scrollValue() > 0f)
    }

    // 퇴장 중에 뗀 키를 계속 누른 것으로 알면, 다시 연 목록에서 새로 누르지 않은 키의 뗌이 목록을 닫는다.
    @Test
    fun keyReleasedWhileClosingIsForgotten() {
        show()
        val reopen = composeRule.selectTrigger().clickAction()
        openWith(Key.Enter)
        val down = android.view.KeyEvent(ACTION_DOWN, KEYCODE_ENTER)
        val up = android.view.KeyEvent(ACTION_UP, KEYCODE_ENTER)
        composeRule.runOnUiThread { latestDialog().dispatchKeyEvent(down) }
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { sendBack() }
        composeRule.mainClock.advanceTimeBy(EXITING_MILLIS)
        composeRule.assertSelectWindows(1)
        composeRule.runOnUiThread { latestDialog().dispatchKeyEvent(up) }
        composeRule.changeNow { reopen() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        // Compose는 누름을 보지 못한 뗌을 버린다. 창 밖에서 누르기 시작한 키의 반복을 먼저 보낸다.
        composeRule.runOnUiThread {
            latestDialog().dispatchKeyEvent(android.view.KeyEvent(0, 0, ACTION_DOWN, KEYCODE_ENTER, 1))
            latestDialog().dispatchKeyEvent(up)
        }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertEquals(emptyList<List<Int>>(), changes)
    }

    @Test
    fun arrowContinuesFromMouseHighlight() {
        items = numberedItems(5, disabled = setOf(3))
        show()
        openWithPointer()
        // 처음 본 자리는 이동으로 세지 않는다.
        listOf(0, 2).forEach { index ->
            composeRule.selectOption(index).performMouseInput { moveTo(center) }
            composeRule.waitForIdle()
        }
        composeRule.selectOption(2).assertIsNotFocused()
        composeRule.selectPane().press(Key.DirectionDown)
        assertHighlighted(4)
    }

    /** [close]와 트리거의 키 [code]를 잇달아 보내는 동작. 메인 스레드에서 한 번에 불러야 같은 프레임이 된다. */
    private fun closeThenPressOnTrigger(
        code: Int,
        close: () -> Unit,
    ): () -> Unit {
        val root = checkNotNull(composeRule.selectTrigger().fetchSemanticsNode().root)
        return {
            close()
            root.sendKeyEvent(KeyEvent(android.view.KeyEvent(ACTION_DOWN, code)))
            root.sendKeyEvent(KeyEvent(android.view.KeyEvent(ACTION_UP, code)))
        }
    }

    private fun assertHighlighted(index: Int) = composeRule.selectOption(index).assertIsFocused()

    private fun assertNoHighlight() = items.indices.forEach { composeRule.selectOption(it).assertIsNotFocused() }

    private fun assertClosedWith(vararg expected: List<Int>) {
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        assertEquals(expected.toList(), changes)
    }

    private fun openWith(key: Key) {
        composeRule.selectTrigger().requestFocus()
        composeRule.selectTrigger().press(key)
        composeRule.assertSelectWindows(1)
    }

    private fun openWithPointer() {
        composeRule.waitForIdle()
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun SemanticsNodeInteraction.press(key: Key) {
        performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun show(multiple: Boolean = false) {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        composeRule.setContent {
            inputModeManager = LocalInputModeManager.current
            PushlogTheme(darkTheme = false) {
                Column {
                    SelectBase(
                        selection =
                            rememberSelectSelection(values, multiple) {
                                changes += it
                                values = it
                            },
                        groups = listOf(PushlogSelectGroup(items)),
                        shownText = null,
                        modifier = Modifier,
                        size = PushlogSelectSize.LARGE,
                        placeholder = null,
                        prefixIcon = null,
                        contentDescription = SELECT_NAME,
                        invalid = false,
                        enabled = enabled,
                        readOnly = readOnly,
                        interactionSource = null,
                        isLetterKeyboard = { letterKeyboard },
                    )
                    PushlogActionButton(text = NEXT, onClick = {})
                }
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val NEXT = "다음"
        const val TARGET = "target"

        // 키 반복이 시작되는 500ms보다 길다.
        const val HOLD_MILLIS = 1000L

        // 퇴장 모션의 중간.
        const val EXITING_MILLIS = 48L

        // 한 화면에 다 들어가지 않는 수.
        const val LONG_LIST = 40
    }
}
