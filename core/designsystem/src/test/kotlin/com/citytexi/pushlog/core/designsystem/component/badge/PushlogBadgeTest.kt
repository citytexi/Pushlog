package com.citytexi.pushlog.core.designsystem.component.badge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val DENSITY = 2f
private const val NATURAL_LABEL = "완료"
private const val WIDE_LABEL = "진행"
private const val LONG_LABEL = "아주 긴 라벨이 들어가는 배지입니다"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun outlineKeepsSolidSize() {
        val sizes = mutableMapOf<Pair<PushlogBadgeSize, PushlogBadgeVariant>, IntSize>()
        setThemedContent {
            PushlogBadgeSize.entries.forEach { size ->
                listOf(PushlogBadgeVariant.SOLID, PushlogBadgeVariant.OUTLINE).forEach { variant ->
                    PushlogBadge("완료", Modifier.onSizeChanged { sizes[size to variant] = it }, size = size, variant = variant)
                }
            }
        }
        composeRule.waitForIdle()
        PushlogBadgeSize.entries.forEach {
            assertEquals(sizes.getValue(it to PushlogBadgeVariant.SOLID), sizes.getValue(it to PushlogBadgeVariant.OUTLINE))
        }
    }

    @Test
    fun minHeights() {
        val heights = mutableMapOf<PushlogBadgeSize, Float>()
        setThemedContent {
            PushlogBadgeSize.entries.forEach { size ->
                PushlogBadge("완료", Modifier.onSizeChanged { heights[size] = it.height / DENSITY }, size = size)
            }
        }
        composeRule.waitForIdle()
        assertEquals(24f, heights.getValue(PushlogBadgeSize.LARGE), 0.5f)
        assertEquals(20f, heights.getValue(PushlogBadgeSize.MEDIUM), 0.5f)
    }

    @Test
    fun longLabelKeepsIconSize() {
        var iconSize = Size.Zero
        val probe =
            object : Painter() {
                override val intrinsicSize = Size.Unspecified

                override fun DrawScope.onDraw() {
                    iconSize = size
                }
            }
        setThemedContent {
            Box(Modifier.width(60.dp)) { PushlogBadge(LONG_LABEL, prefixIcon = probe) }
        }
        composeRule.onRoot().captureToImage()
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(LONG_LABEL).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertTrue(results.single().isLineEllipsized(0))
        assertEquals(Size(12f * DENSITY, 12f * DENSITY), iconSize)
    }

    @Test
    fun wideBadgeKeepsLabelAtStart() {
        setThemedContent {
            Column {
                PushlogBadge(NATURAL_LABEL)
                PushlogBadge(WIDE_LABEL, Modifier.width(200.dp))
            }
        }
        val natural = leftOf(NATURAL_LABEL)
        assertTrue(natural > 0f)
        assertEquals(natural, leftOf(WIDE_LABEL), 0f)
    }

    @Test
    fun iconIsDecorative() {
        setThemedContent { PushlogBadge("완료", prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus)) }
        composeRule.onNodeWithText("완료", useUnmergedTree = true).assertExists()
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .assertCountEquals(1)
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    private fun leftOf(label: String): Float =
        composeRule
            .onNodeWithText(label, useUnmergedTree = true)
            .fetchSemanticsNode()
            .positionInRoot
            .x

    private fun setThemedContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY, fontScale = 1f)) {
                PushlogTheme(darkTheme = false, content = content)
            }
        }
    }
}
