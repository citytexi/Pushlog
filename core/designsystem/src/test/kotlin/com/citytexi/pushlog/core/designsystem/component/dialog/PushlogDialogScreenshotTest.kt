package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 미리보기 캔버스는 좁아 두 크기의 너비가 같다. 넓은 창에서 따로 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1000dp-h800dp")
class PushlogDialogScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mediumLight() = capture("dialog_medium_light", PushlogDialogSize.MEDIUM, darkTheme = false)

    @Test
    fun mediumDark() = capture("dialog_medium_dark", PushlogDialogSize.MEDIUM, darkTheme = true)

    @Test
    fun largeLight() = capture("dialog_large_light", PushlogDialogSize.LARGE, darkTheme = false)

    @Test
    fun largeDark() = capture("dialog_large_dark", PushlogDialogSize.LARGE, darkTheme = true)

    /** dialog는 다른 창이라 `onRoot`로는 찍히지 않는다. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        size: PushlogDialogSize,
        darkTheme: Boolean,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(PushlogTheme.color.bg.layerDefault))
                PushlogDialog(
                    visible = true,
                    onDismissRequest = {},
                    size = size,
                    title = "제목",
                    description = "제목 아래에 놓이는 설명",
                    footer = { PushlogActionButton("확인", {}, Modifier.fillMaxWidth()) },
                ) {
                    repeat(BODY_LINES) {
                        Text("본문 ${it + 1}", style = PushlogTheme.typography.t5Regular, color = PushlogTheme.color.fg.neutral)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/$name.png")
    }

    private companion object {
        const val BODY_LINES = 40
    }
}
