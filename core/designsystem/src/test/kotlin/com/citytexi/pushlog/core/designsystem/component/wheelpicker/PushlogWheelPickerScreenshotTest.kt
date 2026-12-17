package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogTimePicker
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalTime

/**
 * 프리뷰로 그릴 수 없는 칸 사이 오프셋(띠와 반쯤 겹친 항목이 안쪽·바깥 두 색으로 갈림)과 time-picker 기본 모양을 찍는다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h300dp")
class PushlogWheelPickerScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun halfCellLight() = captureHalfCell("wheel_picker_half_cell_light", darkTheme = false)

    @Test
    fun halfCellDark() = captureHalfCell("wheel_picker_half_cell_dark", darkTheme = true)

    @Test
    fun timePickerLight() = captureTimePicker("time_picker_default_light", darkTheme = false)

    @Test
    fun timePickerDark() = captureTimePicker("time_picker_default_dark", darkTheme = true)

    // 0.5칸 끈 채 손을 떼지 않고 찍는다. 띠 위아래 경계에 두 항목이 반씩 걸친다.
    private fun captureHalfCell(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Themed(darkTheme) {
                var value by remember { mutableIntStateOf(START_VALUE) }
                PushlogWheelPicker("group", Modifier.width(WheelTestWidth)) {
                    PushlogWheelPickerColumn((0..99).toList(), value, { v, _ -> value = v }, WHEEL_COLUMN)
                }
            }
        }
        composeRule.onNodeWithContentDescription(WHEEL_COLUMN).dragCells(composeRule, HALF_CELL, release = false)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun captureTimePicker(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Themed(darkTheme) {
                var time by remember { mutableStateOf(LocalTime.of(PREVIEW_HOUR, PREVIEW_MINUTE)) }
                PushlogTimePicker(value = time, onValueChange = { time = it }, modifier = Modifier.width(TIME_PICKER_WIDTH.dp))
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Composable
    private fun Themed(
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) {
        PushlogTheme(darkTheme = darkTheme) {
            Box(Modifier.background(PushlogTheme.color.bg.layerDefault).padding(16.dp)) {
                content()
            }
        }
    }

    private companion object {
        const val START_VALUE = 3
        const val HALF_CELL = 0.5f
        const val PREVIEW_HOUR = 9
        const val PREVIEW_MINUTE = 30
        const val TIME_PICKER_WIDTH = 320
    }
}
