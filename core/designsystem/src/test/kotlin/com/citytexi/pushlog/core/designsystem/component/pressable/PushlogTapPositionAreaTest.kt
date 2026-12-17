package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.coroutines.cancellation.CancellationException

@RunWith(RobolectricTestRunner::class)
class PushlogTapPositionAreaTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tapReportsPosition() {
        var tapped: Offset? = null
        setArea(onTap = { tapped = it })
        node().performTouchInput { click(Offset(30f, 40f)) }
        composeRule.waitForIdle()
        assertEquals(Offset(30f, 40f), tapped)
    }

    @Test
    fun pressReportsPositionBeforeRelease() {
        var pressed: Offset? = null
        var released: Boolean? = null
        setArea(onPress = {
            pressed = it
            released = tryAwaitRelease()
        })
        node().performTouchInput { down(Offset(10f, 10f)) }
        composeRule.waitForIdle()
        assertEquals(Offset(10f, 10f), pressed)
        assertNull(released)
        node().performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(true, released)
    }

    @Test
    fun disabledIgnoresTouches() {
        var tapped: Offset? = null
        var pressed: Offset? = null
        setArea(enabled = false, onPress = { pressed = it }, onTap = { tapped = it })
        node().performTouchInput { click(Offset(30f, 40f)) }
        composeRule.waitForIdle()
        assertNull(pressed)
        assertNull(tapped)
    }

    @Test
    fun enabledChangeAtRuntimeTakesEffect() {
        var taps = 0
        var enabled by mutableStateOf(true)
        composeRule.setContent {
            Box(Modifier.size(100.dp).testTag(TAG).pushlogTapPositionArea(enabled = enabled, onTap = { taps++ }))
        }
        node().performTouchInput { click(Offset(30f, 40f)) }
        composeRule.waitForIdle()
        assertEquals(1, taps)
        enabled = false
        composeRule.waitForIdle()
        node().performTouchInput { click(Offset(30f, 40f)) }
        composeRule.waitForIdle()
        assertEquals("disabled at runtime ignores taps", 1, taps)
        enabled = true
        composeRule.waitForIdle()
        node().performTouchInput { click(Offset(30f, 40f)) }
        composeRule.waitForIdle()
        assertEquals("re-enabled at runtime accepts taps", 2, taps)
    }

    @Test
    fun consumedMoveCancelsTap() {
        var taps = 0
        var released: Boolean? = null
        composeRule.setContent {
            Box(
                Modifier
                    .size(100.dp)
                    .testTag(TAG)
                    .pushlogTapPositionArea(
                        enabled = true,
                        onPress = { released = tryAwaitRelease() },
                        onTap = { taps++ },
                    ).draggable(rememberDraggableState {}, Orientation.Horizontal),
            )
        }
        node().performTouchInput {
            down(Offset(10f, 50f))
            moveBy(Offset(50f, 0f))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0, taps)
        assertEquals(false, released)
    }

    @Test
    fun movingOutsideAreaCancelsPressAndTap() {
        var taps = 0
        var released: Boolean? = null
        setArea(onPress = { released = tryAwaitRelease() }, onTap = { taps++ })
        node().performTouchInput {
            down(Offset(10f, 10f))
            moveTo(Offset(-500f, -500f))
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0, taps)
        assertEquals(false, released)
    }

    @Test
    fun disablingWhilePressedSkipsTap() {
        var taps = 0
        var enabled by mutableStateOf(true)
        composeRule.setContent {
            Box(Modifier.size(100.dp).testTag(TAG).pushlogTapPositionArea(enabled = enabled, onTap = { taps++ }))
        }
        node().performTouchInput { down(Offset(10f, 10f)) }
        composeRule.waitForIdle()
        enabled = false
        composeRule.waitForIdle()
        node().performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0, taps)
    }

    @Test
    fun disablingWhilePressedCancelsOnPress() {
        var enabled by mutableStateOf(true)
        val press = PressProbe()
        composeRule.setContent {
            Box(Modifier.size(100.dp).testTag(TAG).pushlogTapPositionArea(enabled = enabled, onPress = { press.run(this) }, onTap = {}))
        }
        node().performTouchInput { down(Offset(10f, 10f)) }
        composeRule.waitForIdle()
        enabled = false
        composeRule.waitForIdle()
        node().performTouchInput { up() }
        composeRule.waitForIdle()
        assertTrue("onPress is cancelled", press.cancelled)
        assertFalse("code after tryAwaitRelease does not run", press.resumed)
    }

    @Test
    fun removingNodeWhilePressedEndsPressWithoutTap() {
        var shown by mutableStateOf(true)
        var taps = 0
        val press = PressProbe()
        composeRule.setContent {
            Box(Modifier.size(100.dp).testTag(OUTER)) {
                if (shown) {
                    Box(
                        Modifier
                            .size(
                                100.dp,
                            ).testTag(TAG)
                            .pushlogTapPositionArea(enabled = true, onPress = { press.run(this) }, onTap = { taps++ }),
                    )
                }
            }
        }
        node().performTouchInput { down(Offset(10f, 10f)) }
        composeRule.waitForIdle()
        shown = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(OUTER).performTouchInput { up() }
        composeRule.waitForIdle()
        // 떨어질 때 누름이 취소 이벤트로 끝나는지 코루틴 취소로 끝나는지는 Compose가 정한다. 어느 쪽이든 뗌으로 끝나면 안 된다.
        if (!press.cancelled) assertEquals("press ends without release", false, press.released)
        assertEquals(0, taps)
    }

    @Test
    fun hasNoSemanticsNode() {
        setArea(onTap = {})
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(0)
        val config = node().fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsProperties.Role))
        // 포커스를 받을 수 없는 노드에는 RequestFocus 동작이 없어 requestFocus()가 실행되지 않는다. 그래서 포커스 키와 동작이 모두 없는지 본다.
        node()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
    }

    @Test
    fun callbackSwapKeepsGesture() {
        var first = 0
        var second = 0
        var swapped by mutableStateOf(false)
        composeRule.setContent {
            val onTap: (Offset) -> Unit = if (swapped) { _ -> second++ } else { _ -> first++ }
            Box(Modifier.size(100.dp).testTag(TAG).pushlogTapPositionArea(enabled = true, onTap = onTap))
        }
        node().performTouchInput { down(Offset(10f, 10f)) }
        composeRule.waitForIdle()
        swapped = true
        composeRule.waitForIdle()
        node().performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0, first)
        assertEquals(1, second)
    }

    private fun setArea(
        enabled: Boolean = true,
        onPress: suspend PressGestureScope.(Offset) -> Unit = {},
        onTap: (Offset) -> Unit = {},
    ) {
        composeRule.setContent {
            Box(Modifier.size(100.dp).testTag(TAG).pushlogTapPositionArea(enabled, onPress, onTap))
        }
        composeRule.waitForIdle()
    }

    private fun node() = composeRule.onNodeWithTag(TAG)

    // onPress가 tryAwaitRelease 뒤로 이어졌는지, CancellationException으로 끝났는지 기록한다.
    private class PressProbe {
        var cancelled = false
        var resumed = false
        var released: Boolean? = null

        suspend fun run(scope: PressGestureScope) {
            try {
                released = scope.tryAwaitRelease()
                resumed = true
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            }
        }
    }

    private companion object {
        const val TAG = "a"
        const val OUTER = "outer"
    }
}
