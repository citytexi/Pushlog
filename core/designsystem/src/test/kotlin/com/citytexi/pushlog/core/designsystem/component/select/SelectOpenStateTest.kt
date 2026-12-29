package com.citytexi.pushlog.core.designsystem.component.select

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectOpenStateTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var value by mutableStateOf<Int?>(null)
    private var enabled by mutableStateOf(true)
    private var readOnly by mutableStateOf(false)
    private var itemCount = 3
    private var sheetVisible by mutableStateOf(false)
    private val changes = mutableListOf<Int>()

    @Test
    fun openListStaysWhenDisabled() = assertOpenListStays { enabled = !it }

    @Test
    fun openListStaysWhenReadOnly() = assertOpenListStays { readOnly = it }

    @Test
    fun disablingInOpeningCompositionDoesNotOpen() {
        showSelect()
        val click = composeRule.selectTrigger().clickAction()
        composeRule.runOnUiThread {
            click()
            enabled = false
        }
        composeRule.waitForIdle()
        assertEquals(0, ShadowDialog.getShownDialogs().size)
        enabled = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)

        // 대조군: 비활성으로 바꾸지 않으면 같은 동작으로 열린다.
        composeRule.runOnUiThread { click() }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    @Test
    fun disablingWhileReopeningFinishesExit() {
        showSelect()
        val click = composeRule.selectTrigger().clickAction()
        open()
        composeRule.mainClock.autoAdvance = false
        beginExit()
        composeRule.changeNow {
            click()
            enabled = false
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        enabled = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)

        // 대조군: 비활성으로 바꾸지 않으면 퇴장 중에 다시 열린다.
        open()
        composeRule.mainClock.autoAdvance = false
        beginExit()
        composeRule.changeNow { click() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    @Test
    fun restoreWhenInteractive() {
        showSelect()
        open()
        recreate()
        composeRule.assertSelectWindows(1)
        composeRule.selectOption(1).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(1), changes)
        composeRule.assertSelectWindows(0)
    }

    @Test
    fun restoreWhenDisabled() = assertNotRestored { enabled = !it }

    @Test
    fun restoreWhenReadOnly() = assertNotRestored { readOnly = it }

    @Test
    fun openAfterBlockedRestoreStartsOverWhenDisabled() = assertStartsOverAfterBlockedRestore { enabled = !it }

    @Test
    fun openAfterBlockedRestoreStartsOverWhenReadOnly() = assertStartsOverAfterBlockedRestore { readOnly = it }

    @Test
    fun restoreAfterReopeningKeepsScroll() {
        showLongSelect()
        open()
        composeRule.pressBack()
        open()
        scrollToTop()
        recreate()
        composeRule.assertSelectWindows(1)
        assertEquals(0f, composeRule.scrollValue())
    }

    @Test
    fun reopeningDuringExitKeepsScroll() {
        showLongSelect()
        val click = composeRule.selectTrigger().clickAction()
        open()
        scrollToTop()
        composeRule.mainClock.autoAdvance = false
        beginExit()
        composeRule.changeNow { click() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertEquals(0f, composeRule.scrollValue())
    }

    @Test
    fun closesWithParentSheet() {
        show { PushlogBottomSheet(sheetVisible, { sheetVisible = false }, title = "시트") { Select() } }
        sheetVisible = true
        composeRule.waitForIdle()
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(2)

        sheetVisible = false
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        sheetVisible = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        composeRule.selectTrigger().assertExists()

        // 시트가 사라지기 전에 다시 열면 select의 조합이 남아 있어, 닫힘을 기억하지 않으면 목록도 함께 열린다.
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(2)
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { sheetVisible = false }
        composeRule.mainClock.advanceTimeBy(48)
        composeRule.changeNow { sheetVisible = true }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertEquals(emptyList<Int>(), changes)
    }

    @Test
    fun closedDisabledIgnoresTap() {
        showSelect()
        enabled = false
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)

        enabled = true
        readOnly = true
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)

        readOnly = false
        open()
    }

    /** [block]은 막는 상태를 켜거나 끈다. */
    private fun assertOpenListStays(block: (Boolean) -> Unit) {
        showSelect()
        open()
        val heldClick = composeRule.selectOption(0).clickAction()
        block(true)
        composeRule.waitForIdle()
        composeRule.selectOption(0).performClick()
        composeRule.selectOption(1).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnUiThread { heldClick() }
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        assertEquals(emptyList<Int>(), changes)

        block(false)
        composeRule.waitForIdle()
        composeRule.selectOption(1).performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        assertEquals(listOf(1), changes)

        listOf({ composeRule.tapOutside() }, { composeRule.pressBack() }).forEach { dismiss ->
            open()
            block(true)
            composeRule.waitForIdle()
            dismiss()
            composeRule.assertSelectWindows(0)
            block(false)
            composeRule.waitForIdle()
            composeRule.assertSelectWindows(0)
        }
        assertEquals(listOf(1), changes)
    }

    private fun assertNotRestored(block: (Boolean) -> Unit) {
        showSelect()
        open()
        block(true)
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
        val created = ShadowDialog.getShownDialogs().size
        recreate()
        assertEquals(created, ShadowDialog.getShownDialogs().size)
        composeRule.assertSelectWindows(0)
        block(false)
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
    }

    /** 막혀서 쓰이지 않은 복원값이 나중에 새로 연 목록에 들어가면 고른 항목이 보이지 않는다. */
    private fun assertStartsOverAfterBlockedRestore(block: (Boolean) -> Unit) {
        showLongSelect()
        open()
        val revealed = composeRule.scrollValue()
        assertTrue("selection needs no scroll", revealed > 0f)
        scrollToTop()
        block(true)
        composeRule.waitForIdle()
        recreate()
        composeRule.assertSelectWindows(0)
        block(false)
        composeRule.waitForIdle()
        open()
        assertEquals(revealed, composeRule.scrollValue())
    }

    private fun showLongSelect() {
        itemCount = 50
        value = 40
        showSelect()
    }

    private fun scrollToTop() {
        composeRule.selectListScroller().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -10_000f) }
        composeRule.waitForIdle()
        assertEquals(0f, composeRule.scrollValue())
    }

    /** 뒤로 가기를 보내고 퇴장 모션의 중간까지 간다. 시계가 멈춰 있어야 한다. */
    private fun beginExit() {
        composeRule.changeNow { sendBack() }
        composeRule.mainClock.advanceTimeBy(48)
        composeRule.assertSelectWindows(1)
    }

    private fun open() {
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showSelect()
    }

    // 저장된 상태의 키는 호출한 자리에서 나온다. 다시 만들기 앞뒤가 같은 자리를 써야 복원된다.
    private fun showSelect() = show { Select() }

    @Composable
    private fun Select() {
        PushlogSelect(
            value = value,
            onValueChange = {
                changes += it
                value = it
            },
            groups = listOf(PushlogSelectGroup(numberedItems(itemCount))),
            contentDescription = SELECT_NAME,
            enabled = enabled,
            readOnly = readOnly,
        )
    }

    // 규칙의 setContent는 한 번만 부를 수 있어 다시 만든 Activity에 쓸 수 없다.
    private fun show(content: @Composable () -> Unit) {
        composeRule.activityRule.scenario.onActivity { activity ->
            val view = ComposeView(activity)
            view.setContent { PushlogTheme(darkTheme = false, content = content) }
            activity.setContentView(view)
        }
        composeRule.waitForIdle()
    }
}
