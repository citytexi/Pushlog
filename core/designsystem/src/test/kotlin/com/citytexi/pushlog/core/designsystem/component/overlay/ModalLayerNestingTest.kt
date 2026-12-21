package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class ModalLayerNestingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var parentVisible by mutableStateOf(false)
    private var childVisible by mutableStateOf(false)
    private var childPresent by mutableStateOf(true)
    private var childFollowsParent = true
    private val parentReasons = mutableListOf<PushlogDismissReason>()
    private val childReasons = mutableListOf<PushlogDismissReason>()
    private val exits = mutableListOf<String>()
    private lateinit var parentState: ModalLayerState
    private lateinit var childState: ModalLayerState

    @Test
    fun backClosesOnlyTopLayer() {
        openBoth()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), childReasons)
        assertEquals(emptyList<PushlogDismissReason>(), parentReasons)
    }

    @Test
    fun closingParentSendsParentClosedOnce() {
        openBoth()
        closeParent()
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), childReasons)
        assertEquals(emptyList<PushlogDismissReason>(), parentReasons)
    }

    @Test
    fun parentWindowOutlivesChildExit() {
        openBoth()
        closeParent()
        assertEquals(listOf(CHILD, PARENT), exits)
    }

    @Test
    fun parentWindowOutlivesChildExitWhenChildIgnoresRequest() {
        childFollowsParent = false
        openBoth()
        closeParent()
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), childReasons)
        assertEquals(listOf(CHILD, PARENT), exits)
        // 퇴장 중에도 태그는 트리에서 빠지므로 창으로 확인한다.
        assertTrue(ShadowDialog.getShownDialogs().none { it.isShowing })
    }

    @Test
    fun childAlreadyExitingGetsNoParentClosed() {
        openBoth()
        composeRule.mainClock.autoAdvance = false
        changeNow { childVisible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertTrue("child is still exiting", latestDialog().isShowing && !childState.acceptsInput)
        changeNow { parentVisible = false }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(emptyList<PushlogDismissReason>(), childReasons)
        assertEquals(listOf(CHILD, PARENT), exits)
    }

    @Test
    fun parentClosesWhenChildLeavesComposition() {
        openBoth()
        composeRule.runOnUiThread {
            parentVisible = false
            childVisible = false
            childPresent = false
        }
        composeRule.waitForIdle()
        assertTrue(ShadowDialog.getShownDialogs().none { it.isShowing })
        assertEquals(listOf(PARENT), exits)
    }

    @Test
    fun parentClosesWhenExitingChildLeavesComposition() {
        openBoth()
        composeRule.mainClock.autoAdvance = false
        changeNow { parentVisible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertFalse(childState.acceptsInput)
        changeNow { childPresent = false }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertTrue(ShadowDialog.getShownDialogs().none { it.isShowing })
        assertEquals(listOf(PARENT), exits)
    }

    @Test
    fun childOpeningAsParentClosesIsClosedToo() {
        openParent()
        composeRule.runOnUiThread {
            parentVisible = false
            childVisible = true
            Snapshot.sendApplyNotifications()
        }
        composeRule.waitForIdle()
        assertTrue(ShadowDialog.getShownDialogs().none { it.isShowing })
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), childReasons)
        assertEquals(PARENT, exits.last())
    }

    @Test
    fun childOpenedWhileParentExitsIsToldOnceAndNeverOpens() {
        childFollowsParent = false
        openParent()
        composeRule.mainClock.autoAdvance = false
        changeNow { parentVisible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertFalse(parentState.acceptsInput)
        changeNow { childVisible = true }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), childReasons)
        assertEquals("only the parent ever had a window", 1, ShadowDialog.getShownDialogs().size)
        assertEquals(listOf(PARENT), exits)
    }

    @Test
    fun reopeningParentSendsNoParentClosed() {
        openBoth()
        closeParent()
        childReasons.clear()
        composeRule.runOnUiThread {
            parentVisible = true
            childVisible = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CHILD).assertExists()
        assertEquals(emptyList<PushlogDismissReason>(), childReasons)
    }

    @Test
    fun reopeningBothDuringParentExitSendsNoParentClosed() {
        openBoth()
        composeRule.mainClock.autoAdvance = false
        changeNow { parentVisible = false }
        composeRule.mainClock.advanceTimeBy(100)
        assertFalse(parentState.acceptsInput)
        assertFalse("child followed the parent", childVisible)
        childReasons.clear()
        changeNow {
            parentVisible = true
            childVisible = true
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(emptyList<PushlogDismissReason>(), childReasons)
        assertEquals(2, ShadowDialog.getShownDialogs().count { it.isShowing })
        composeRule.onNodeWithTag(CHILD).assertExists()
        assertEquals(emptyList<String>(), exits)
    }

    private fun openBoth() {
        openParent()
        childVisible = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CHILD).assertExists()
    }

    private fun openParent() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                TestModalLayer(parentVisible, PARENT, { parentReasons += it }, onExited = { exits += PARENT }) {
                    parentState = it
                    if (childPresent) {
                        TestModalLayer(childVisible, CHILD, ::onChildRequest, onExited = { exits += CHILD }) { childState = it }
                    }
                }
            }
        }
        parentVisible = true
        composeRule.waitForIdle()
    }

    // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
    private fun changeNow(change: () -> Unit) =
        composeRule.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

    private fun onChildRequest(reason: PushlogDismissReason) {
        childReasons += reason
        if (childFollowsParent) childVisible = false
    }

    private fun closeParent() {
        parentVisible = false
        composeRule.waitForIdle()
    }

    private companion object {
        const val PARENT = "parent"
        const val CHILD = "child"
    }
}
