package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogMultiSelectTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var values by mutableStateOf(emptyList<Int>())
    private var groups by mutableStateOf(listOf(PushlogSelectGroup(numberedItems(3))))
    private var formatValues by mutableStateOf<((List<PushlogSelectItem<Int>>) -> String)?>(null)
    private val changes = mutableListOf<List<Int>>()

    @Test
    fun togglesStayOpenInPickOrder() {
        show()
        open()
        composeRule.selectOption(1).performClick()
        composeRule.selectOption(0).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(listOf(1), listOf(1, 0)), changes)
        composeRule.assertSelectWindows(1)
        composeRule.selectOption(0).assertIsSelected()
        composeRule.selectOption(1).assertIsSelected()
        composeRule.selectOption(2).assertIsNotSelected()
    }

    @Test
    fun togglesInOneFrameKeepBoth() {
        show()
        open()
        val first = composeRule.selectOption(0).clickAction()
        val second = composeRule.selectOption(1).clickAction()
        composeRule.runOnUiThread {
            first()
            second()
        }
        assertEquals(listOf(listOf(0), listOf(0, 1)), changes)
    }

    @Test
    fun toggleAfterDismissRequestIsIgnored() {
        show()
        open()
        val toggle = composeRule.selectOption(0).clickAction()
        composeRule.runOnUiThread {
            sendBack()
            toggle()
        }
        composeRule.waitForIdle()
        assertEquals(emptyList<List<Int>>(), changes)
        composeRule.assertSelectWindows(0)
    }

    @Test
    fun toggleDuringExitIsIgnored() {
        show()
        open()
        val toggle = composeRule.selectOption(0).clickAction()
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { sendBack() }
        composeRule.mainClock.advanceTimeBy(48)
        composeRule.assertSelectWindows(1)
        composeRule.runOnUiThread { toggle() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(emptyList<List<Int>>(), changes)
        composeRule.assertSelectWindows(0)
    }

    @Test
    fun triggerText() {
        values = listOf(2, MISSING, 0)
        show()
        assertTriggerText("${itemLabel(2)}, ${itemLabel(0)}")

        val received = mutableListOf<List<Int>>()
        formatValues = { items ->
            received += items.map { it.value }
            "${items.size}개"
        }
        composeRule.waitForIdle()
        assertTriggerText("2개")
        assertEquals(setOf(listOf(2, 0)), received.toSet())

        received.clear()
        values = listOf(MISSING)
        composeRule.waitForIdle()
        assertTriggerText(PLACEHOLDER)
        assertEquals(emptyList<List<Int>>(), received)
    }

    @Test
    fun emptyFormattedTextDoesNotFallBackToPlaceholder() {
        values = listOf(0)
        formatValues = { "" }
        show()
        assertTriggerText("")
    }

    @Test
    fun triggerTextFollowsInPlaceChange() {
        val inPlaceValues = mutableStateListOf(0)
        val inPlaceGroups = mutableStateListOf(PushlogSelectGroup(numberedItems(2)))
        var unit by mutableStateOf("개")
        values = inPlaceValues
        groups = inPlaceGroups
        show()
        assertTriggerText(itemLabel(0))

        composeRule.runOnIdle { inPlaceValues += 2 }
        composeRule.waitForIdle()
        assertTriggerText(itemLabel(0))
        composeRule.runOnIdle { inPlaceGroups += PushlogSelectGroup(listOf(PushlogSelectItem(2, itemLabel(2)))) }
        composeRule.waitForIdle()
        assertTriggerText("${itemLabel(0)}, ${itemLabel(2)}")
        composeRule.runOnIdle { inPlaceValues.removeAt(0) }
        composeRule.waitForIdle()
        assertTriggerText(itemLabel(2))

        formatValues = { "${it.size}$unit" }
        composeRule.waitForIdle()
        assertTriggerText("1개")
        unit = "건"
        composeRule.waitForIdle()
        assertTriggerText("1건")

        open()
        composeRule.runOnIdle { inPlaceGroups += PushlogSelectGroup(listOf(PushlogSelectItem(3, itemLabel(3)))) }
        composeRule.waitForIdle()
        composeRule.selectOption(3).assertExists()
    }

    @Test
    fun prefixIconRule() {
        val own = RecordingPainter()
        val fallback = RecordingPainter()
        groups =
            listOf(PushlogSelectGroup(listOf(PushlogSelectItem(0, itemLabel(0), prefixIcon = own), PushlogSelectItem(1, itemLabel(1)))))
        show(prefixIcon = fallback)
        listOf(
            listOf(0) to own,
            listOf(0, 1) to fallback,
            listOf(1) to fallback,
            listOf(0, MISSING) to fallback,
            emptyList<Int>() to fallback,
        ).forEach { (selected, expected) ->
            values = selected
            composeRule.waitForIdle()
            listOf(own, fallback).forEach { it.drawn = false }
            composeRule.selectTrigger().captureToImage()
            assertEquals("own icon for $selected", expected === own, own.drawn)
            assertEquals("prefixIcon for $selected", expected === fallback, fallback.drawn)
        }
    }

    @Test
    fun duplicateValuesToggleTogether() {
        groups =
            listOf(PushlogSelectGroup(listOf(PushlogSelectItem(0, FRONT), PushlogSelectItem(0, BACK), PushlogSelectItem(1, itemLabel(1)))))
        values = listOf(0)
        show()
        assertTriggerText(FRONT)
        open()
        composeRule.onNodeWithText(FRONT).assertIsSelected()
        composeRule.onNodeWithText(BACK).assertIsSelected().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(emptyList<Int>()), changes)
        composeRule.onNodeWithText(FRONT).assertIsNotSelected()
        composeRule.onNodeWithText(BACK).assertIsNotSelected()
    }

    private fun assertTriggerText(expected: String) = assertEquals("$SELECT_NAME, $expected", composeRule.selectTriggerName())

    private fun open() {
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun show(prefixIcon: Painter? = null) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogMultiSelect(
                    values = values,
                    onValuesChange = {
                        changes += it
                        values = it
                    },
                    groups = groups,
                    placeholder = PLACEHOLDER,
                    prefixIcon = prefixIcon,
                    formatValues = formatValues,
                    contentDescription = SELECT_NAME,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private class RecordingPainter : Painter() {
        var drawn = false
        override val intrinsicSize = Size.Unspecified

        override fun DrawScope.onDraw() {
            drawn = true
        }
    }

    private companion object {
        const val PLACEHOLDER = "고르세요"
        const val FRONT = "앞"
        const val BACK = "뒤"
        const val MISSING = 9
    }
}
