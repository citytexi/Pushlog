package com.citytexi.pushlog.core.designsystem.component.skeleton

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogSkeletonMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var base = Color.Unspecified

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun shimmerShowsMidCycle() {
        show()
        composeRule.mainClock.advanceTimeBy(MID_CYCLE_MILLIS)

        assertNotEquals(base.toArgb(), center().toArgb())
    }

    @Test
    fun reduceMotionDrawsBaseOnly() {
        composeRule.setAnimatorScale(0f)
        show()
        composeRule.mainClock.advanceTimeBy(MID_CYCLE_MILLIS)

        assertBaseOnly()
    }

    @Test
    fun togglingReduceMotionStopsAndRestarts() {
        show()
        composeRule.mainClock.advanceTimeBy(MID_CYCLE_MILLIS)

        composeRule.setAnimatorScale(0f)
        composeRule.mainClock.advanceTimeByFrame()
        assertBaseOnly()

        composeRule.setAnimatorScale(1f)
        composeRule.mainClock.advanceTimeBy(MID_CYCLE_MILLIS)
        assertNotEquals(base.toArgb(), center().toArgb())
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun framesDoNotRecompose() {
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            show()
            // 대조군: 첫 조합은 센다. 0이면 아래 단언이 의미 없이 통과한다.
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            composeRule.mainClock.advanceTimeBy(MID_CYCLE_MILLIS)

            tracer.compositions = 0
            val before = pixels()
            repeat(5) { composeRule.mainClock.advanceTimeByFrame() }
            assertNotEquals(before, pixels())
            assertEquals(0, tracer.compositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    private fun show() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                base = PushlogSkeletonTone.NEUTRAL.baseColor()
                PushlogSkeleton(Modifier.testTag(SKELETON).size(200.dp, 40.dp), radius = PushlogSkeletonRadius.NONE)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun assertBaseOnly() {
        val image = composeRule.bodyImage(SKELETON)
        listOf(0, image.width / 2, image.width - 1).forEach { x -> assertColor(base, image[x, image.height / 2], EXACT) }
    }

    private fun center(): Color = composeRule.bodyImage(SKELETON).let { it[it.width / 2, it.height / 2] }

    private fun pixels(): List<Color> {
        val image = composeRule.bodyImage(SKELETON)
        return List(image.width * image.height) { image[it % image.width, it / image.width] }
    }

    private companion object {
        const val SKELETON = "skeleton"
        const val MID_CYCLE_MILLIS = 600L

        // 라이트에서 빛의 차이는 몇 단계뿐이라 8비트 한 단계보다 좁게 본다.
        const val EXACT = 0.002f
    }
}
