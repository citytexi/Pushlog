package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogProgressCircleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun indeterminateExposesProgressAndName() {
        show { PushlogProgressCircle(Modifier.testTag(CIRCLE)) }

        assertRange(ProgressBarRangeInfo.Indeterminate)
        composeRule.onNodeWithTag(CIRCLE).assertContentDescriptionEquals("불러오는 중")
    }

    @Test
    fun determinateExposesValue() {
        show { PushlogProgressCircle(Modifier.testTag(CIRCLE), progress = 0.4f) }

        assertRange(ProgressBarRangeInfo(0.4f, 0f..1f))
        composeRule.onNodeWithTag(CIRCLE).assertContentDescriptionEquals("불러오는 중")
    }

    @Test
    fun outOfRangeIsClamped() {
        var progress by mutableStateOf(1.2f)
        show { PushlogProgressCircle(Modifier.testTag(CIRCLE), progress = progress) }
        assertRange(ProgressBarRangeInfo(1f, 0f..1f))

        composeRule.runOnIdle { progress = -0.2f }
        assertRange(ProgressBarRangeInfo(0f, 0f..1f))
    }

    @Test
    fun nanThrows() = assertProgressThrows(Float.NaN)

    @Test
    fun positiveInfinityThrows() = assertProgressThrows(Float.POSITIVE_INFINITY)

    @Test
    fun negativeInfinityThrows() = assertProgressThrows(Float.NEGATIVE_INFINITY)

    @Test
    fun modifierOverridesName() {
        show { PushlogProgressCircle(Modifier.testTag(CIRCLE).semantics { contentDescription = "저장 중" }) }

        composeRule.onNodeWithTag(CIRCLE).assertContentDescriptionEquals("저장 중")
    }

    @Test
    fun circleKeepsDiameterAndStaysCentered() {
        var small by mutableStateOf(false)
        show {
            Box(Modifier.testTag(PARENT).size(200.dp, 100.dp).background(Color.Black), Alignment.Center) {
                PushlogProgressCircle(
                    modifier = if (small) Modifier.size(20.dp) else Modifier.fillMaxSize(),
                    progress = 1f,
                    tone = PushlogProgressCircleTone.STATIC_WHITE,
                )
            }
        }
        assertCircle(composeRule.bodyImage(PARENT))

        composeRule.runOnIdle { small = true }
        assertCircle(composeRule.bodyImage(PARENT))
    }

    private fun assertProgressThrows(progress: Float) {
        assertThrows(IllegalArgumentException::class.java) { show { PushlogProgressCircle(progress = progress) } }
    }

    private fun assertCircle(image: PixelMap) {
        val density = image.width / 200f
        val xs = (0 until image.width).filter { x -> (0 until image.height).any { y -> image[x, y].red > 0.1f } }
        val ys = (0 until image.height).filter { y -> (0 until image.width).any { x -> image[x, y].red > 0.1f } }
        assertEquals(40 * density, (xs.last() - xs.first() + 1).toFloat(), 1f)
        assertEquals(40 * density, (ys.last() - ys.first() + 1).toFloat(), 1f)
        assertEquals(image.width / 2f, (xs.first() + xs.last() + 1) / 2f, 1f)
        assertEquals(image.height / 2f, (ys.first() + ys.last() + 1) / 2f, 1f)
    }

    private fun assertRange(expected: ProgressBarRangeInfo) {
        composeRule.onNodeWithTag(CIRCLE).assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, expected))
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { PushlogTheme(darkTheme = false) { content() } }
    }

    private companion object {
        const val CIRCLE = "circle"
        const val PARENT = "parent"
    }
}
