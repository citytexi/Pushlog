package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h320dp-xhdpi")
class PushlogSnackbarHostScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = capture("snackbar_host_light")

    @Test
    fun dark() = capture("snackbar_host_dark", darkTheme = true)

    @Test
    fun lightFont2x() = capture("snackbar_host_light_font_2x", fontScale = 2f)

    /** 시계가 저절로 가면 막대가 4초 뒤 사라진 화면이 찍힌다. 멈춰 두고 입장이 끝날 만큼만 흘린다. */
    private fun capture(
        name: String,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        val state = composeRule.snackbarState()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(PushlogTheme.color.bg.layerDefault)) {
                        PushlogSnackbarHost(state, Modifier.align(Alignment.BottomCenter))
                    }
                    LaunchedEffect(state) { state.show("알림을 보관함으로 옮겼어요", ACTION, PushlogSnackbarVariant.POSITIVE) }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(ENTERED_MILLIS)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private companion object {
        const val ENTERED_MILLIS = 300L
    }
}
