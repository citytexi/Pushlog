package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogTouchObserverTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()
    private var observed by mutableStateOf(true)
    private var taps = 0
    private var siblingTaps = 0

    @Test
    fun twoFingersAreOneTouch() {
        setArea()
        area().performTouchInput {
            down(0, center)
            down(1, center + Offset(20f, 0f))
            moveBy(0, Offset(0f, 5f))
            up(0)
        }
        assertEquals(listOf(START), events)

        area().performTouchInput { up(1) }
        assertEquals(listOf(START, END), events)
    }

    @Test
    fun childStillReceivesTap() {
        setArea()
        area().performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(1, taps)
        assertEquals(listOf(START, END), events)
    }

    @Test
    fun systemCancelEndsTouch() {
        setArea()
        area().performTouchInput {
            down(center)
            cancel()
        }

        assertEquals(listOf(START, END), events)
    }

    @Test
    fun removingNodeDuringTouchEndsItOnce() {
        setArea()
        area().performTouchInput { down(center) }
        observed = false
        composeRule.waitForIdle()
        assertEquals(listOf(START, END), events)

        area().performTouchInput { up() }
        assertEquals(listOf(START, END), events)
    }

    @Test
    fun mouseIsNotTouch() {
        setArea()
        area().performMouseInput { click() }
        composeRule.waitForIdle()

        assertEquals("mouse still reaches the child", 1, taps)
        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun siblingBehindDoesNotReceiveTap() {
        composeRule.setContent {
            Box(Modifier.size(200.dp).testTag(TAG)) {
                Box(Modifier.fillMaxSize().clickable { siblingTaps++ })
                Box(Modifier.fillMaxSize().observer())
            }
        }
        area().performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals(listOf(START, END), events)
        assertEquals(0, siblingTaps)
    }

    private fun area() = composeRule.onNodeWithTag(TAG)

    private fun Modifier.observer() = pushlogTouchObserver(onTouchStart = { events += START }, onTouchEnd = { events += END })

    private fun setArea() {
        composeRule.setContent {
            Box(Modifier.size(200.dp).testTag(TAG).then(if (observed) Modifier.observer() else Modifier)) {
                Box(Modifier.fillMaxSize().clickable { taps++ })
            }
        }
    }

    private companion object {
        const val TAG = "area"
        const val START = "start"
        const val END = "end"
    }
}
