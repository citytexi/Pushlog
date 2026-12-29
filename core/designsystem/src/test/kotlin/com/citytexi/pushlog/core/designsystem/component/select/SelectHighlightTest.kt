package com.citytexi.pushlog.core.designsystem.component.select

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectHighlightTest {
    @Test
    fun indexWrapsAtBothEnds() {
        val items = items(true, true, true)

        assertEquals(0, items.enabledIndexFrom(2, 1))
        assertEquals(2, items.enabledIndexFrom(0, -1))
    }

    @Test
    fun indexSkipsDisabled() {
        val items = items(false, true, false, true, false)

        assertEquals(3, items.enabledIndexFrom(1, 1))
        assertEquals(1, items.enabledIndexFrom(3, -1))
        assertEquals(1, items.enabledIndexFrom(3, 1))
        assertEquals(3, items.enabledIndexFrom(2, 1))
        assertEquals(1, items.firstEnabledIndex())
        assertEquals(3, items.lastEnabledIndex())
    }

    @Test
    fun indexIsNullWhenAllDisabled() {
        val items = items(false, false)

        assertNull(items.enabledIndexFrom(0, 1))
        assertNull(items.enabledIndexFrom(0, -1))
        assertNull(items.firstEnabledIndex())
        assertNull(items.lastEnabledIndex())
    }

    @Test
    fun indexStaysWithSingleEnabled() {
        val items = items(false, true, false)

        assertEquals(1, items.enabledIndexFrom(1, 1))
        assertEquals(1, items.enabledIndexFrom(1, -1))
    }

    @Test
    fun indexIsNullForEmptyList() {
        val items = items()

        assertNull(items.enabledIndexFrom(0, 1))
        assertNull(items.firstEnabledIndex())
        assertNull(items.lastEnabledIndex())
    }

    @Test
    fun startIndexPicksEarliestSelectedInList() {
        assertEquals(1, items(true, true, true).startIndex(listOf(2, 1)))
    }

    @Test
    fun startIndexKeepsDisabledSelected() {
        assertEquals(1, items(true, false).startIndex(listOf(1)))
    }

    @Test
    fun startIndexFallsBackToFirstEnabled() {
        assertEquals(1, items(false, true).startIndex(emptyList()))
        assertEquals(1, items(false, true).startIndex(listOf(9)))
        assertNull(items(false).startIndex(emptyList()))
    }

    @Test
    fun mouseMoveReplacesKeyboard() {
        val highlight = SelectHighlight { true }

        highlight.moveByKeyboard(1)
        assertTrue(highlight.byKeyboard)
        highlight.moveByMouse(3)

        assertEquals(3, highlight.index)
        assertFalse(highlight.byKeyboard)
    }

    @Test
    fun keyboardMovesCountRepeatedMoves() {
        val highlight = SelectHighlight { true }

        repeat(2) { highlight.moveByKeyboard(1) }
        assertEquals(2, highlight.keyboardMoves)
        highlight.moveByMouse(1)
        assertEquals(2, highlight.keyboardMoves)
    }

    @Test
    fun clearRemovesHighlight() {
        val highlight = SelectHighlight { true }
        highlight.moveByKeyboard(1)

        highlight.clear()

        assertNull(highlight.index)
        assertFalse(highlight.byKeyboard)
    }

    /** 값이 곧 순번인 항목. */
    private fun items(vararg enabled: Boolean) =
        enabled.mapIndexed { index, isEnabled -> PushlogSelectItem(index, "$index", enabled = isEnabled) }
}
