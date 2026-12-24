package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogProgressCircleScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = capture("progress_circle_light", darkTheme = false)

    @Test
    fun dark() = capture("progress_circle_dark", darkTheme = true)

    /** 회전은 무한 전환이라 시계를 멈추고 직접 흘려야 보인다. */
    private fun capture(
        name: String,
        darkTheme: Boolean,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { PushlogTheme(darkTheme = darkTheme) { Circles() } }
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Composable
    private fun Circles() {
        Column(
            Modifier.background(PushlogTheme.color.bg.layerDefault).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PushlogProgressCircleTone.entries.forEach { tone -> ToneRow(tone) }
        }
    }

    @Composable
    private fun ToneRow(tone: PushlogProgressCircleTone) {
        val background =
            if (tone == PushlogProgressCircleTone.STATIC_WHITE) {
                Modifier.background(PushlogTheme.color.bg.overlay)
            } else {
                Modifier
            }
        Box(background.padding(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PushlogProgressCircleSize.entries.forEach { size -> PushlogProgressCircle(size = size, tone = tone) }
            }
        }
    }
}
