package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScrolledDividerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var state: ScrollState

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun dividerShowsOnlyWhenScrolled() {
        show()
        assertColor(CONTENT, fromTop(0))

        scrollTo(10)
        assertColor(DIVIDER, fromTop(0))
        assertColor(CONTENT, fromTop(1))

        scrollTo(0)
        assertColor(CONTENT, fromTop(0))
    }

    @Test
    fun dividerFadesOverColorTransition() {
        show()
        composeRule.mainClock.autoAdvance = false
        scrollTo(10)
        composeRule.mainClock.advanceTimeBy(COLOR_TRANSITION_MILLIS / 2)
        val halfway = fromTop(0).blue
        assertTrue("halfway $halfway", halfway in 0.1f..0.9f)
        composeRule.mainClock.advanceTimeBy(COLOR_TRANSITION_MILLIS)
        assertColor(DIVIDER, fromTop(0))
    }

    @Test
    fun reduceMotionShowsDividerImmediately() {
        composeRule.setAnimatorScale(0f)
        show()
        composeRule.mainClock.autoAdvance = false
        scrollTo(10)
        composeRule.mainClock.advanceTimeBy(FRAME_SLACK_MILLIS)
        assertColor(DIVIDER, fromTop(0))
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun scrollingDoesNotRecompose() {
        show()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 구분선이 나타날 때는 센다. 0이면 아래 단언이 의미 없이 통과한다.
            scrollTo(10)
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            tracer.compositions = 0
            repeat(5) { scrollTo(20 + it * 10) }
            assertEquals(60, state.value)
            assertEquals(0, tracer.compositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    private fun show() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                state = rememberScrollState()
                Box(
                    Modifier
                        .testTag(BODY)
                        .size(BODY_SIZE.dp)
                        .scrolledDivider(state, DIVIDER)
                        .verticalScroll(state),
                ) {
                    Box(Modifier.fillMaxWidth().height(CONTENT_HEIGHT.dp).background(CONTENT))
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun scrollTo(value: Int) {
        runBlocking { state.scrollTo(value) }
        composeRule.waitForIdle()
    }

    /** 위쪽 끝에서 [dp]dp 아래에서 시작하는 가운데 픽셀. */
    private fun fromTop(dp: Int): Color {
        val image = composeRule.bodyImage(BODY)
        return image[image.width / 2, dp * (image.height / BODY_SIZE)]
    }

    private companion object {
        const val BODY = "body"
        const val BODY_SIZE = 100
        const val CONTENT_HEIGHT = 300

        // SEED popover.yaml 구분선의 color-transition.
        const val COLOR_TRANSITION_MILLIS = 150L
        val CONTENT = Color.Red
        val DIVIDER = Color.Blue
    }
}
