package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.test.junit4.createComposeRule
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

/** 퇴장 중의 포커스. 퇴장 중에는 의미 정보가 없어 포커스를 modifier로 듣는다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class OverlayPaneFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var visible by mutableStateOf(true)
    private val field = FocusRequester()
    private val fieldFocus = mutableListOf<Boolean>()
    private var paneFocused = false
    private lateinit var state: ModalLayerState

    @Test
    fun focusRequestDuringExitIsRefused() {
        setLayer { Field() }
        startExit()
        fieldFocus.clear()
        assertFalse("request is refused", requestFieldFocus())
        assertFieldStaysUnfocused()
    }

    @Test
    fun focusRequestFromScrollBodyDuringExitIsRefused() {
        setLayer { Column(Modifier.verticalScroll(rememberScrollState())) { Field() } }
        startExit()
        fieldFocus.clear()
        assertFalse("request is refused", requestFieldFocus())
        assertFieldStaysUnfocused()
    }

    @Test
    fun focusRequestAfterReopeningSucceeds() {
        setLayer { Field() }
        startExit()
        changeNow { visible = true }
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("reopened", state.acceptsInput)
        assertTrue("request is accepted", requestFieldFocus())
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals("field keeps focus", true, fieldFocus.last())
    }

    @Test
    fun paneTakesFocusWhenExitStarts() {
        setLayer { Field() }
        assertTrue(requestFieldFocus())
        composeRule.waitForIdle()
        assertEquals("field has focus while open", true, fieldFocus.last())
        assertFalse("pane itself is not focused", paneFocused)
        startExit()
        assertEquals("field loses focus", false, fieldFocus.last())
        assertTrue("pane has focus", paneFocused)
    }

    private fun assertFieldStaysUnfocused() {
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        assertFalse("still exiting", state.acceptsInput)
        assertFalse("field was never focused: $fieldFocus", true in fieldFocus)
        assertTrue("pane keeps focus", paneFocused)
    }

    private fun startExit() {
        composeRule.mainClock.autoAdvance = false
        changeNow { visible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertTrue("exit is under way: ${state.progress}", state.progress in 0.05f..0.95f)
    }

    private fun requestFieldFocus(): Boolean = composeRule.runOnUiThread { field.requestFocus() }

    // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
    private fun changeNow(change: () -> Unit) =
        composeRule.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

    private fun setLayer(content: @Composable () -> Unit) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                ModalLayer(visible, onDismissRequest = {}, motion = testModalMotion(), dismissOnOutsideTap = true, onExited = null) {
                    state = it
                    Box(
                        Modifier
                            .size(200.dp)
                            .onFocusChanged { focus -> paneFocused = focus.isFocused }
                            .overlayPane(it, PANE_TITLE) {},
                    ) { content() }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Field() =
        BasicTextField(
            rememberTextFieldState(),
            Modifier
                .size(80.dp)
                .focusRequester(field)
                .onFocusChanged { fieldFocus += it.isFocused },
        )
}
