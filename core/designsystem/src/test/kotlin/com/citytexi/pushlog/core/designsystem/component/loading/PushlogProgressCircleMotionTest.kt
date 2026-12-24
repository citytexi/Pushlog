package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogProgressCircleMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var progress by mutableStateOf<Float?>(null)
    private var track = Color.Unspecified
    private var range = Color.Unspecified

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun firstValueHasNoTransition() {
        show(0.5f)
        assertColor(range, at(THREE_OCLOCK))

        set(null)
        set(0.5f)
        assertColor(range, at(THREE_OCLOCK))
    }

    @Test
    fun nextValueTransitions() {
        show(0.1f)
        set(0.9f)
        assertColor(track, at(NINE_OCLOCK))

        composeRule.mainClock.advanceTimeBy(TRANSITION_MILLIS)
        assertColor(range, at(NINE_OCLOCK))
    }

    @Test
    fun valueDuringTransitionContinues() {
        show(0.1f)
        set(0.9f)
        composeRule.mainClock.advanceTimeBy(TRANSITION_MILLIS / 3)
        assertColor(range, at(THREE_OCLOCK))

        set(0.8f)
        assertColor(range, at(THREE_OCLOCK))
        // 새 값의 끝 길이로 건너뛰지 않았다.
        assertColor(track, at(JUST_BEFORE_EIGHTY_PERCENT))
    }

    @Test
    fun reduceMotionDuringTransitionSnapsToEnd() {
        show(0.1f)
        set(0.9f)
        composeRule.mainClock.advanceTimeBy(TRANSITION_MILLIS / 3)
        assertColor(track, at(JUST_BEFORE_NINETY_PERCENT))

        composeRule.setAnimatorScale(0f)
        composeRule.mainClock.advanceTimeByFrame()
        assertColor(range, at(JUST_BEFORE_NINETY_PERCENT))
    }

    @Test
    fun valueUpdatedEveryFrameKeepsGrowing() {
        show(0.1f)
        (1..40).forEach { set(0.1f + 0.02f * it) }

        assertColor(range, at(THREE_OCLOCK))
    }

    @Test
    fun nullAfterValueStartsSpinning() {
        show(0.5f)

        set(null)
        composeRule.onNodeWithTag(CIRCLE).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate),
        )
        composeRule.mainClock.advanceTimeBy(200)
        val first = pixels()
        composeRule.mainClock.advanceTimeBy(200)
        assertNotEquals(first, pixels())
    }

    @Test
    fun zeroHidesArcAndRestartsFromZero() {
        show(0.4f)
        assertColor(range, at(ONE_OCLOCK))

        set(0f)
        assertColor(track, at(ONE_OCLOCK))

        set(0.6f)
        assertColor(track, at(THREE_OCLOCK))
    }

    @Test
    fun reduceMotionDrawsStillArc() {
        composeRule.setAnimatorScale(0f)
        show(null)
        assertColor(range, at(ONE_OCLOCK))
        assertColor(track, at(SIX_OCLOCK))

        val still = pixels()
        composeRule.mainClock.advanceTimeBy(500)
        assertEquals(still, pixels())
    }

    @Test
    fun reduceMotionSnapsProgress() {
        composeRule.setAnimatorScale(0f)
        show(0.1f)
        assertColor(track, at(NINE_OCLOCK))

        set(0.9f)
        assertColor(range, at(NINE_OCLOCK))
    }

    @Test
    fun togglingReduceMotionSwitchesMotion() {
        show(null)
        composeRule.mainClock.advanceTimeBy(600)

        composeRule.setAnimatorScale(0f)
        composeRule.mainClock.advanceTimeByFrame()
        assertColor(range, at(ONE_OCLOCK))
        assertColor(track, at(SIX_OCLOCK))
        val still = pixels()
        composeRule.mainClock.advanceTimeBy(500)
        assertEquals(still, pixels())

        composeRule.setAnimatorScale(1f)
        composeRule.mainClock.advanceTimeBy(600)
        assertNotEquals(still, pixels())
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun framesDoNotRecompose() {
        show(null)
        composeRule.mainClock.advanceTimeBy(200)
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            assertFramesDoNotRecompose(tracer)

            // 대조군: 값이 바뀔 때는 센다. 0이면 위아래 단언이 의미 없이 통과한다.
            set(0.1f)
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            set(0.9f)
            assertFramesDoNotRecompose(tracer)
        } finally {
            Composer.setTracer(null)
        }
    }

    private fun assertFramesDoNotRecompose(tracer: CountingTracer) {
        tracer.compositions = 0
        val before = pixels()
        repeat(5) { composeRule.mainClock.advanceTimeByFrame() }
        assertNotEquals(before, pixels())
        assertEquals(0, tracer.compositions)
    }

    private fun show(initial: Float?) {
        progress = initial
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                track = PushlogProgressCircleTone.BRAND.trackColor()
                range = PushlogProgressCircleTone.BRAND.rangeColor()
                PushlogProgressCircle(Modifier.testTag(CIRCLE), progress = progress, tone = PushlogProgressCircleTone.BRAND)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun set(value: Float?) {
        // 알림을 바로 보내지 않으면 다음 프레임에 recomposition이 일어나지 않을 수 있다.
        composeRule.runOnIdle {
            progress = value
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    /** 호의 두께 한가운데에서 [degrees] 방향의 픽셀. 오른쪽이 0, 위쪽이 -90이다. */
    private fun at(degrees: Int): Color {
        val image = composeRule.bodyImage(CIRCLE)
        val radius = image.width * RING_CENTER_DP / DIAMETER_DP
        val radians = Math.toRadians(degrees.toDouble())
        return image[
            (image.width / 2 + radius * cos(radians)).roundToInt(),
            (image.height / 2 + radius * sin(radians)).roundToInt(),
        ]
    }

    private fun pixels(): List<Color> {
        val image = composeRule.bodyImage(CIRCLE)
        return List(image.width * image.height) { image[it % image.width, it / image.width] }
    }

    private companion object {
        const val CIRCLE = "circle"
        const val DIAMETER_DP = 40f
        const val RING_CENTER_DP = 17.5f
        const val ONE_OCLOCK = -60
        const val THREE_OCLOCK = 0
        const val SIX_OCLOCK = 90
        const val NINE_OCLOCK = 180

        // 0.8의 끝(198도) 바로 안쪽
        const val JUST_BEFORE_EIGHTY_PERCENT = 195

        // 0.9의 끝(234도) 바로 안쪽
        const val JUST_BEFORE_NINETY_PERCENT = 225

        // motion.duration.d6
        const val TRANSITION_MILLIS = 300L
    }
}
