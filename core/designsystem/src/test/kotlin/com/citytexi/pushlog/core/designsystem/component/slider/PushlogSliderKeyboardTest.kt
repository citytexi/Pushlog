package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class PushlogSliderKeyboardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableFloatStateOf(50f)
    private var finished = 0

    @Test
    fun arrowShiftPageHomeEnd() {
        setSlider()
        thumb().requestFocus()
        key(Key.DirectionRight, 51f, 1)
        key(Key.DirectionLeft, 50f, 2)
        thumb().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
        assertValue(60f, 3)
        key(Key.PageUp, 70f, 4)
        key(Key.MoveHome, 0f, 5)
        key(Key.MoveEnd, 100f, 6)
        key(Key.PageDown, 90f, 7)
        key(Key.DirectionDown, 89f, 8)
        key(Key.DirectionUp, 90f, 9)
    }

    @Test
    fun rtlInvertsArrows() {
        setSlider(rtl = true)
        thumb().requestFocus()
        key(Key.DirectionRight, 49f, 1)
        value = 50f
        key(Key.DirectionUp, 49f, 2)
    }

    @Test
    fun continuousKeyStepIsOnePercent() {
        value = 0f
        setSlider(step = null, range = 0f..1f)
        thumb().requestFocus()
        thumb().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        assertEquals(0.01f, value, 1e-6f)
    }

    @Test
    fun readOnlyKeysDoNothing() {
        setSlider(readOnly = true)
        thumb().requestFocus()
        thumb().performKeyInput { pressKey(Key.DirectionRight) }
        thumb().performKeyInput { pressKey(Key.MoveEnd) }
        composeRule.waitForIdle()
        assertEquals(50f, value)
        assertEquals(0, finished)
    }

    @Test
    fun setProgressNormalizes() {
        setSlider()
        thumb().performSemanticsAction(SemanticsActions.SetProgress) { it(37.4f) }
        composeRule.waitForIdle()
        assertEquals(37f, value)
        assertEquals(1, finished)
    }

    @Test
    fun talkBackSetProgressMovesToNextAllowed() {
        value = 0f
        setSlider(allowedValues = listOf(0f, 50f, 100f))
        thumb().performSemanticsAction(SemanticsActions.SetProgress) { it(5f) }
        composeRule.waitForIdle()
        assertEquals(50f, value)
    }

    @Test
    fun rangeInfoStepsPerMode() {
        composeRule.setContent {
            PushlogTheme {
                Column {
                    PushlogSlider(0f, {}, 0f..10f, step = 1f, contentDescription = "step")
                    PushlogSlider(0f, {}, 0f..10f, allowedValues = listOf(0f, 5f, 10f), contentDescription = "허용값")
                    PushlogSlider(0f, {}, 0f..10f, contentDescription = "연속")
                }
            }
        }
        val steps =
            composeRule
                .onAllNodes(
                    isSliderThumb,
                ).fetchSemanticsNodes()
                .map { it.config[SemanticsProperties.ProgressBarRangeInfo].steps }
        assertEquals(listOf(9, 1, 0), steps)
    }

    @Test
    fun indicatorShownForKeyboardFocusOnly() {
        setSlider()
        // 터치로 thumb를 눌러도 포커스가 옮겨지지 않고 말풍선도 없다.
        slider().performTouchInput { click(composeRule.sliderPoint(50f)) }
        composeRule.waitForIdle()
        thumb().assertIsNotFocused()
        indicator().assertDoesNotExist()
        // 키보드 모드에서 thumb가 포커스되면 보인다.
        thumb().requestFocus()
        thumb().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        indicator().assertIsDisplayed()
        // 말풍선 글자는 접근성 트리에 없다.
        composeRule.onAllNodesWithText("51").assertCountEquals(0)
    }

    @Test
    fun indicatorHiddenWhenTurnedOffOrDisabled() {
        setSlider(showValueIndicator = false)
        slider().performTouchInput {
            down(composeRule.sliderPoint(50f))
            repeat(3) { moveBy(Offset(composeRule.dpToPx(20f), 0f)) }
        }
        composeRule.waitForIdle()
        indicator().assertDoesNotExist()
        slider().performTouchInput { up() }
    }

    @Test
    fun indicatorHiddenWhenDisabled() {
        setSlider(enabled = false)
        slider().performTouchInput {
            down(composeRule.sliderPoint(50f))
            repeat(3) { moveBy(Offset(composeRule.dpToPx(20f), 0f)) }
        }
        composeRule.waitForIdle()
        indicator().assertDoesNotExist()
        slider().performTouchInput { up() }
    }

    @Test
    fun nameRequiredWithoutLabel() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent {
                PushlogTheme { PushlogSlider(value = 0f, onValueChange = {}, valueRange = 0f..1f) }
            }
        }
    }

    @Test
    fun fieldLabelAndErrorOnThumb() {
        composeRule.setContent {
            PushlogTheme {
                PushlogField(label = "음량", invalid = true, errorMessage = "너무 큼", description = "0~100") {
                    PushlogSlider(value = value, onValueChange = { value = it }, valueRange = 0f..100f)
                }
            }
        }
        thumb().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("음량")))
        thumb().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "너무 큼"))
        // field 설명이 값을 가리지 않는다. valueText가 없으면 값은 말풍선 기본 서식으로 읽힌다.
        thumb().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "50, 0~100"))
    }

    @Test
    fun noStateDescriptionWithoutValueTextOutsideField() {
        setSlider()
        // 상태 설명이 없어야 Compose 기본 퍼센트 읽기가 남는다.
        thumb().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun defaultLabelUsesStepScale() {
        assertEquals("2.5", defaultSliderLabel(2.50f, 0.5f))
        assertEquals("0.33", defaultSliderLabel(0.333f, null))
        assertEquals("100", defaultSliderLabel(100f, 1f))
    }

    private fun key(
        key: Key,
        expected: Float,
        commits: Int,
    ) {
        thumb().performKeyInput { pressKey(key) }
        assertValue(expected, commits)
    }

    private fun assertValue(
        expected: Float,
        commits: Int,
    ) {
        composeRule.waitForIdle()
        assertEquals(expected, value)
        assertEquals(commits, finished)
    }

    private fun slider() = composeRule.onNodeWithTag(SLIDER_TAG)

    private fun thumb() = composeRule.onNode(isSliderThumb)

    private fun indicator() = composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG)

    private fun setSlider(
        step: Float? = 1f,
        range: ClosedFloatingPointRange<Float> = 0f..100f,
        allowedValues: List<Float>? = null,
        rtl: Boolean = false,
        enabled: Boolean = true,
        readOnly: Boolean = false,
        showValueIndicator: Boolean = true,
    ) {
        composeRule.setContent {
            PushlogTheme {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Box(Modifier.padding(top = 80.dp)) {
                        PushlogSlider(
                            value = value,
                            onValueChange = { value = it },
                            valueRange = range,
                            step = step,
                            allowedValues = allowedValues,
                            onValueChangeFinished = { finished++ },
                            showValueIndicator = showValueIndicator,
                            contentDescription = "음량",
                            enabled = enabled,
                            readOnly = readOnly,
                            modifier = Modifier.width(SliderTestWidth).testTag(SLIDER_TAG),
                        )
                    }
                }
            }
        }
    }
}
