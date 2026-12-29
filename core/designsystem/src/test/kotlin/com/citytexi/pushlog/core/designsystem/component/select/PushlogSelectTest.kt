package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.pressEscape
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogSelectTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableStateOf<Int?>(null)
    private var groups by mutableStateOf(listOf(PushlogSelectGroup(numberedItems(3))))
    private var width by mutableStateOf(320.dp)
    private var top by mutableStateOf(100.dp)
    private val changes = mutableListOf<Int>()

    @Test
    fun pickNotifiesOnceAndCloses() {
        show()
        open()
        composeRule.selectOption(1).performClick()
        assertClosedWith(1)

        open()
        composeRule.selectOption(2).performSemanticsAction(SemanticsActions.OnClick)
        assertClosedWith(1, 2)
        assertEquals("$SELECT_NAME, ${itemLabel(2)}", composeRule.selectTriggerName())
    }

    @Test
    fun twoPicksInOneFrameNotifyOnce() {
        show()
        open()
        val first = composeRule.selectOption(0).clickAction()
        val second = composeRule.selectOption(1).clickAction()
        composeRule.runOnUiThread {
            first()
            second()
        }
        assertClosedWith(0)

        open()
        val third = composeRule.selectOption(2).clickAction()
        composeRule.runOnUiThread {
            third()
            sendBack()
        }
        assertClosedWith(0, 2)

        open()
        val afterBack = composeRule.selectOption(1).clickAction()
        composeRule.runOnUiThread {
            sendBack()
            afterBack()
        }
        assertClosedWith(0, 2)
    }

    @Test
    fun pickingSelectedItemClosesSilently() {
        value = 1
        show()
        open()
        composeRule.selectOption(1).performClick()
        assertClosedWith()

        open()
        composeRule.selectOption(1).performSemanticsAction(SemanticsActions.OnClick)
        assertClosedWith()
    }

    @Test
    fun dismissKeepsValue() {
        value = 1
        groups =
            listOf(
                PushlogSelectGroup(numberedItems(3), label = GROUP),
                PushlogSelectGroup(listOf(PushlogSelectItem(LAST, itemLabel(LAST)))),
            )
        show()
        listOf(
            { composeRule.tapOutside() },
            { composeRule.pressBack() },
            { composeRule.pressEscape() },
            { composeRule.selectPane().performSemanticsAction(SemanticsActions.Dismiss) },
        ).forEach { dismiss ->
            open()
            dismiss()
            assertClosedWith()
        }

        open()
        val pane = composeRule.selectPane().getUnclippedBoundsInRoot()
        val divider = (composeRule.rowBounds(2).bottom + composeRule.rowBounds(LAST).top) / 2 - pane.top
        composeRule.onNodeWithText(GROUP).performClick()
        listOf(4.dp, divider, pane.bottom - pane.top - 4.dp).forEach { y ->
            composeRule.selectPane().performTouchInput { click(Offset(centerX, y.toPx())) }
        }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        composeRule.selectOption(1).assertExists()
        assertEquals(emptyList<Int>(), changes)
    }

    @Test
    fun listFollowsTriggerWidth() {
        show()
        open()
        assertListWidth(280.dp)
        width = 260.dp
        composeRule.waitForIdle()
        assertListWidth(220.dp)
    }

    @Test
    fun listSideFollowsRoom() {
        groups = listOf(PushlogSelectGroup(numberedItems(40)))
        show()
        assertListPlace(anchorTop = 100.dp, listTop = 160.dp, height = 480.dp)
        assertListPlace(anchorTop = 500.dp, listTop = 12.dp, height = 480.dp)
        assertListPlace(anchorTop = 480.dp, listTop = 8.dp, height = 464.dp)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun prefixIconRule() {
        val own = RecordingPainter()
        val fallback = RecordingPainter()
        groups =
            listOf(PushlogSelectGroup(listOf(PushlogSelectItem(0, itemLabel(0), prefixIcon = own), PushlogSelectItem(1, itemLabel(1)))))
        show(prefixIcon = fallback)
        // 같은 모습이 이어지면 다시 그리지 않아 셀 수 없다. 앞뒤의 문구가 다르게 늘어놓는다.
        listOf(0 to own, null to fallback, 1 to fallback, MISSING to fallback).forEach { (selected, expected) ->
            value = selected
            composeRule.waitForIdle()
            listOf(own, fallback).forEach { it.drawn = false }
            composeRule.selectTrigger().captureToImage()
            assertEquals("own icon for $selected", expected === own, own.drawn)
            assertEquals("prefixIcon for $selected", expected === fallback, fallback.drawn)
        }
    }

    @Test
    fun missingValueShowsPlaceholder() {
        value = MISSING
        show()
        assertEquals("$SELECT_NAME, $PLACEHOLDER", composeRule.selectTriggerName())
        assertEquals(emptyList<Int>(), changes)

        groups = listOf(PushlogSelectGroup(numberedItems(MISSING + 1)))
        composeRule.waitForIdle()
        assertEquals("$SELECT_NAME, ${itemLabel(MISSING)}", composeRule.selectTriggerName())
    }

    private fun assertListPlace(
        anchorTop: Dp,
        listTop: Dp,
        height: Dp,
    ) {
        top = anchorTop
        composeRule.waitForIdle()
        val trigger = composeRule.selectTrigger().getUnclippedBoundsInRoot()
        assertEquals(anchorTop, trigger.top)
        assertEquals(anchorTop + 52.dp, trigger.bottom)
        open()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        val list = composeRule.selectPane().getUnclippedBoundsInRoot()
        assertEquals(listTop, list.top)
        assertEquals(height, list.bottom - list.top)
        composeRule.pressBack()
    }

    /** 바깥 여백 20dp를 뺀 트리거의 너비가 [expected]이고 목록이 그것과 같은 자리에 있다. */
    private fun assertListWidth(expected: Dp) {
        val trigger = composeRule.selectTrigger().getUnclippedBoundsInRoot()
        val list = composeRule.selectPane().getUnclippedBoundsInRoot()
        assertEquals(expected, trigger.right - trigger.left)
        assertEquals(trigger.left, list.left)
        assertEquals(trigger.right, list.right)
    }

    private fun assertClosedWith(vararg expected: Int) {
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        assertEquals(expected.toList(), changes)
    }

    private fun open() {
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun show(prefixIcon: Painter? = null) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    PushlogSelect(
                        value = value,
                        onValueChange = {
                            changes += it
                            value = it
                        },
                        groups = groups,
                        modifier = Modifier.offset(y = top).width(width).padding(horizontal = 20.dp),
                        placeholder = PLACEHOLDER,
                        prefixIcon = prefixIcon,
                        contentDescription = SELECT_NAME,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val GROUP = "묶음"
        const val LAST = 3
        const val MISSING = 9
        const val PLACEHOLDER = "고르세요"
    }
}
