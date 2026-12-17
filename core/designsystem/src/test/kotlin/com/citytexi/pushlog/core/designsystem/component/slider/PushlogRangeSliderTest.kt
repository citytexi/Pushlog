package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class PushlogRangeSliderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var values by mutableStateOf(20f..80f)
    private val notified = mutableListOf<ClosedFloatingPointRange<Float>>()
    private var finished = 0

    @Test
    fun pressPicksNearestThumb() {
        setSlider()
        slider().performTouchInput {
            down(composeRule.sliderPoint(70f))
            repeat(3) { moveBy(Offset(composeRule.dpToPx(15f), 0f)) }
            up()
        }
        composeRule.waitForIdle()
        assertTrue(notified.isNotEmpty())
        assertTrue(notified.all { it.start == 20f })
        assertNotEquals(80f, values.endInclusive)
        assertEquals(1, finished)
    }

    @Test
    fun dragAcrossOtherThumbSwapsActive() {
        values = 40f..60f
        setSlider()
        val move = composeRule.dpToPx(10f)
        val target = composeRule.sliderPoint(80f)
        slider().performTouchInput {
            var x = composeRule.sliderPoint(40f).x
            down(composeRule.sliderPoint(40f))
            while (x + move < target.x) {
                moveBy(Offset(move, 0f))
                x += move
            }
            moveTo(target)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(60f..80f, notified.last())
        // 끌기가 시작된 뒤 한 번 알릴 때 값은 한 칸 + 한 번 끈 거리(10dp는 약 3.3칸)보다 많이 움직이지 않는다.
        val limit = 1f + 10f / CELL_DP
        notified.zipWithNext().forEach { (a, b) ->
            assertTrue("$a -> $b", abs(a.start - b.start) <= limit && abs(a.endInclusive - b.endInclusive) <= limit)
        }
        assertEquals(1, finished)
    }

    @Test
    fun minStepsBetweenThumbsBlocksUpdate() {
        values = 40f..50f
        setSlider(minStepsBetweenThumbs = 5)
        composeRule.onAllNodes(isSliderThumb).assertCountEquals(2)
        composeRule.onAllNodes(isSliderThumb)[0].performSemanticsAction(SemanticsActions.SetProgress) { it(47f) }
        composeRule.waitForIdle()
        assertTrue(notified.isEmpty())
        assertEquals(40f..50f, values)
        assertEquals(0, finished)
    }

    @Test
    fun bothThumbsCarryLabelsAndError() {
        composeRule.setContent {
            PushlogTheme {
                PushlogField(label = "가격", invalid = true, errorMessage = "범위 오류", description = "만 원") {
                    PushlogRangeSlider(
                        values = values,
                        onValuesChange = { values = it },
                        valueRange = 0f..100f,
                        startThumbLabel = "최소",
                        endThumbLabel = "최대",
                    )
                }
            }
        }
        val thumbs = composeRule.onAllNodes(isSliderThumb)
        thumbs.assertCountEquals(2)
        thumbs[0].assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("가격, 최소")))
        thumbs[1].assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("가격, 최대")))
        thumbs[0].assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "범위 오류"))
        thumbs[1].assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "범위 오류"))
        thumbs[0].assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "20, 만 원"))
        thumbs[1].assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "80, 만 원"))
    }

    @Test
    fun thumbsKeepBareLabelsOutsideField() {
        setSlider()
        val thumbs = composeRule.onAllNodes(isSliderThumb)
        thumbs[0].assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("최소")))
        thumbs[1].assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("최대")))
    }

    private fun slider() = composeRule.onNodeWithTag(SLIDER_TAG)

    private fun setSlider(minStepsBetweenThumbs: Int = 0) {
        composeRule.setContent {
            PushlogTheme {
                Box(Modifier.padding(top = 80.dp)) {
                    PushlogRangeSlider(
                        values = values,
                        onValuesChange = {
                            notified += it
                            values = it
                        },
                        valueRange = 0f..100f,
                        startThumbLabel = "최소",
                        endThumbLabel = "최대",
                        step = 1f,
                        minStepsBetweenThumbs = minStepsBetweenThumbs,
                        onValueChangeFinished = { finished++ },
                        modifier = Modifier.width(SliderTestWidth).testTag(SLIDER_TAG),
                    )
                }
            }
        }
    }

    private companion object {
        // 한 칸(값 1)의 폭. (320dp - thumb 20dp) / 100
        const val CELL_DP = 3f
    }
}
