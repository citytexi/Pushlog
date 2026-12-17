package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 프리뷰로 그릴 수 없는 thumb 눌림과 끄는 중 말풍선만 찍는다. 모드·상태는 `@PushlogPreview`가 찍는다.
 * 말풍선은 slider 위로 겹쳐 그리므로 위에 여백을 둔다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h200dp")
class PushlogSliderScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pressedLight() = capturePressed("slider_pressed_light", darkTheme = false)

    @Test
    fun pressedDark() = capturePressed("slider_pressed_dark", darkTheme = true)

    @Test
    fun draggingCenterLight() = captureDragging("slider_dragging_center_light", darkTheme = false, start = 50f, dx = DRAG_DP)

    @Test
    fun draggingCenterDark() = captureDragging("slider_dragging_center_dark", darkTheme = true, start = 50f, dx = DRAG_DP)

    // 양 끝에서는 말풍선 본체가 트랙 폭 안으로 밀리고 화살표만 thumb를 따른다.
    @Test
    fun draggingStartLight() = captureDragging("slider_dragging_start_light", darkTheme = false, start = 0f, dx = -DRAG_DP)

    @Test
    fun draggingStartDark() = captureDragging("slider_dragging_start_dark", darkTheme = true, start = 0f, dx = -DRAG_DP)

    @Test
    fun draggingEndLight() = captureDragging("slider_dragging_end_light", darkTheme = false, start = 100f, dx = DRAG_DP)

    @Test
    fun draggingEndDark() = captureDragging("slider_dragging_end_dark", darkTheme = true, start = 100f, dx = DRAG_DP)

    @Test
    fun rangeDraggingLight() = captureRangeDragging("range_slider_dragging_light", darkTheme = false)

    @Test
    fun rangeDraggingDark() = captureRangeDragging("range_slider_dragging_dark", darkTheme = true)

    // thumb를 눌러 둔 채 scale 전환이 끝난 뒤 찍는다. 끌지 않았으므로 말풍선은 없다.
    private fun capturePressed(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Themed(darkTheme) { SingleSlider(40f) } }
        composeRule.onNodeWithTag(SLIDER_TAG).performTouchInput { down(composeRule.sliderPoint(40f)) }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    // thumb를 잡고 슬롭을 넘겨 끈 채로 말풍선 등장이 끝난 뒤 찍는다.
    private fun captureDragging(
        name: String,
        darkTheme: Boolean,
        start: Float,
        dx: Float,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Themed(darkTheme) { SingleSlider(start) } }
        dragFrom(composeRule.sliderPoint(start), dx)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun captureRangeDragging(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Themed(darkTheme) {
                var values by remember { mutableStateOf(20f..60f) }
                PushlogRangeSlider(
                    values = values,
                    onValuesChange = { values = it },
                    valueRange = 0f..100f,
                    startThumbLabel = "최소",
                    endThumbLabel = "최대",
                    step = 1f,
                    modifier = Modifier.width(SliderTestWidth).testTag(SLIDER_TAG),
                )
            }
        }
        dragFrom(composeRule.sliderPoint(60f), DRAG_DP)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun dragFrom(
        point: Offset,
        dx: Float,
    ) {
        val stepPx = composeRule.dpToPx(dx / DRAG_MOVES)
        composeRule.onNodeWithTag(SLIDER_TAG).performTouchInput {
            down(point)
            repeat(DRAG_MOVES) { moveBy(Offset(stepPx, 0f)) }
        }
        composeRule.mainClock.advanceTimeBy(300)
    }

    @Composable
    private fun SingleSlider(initial: Float) {
        var value by remember { mutableFloatStateOf(initial) }
        PushlogSlider(
            value = value,
            onValueChange = { value = it },
            valueRange = 0f..100f,
            step = 1f,
            contentDescription = "음량",
            modifier = Modifier.width(SliderTestWidth).testTag(SLIDER_TAG),
        )
    }

    @Composable
    private fun Themed(
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) {
        PushlogTheme(darkTheme = darkTheme) {
            Box(Modifier.background(PushlogTheme.color.bg.layerDefault).padding(start = 8.dp, top = 56.dp, end = 8.dp, bottom = 16.dp)) {
                content()
            }
        }
    }

    private companion object {
        const val DRAG_DP = 40f
        const val DRAG_MOVES = 4
    }
}
