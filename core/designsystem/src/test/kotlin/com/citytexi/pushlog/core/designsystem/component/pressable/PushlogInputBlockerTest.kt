package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogInputBlockerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var blocked by mutableStateOf(false)
    private var taps = 0
    private var dragged = 0f

    @Test
    fun blockedAreaSwallowsTapAndDrag() {
        blocked = true
        setArea()
        tapAndDrag()
        assertEquals(0, taps)
        assertEquals(0f, dragged)
    }

    @Test
    fun unblockedAreaPassesInput() {
        setArea()
        tapAndDrag()
        assertEquals(1, taps)
        assertTrue("dragged $dragged", dragged > 0f)
    }

    @Test
    fun blockingDuringPressCancelsTap() {
        setArea()
        composeRule.onNodeWithTag(TAG).performTouchInput { down(center) }
        blocked = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TAG).performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0, taps)
    }

    private fun setArea() {
        composeRule.setContent {
            Box(Modifier.size(200.dp).testTag(TAG).pushlogInputBlocker(blocked)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .draggable(rememberDraggableState { dragged += it }, Orientation.Vertical)
                        .clickable { taps++ },
                )
            }
        }
    }

    private fun tapAndDrag() {
        composeRule.onNodeWithTag(TAG).performTouchInput { click() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TAG).performTouchInput {
            down(Offset(centerX, top + 1f))
            repeat(5) { moveBy(Offset(0f, height / 10f)) }
            up()
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TAG = "area"
    }
}
