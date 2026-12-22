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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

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
        assertColor(fog, composeRule.bodyImage(BODY).fromBottom(1, BODY_HEIGHT))

        runBlocking { state.scrollTo(state.maxValue) }
        composeRule.waitForIdle()
        assertColor(content, composeRule.bodyImage(BODY).fromBottom(1, BODY_HEIGHT))
    }

    @Test
    fun noFogWhenContentFits() {
        show(contentHeight = BODY_HEIGHT)
        assertColor(content, composeRule.bodyImage(BODY).fromBottom(1, BODY_HEIGHT))
    }

    @Test
    fun fogDoesNotCoverAboveItsHeight() {
        show(contentHeight = OVERFLOW_HEIGHT)
        assertColor(content, composeRule.bodyImage(BODY).fromBottom(FOG_HEIGHT + 1, BODY_HEIGHT))
    }

    private fun show(
        contentHeight: Int,
        fogHeight: Int = FOG_HEIGHT,
        bodyHeight: Int = BODY_HEIGHT,
    ): ScrollState {
        lateinit var state: ScrollState
        composeRule.setContent {
            state = rememberScrollState()
            Box(
                Modifier
                    .testTag(BODY)
                    .size(BODY_WIDTH.dp, bodyHeight.dp)
                    .scrollFog(state, fogHeight.dp, fog)
                    .verticalScroll(state),
            ) {
                Box(Modifier.fillMaxWidth().height(contentHeight.dp).background(content))
            }
        }
        composeRule.waitForIdle()
        return state
    }

    @Test
    fun fogMatchesSeedFadeMaskInsideBand() {
        // 기대 알파는 SEED gradient.yaml의 fade-mask 정지점(위치 -> 마스크 알파)에서 직접 옮긴 값이다. 띠가 클수록 위치가 정확해 100dp로 잰다. 본문은 띠가 줄어들지 않게 네 배로 둔다.
        show(contentHeight = TALL_BODY_HEIGHT + 1, fogHeight = BAND_HEIGHT, bodyHeight = TALL_BODY_HEIGHT)
        val image = composeRule.bodyImage(BODY)
        // 픽셀 중심이 정지점에서 0.5dp 안쪽이라 위치가 .005 어긋난다. 허용 오차 안이다.
        for ((fromBottom, maskAlpha) in SEED_SAMPLES) {
            val overlay = 1f - maskAlpha / 255f
            val expected = Color(red = 1f - overlay, green = 0f, blue = overlay)
            assertColor(expected, image.fromBottom(fromBottom, TALL_BODY_HEIGHT))
        }
    }

    private companion object {
        const val BODY = "body"
        const val BODY_WIDTH = 100
        const val BODY_HEIGHT = 100
        const val OVERFLOW_HEIGHT = 300
        const val FOG_HEIGHT = 20
        const val BAND_HEIGHT = 100
        const val TALL_BODY_HEIGHT = BAND_HEIGHT * 4

        // 아래에서 떨어진 dp(= 위치 x 100) -> 마스크 알파. 위치 .29 .47 .71 .92.
        val SEED_SAMPLES = listOf(30 to 0x14, 47 to 0x40, 71 to 0x94, 92 to 0xe3)
    }
}
