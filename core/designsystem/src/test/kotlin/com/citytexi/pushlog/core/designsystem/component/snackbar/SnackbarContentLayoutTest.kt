package com.citytexi.pushlog.core.designsystem.component.snackbar

import org.junit.Assert.assertEquals
import org.junit.Test

class SnackbarContentLayoutTest {
    @Test
    fun shortActionStaysBesideMessage() {
        assertStacks(false, contentWidth = 302, messageWidth = 200, actionWidth = 60)
        assertStacks(false, contentWidth = 302, messageWidth = 400, actionWidth = 60)
    }

    @Test
    fun wideActionMovesBelowWhenMessageWouldWrap() = assertStacks(true, contentWidth = 302, messageWidth = 200, actionWidth = 180)

    @Test
    fun wideActionStaysWhenMessageFitsOneLine() = assertStacks(false, contentWidth = 302, messageWidth = 100, actionWidth = 180)

    @Test
    fun equalWidthsStayBeside() = assertStacks(false, contentWidth = 310, messageWidth = 400, actionWidth = 150)

    @Test
    fun actionWiderThanContentMovesBelow() = assertStacks(true, contentWidth = 302, messageWidth = 50, actionWidth = 400)

    private fun assertStacks(
        expected: Boolean,
        contentWidth: Int,
        messageWidth: Int,
        actionWidth: Int,
    ) = assertEquals(expected, stacksAction(contentWidth, messageWidth, actionWidth, gap = 10))
}
