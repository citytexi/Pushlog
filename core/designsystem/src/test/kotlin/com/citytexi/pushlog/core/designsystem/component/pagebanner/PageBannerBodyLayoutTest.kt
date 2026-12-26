package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.ui.unit.Constraints
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageBannerBodyLayoutTest {
    @Test
    fun exactWidthFits() = assertTrue(fitsBeside(bodyWidth = 100, gap = 6, actionWidth = 50, available = 156))

    @Test
    fun onePixelShortDoesNotFit() = assertFalse(fitsBeside(bodyWidth = 100, gap = 6, actionWidth = 50, available = 155))

    @Test
    fun unboundedWidthFits() = assertTrue(fitsBeside(bodyWidth = 100, gap = 6, actionWidth = 50, available = Constraints.Infinity))
}
