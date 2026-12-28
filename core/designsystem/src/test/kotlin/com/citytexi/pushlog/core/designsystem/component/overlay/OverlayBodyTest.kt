package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OverlayBodyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ownScrollScrollsBody() {
        composeRule.setContent {
            Body(PaddingValues(0.dp), scrollableState = null) {
                repeat(LINES) { Text("줄 $it", Modifier.height(LINE_HEIGHT.dp)) }
            }
        }
        repeat(SWIPES) { composeRule.onNodeWithTag(BODY).performTouchInput { swipeUp() } }
        composeRule.onNodeWithText("줄 ${LINES - 1}").assertIsDisplayed()
    }

    @Test
    fun externalStateLeavesScrollToCaller() {
        lateinit var state: LazyListState
        composeRule.setContent {
            state = rememberLazyListState()
            Body(PaddingValues(0.dp), scrollableState = state) {
                LazyColumn(Modifier.weight(1f), state) {
                    items(ITEMS) { Box(Modifier.fillMaxWidth().height(LINE_HEIGHT.dp).background(CONTENT)) }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy)).assertCountEquals(1)
        assertColor(FOG, composeRule.bodyImage(BODY).fromBottom(1, BODY_SIZE))

        runBlocking { state.scrollToItem(ITEMS - 1) }
        composeRule.waitForIdle()
        assertColor(CONTENT, composeRule.bodyImage(BODY).fromBottom(1, BODY_SIZE))
    }

    @Test
    fun bodyPaddingIsApplied() {
        var padding by mutableStateOf(PaddingValues(0.dp))
        composeRule.setContent {
            Body(padding, scrollableState = null) { Box(Modifier.testTag(INNER).size(10.dp)) }
        }
        assertEquals(bodyLeft(), innerLeft())

        padding = PaddingValues(PADDING.dp)
        composeRule.waitForIdle()
        assertEquals(bodyLeft() + PADDING.dp, innerLeft())
    }

    @Test
    fun overflowPaddingOnlyWhenOverflowing() {
        var contentHeight by mutableStateOf(90)
        composeRule.setContent {
            Body(PaddingValues(0.dp), scrollableState = null, overflowPadding = OVERFLOW_PADDING.dp) {
                Box(Modifier.testTag(INNER).fillMaxWidth().height(contentHeight.dp))
            }
        }
        assertEquals(0f, maxScroll())

        contentHeight = 150
        composeRule.waitForIdle()
        assertEquals(with(composeRule.density) { (50 + OVERFLOW_PADDING).dp.toPx() }, maxScroll())
        composeRule.onNodeWithTag(BODY).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, maxScroll()) }
        composeRule.waitForIdle()
        assertEquals(bodyBottom() - OVERFLOW_PADDING.dp, innerBottom())
    }

    @Test
    fun paddingAtBoundaryIsStable() {
        var contentHeight by mutableStateOf(BODY_SIZE)
        var measures = 0
        val countMeasures =
            Modifier.layout { measurable, constraints ->
                measures++
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
        composeRule.setContent {
            OverlayBody(
                padding = PaddingValues(0.dp),
                scrollableState = null,
                fogHeight = FOG_HEIGHT.dp,
                fogColor = FOG,
                modifier =
                    Modifier
                        .testTag(BODY)
                        .width(BODY_SIZE.dp)
                        .heightIn(max = BODY_SIZE.dp)
                        .then(countMeasures),
                overflowPadding = OVERFLOW_PADDING.dp,
            ) {
                Box(Modifier.fillMaxWidth().height(contentHeight.dp).background(CONTENT))
            }
        }
        composeRule.waitForIdle()
        repeat(5) { round ->
            measures = 0
            contentHeight = BODY_SIZE + 1
            composeRule.waitForIdle()
            assertEquals("round $round", BODY_SIZE.dp, bodyBottom())
            assertEquals("round $round", with(composeRule.density) { (1 + OVERFLOW_PADDING).dp.toPx() }, maxScroll())
            assertColor(FOG, composeRule.bodyImage(BODY).fromBottom(1, BODY_SIZE))
            composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
            assertEquals("overflowing measured once in round $round", 1, measures)

            measures = 0
            contentHeight = BODY_SIZE
            composeRule.waitForIdle()
            assertEquals("round $round", BODY_SIZE.dp, bodyBottom())
            assertEquals("round $round", 0f, maxScroll())
            assertColor(CONTENT, composeRule.bodyImage(BODY).fromBottom(1, BODY_SIZE))
            composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
            assertEquals("fitting measured once in round $round", 1, measures)
        }
    }

    @Test
    fun externalStateGetsNoOverflowPadding() {
        lateinit var state: LazyListState
        composeRule.setContent {
            state = rememberLazyListState()
            Body(PaddingValues(0.dp), scrollableState = state, overflowPadding = OVERFLOW_PADDING.dp) {
                LazyColumn(Modifier.weight(1f), state) {
                    items(ITEMS) { Box(Modifier.testTag("$INNER$it").fillMaxWidth().height(LINE_HEIGHT.dp)) }
                }
            }
        }
        composeRule.waitForIdle()
        runBlocking { state.scrollToItem(ITEMS - 1) }
        composeRule.waitForIdle()
        assertEquals(bodyBottom(), composeRule.onNodeWithTag("$INNER${ITEMS - 1}").getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun dividerFollowsScrollOnlyWhenColorIsGiven() {
        var dividerColor by mutableStateOf<Color?>(null)
        composeRule.setContent {
            Body(PaddingValues(0.dp), scrollableState = null, dividerColor = dividerColor) {
                Box(Modifier.fillMaxWidth().height(150.dp).background(CONTENT))
            }
        }
        composeRule.onNodeWithTag(BODY).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10f) }
        composeRule.waitForIdle()
        assertColor(CONTENT, topPixel())

        dividerColor = DIVIDER
        composeRule.waitForIdle()
        assertColor(DIVIDER, topPixel())
    }

    @Test
    fun shortBodyKeepsContentReadable() {
        showColoredBody(viewport = 48, contentHeight = 52)
        assertColor(CONTENT, composeRule.bodyImage(BODY).fromBottom(26, 48))

        scrollToEnd()
        val image = composeRule.bodyImage(BODY)
        listOf(47, 26, 13).forEach { assertColor(CONTENT, image.fromBottom(it, 48)) }
    }

    @Test
    fun fogAndOverflowPaddingShareViewportLimit() {
        var viewport by mutableStateOf(48)
        composeRule.setContent { ColoredBody(viewport, contentHeight = 1000) }
        // 192dp가 48dp의 네 배다. 그 위로는 토큰 값 그대로다.
        for ((height, expected) in listOf(48 to 12, 120 to 30, 188 to 47, 192 to 48, 400 to 48)) {
            viewport = height
            composeRule.waitForIdle()
            val image = composeRule.bodyImage(BODY)
            assertColor(CONTENT, image.fromBottom(expected + 1, height))
            assertTrue("band at $height", image.fromBottom(expected / 2, height).blue > 0.3f)
            assertEquals("padding at $height", with(composeRule.density) { (1000 - height + expected).dp.toPx() }, maxScroll())
        }
    }

    @Test
    fun shortBodyAtBoundaryDoesNotScroll() {
        showColoredBody(viewport = 48, contentHeight = 48)
        assertEquals(0f, maxScroll())
        assertColor(CONTENT, composeRule.bodyImage(BODY).fromBottom(1, 48))
    }

    private fun showColoredBody(
        viewport: Int,
        contentHeight: Int,
    ) = composeRule.setContent { ColoredBody(viewport, contentHeight) }

    @Composable
    private fun ColoredBody(
        viewport: Int,
        contentHeight: Int,
    ) {
        OverlayBody(
            padding = PaddingValues(0.dp),
            scrollableState = null,
            fogHeight = 48.dp,
            fogColor = FOG,
            modifier = Modifier.testTag(BODY).width(BODY_SIZE.dp).heightIn(max = viewport.dp),
            overflowPadding = 48.dp,
        ) {
            Box(Modifier.fillMaxWidth().height(contentHeight.dp).background(CONTENT))
        }
    }

    private fun scrollToEnd() {
        composeRule.onNodeWithTag(BODY).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, maxScroll()) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Body(
        padding: PaddingValues,
        scrollableState: ScrollableState?,
        overflowPadding: Dp = 0.dp,
        dividerColor: Color? = null,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        OverlayBody(
            padding = padding,
            scrollableState = scrollableState,
            fogHeight = FOG_HEIGHT.dp,
            fogColor = FOG,
            modifier = Modifier.testTag(BODY).size(BODY_SIZE.dp),
            overflowPadding = overflowPadding,
            dividerColor = dividerColor,
            content = content,
        )
    }

    private fun bodyLeft() = composeRule.onNodeWithTag(BODY).getUnclippedBoundsInRoot().left

    private fun innerLeft() = composeRule.onNodeWithTag(INNER).getUnclippedBoundsInRoot().left

    private fun bodyBottom() = composeRule.onNodeWithTag(BODY).getUnclippedBoundsInRoot().bottom

    private fun innerBottom() = composeRule.onNodeWithTag(INNER).getUnclippedBoundsInRoot().bottom

    private fun maxScroll(): Float =
        composeRule
            .onNodeWithTag(BODY)
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .maxValue()

    private fun topPixel(): Color = composeRule.bodyImage(BODY).let { it[it.width / 2, 0] }

    private companion object {
        const val BODY = "body"
        const val INNER = "inner"
        const val BODY_SIZE = 100
        const val FOG_HEIGHT = 20
        const val LINES = 10
        const val LINE_HEIGHT = 50
        const val ITEMS = 30
        const val SWIPES = 6
        const val PADDING = 16

        // 본문 높이의 4분의 1보다 작아 줄어들지 않는다.
        const val OVERFLOW_PADDING = 24
        const val SETTLE_MILLIS = 200L
        val CONTENT = Color.Red
        val FOG = Color.Blue
        val DIVIDER = Color.Green
    }
}
