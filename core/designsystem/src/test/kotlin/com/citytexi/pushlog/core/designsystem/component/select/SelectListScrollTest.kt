package com.citytexi.pushlog.core.designsystem.component.select

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 창 안의 목록. 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectListScrollTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val scenario = ActivityScenario.launch(ComponentActivity::class.java)
    private val highlight = SelectHighlight { true }
    private var visible by mutableStateOf(true)
    private var groups by mutableStateOf(listOf(PushlogSelectGroup(numberedItems(COUNT))))
    private var selected = listOf(TARGET)
    private var beforeRowEffects = {}
    private lateinit var inputModeManager: InputModeManager

    @After
    fun closeActivity() {
        setAnimatorScale(1f)
        scenario.close()
    }

    @Test
    fun selectedItemIsVisibleInFirstFrame() {
        setAnimatorScale(0f)
        visible = false
        show()
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { visible = true }

        // 앵커의 자리를 알아야 목록을 재므로 놓일 때까지 한 프레임씩 넘긴다.
        val frames = generateSequence { composeRule.mainClock.advanceTimeByFrame() }.take(MAX_FRAMES)
        assertTrue("list was not placed", frames.any { isListPlaced() })

        assertRowAtEnd(TARGET)
    }

    @Test
    fun visibleSelectionDoesNotScroll() {
        selected = listOf(2)
        show()
        assertTrue("list does not scroll", composeRule.scrollRange().maxValue() > 0f)
        assertEquals(0f, composeRule.scrollValue())
    }

    @Test
    fun reopeningRevealsSelectionAgain() {
        show()
        scrollBy(-10_000f)
        assertEquals(0f, composeRule.scrollValue())
        visible = false
        composeRule.waitForIdle()
        visible = true
        composeRule.waitForIdle()
        assertRowAtEnd(TARGET)
    }

    @Test
    fun recreateKeepsUserScroll() {
        show()
        scrollBy(-500f)
        val scrolled = composeRule.scrollValue()
        assertRowHidden(TARGET)
        val before = latestDialog()

        scenario.recreate()
        show()

        assertNotSame(before, latestDialog())
        assertEquals(scrolled, composeRule.scrollValue())
    }

    @Test
    fun shrinkKeepsSelectionVisible() {
        show()
        val height = composeRule.selectListBounds().height
        shrink()
        assertTrue("list did not shrink", composeRule.selectListBounds().height < height)
        assertRowAtEnd(TARGET)
    }

    @Test
    fun shrinkKeepsScrollWhenSelectionWasHidden() {
        show()
        scrollBy(-500f)
        val scrolled = composeRule.scrollValue()
        assertRowHidden(TARGET)
        val height = composeRule.selectListBounds().height
        shrink()
        assertTrue("list did not shrink", composeRule.selectListBounds().height < height)
        assertEquals(scrolled, composeRule.scrollValue())
    }

    @Test
    fun itemsArrivingLateRevealSelection() {
        groups = emptyList()
        show()
        groups = listOf(PushlogSelectGroup(numberedItems(COUNT)))
        composeRule.waitForIdle()
        assertRowAtEnd(TARGET)
    }

    @Test
    fun highlightOutOfRangeFallsBackToSelection() {
        groups = emptyList()
        highlight.moveByKeyboard(COUNT)
        show()
        groups = listOf(PushlogSelectGroup(numberedItems(COUNT)))
        composeRule.waitForIdle()
        assertRowAtEnd(TARGET)
    }

    @Test
    fun keyboardHighlightRevealsAndFocuses() {
        selected = emptyList()
        show()
        useKeyboard()
        composeRule.runOnIdle { highlight.moveByKeyboard(TARGET) }
        composeRule.waitForIdle()
        assertRowAtEnd(TARGET)
        composeRule.onNodeWithText(itemLabel(TARGET)).assertIsFocused()

        composeRule.runOnIdle { highlight.moveByKeyboard(0) }
        composeRule.waitForIdle()
        assertEquals(0f, composeRule.scrollValue())
        composeRule.onNodeWithText(itemLabel(0)).assertIsFocused()
    }

    // 줄의 effect가 조합보다 늦게 돌아, 그사이에 온 키가 옮긴 강조를 되돌릴 수 있다.
    @Test
    fun lateEffectKeepsNewerHighlight() {
        selected = emptyList()
        show()
        useKeyboard()
        beforeRowEffects = { if (highlight.index == 1) highlight.moveByKeyboard(2) }
        composeRule.runOnIdle { highlight.moveByKeyboard(1) }
        composeRule.waitForIdle()
        assertEquals(2, highlight.index)
        composeRule.onNodeWithText(itemLabel(2)).assertIsFocused()
    }

    @Test
    fun openingWithKeyboardHighlightFocusesRow() {
        visible = false
        show()
        useKeyboard()
        highlight.moveByKeyboard(TARGET)
        visible = true
        composeRule.waitForIdle()
        assertRowAtEnd(TARGET)
        composeRule.onNodeWithText(itemLabel(TARGET)).assertIsFocused()
    }

    @Test
    fun focusMovesHighlightAndReveals() {
        selected = emptyList()
        show()
        useKeyboard()
        composeRule.onNodeWithText(itemLabel(TARGET)).requestFocus()
        composeRule.waitForIdle()
        assertEquals(TARGET, highlight.index)
        assertTrue(highlight.byKeyboard)
        assertRowAtEnd(TARGET)
    }

    // 마우스가 강조한 줄을 휠로 가린 뒤 Tab으로 가는 경우다. 순번이 같아도 보이게 해야 한다.
    @Test
    fun focusRevealsRowHighlightedByMouse() {
        selected = emptyList()
        show()
        useKeyboard()
        composeRule.runOnIdle { highlight.moveByKeyboard(4) }
        composeRule.waitForIdle()
        composeRule.runOnIdle { highlight.moveByMouse(5) }
        scrollBy(500f)
        assertTrue("row is visible", composeRule.rowBounds(5).bottom <= composeRule.selectListBounds().top)
        composeRule.selectList().performKeyInput { pressKey(Key.Tab) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(itemLabel(5)).assertIsFocused()
        assertEquals(5, highlight.index)
        assertTrue(highlight.byKeyboard)
        assertEquals((composeRule.selectListBounds().top + MARGIN).value, composeRule.rowBounds(5).top.value, 0.01f)
    }

    @Test
    fun mousePressKeepsMouseHighlight() {
        selected = emptyList()
        show()
        useKeyboard()
        composeRule.onNodeWithText(itemLabel(0)).performMouseInput { moveTo(center) }
        composeRule.onNodeWithText(itemLabel(2)).performMouseInput {
            moveTo(center)
            click()
        }
        composeRule.waitForIdle()
        assertEquals(2, highlight.index)
        assertEquals(false, highlight.byKeyboard)
        composeRule.onNodeWithText(itemLabel(2)).assertIsNotFocused()
    }

    // 목록 순서로 첫 번째다. 고른 순서로 첫 번째가 아니다.
    @Test
    fun revealsEarliestSelectionInList() {
        selected = listOf(TARGET, 20)
        show()
        assertRowAtEnd(20)
    }

    // Compose가 포커스된 줄을 따라가는 스크롤을 함께 하면 자리가 달라진다.
    @Test
    fun shrinkMovesFocusedRowOnce() {
        selected = emptyList()
        show()
        useKeyboard()
        composeRule.runOnIdle { highlight.moveByKeyboard(TARGET) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(itemLabel(TARGET)).assertIsFocused()
        shrink()
        assertRowAtEnd(TARGET)
    }

    private fun show() {
        scenario.onActivity { activity ->
            val view = ComposeView(activity)
            view.setContent {
                TestSelectWindow(visible) { state ->
                    inputModeManager = LocalInputModeManager.current
                    val selection = remember { SelectSelection(selected, multiple = selected.size > 1, onChange = {}) }
                    // 먼저 조합된 effect가 먼저 돈다.
                    LaunchedEffect(highlight.index) { beforeRowEffects() }
                    TestSelectList(state, groups, selection, highlight)
                }
            }
            activity.setContentView(view)
        }
        composeRule.waitForIdle()
    }

    /** 터치 방식에서는 줄이 포커스를 받지 않는다. 계측의 터치 방식이 창 전체에 걸린다. */
    private fun useKeyboard() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        composeRule.waitForIdle()
        if (visible) composeRule.runOnIdle { assertEquals(InputMode.Keyboard, inputModeManager.inputMode) }
    }

    private fun setAnimatorScale(scale: Float) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        composeRule.waitForIdle()
    }

    private fun shrink() = composeRule.dispatchInsets(statusBar = 0, navigationBar = 300)

    private fun scrollBy(y: Float) {
        composeRule.selectListScroller().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y) }
        composeRule.waitForIdle()
    }

    private fun isListPlaced(): Boolean =
        composeRule
            .onAllNodes(hasTestTag(SELECT_LIST))
            .fetchSemanticsNodes()
            .any { it.size.height > 0 }

    private fun assertRowAtEnd(index: Int) {
        val list = composeRule.selectListBounds()
        assertEquals((list.bottom - MARGIN).value, composeRule.rowBounds(index).bottom.value, 0.01f)
        assertTrue("row is above the list", composeRule.rowBounds(index).top >= list.top)
    }

    private fun assertRowHidden(index: Int) =
        assertTrue("row is visible", composeRule.rowBounds(index).bottom > composeRule.selectListBounds().bottom)

    private companion object {
        const val COUNT = 40
        const val TARGET = 34
        const val MAX_FRAMES = 10
        val MARGIN = 8.dp
    }
}
