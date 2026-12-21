package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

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
        assertColor(FOG, bodyImage().fromBottom(1))

        runBlocking { state.scrollToItem(ITEMS - 1) }
        composeRule.waitForIdle()
        assertColor(CONTENT, bodyImage().fromBottom(1))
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

    @Composable
    private fun Body(
        padding: PaddingValues,
        scrollableState: ScrollableState?,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        OverlayBody(
            padding = padding,
            scrollableState = scrollableState,
            fogHeight = FOG_HEIGHT.dp,
            fogColor = FOG,
            modifier = Modifier.testTag(BODY).size(BODY_SIZE.dp),
            content = content,
        )
    }

    private fun assertColor(
        expected: Color,
        actual: Color,
    ) = assertTrue(
        "expected $expected but was $actual",
        abs(expected.red - actual.red) < TOLERANCE &&
            abs(expected.green - actual.green) < TOLERANCE &&
            abs(expected.blue - actual.blue) < TOLERANCE,
    )

    private fun bodyLeft() = composeRule.onNodeWithTag(BODY).getUnclippedBoundsInRoot().left

    private fun innerLeft() = composeRule.onNodeWithTag(INNER).getUnclippedBoundsInRoot().left

    private fun bodyImage(): PixelMap = composeRule.onNodeWithTag(BODY).captureToImage().toPixelMap()

    private fun PixelMap.fromBottom(dp: Int): Color = this[width / 2, height - dp * (height / BODY_SIZE)]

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
        const val TOLERANCE = 0.03f
        val CONTENT = Color.Red
        val FOG = Color.Blue
    }
}
