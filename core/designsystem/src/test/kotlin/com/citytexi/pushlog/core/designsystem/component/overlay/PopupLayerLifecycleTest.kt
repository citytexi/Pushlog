package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntOffset
import com.citytexi.pushlog.core.designsystem.component.slider.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PopupLayerLifecycleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = PopupLayerHost()

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun rejectedRequestKeepsOpen() {
        open()
        composeRule.tapScreen(OUTSIDE)
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), host.reasons)
        composeRule.onNodeWithTag(POPUP_BODY).assertExists()
        composeRule.tapScreen(OUTSIDE)
        assertEquals(listOf(PushlogDismissReason.OUTSIDE, PushlogDismissReason.OUTSIDE), host.reasons)
    }

    @Test
    fun reopenDuringExitContinues() {
        open()
        composeRule.changePaused(host, visible = false, millis = EXIT_MILLIS / 2)
        val interrupted = host.state.progress
        assertTrue("progress $interrupted", interrupted > 0f && interrupted < 1f)
        val window = composeRule.popupRoot()
        composeRule.changePaused(host, visible = true, millis = 0)
        assertTrue("restarts near $interrupted: ${host.state.progress}", host.state.progress > interrupted / 2)
        val seen = mutableListOf<Float>()
        repeat(40) {
            seen += host.state.progress
            composeRule.mainClock.advanceTimeByFrame()
        }
        assertEquals("never falls back", seen.sorted(), seen)
        assertEquals(1f, host.state.progress)
        composeRule.finishMotion()
        assertEquals(0, host.exits)
        assertTrue("same window", window === composeRule.popupRoot())
    }

    @Test
    fun exitedOnceAfterWindowGone() {
        var windowAtExit = true
        host.onExited = { windowAtExit = composeRule.popupRoot() != null }
        open()
        assertNotNull(composeRule.popupRoot())
        host.visible = false
        composeRule.waitForIdle()
        assertEquals(1, host.exits)
        assertEquals("window is gone before onExited", false, windowAtExit)
        assertNull(composeRule.popupRoot())
    }

    @Test
    fun ignoresInputDuringExit() {
        open()
        composeRule.changePaused(host, visible = false, millis = EXIT_MILLIS / 2)
        assertNotNull("still exiting", composeRule.popupRoot())
        composeRule.tapScreen(OUTSIDE)
        composeRule.tapScreen(ON_STRIP)
        assertEquals(emptyList<PushlogDismissReason>(), host.reasons)
        composeRule.onAllNodesWithTag(POPUP_BODY).assertCountEquals(0)
    }

    @Test
    fun parentClosedOnceAndParentWaits() {
        var parentVisible by mutableStateOf(true)
        val exits = mutableListOf<String>()
        host.onExited = { exits += "child" }
        host.closesOnRequest = true
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                TestModalLayer(parentVisible, "parent", {}, onExited = { exits += "parent" }) { host.Page() }
            }
        }
        composeRule.show(host)
        assertNotNull(composeRule.popupRoot())
        parentVisible = false
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), host.reasons)
        assertEquals(listOf("child", "parent"), exits)
    }

    @Test
    fun reduceMotionSkipsAnimation() {
        composeRule.setAnimatorScale(0f)
        composeRule.setContent { host.Page() }
        composeRule.waitForIdle()
        composeRule.changePaused(host, visible = true, millis = 0)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(1f, host.state.progress)
    }

    private fun open() {
        composeRule.setContent { host.Page() }
        composeRule.show(host)
    }

    private companion object {
        val OUTSIDE = IntOffset(20, 340)
        val ON_STRIP = IntOffset(155, 372)
    }
}
