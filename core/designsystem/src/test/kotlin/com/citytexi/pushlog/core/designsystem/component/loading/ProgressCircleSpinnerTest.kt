package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class ProgressCircleSpinnerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun reduceMotionDrawsStillQuarter() {
        composeRule.setAnimatorScale(0f)
        show()
        assertQuarter()
        val still = pixels()
        composeRule.mainClock.advanceTimeBy(500)
        assertEquals(still, pixels())
    }

    @Test
    fun togglingReduceMotionSwitchesMotion() {
        show()
        composeRule.mainClock.advanceTimeBy(600)
        val spinning = pixels()
        composeRule.mainClock.advanceTimeBy(200)
        assertNotEquals("control: spinning", spinning, pixels())

        composeRule.setAnimatorScale(0f)
        composeRule.mainClock.advanceTimeByFrame()
        assertQuarter()
        val still = pixels()

        composeRule.setAnimatorScale(1f)
        composeRule.mainClock.advanceTimeBy(600)
        assertNotEquals(still, pixels())
    }

    /** 12시에서 3시까지만 호가 있다. */
    private fun assertQuarter() {
        val image = composeRule.bodyImage(SPINNER)
        assertColor(Color.Blue, image.at(-45))
        listOf(45, 135, 225).forEach { assertColor(Color.Gray, image.at(it)) }
    }

    private fun show() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                ProgressCircleSpinner(SIZE_DP.dp, trackColor = Color.Gray, rangeColor = Color.Blue, modifier = Modifier.testTag(SPINNER))
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    /** 두께 2dp인 호의 한가운데에서 [degrees] 방향의 픽셀. 오른쪽이 0, 위쪽이 -90이다. */
    private fun PixelMap.at(degrees: Int): Color {
        val radius = width * (SIZE_DP / 2f - 1) / SIZE_DP
        val radians = Math.toRadians(degrees.toDouble())
        return this[(width / 2 + radius * cos(radians)).roundToInt(), (height / 2 + radius * sin(radians)).roundToInt()]
    }

    private fun pixels(): List<Color> {
        val image = composeRule.bodyImage(SPINNER)
        return List(image.width * image.height) { image[it % image.width, it / image.width] }
    }

    private companion object {
        const val SPINNER = "spinner"
        const val SIZE_DP = 24
    }
}
