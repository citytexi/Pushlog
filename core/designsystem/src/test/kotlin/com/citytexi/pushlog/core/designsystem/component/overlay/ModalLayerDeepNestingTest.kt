package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** 두 겹보다 깊은 겹침. 0번이 가장 바깥이다. */
@RunWith(RobolectricTestRunner::class)
class ModalLayerDeepNestingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var layers: List<Layer>
    private val exits = mutableListOf<Int>()

    @Test
    fun reopeningTwoLayersTogether() = assertReopensTogether(2)

    @Test
    fun reopeningThreeLayersTogether() = assertReopensTogether(3)

    @Test
    fun reopeningFourLayersTogether() = assertReopensTogether(4)

    @Test
    fun closingOutermostTellsEveryLayerOnce() {
        openLayers(4)
        composeRule.runOnUiThread { layers[0].visible = false }
        composeRule.waitForIdle()
        assertEquals(listOf(NONE, PARENT_CLOSED_ONCE, PARENT_CLOSED_ONCE, PARENT_CLOSED_ONCE), reasons())
        assertEquals(listOf(3, 2, 1, 0), exits)
        assertEquals(0, openWindows())
    }

    @Test
    fun closingMiddleRightAfterReopeningTellsInnermostOnce() {
        openLayers(3)
        closeOutermostAndReopenAll()
        composeRule.mainClock.advanceTimeByFrame()
        changeNow { layers[1].visible = false }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(listOf(NONE, NONE, PARENT_CLOSED_ONCE), reasons())
        assertEquals(listOf(2, 1), exits)
        assertEquals(1, openWindows())
        assertTrue("outermost stays open", layers[0].state.acceptsInput)
    }

    @Test
    fun backAfterParentClosedSendsNothing() {
        openLayers(3)
        composeRule.mainClock.autoAdvance = false
        changeNow { layers[0].visible = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.runOnUiThread { sendBack() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(listOf(NONE, PARENT_CLOSED_ONCE, PARENT_CLOSED_ONCE), reasons())
    }

    private fun assertReopensTogether(count: Int) {
        openLayers(count)
        closeOutermostAndReopenAll()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals("no layer is told to close", List(count) { NONE }, reasons())
        assertEquals("two frames later", List(count) { true }, layers.map { it.state.acceptsInput })
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(List(count) { NONE }, reasons())
        assertEquals(emptyList<Int>(), exits)
        assertEquals(count, openWindows())
    }

    private fun openLayers(count: Int) {
        layers = List(count) { Layer() }
        composeRule.setContent { PushlogTheme(darkTheme = false) { Nested(0) } }
        composeRule.waitForIdle()
        assertEquals("all open", count, openWindows())
    }

    /** 퇴장 100ms에 모두 다시 열라고 하고 시계를 멈춰 둔다. */
    private fun closeOutermostAndReopenAll() {
        composeRule.mainClock.autoAdvance = false
        changeNow { layers[0].visible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertEquals("all are exiting", List(layers.size) { false }, layers.map { it.state.acceptsInput })
        assertEquals("all are asked to close", List(layers.size) { false }, layers.map { it.visible })
        layers.forEach { it.reasons.clear() }
        changeNow { layers.forEach { it.visible = true } }
    }

    // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
    private fun changeNow(change: () -> Unit) =
        composeRule.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

    private fun reasons(): List<List<PushlogDismissReason>> = layers.map { it.reasons.toList() }

    private fun openWindows(): Int = ShadowDialog.getShownDialogs().count { it.isShowing }

    @Composable
    private fun Nested(index: Int) {
        val layer = layers.getOrNull(index) ?: return
        TestModalLayer(layer.visible, "layer$index", layer::onRequest, onExited = { exits += index }) {
            layer.state = it
            Nested(index + 1)
        }
    }

    private class Layer {
        var visible by mutableStateOf(true)
        val reasons = mutableListOf<PushlogDismissReason>()
        lateinit var state: ModalLayerState

        fun onRequest(reason: PushlogDismissReason) {
            reasons += reason
            if (reason == PushlogDismissReason.PARENT_CLOSED) visible = false
        }
    }

    private companion object {
        val NONE = emptyList<PushlogDismissReason>()
        val PARENT_CLOSED_ONCE = listOf(PushlogDismissReason.PARENT_CLOSED)
    }
}
