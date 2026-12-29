package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 마우스와 입력 방식이 강조에 하는 일. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectListPointerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val highlight = SelectHighlight { true }
    private val inputMode = FakeInputModeManager(InputMode.Keyboard)
    private var visible by mutableStateOf(true)
    private var anchorTop by mutableStateOf(100.dp)

    @Test
    fun mouseTakesOverHighlight() {
        showWindow()
        moveMouseTo(rowCenter(0))
        composeRule.runOnIdle { highlight.moveByKeyboard(1) }
        composeRule.waitForIdle()
        moveMouseTo(rowCenter(3))
        assertEquals(3, highlight.index)
        assertFalse(highlight.byKeyboard)
    }

    @Test
    fun mouseFindsRowAfterScroll() {
        showWindow()
        composeRule.runOnIdle { highlight.moveByKeyboard(LAST) }
        composeRule.waitForIdle()
        assertTrue(composeRule.scrollValue() > 0f)
        moveMouseTo(rowCenter(LAST - 1))
        moveMouseTo(rowCenter(LAST - 2))
        assertEquals(LAST - 2, highlight.index)
    }

    @Test
    fun hoverDoesNotScrollOrHighlightDisabled() {
        showWindow(disabled = setOf(2))
        val clipped = (0..LAST).first { composeRule.rowBounds(it).bottom > composeRule.selectListBounds().bottom }
        val list = composeRule.selectListBounds()
        assertTrue("row is not half visible", composeRule.rowBounds(clipped).top < list.bottom - 1.dp)
        moveMouseTo(rowCenter(0))
        moveMouseTo(Offset(50f, (list.bottom - list.top).value - 1f))
        assertEquals(clipped, highlight.index)
        assertEquals(0f, composeRule.scrollValue())

        moveMouseTo(rowCenter(2))
        assertEquals("disabled row", clipped, highlight.index)
        moveMouseTo(Offset(50f, 2f))
        assertEquals("top padding", clipped, highlight.index)
        moveMouseTo(rowCenter(1))
        assertEquals(1, highlight.index)
    }

    @Test
    fun stillMouseDoesNotStealHighlight() {
        showWindow()
        moveMouseTo(rowCenter(1))
        moveMouseTo(rowCenter(3))
        assertEquals(3, highlight.index)
        composeRule.runOnIdle { highlight.moveByKeyboard(LAST) }
        composeRule.waitForIdle()
        assertTrue("list did not scroll", composeRule.scrollValue() > 0f)
        assertEquals(LAST, highlight.index)
        assertTrue(highlight.byKeyboard)
    }

    // 입장하는 동안 배율이 바뀌어, 멈춘 마우스도 목록 안의 좌표로는 움직인다.
    @Test
    fun stillMouseDuringEnterDoesNotStealHighlight() {
        visible = false
        showWindow()
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { visible = true }
        repeat(ENTER_FRAMES) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.selectList().performMouseInput { moveTo(Offset(FAR_X, FAR_Y)) }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.runOnIdle { highlight.moveByKeyboard(LAST) }
        composeRule.waitForIdle()
        assertTrue("list did not scroll", composeRule.scrollValue() > 0f)
        assertEquals(LAST, highlight.index)
        assertTrue(highlight.byKeyboard)
        // 대조군: 실제로 움직이면 옮긴다.
        moveMouseTo(rowCenter(LAST - 1))
        assertEquals(LAST - 1, highlight.index)
    }

    @Test
    fun stillMouseWhileListMovesDoesNotStealHighlight() {
        showWindow()
        moveMouseTo(rowCenter(1))
        moveMouseTo(rowCenter(3))
        composeRule.runOnIdle { highlight.moveByKeyboard(1) }
        composeRule.waitForIdle()
        val top = composeRule.selectListBounds().top
        anchorTop = 160.dp
        composeRule.waitForIdle()
        assertEquals(60f, (composeRule.selectListBounds().top - top).value, 0.01f)
        assertEquals(1, highlight.index)
        assertTrue(highlight.byKeyboard)
    }

    @Test
    fun touchModeClearsKeyboardHighlightOnly() {
        showWithoutWindow()
        composeRule.runOnIdle { highlight.moveByKeyboard(1) }
        composeRule.waitForIdle()
        inputMode.inputMode = InputMode.Touch
        composeRule.waitForIdle()
        assertNull(highlight.index)

        inputMode.inputMode = InputMode.Keyboard
        composeRule.waitForIdle()
        composeRule.runOnIdle { highlight.moveByMouse(2) }
        inputMode.inputMode = InputMode.Touch
        composeRule.waitForIdle()
        assertEquals(2, highlight.index)
    }

    @Test
    fun startingInTouchModeKeepsHighlight() {
        inputMode.inputMode = InputMode.Touch
        highlight.moveByKeyboard(1)
        showWithoutWindow()
        assertEquals(1, highlight.index)
        assertTrue(highlight.byKeyboard)
    }

    private fun showWindow(disabled: Set<Int> = emptySet()) {
        val groups = listOf(PushlogSelectGroup(numberedItems(LAST + 1, disabled)))
        composeRule.setContent {
            TestSelectWindow(visible, anchorTop) { state ->
                TestSelectList(state, groups, remember { emptySelection() }, highlight)
            }
        }
        composeRule.waitForIdle()
    }

    private fun showWithoutWindow() {
        val groups = listOf(PushlogSelectGroup(numberedItems(5)))
        composeRule.setContent {
            CompositionLocalProvider(LocalInputModeManager provides inputMode) {
                PushlogTheme(darkTheme = false) {
                    TestSelectList(remember { ModalLayerState(initiallyShown = true) }, groups, remember { emptySelection() }, highlight)
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun emptySelection() = SelectSelection(emptyList<Int>(), multiple = false, onChange = {})

    /** 목록 안의 좌표로 마우스를 옮긴다. */
    private fun moveMouseTo(position: Offset) {
        composeRule.selectList().performMouseInput { moveTo(position) }
        composeRule.waitForIdle()
    }

    private fun rowCenter(index: Int): Offset {
        val row = composeRule.rowBounds(index)
        val list = composeRule.selectListBounds()
        return Offset(50f, ((row.top + row.bottom) / 2 - list.top).value)
    }

    private class FakeInputModeManager(
        initial: InputMode,
    ) : InputModeManager {
        override var inputMode by mutableStateOf(initial)

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }

    private companion object {
        const val LAST = 39

        // 입장 모션이 도는 도중. 배율의 기준점에서 먼 자리일수록 좌표가 많이 달라진다.
        const val ENTER_FRAMES = 4
        const val FAR_X = 300f
        const val FAR_Y = 400f
    }
}
