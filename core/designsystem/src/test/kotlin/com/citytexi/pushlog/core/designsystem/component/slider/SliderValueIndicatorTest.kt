package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SliderValueIndicatorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var visible by mutableStateOf(true)

    @Test
    fun shownIndicatorIsAboveControlAndHiddenFromAccessibility() {
        setIndicator(reduceMotion = false)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertIsDisplayed()
        composeRule.onAllNodesWithText("42").assertCountEquals(0)
        // 말풍선은 control 위로 겹쳐 그리고 control 높이는 그대로다.
        composeRule.onNodeWithTag(CONTROL_TAG).assertHeightIsEqualTo(26.dp)
        val control = composeRule.onNodeWithTag(CONTROL_TAG).getBoundsInRoot()
        val body = composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).getBoundsInRoot()
        assertTrue(body.bottom < control.top + 13.dp)
    }

    @Test
    fun exitAnimatesThenLeavesNoNode() {
        setIndicator(reduceMotion = false)
        assertTrue(elapsedUntilIdle { visible = false } >= EXIT_MILLIS)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
    }

    @Test
    fun reduceMotionShowsAndHidesWithoutAnimation() {
        visible = false
        setIndicator(reduceMotion = true)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
        assertTrue(elapsedUntilIdle { visible = true } < EXIT_MILLIS)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertIsDisplayed()
        assertTrue(elapsedUntilIdle { visible = false } < EXIT_MILLIS)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
    }

    // 시계를 자동으로 돌려 idle까지 걸린 시간. 애니메이션이 돌면 그 길이만큼 늘어난다.
    private fun elapsedUntilIdle(change: () -> Unit): Long {
        composeRule.waitForIdle()
        val before = composeRule.mainClock.currentTime
        composeRule.runOnIdle(change)
        composeRule.waitForIdle()
        return composeRule.mainClock.currentTime - before
    }

    private fun setIndicator(reduceMotion: Boolean) {
        composeRule.setContent {
            PushlogTheme {
                Box(
                    Modifier
                        .padding(top = 80.dp)
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag(CONTROL_TAG),
                ) {
                    SliderValueIndicator(
                        visible = visible,
                        label = "42",
                        centerX = { 100f },
                        trackWidthPx = 300,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                }
            }
        }
    }

    private companion object {
        const val CONTROL_TAG = "control"

        // PushlogTheme.motion.duration.d4
        const val EXIT_MILLIS = 200L
    }
}
