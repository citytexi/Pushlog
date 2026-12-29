package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SelectSelectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val changes = mutableListOf<List<String>>()
    private lateinit var selection: SelectSelection<String>

    @Test
    fun twoTogglesBeforeCompositionKeepBoth() {
        show(emptyList())

        composeRule.runOnUiThread {
            selection.toggle("A")
            selection.toggle("B")
        }

        assertEquals(listOf(listOf("A"), listOf("A", "B")), changes)
    }

    @Test
    fun sameToggleTwiceBeforeCompositionReturns() {
        show(emptyList())

        composeRule.runOnUiThread {
            selection.toggle("A")
            selection.toggle("A")
        }

        assertEquals(listOf(listOf("A"), emptyList<String>()), changes)
    }

    @Test
    fun rejectedChangeResetsBase() {
        show(emptyList())

        composeRule.runOnUiThread { selection.toggle("A") }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { selection.toggle("B") }

        assertEquals(listOf(listOf("A"), listOf("B")), changes)
    }

    @Test
    fun toggleRemovesEveryEqualValue() {
        show(listOf("A", "B", "A"))

        composeRule.runOnUiThread { selection.toggle("A") }

        assertEquals(listOf(listOf("B")), changes)
    }

    @Test
    fun replaceWithSameValueIsSilent() {
        show(listOf("A"), multiple = false)

        composeRule.runOnUiThread { selection.replace("A") }

        assertEquals(emptyList<List<String>>(), changes)
    }

    @Test
    fun valueNotInItemsIsKept() {
        show(listOf("X"))

        composeRule.runOnUiThread { selection.toggle("A") }

        assertEquals(listOf(listOf("X", "A")), changes)
    }

    @Test
    fun inPlaceChangeIsUsedByNextToggle() {
        val values = mutableStateListOf("A")
        show(values)

        composeRule.runOnUiThread { values.add("B") }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { selection.toggle("C") }

        assertEquals(listOf(listOf("A", "B", "C")), changes)
    }

    @Test
    fun inPlaceChangeBeforeCompositionDoesNotMoveBase() {
        val values = mutableStateListOf("A")
        show(values)

        composeRule.runOnUiThread {
            values.add("B")
            selection.toggle("C")
        }

        assertEquals(listOf(listOf("A", "C")), changes)
    }

    @Test
    fun newValuesAndCallbackReplaceOldOnes() {
        var values by mutableStateOf(listOf("A"))
        val later = mutableListOf<List<String>>()
        var onChange by mutableStateOf<(List<String>) -> Unit>({ changes += it })
        composeRule.setContent { selection = rememberSelectSelection(values, multiple = true, onChange = onChange) }
        composeRule.waitForIdle()
        assertEquals(listOf("A"), selection.values)

        composeRule.runOnIdle {
            values = listOf("B")
            onChange = { later += it }
        }
        composeRule.waitForIdle()
        assertEquals(listOf("B"), selection.values)
        composeRule.runOnUiThread { selection.toggle("C") }

        assertEquals(emptyList<List<String>>(), changes)
        assertEquals(listOf(listOf("B", "C")), later)
    }

    @Test
    fun replaceWithOtherValueSendsOnlyNewValue() {
        show(listOf("A"), multiple = false)

        composeRule.runOnUiThread { selection.replace("B") }

        assertEquals(listOf(listOf("B")), changes)
    }

    /** 콜백은 알림을 기록만 하고 값을 바꾸지 않는다. */
    private fun show(
        values: List<String>,
        multiple: Boolean = true,
    ) {
        composeRule.setContent {
            selection = rememberSelectSelection(values, multiple) { changes += it }
        }
        composeRule.waitForIdle()
    }
}
