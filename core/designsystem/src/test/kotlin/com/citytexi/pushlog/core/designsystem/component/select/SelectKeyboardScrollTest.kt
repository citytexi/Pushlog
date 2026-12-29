package com.citytexi.pushlog.core.designsystem.component.select

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 키보드로 옮긴 뒤의 스크롤 자리. 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectKeyboardScrollTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val scenario = ActivityScenario.launch(ComponentActivity::class.java)

    @After
    fun closeActivity() {
        setAnimatorScale(1f)
        scenario.close()
    }

    @Test
    fun oneScrollAfterShrink() = assertOneScroll()

    @Test
    fun oneScrollAfterShrinkWithoutAnimations() {
        setAnimatorScale(0f)
        assertOneScroll()
    }

    // 강조가 이미 그 항목에 있어도 다시 보이게 한다.
    @Test
    fun homeRevealsHighlightedRowAfterPageDown() {
        show(selected = 0)
        openWithEnter()
        press(Key.PageDown)
        assertTrue("first row is visible", composeRule.rowBounds(0).bottom <= paneBounds().top)
        press(Key.MoveHome)
        assertEquals(0f, composeRule.scrollValue())
        composeRule.selectOption(0).assertIsFocused()
    }

    private fun assertOneScroll() {
        show(selected = SELECTED)
        openWithEnter()
        composeRule.selectOption(SELECTED).assertIsFocused()
        val height = paneBounds().height
        assertScrollsTo(SELECTED) { composeRule.dispatchInsets(statusBar = 0, navigationBar = 300) }
        assertTrue("list did not shrink", paneBounds().height < height)

        press(Key.MoveHome)
        assertScrollsTo(COUNT - 1) { press(Key.DirectionUp) }
        press(Key.MoveHome)
        val bottom = paneBounds().bottom
        val hidden = (0 until COUNT).first { composeRule.rowBounds(it).bottom > bottom }
        repeat(hidden - 1) { press(Key.DirectionDown) }
        assertScrollsTo(hidden) { press(Key.Tab) }
        assertScrollsTo(hidden + 1) { press(Key.DirectionDown) }
        composeRule.pressBack()
    }

    /** [move]를 하면 [index]가 포커스를 갖고, 스크롤이 하기 전의 자리에서 구한 [revealedScroll]과 같다. */
    private fun assertScrollsTo(
        index: Int,
        move: () -> Unit,
    ) {
        val before = composeRule.scrollValue().toInt()
        val origin = paneBounds().top - before.dp
        val row = composeRule.rowBounds(index)
        move()
        val expected =
            revealedScroll(
                top = (row.top - origin).value.toInt(),
                bottom = (row.bottom - origin).value.toInt(),
                margin = MARGIN,
                scroll = before,
                viewport = paneBounds().height.value.toInt(),
                maxScroll = composeRule.scrollRange().maxValue().toInt(),
            )
        assertTrue("nothing to scroll", expected != before)
        assertEquals(expected.toFloat(), composeRule.scrollValue())
        composeRule.selectOption(index).assertIsFocused()
    }

    private fun paneBounds() = composeRule.selectPane().getUnclippedBoundsInRoot()

    private fun openWithEnter() {
        composeRule.selectTrigger().requestFocus()
        composeRule.selectTrigger().performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun press(key: Key) {
        composeRule.selectPane().performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun show(selected: Int) {
        // 터치 방식에서는 줄이 포커스를 받지 않는다.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        scenario.onActivity { activity ->
            val view = ComposeView(activity)
            view.setContent {
                PushlogTheme(darkTheme = false) {
                    Box(Modifier.fillMaxSize()) {
                        PushlogSelect(
                            value = selected,
                            onValueChange = {},
                            groups = listOf(PushlogSelectGroup(numberedItems(COUNT))),
                            contentDescription = SELECT_NAME,
                        )
                    }
                }
            }
            activity.setContentView(view)
        }
        composeRule.waitForIdle()
    }

    private fun setAnimatorScale(scale: Float) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        composeRule.waitForIdle()
    }

    private companion object {
        const val COUNT = 40
        const val SELECTED = 20
        const val MARGIN = 8
    }
}
