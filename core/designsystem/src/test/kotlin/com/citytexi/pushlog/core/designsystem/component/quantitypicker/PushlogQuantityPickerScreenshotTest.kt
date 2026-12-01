package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** 프리뷰로 그릴 수 없는 버튼 눌림과 로딩 진행 원만 찍는다. 크기·상태는 `@PushlogPreview`가 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w600dp-h800dp")
class PushlogQuantityPickerScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pressedLight() = capturePressed("quantity_picker_pressed_light", darkTheme = false)

    @Test
    fun pressedDark() = capturePressed("quantity_picker_pressed_dark", darkTheme = true)

    @Test
    fun loadingLight() = captureLoading("quantity_picker_loading_light", darkTheme = false)

    @Test
    fun loadingDark() = captureLoading("quantity_picker_loading_dark", darkTheme = true)

    // 크기마다 더하기 버튼을 눌러 둔 채 눌림 전환이 끝난 뒤 찍는다.
    private fun capturePressed(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Themed(darkTheme) {
                PushlogQuantityPickerSize.entries.forEach {
                    PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = it.name, size = it, incrementLabel = "+${it.name}")
                }
            }
        }
        // 손가락마다 다른 포인터로 눌러 세 버튼을 함께 눌린 채로 둔다.
        PushlogQuantityPickerSize.entries.forEachIndexed { index, size ->
            composeRule.onNodeWithContentDescription("+${size.name}").performTouchInput { down(index, center) }
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    // 진행 원은 무한 애니메이션이라 시계를 멈추고 0ms·300ms 두 장을 찍는다.
    private fun captureLoading(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Themed(darkTheme) {
                PushlogQuantityPickerSize.entries.forEach {
                    PushlogQuantityPicker(
                        2,
                        {},
                        min = 0,
                        max = 5,
                        contentDescription = it.name,
                        size = it,
                        loading = PushlogQuantityPickerLoading.BOTH,
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_0ms.png")
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_300ms.png")
    }

    @Composable
    private fun Themed(
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) {
        PushlogTheme(darkTheme = darkTheme) {
            Column(
                Modifier.background(PushlogTheme.color.bg.layerDefault).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { content() }
        }
    }
}
