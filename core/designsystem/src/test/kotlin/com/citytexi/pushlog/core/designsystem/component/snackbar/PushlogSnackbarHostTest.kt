package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PushlogSnackbarHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state by lazy { composeRule.snackbarState() }
    private lateinit var scope: CoroutineScope
    private var hostPresent by mutableStateOf(true)
    private var tapsBehind = 0

    @Test
    fun emptyHostHasNoHeight() {
        setHost()
        assertEquals(0.dp, hostBounds().height)
        assertEquals("keeps its width", 360.dp, hostBounds().width)
        val result = show()
        assertEquals("bar and margin", 60.dp, hostBounds().height)
        composeRule.onNodeWithText(ACTION).performClick()
        composeRule.settle()
        assertTrue(result.isCompleted)
        assertEquals(0.dp, hostBounds().height)
    }

    @Test
    fun showDrawsMessageAndAction() {
        setHost()
        show()
        composeRule.onNodeWithText(MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(ACTION).assertIsDisplayed()
        assertEquals(1f, composeRule.barScale(), 0f)
        val bounds = composeRule.bar().getUnclippedBoundsInRoot()
        assertEquals(8.dp, bounds.left)
        assertEquals(344.dp, bounds.width)
        assertEquals(792.dp, bounds.bottom)
    }

    @Test
    fun actionTapReturnsActionPerformed() {
        setHost()
        val result = show()
        assertFalse(result.isCompleted)
        composeRule.onNodeWithText(ACTION).performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, result.getCompleted())
        assertEquals("result comes before the bar is gone", 1, composeRule.bars().size)
        composeRule.settle()
        assertEquals(0, composeRule.bars().size)
    }

    @Test
    fun dismissActionReturnsTimedOut() {
        setHost()
        listOf(ACTION, null).forEach { label ->
            val result = show(label)
            composeRule.bar().performSemanticsAction(SemanticsActions.Dismiss)
            composeRule.settle()
            assertEquals("action $label", PushlogSnackbarResult.TIMED_OUT, result.getCompleted())
            assertEquals("action $label", 0, composeRule.bars().size)
        }
    }

    @Test
    fun barHasPoliteLiveRegionAndPaneTitle() {
        setHost()
        show()
        composeRule
            .bar()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "안내"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        val children = composeRule.bar().fetchSemanticsNode().children
        assertEquals("message and action are read separately", 2, children.size)
    }

    @Test
    fun exitingBarHasNoSemantics() {
        setHost()
        show()
        composeRule.onNodeWithText(ACTION).performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        val exiting = composeRule.bars().single()
        assertEquals(emptyList<Any>(), exiting.config.map { it.key })
        assertTrue("still drawn", composeRule.isMessageDrawn(MESSAGE))
        listOf(MESSAGE, ACTION).forEach { assertFalse(composeRule.isMessageReadable(it)) }
    }

    @Test
    fun showBeforeHostAttachesIsDrawnWhenItAttaches() {
        hostPresent = false
        setHost()
        val result = show()
        assertFalse(composeRule.isMessageDrawn(MESSAGE))
        composeRule.writeNow { hostPresent = true }
        composeRule.settle()
        composeRule.onNodeWithText(MESSAGE).assertIsDisplayed()
        assertFalse(result.isCompleted)
    }

    @Test
    fun sameMessageTwiceIsShownAgain() {
        setHost()
        val first = show()
        val firstBar = composeRule.bars().single().id
        val second = scope.async { state.show(MESSAGE, ACTION) }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.REPLACED, first.getCompleted())
        assertFalse(second.isCompleted)
        composeRule.onNodeWithText(MESSAGE).assertIsDisplayed()
        assertFalse("new bar", firstBar == composeRule.bars().single().id)
    }

    @Test
    fun tapBehindBarIsBlocked() {
        setHost()
        show()
        composeRule.onNodeWithText(MESSAGE).performClick()
        val bar = composeRule.bar().getUnclippedBoundsInRoot()
        tap(Offset(bar.left.value + 1f, bar.top.value + 1f))
        assertEquals(0, tapsBehind)
    }

    @Test
    fun tapBehindMarginPassesThrough() {
        setHost()
        tap(Offset(180f, 795f))
        assertEquals("empty host", 1, tapsBehind)
        show()
        listOf(Offset(4f, 770f), Offset(356f, 770f), Offset(180f, 743f), Offset(180f, 797f)).forEach { tap(it) }
        assertEquals("margin on each side", 5, tapsBehind)
    }

    @Test
    fun focusIsNotTakenOnShow() {
        setHost(InputMode.Keyboard)
        composeRule.onNodeWithTag(BEHIND).requestFocus()
        composeRule.mainClock.advanceTimeByFrame()
        show()
        composeRule.onNodeWithTag(BEHIND).assertIsFocused()
    }

    private fun setHost(inputMode: InputMode = InputMode.Touch) {
        scope = composeRule.setSnackbarHost(state, { hostPresent }, inputMode, onTapBehind = { tapsBehind++ })
    }

    private fun show(label: String? = ACTION): Deferred<PushlogSnackbarResult> {
        val result = scope.async { state.show(MESSAGE, label) }
        composeRule.settle()
        return result
    }

    private fun tap(position: Offset) {
        composeRule.onNodeWithTag(ROOT).performTouchInput { click(position) }
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun hostBounds() = composeRule.onNodeWithTag(HOST).getUnclippedBoundsInRoot()
}
