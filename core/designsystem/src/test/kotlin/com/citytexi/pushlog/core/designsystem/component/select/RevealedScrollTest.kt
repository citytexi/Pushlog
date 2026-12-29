package com.citytexi.pushlog.core.designsystem.component.select

import org.junit.Assert.assertEquals
import org.junit.Test

/** 뷰포트 100, 내용 500, 여백 8에서 줄을 보이게 하는 스크롤 값. */
class RevealedScrollTest {
    @Test
    fun visibleRowKeepsScroll() {
        assertEquals(50, revealed(top = 60, bottom = 100, scroll = 50))
        assertEquals("both edges touch", 52, revealed(top = 60, bottom = 144, scroll = 52))
    }

    @Test
    fun rowAboveAlignsToStart() = assertEquals(92, revealed(top = 100, bottom = 140, scroll = 200))

    @Test
    fun rowBelowAlignsToEnd() = assertEquals(248, revealed(top = 300, bottom = 340, scroll = 0))

    @Test
    fun marginCountsAsPartOfRow() {
        assertEquals(92, revealed(top = 100, bottom = 140, scroll = 93))
        assertEquals(48, revealed(top = 100, bottom = 140, scroll = 47))
    }

    @Test
    fun rowLongerThanViewportAlignsToStart() {
        assertEquals("from above", 192, revealed(top = 200, bottom = 290, scroll = 0))
        assertEquals("from below", 192, revealed(top = 200, bottom = 290, scroll = 300))
        assertEquals("already covering the viewport", 192, revealed(top = 200, bottom = 350, scroll = 220))
    }

    @Test
    fun resultStaysInRange() {
        assertEquals(0, revealed(top = 4, bottom = 44, scroll = 50))
        assertEquals(400, revealed(top = 470, bottom = 500, scroll = 0))
        assertEquals("content fits", 0, revealedScroll(top = 8, bottom = 48, margin = 8, scroll = 0, viewport = 100, maxScroll = 0))
    }

    private fun revealed(
        top: Int,
        bottom: Int,
        scroll: Int,
    ): Int = revealedScroll(top, bottom, margin = 8, scroll = scroll, viewport = 100, maxScroll = 400)
}
