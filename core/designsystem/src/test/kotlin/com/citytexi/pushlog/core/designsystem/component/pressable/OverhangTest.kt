package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class OverhangTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var overhang by mutableStateOf<Modifier>(Modifier)
    private var reported = IntSize.Zero
    private var contentSize = IntSize.Zero
    private var reportedAt = IntOffset.Zero
    private var contentAt = IntOffset.Zero

    @Test
    fun axesShrinkAndShiftSeparately() {
        show(Modifier.overhang(horizontal = 14.dp, vertical = 8.dp))

        assertEquals(IntSize(32, 24), reported)
        assertEquals(IntSize(60, 40), contentSize)
        assertEquals(IntOffset(-14, -8), contentAt - reportedAt)
    }

    @Test
    fun singleValueEqualsSameValueOnBothAxes() {
        show(Modifier.overhang(8.dp))
        val single = Triple(reported, contentSize, contentAt - reportedAt)

        overhang = Modifier.overhang(8.dp, 8.dp)
        composeRule.waitForIdle()

        assertEquals(single, Triple(reported, contentSize, contentAt - reportedAt))
        assertEquals(IntSize(44, 24), reported)
    }

    @Test
    fun zeroKeepsSize() {
        show(Modifier.overhang(0.dp))

        assertEquals(IntSize(60, 40), reported)
        assertEquals(IntOffset.Zero, contentAt - reportedAt)
    }

    @Test
    fun nonPositiveAxisCountsAsZero() {
        show(Modifier.overhang(horizontal = (-5).dp, vertical = 8.dp))
        assertEquals(IntSize(60, 24), reported)
        assertEquals(IntOffset(0, -8), contentAt - reportedAt)

        overhang = Modifier.overhang(horizontal = 14.dp, vertical = 0.dp)
        composeRule.waitForIdle()
        assertEquals(IntSize(32, 40), reported)
        assertEquals(IntOffset(-14, 0), contentAt - reportedAt)
    }

    private fun show(modifier: Modifier) {
        overhang = modifier
        composeRule.setContent {
            Box(Modifier.padding(50.dp)) {
                Box(
                    Modifier
                        .onSizeChanged { reported = it }
                        .onGloballyPositioned { reportedAt = it.positionInRoot().round() }
                        .then(overhang)
                        .onSizeChanged { contentSize = it }
                        .onGloballyPositioned { contentAt = it.positionInRoot().round() }
                        .size(60.dp, 40.dp),
                )
            }
        }
        composeRule.waitForIdle()
    }
}
