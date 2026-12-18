package com.citytexi.pushlog.core.designsystem.component.timepicker

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.WheelTestWidth
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.dragCells
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.wheelItemPx
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.time.LocalTime

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogTimePickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableStateOf(LocalTime.of(9, 30))
    private var tick by mutableIntStateOf(0)
    private var accept = true
    private val changes = mutableListOf<LocalTime>()

    @Test
    fun offGridValueCallsOnceNormalized() {
        value = LocalTime.of(9, 13)
        setPicker()
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(9, 15)), changes)
        assertEquals(LocalTime.of(9, 15), value)
    }

    @Test
    fun rejectedNormalizationCallsOnlyOnce() {
        accept = false
        value = LocalTime.of(9, 13)
        setPicker()
        composeRule.waitForIdle()
        tick++
        composeRule.waitForIdle()
        tick++
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(9, 15)), changes)
        minute().assert(stateIs("15"))
    }

    @Test
    fun onGridValueNoCall() {
        value = LocalTime.of(9, 15)
        setPicker()
        composeRule.waitForIdle()
        assertEquals(emptyList<LocalTime>(), changes)
    }

    @Test
    fun hourCrossingNoonAppliesOnce() {
        value = LocalTime.of(11, 0)
        setPicker()
        hour().requestFocus()
        hour().performKeyInput { pressKey(Key.DirectionDown) }
        // 시 열 정착, 오전·오후 열의 부드러운 이동이 모두 끝날 때까지 시계를 돌린다.
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(12, 0)), changes)
        assertEquals(LocalTime.of(12, 0), value)
        period().assert(stateIs("오후"))
        hour().assert(stateIs("12"))
    }

    @Test
    fun midnightUpGoesTo2300() {
        value = LocalTime.of(0, 0)
        setPicker()
        hour().requestFocus()
        hour().performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(23, 0)), changes)
        period().assert(stateIs("오후"))
        hour().assert(stateIs("11"))
    }

    @Test
    fun minuteWrapKeepsHour() {
        value = LocalTime.of(10, 55)
        setPicker(step = PushlogMinuteStep.FIVE)
        minute().requestFocus()
        minute().performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(10, 0)), changes)
        minute().assert(stateIs("00"))
    }

    @Test
    fun minuteStepOneKeepsValueAndMovesByOne() {
        value = LocalTime.of(9, 13)
        setPicker(step = PushlogMinuteStep.ONE)
        composeRule.waitForIdle()
        assertEquals("on grid", emptyList<LocalTime>(), changes)
        minute().assert(stateIs("13"))
        minute().requestFocus()
        minute().performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(9, 14)), changes)
    }

    @Test
    fun periodColumnTogglesTwelve() {
        value = LocalTime.of(9, 30)
        setPicker()
        period().requestFocus()
        period().performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        assertEquals(listOf(LocalTime.of(21, 30)), changes)
        hour().assert(stateIs("9"))
        minute().assert(stateIs("30"))
    }

    @Test
    fun columnLabelsAndValues() {
        value = LocalTime.of(9, 30)
        setPicker()
        composeRule.onNodeWithContentDescription("시간 선택").assertExists()
        period().assert(stateIs("오전"))
        hour().assert(stateIs("9"))
        minute().assert(stateIs("30"))
    }

    @Test
    fun disabledBlocksAll() {
        value = LocalTime.of(9, 30)
        setPicker(enabled = false)
        val columns = listOf(period(), hour(), minute())
        columns.forEach { column ->
            column.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
            column.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
            column.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        }
        val itemPx = composeRule.wheelItemPx()
        columns.forEach { column ->
            column.dragCells(composeRule, 2f)
            column.performTouchInput { click(center + Offset(0f, itemPx)) }
            column.performKeyInput { pressKey(Key.DirectionDown) }
        }
        composeRule.waitForIdle()
        assertEquals(emptyList<LocalTime>(), changes)
        period().assert(stateIs("오전"))
        hour().assert(stateIs("9"))
        minute().assert(stateIs("30"))
    }

    private fun setPicker(
        step: PushlogMinuteStep = PushlogMinuteStep.FIVE,
        enabled: Boolean = true,
    ) {
        composeRule.setContent {
            // 바깥 recomposition을 일으키려고 읽는다.
            tick
            PushlogTheme(darkTheme = false) {
                PushlogTimePicker(
                    value = value,
                    onValueChange = {
                        changes += it
                        if (accept) value = it
                    },
                    modifier = Modifier.width(WheelTestWidth),
                    minuteStep = step,
                    enabled = enabled,
                )
            }
        }
    }

    private fun stateIs(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun period() = composeRule.onNodeWithContentDescription("오전/오후")

    private fun hour() = composeRule.onNodeWithContentDescription("시")

    private fun minute() = composeRule.onNodeWithContentDescription("분")
}
