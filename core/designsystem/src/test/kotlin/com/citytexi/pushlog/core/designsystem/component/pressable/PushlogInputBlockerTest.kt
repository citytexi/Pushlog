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
import androidx.compose.ui.test.performMouseInput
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

    @Test
    fun blockedIsReadPerEvent() {
        // 스냅샷 상태가 아니라서 값이 바뀌어도 재조합이 없다.
        var plainBlocked = true
        setArea { plainBlocked }
        tap()
        assertEquals("blocked", 0, taps)
        plainBlocked = false
        tap()
        assertEquals("unblocked", 1, taps)
        plainBlocked = true
        tap()
        assertEquals("blocked again", 1, taps)
    }

    @Test
    fun gestureStartedWhileBlockedIsIgnoredUntilLifted() {
        blocked = true
        setArea()
        val area = composeRule.onNodeWithTag(TAG)
        area.performTouchInput { down(0, Offset(centerX - 10f, top + 1f)) }
        blocked = false
        composeRule.waitForIdle()
        area.performTouchInput { repeat(5) { moveBy(0, Offset(0f, height / 10f)) } }
        assertEquals("same finger", 0f, dragged)
        // 처음 손가락을 떼도 다른 손가락이 남아 있으면 같은 손짓이다.
        area.performTouchInput {
            down(1, Offset(centerX + 10f, top + 1f))
            up(0)
            repeat(5) { moveBy(1, Offset(0f, height / 10f)) }
            up(1)
        }
        composeRule.waitForIdle()
        assertEquals("second finger", 0f, dragged)
        assertEquals(0, taps)
        tapAndDrag()
        assertEquals("a new tap works", 1, taps)
        assertTrue("a new drag works: $dragged", dragged > 0f)
    }

    @Test
    fun mouseWorksAfterReleaseFromBlockedPress() {
        blocked = true
        setArea()
        val area = composeRule.onNodeWithTag(TAG)
        area.performMouseInput {
            moveTo(center)
            press()
        }
        blocked = false
        composeRule.waitForIdle()
        area.performMouseInput { release() }
        composeRule.waitForIdle()
        assertEquals("press started while blocked", 0, taps)
        // 마우스는 떼도 포인터가 사라지지 않는다.
        area.performMouseInput {
            press()
            release()
        }
        composeRule.waitForIdle()
        assertEquals(1, taps)
    }

    private fun setArea(isBlocked: () -> Boolean = { blocked }) {
        composeRule.setContent {
            Box(Modifier.size(200.dp).testTag(TAG).pushlogInputBlocker(isBlocked)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .draggable(rememberDraggableState { dragged += it }, Orientation.Vertical)
                        .clickable { taps++ },
                )
            }
        }
    }

    private fun tap() = composeRule.onNodeWithTag(TAG).performTouchInput { click() }

    private fun tapAndDrag() {
        tap()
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
