package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 열림은 컴포넌트 안의 상태라 프리뷰로 그릴 수 없어 눌러서 연다. 닫힌 모습은 `app-preview`가 찍는다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogSelectScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()

    @Test
    fun openLargeLight() = captureOpen("select_open_large_light", PushlogSelectSize.LARGE)

    @Test
    fun openLargeDark() = captureOpen("select_open_large_dark", PushlogSelectSize.LARGE, darkTheme = true)

    @Test
    fun openMediumLight() = captureOpen("select_open_medium_light", PushlogSelectSize.MEDIUM)

    @Test
    fun openMediumDark() = captureOpen("select_open_medium_dark", PushlogSelectSize.MEDIUM, darkTheme = true)

    @Test
    @Config(fontScale = 2f)
    fun openLargeFont2x() = captureOpen("select_open_large_font_2x", PushlogSelectSize.LARGE)

    @Test
    @Config(fontScale = 2f)
    fun openMediumFont2x() = captureOpen("select_open_medium_font_2x", PushlogSelectSize.MEDIUM)

    @Test
    fun triggerPressed() {
        show(PushlogSelectSize.LARGE)
        composeRule.runOnIdle { source.tryEmit(PressInteraction.Press(Offset.Zero)) }
        capture("select_trigger_pressed")
    }

    @Test
    fun itemPressed() {
        show(PushlogSelectSize.LARGE)
        open()
        composeRule.onNodeWithText(PLAIN).performTouchInput { down(center) }
        // 스크롤 컨테이너 안에서는 누름이 조금 늦게 나온다.
        composeRule.mainClock.advanceTimeBy(PRESS_MILLIS)
        capture("select_item_pressed")
    }

    @Test
    fun itemHighlighted() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        show(PushlogSelectSize.LARGE)
        open()
        // 첫 키는 고른 항목을, 둘째 키는 그다음 항목을 강조한다.
        composeRule.selectPane().performKeyInput { repeat(2) { pressKey(Key.DirectionDown) } }
        capture("select_item_highlighted")
    }

    private fun captureOpen(
        name: String,
        size: PushlogSelectSize,
        darkTheme: Boolean = false,
    ) {
        show(size, darkTheme)
        open()
        capture(name)
    }

    private fun show(
        size: PushlogSelectSize,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                val icon = rememberVectorPainter(PreviewSampleIcons.Plus)
                Box(Modifier.fillMaxSize().background(PushlogTheme.color.bg.layerDefault).padding(24.dp)) {
                    PushlogSelect(
                        value = 1,
                        onValueChange = {},
                        groups =
                            listOf(
                                PushlogSelectGroup(
                                    label = "첫 묶음",
                                    items =
                                        listOf(
                                            PushlogSelectItem(0, "앞 아이콘이 있는 항목", prefixIcon = icon),
                                            PushlogSelectItem(1, "고른 항목", "라벨 아래에 놓이는 설명", icon),
                                            PushlogSelectItem(2, PLAIN),
                                        ),
                                ),
                                PushlogSelectGroup(
                                    label = "둘째 묶음",
                                    items =
                                        listOf(
                                            PushlogSelectItem(3, "비활성 항목", "고를 수 없는 이유", icon, enabled = false),
                                            PushlogSelectItem(4, "라벨이 길어서 한 줄에 다 들어가지 않으면 줄을 바꾸는 항목"),
                                        ),
                                ),
                            ),
                        size = size,
                        contentDescription = SELECT_NAME,
                        interactionSource = source,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun open() {
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    /** 목록은 다른 창이라 `onRoot`로는 찍히지 않는다. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/$name.png")
    }

    private companion object {
        const val PLAIN = "라벨만 있는 항목"
        const val PRESS_MILLIS = 800L
    }
}
