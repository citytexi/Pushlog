package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScrollFogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val content = Color.Red
    private val fog = Color.Blue

    @Test
    fun fogShowsOnlyWhenMoreBelow() {
        val state = show(contentHeight = OVERFLOW_HEIGHT)
        assertColor(fog, bodyImage().fromBottom(1))

        runBlocking { state.scrollTo(state.maxValue) }
        composeRule.waitForIdle()
        assertColor(content, bodyImage().fromBottom(1))
    }

    @Test
    fun noFogWhenContentFits() {
        show(contentHeight = BODY_HEIGHT)
        assertColor(content, bodyImage().fromBottom(1))
    }

    @Test
    fun fogDoesNotCoverAboveItsHeight() {
        show(contentHeight = OVERFLOW_HEIGHT)
        assertColor(content, bodyImage().fromBottom(FOG_HEIGHT + 1))
    }

    private fun show(contentHeight: Int): ScrollState {
        lateinit var state: ScrollState
        composeRule.setContent {
            state = rememberScrollState()
            Box(
                Modifier
                    .testTag(BODY)
                    .size(BODY_WIDTH.dp, BODY_HEIGHT.dp)
                    .scrollFog(state, FOG_HEIGHT.dp, fog)
                    .verticalScroll(state),
            ) {
                Box(Modifier.fillMaxWidth().height(contentHeight.dp).background(content))
            }
        }
        composeRule.waitForIdle()
        return state
    }

    private fun bodyImage(): PixelMap = composeRule.onNodeWithTag(BODY).captureToImage().toPixelMap()

    /** 아래쪽 끝에서 [dp]dp 위 가운데 픽셀. 밀도가 1이 아니어도 맞도록 배율을 곱한다. */
    private fun PixelMap.fromBottom(dp: Int): Color = this[width / 2, height - dp * (height / BODY_HEIGHT)]

    private fun assertColor(
        expected: Color,
        actual: Color,
    ) = assertTrue(
        "expected $expected but was $actual",
        abs(expected.red - actual.red) < TOLERANCE &&
            abs(expected.green - actual.green) < TOLERANCE &&
            abs(expected.blue - actual.blue) < TOLERANCE,
    )

    private companion object {
        const val BODY = "body"
        const val BODY_WIDTH = 100
        const val BODY_HEIGHT = 100
        const val OVERFLOW_HEIGHT = 300
        const val FOG_HEIGHT = 20
        const val TOLERANCE = 0.03f
    }
}
