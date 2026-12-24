package com.citytexi.pushlog.core.designsystem.component.skeleton

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import org.junit.Assert.assertEquals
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
class PushlogSkeletonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hiddenFromAccessibility() {
        show { PushlogSkeleton(Modifier.testTag(SKELETON).width(100.dp), textStyle = PushlogTheme.typography.t4Regular) }

        assertTrue(
            composeRule
                .onNodeWithTag(SKELETON)
                .fetchSemanticsNode()
                .config.isClearingSemantics,
        )

        listOf(SemanticsProperties.ContentDescription, SemanticsProperties.Text, SemanticsProperties.ProgressBarRangeInfo)
            .forEach { key ->
                listOf(false, true).forEach { unmerged ->
                    composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(key), useUnmergedTree = unmerged).assertCountEquals(0)
                }
            }
    }

    @Test
    fun textStyleHeightMatchesOneLine() {
        var fontScale by mutableFloatStateOf(1f)
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                Column {
                    val style = PushlogTheme.typography.t4Regular
                    PushlogSkeleton(Modifier.testTag(SKELETON).width(100.dp), textStyle = style)
                    Text("가", Modifier.testTag(TEXT), style = style)
                }
            }
        }
        listOf(1f, 2f).forEach { scale ->
            composeRule.runOnIdle { fontScale = scale }
            assertEquals("fontScale $scale", height(TEXT), height(SKELETON))
        }
    }

    @Test
    fun unspecifiedLineHeightDoesNotThrow() {
        show { PushlogSkeleton(Modifier.testTag(SKELETON).width(100.dp), textStyle = TextStyle(fontSize = 14.sp)) }

        assertTrue(height(SKELETON) > 0)
    }

    @Test
    fun modifierHeightWins() {
        show {
            PushlogSkeleton(
                Modifier.testTag(SKELETON).width(100.dp).height(40.dp),
                textStyle = PushlogTheme.typography.t4Regular,
            )
        }

        composeRule.onNodeWithTag(SKELETON).assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun radiusTokens() {
        val shapes = mutableMapOf<PushlogSkeletonRadius, Shape>()
        val expected = mutableMapOf<PushlogSkeletonRadius, Shape>()
        show {
            val radius = PushlogTheme.radius
            PushlogSkeletonRadius.entries.forEach { shapes[it] = it.shape() }
            expected[PushlogSkeletonRadius.NONE] = RoundedCornerShape(0.dp)
            expected[PushlogSkeletonRadius.MEDIUM] = RoundedCornerShape(radius.r2)
            expected[PushlogSkeletonRadius.LARGE] = RoundedCornerShape(radius.r4)
            expected[PushlogSkeletonRadius.FULL] = radius.full
        }

        composeRule.runOnIdle { assertEquals(expected, shapes) }
    }

    @Test
    fun baseColorFollowsTheme() {
        var darkTheme by mutableStateOf(false)
        val colors = mutableMapOf<PushlogSkeletonTone, Color>()
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                PushlogSkeletonTone.entries.forEach { colors[it] = it.baseColor() }
            }
        }

        composeRule.runOnIdle {
            assertEquals(LightPalette.gray200, colors[PushlogSkeletonTone.NEUTRAL])
            assertEquals(LightPushlogColors.bg.magicWeak, colors[PushlogSkeletonTone.MAGIC])
            darkTheme = true
        }
        composeRule.runOnIdle {
            assertEquals(DarkPalette.gray200, colors[PushlogSkeletonTone.NEUTRAL])
            assertEquals(DarkPushlogColors.bg.magicWeak, colors[PushlogSkeletonTone.MAGIC])
        }
    }

    private fun height(tag: String): Int =
        composeRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .size.height

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { PushlogTheme(darkTheme = false) { content() } }
    }

    private companion object {
        const val SKELETON = "skeleton"
        const val TEXT = "text"
    }
}
