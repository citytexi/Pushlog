package com.citytexi.pushlog.core.designsystem.component.overlay

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 레이어 안의 요소가 포커스를 가진 채 누른 Esc와 뒤로 가기 키. */
@RunWith(RobolectricTestRunner::class)
class ModalLayerCloseKeyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var closes = false
    private val reasons = mutableListOf<PushlogDismissReason>()

    @Test
    fun escapeFromFocusedChildSendsBackOnce() {
        setLayer { FocusableChild() }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
        composeRule.onNodeWithTag(CHILD).assertIsFocused()
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals("a rejected request does not block the next one", BACK_ONCE + BACK_ONCE, reasons)
    }

    @Test
    fun escapeFromTextFieldSendsBackOnce() {
        setLayer { BasicTextField(TextFieldState("a"), Modifier.size(80.dp).testTag(CHILD)) }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
    }

    @Test
    fun escapeThroughFocusableGroupSendsBackOnce() {
        setLayer { Box(Modifier.size(100.dp).focusable()) { FocusableChild() } }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
        composeRule.onNodeWithTag(CHILD).assertIsFocused()
    }

    @Test
    fun childConsumingEscapeWins() {
        var handled = 0
        setLayer {
            FocusableChild(
                Modifier.onKeyEvent {
                    if (it.key == Key.Escape) handled++
                    it.key == Key.Escape
                },
            )
        }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(2, handled)
        assertEquals(NONE, reasons)
    }

    @Test
    fun childConsumingOnlyEscapeDownWins() {
        var consumes = false
        setLayer { FocusableChild(Modifier.onKeyEvent { consumes && it.key == Key.Escape && it.type == KeyEventType.KeyDown }) }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
        consumes = true
        press(KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
    }

    @Test
    fun heldEscapeSendsBackOnceOnRelease() {
        setLayer { FocusableChild() }
        repeat(5) { send(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE, repeatCount = it) }
        // 누를 때 닫으면 창이 사라진 뒤의 뗌이 아래 창으로 간다.
        assertEquals(NONE, reasons)
        composeRule.onNodeWithTag(CHILD).assertIsFocused()
        send(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE)
        assertEquals(BACK_ONCE, reasons)
    }

    @Test
    fun releaseAfterExitStartedSendsNothing() {
        setLayer { FocusableChild() }
        send(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE)
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = false
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeBy(EXIT_MILLIS / 2)
        assertTrue(latestDialog().isShowing)
        send(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE)
        press(KeyEvent.KEYCODE_ESCAPE)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(latestDialog().isShowing)
        assertEquals(NONE, reasons)
    }

    @Test
    fun escapeInUpperLayerLeavesLowerOpen() {
        val upperReasons = mutableListOf<PushlogDismissReason>()
        var upperVisible by mutableStateOf(true)
        setLayer(focus = false) {
            Box(Modifier.size(40.dp).focusable())
            TestModalLayer(
                visible = upperVisible,
                paneTag = "upper",
                onDismissRequest = {
                    upperReasons += it
                    upperVisible = false
                },
            ) { FocusableChild() }
        }
        composeRule.onNodeWithTag(CHILD).requestFocus()
        val upper = latestDialog()
        press(KeyEvent.KEYCODE_ESCAPE)
        assertFalse(upper.isShowing)
        assertEquals(BACK_ONCE, upperReasons)
        assertEquals(NONE, reasons)
        composeRule.onNodeWithTag(PANE).assertExists()
    }

    // 예측형 뒤로 가기를 쓰지 않는 버전에서는 뒤로 가기도 키 이벤트로 온다.
    @Test
    @Config(sdk = [34])
    fun backKeyFromFocusedChildSendsBackOnce() {
        setLayer { FocusableChild() }
        press(KeyEvent.KEYCODE_BACK)
        assertEquals(BACK_ONCE, reasons)
    }

    @Test
    @Config(sdk = [34])
    fun backKeyRunsBackHandlerInContentFirst() {
        var handled = 0
        setLayer { FocusableChild() }
        val callback =
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handled++
                }
            }
        composeRule.runOnUiThread { (latestDialog() as OnBackPressedDispatcherOwner).onBackPressedDispatcher.addCallback(callback) }
        press(KeyEvent.KEYCODE_BACK)
        assertEquals(1, handled)
        assertEquals(NONE, reasons)
    }

    @Test
    fun acceptedEscapeClosesLayer() {
        closes = true
        setLayer { FocusableChild() }
        press(KeyEvent.KEYCODE_ESCAPE)
        assertFalse(latestDialog().isShowing)
        assertEquals(BACK_ONCE, reasons)
    }

    private fun setLayer(
        focus: Boolean = true,
        content: @Composable BoxScope.(ModalLayerState) -> Unit,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                TestModalLayer(
                    visible = visible,
                    paneTag = PANE,
                    onDismissRequest = {
                        reasons += it
                        if (closes) visible = false
                    },
                    content = content,
                )
            }
        }
        if (focus) composeRule.onNodeWithTag(CHILD).requestFocus()
    }

    @Composable
    private fun FocusableChild(modifier: Modifier = Modifier) = Box(modifier.size(40.dp).testTag(CHILD).focusable())

    private fun press(keyCode: Int) {
        send(KeyEvent.ACTION_DOWN, keyCode)
        send(KeyEvent.ACTION_UP, keyCode)
    }

    private fun send(
        action: Int,
        keyCode: Int,
        repeatCount: Int = 0,
    ) {
        composeRule.runOnUiThread { latestDialog().dispatchKeyEvent(KeyEvent(0L, 0L, action, keyCode, repeatCount)) }
        composeRule.waitForIdle()
    }

    private companion object {
        const val PANE = "pane"
        const val CHILD = "child"
        val NONE = emptyList<PushlogDismissReason>()
        val BACK_ONCE = listOf(PushlogDismissReason.BACK)
    }
}
