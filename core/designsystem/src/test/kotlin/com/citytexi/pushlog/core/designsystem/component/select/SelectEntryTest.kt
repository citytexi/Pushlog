package com.citytexi.pushlog.core.designsystem.component.select

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectEntryTest {
    private val first = PushlogSelectItem("A", "가")
    private val second = PushlogSelectItem("B", "나", enabled = false)
    private val third = PushlogSelectItem("C", "다")

    @Test
    fun groupsAreSeparatedAndIndexesContinue() {
        val entries =
            selectEntries(
                listOf(
                    PushlogSelectGroup(listOf(first, second), "앞"),
                    PushlogSelectGroup(listOf(third), "뒤"),
                ),
            )

        assertEquals(
            listOf(
                SelectEntry.Label("앞"),
                SelectEntry.Item(0, first),
                SelectEntry.Item(1, second),
                SelectEntry.Divider,
                SelectEntry.Label("뒤"),
                SelectEntry.Item(2, third),
            ),
            entries,
        )
    }

    @Test
    fun emptyGroupLeavesNoLabelOrDivider() {
        val entries =
            selectEntries(
                listOf(
                    PushlogSelectGroup(emptyList<PushlogSelectItem<String>>(), "빈 앞"),
                    PushlogSelectGroup(listOf(first)),
                    PushlogSelectGroup(emptyList(), "빈 가운데"),
                    PushlogSelectGroup(listOf(third)),
                    PushlogSelectGroup(emptyList(), "빈 뒤"),
                ),
            )

        assertEquals(
            listOf(SelectEntry.Item(0, first), SelectEntry.Divider, SelectEntry.Item(1, third)),
            entries,
        )
    }

    @Test
    fun groupWithoutLabelHasNoLabelEntry() {
        val entries = selectEntries(listOf(PushlogSelectGroup(listOf(first))))

        assertEquals(listOf(SelectEntry.Item(0, first)), entries)
    }
}
