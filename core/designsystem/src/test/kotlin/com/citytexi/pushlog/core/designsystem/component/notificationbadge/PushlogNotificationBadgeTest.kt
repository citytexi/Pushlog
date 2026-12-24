package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val DENSITY = 2f
private const val TAG = "badges"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogNotificationBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sizes() {
        var dot = IntSize.Zero
        var one = IntSize.Zero
        var overflow = IntSize.Zero
        setThemedContent {
            Column {
                PushlogNotificationBadge(Modifier.onSizeChanged { dot = it })
                PushlogNotificationBadge(count = 1, Modifier.onSizeChanged { one = it })
                PushlogNotificationBadge(count = 100, Modifier.onSizeChanged { overflow = it })
            }
        }
        composeRule.waitForIdle()
        assertEquals(squareOf(6), dot)
        assertEquals(squareOf(18), one)
        assertEquals(squareOf(18).height, overflow.height)
        assertTrue("overflow width ${overflow.width}", overflow.width > squareOf(18).width)
    }

    @Test
    fun sizeIgnoresFontScale() {
        val sizes = mutableMapOf<Float, IntSize>()
        setThemedContent {
            Column {
                listOf(1f, 2f).forEach { scale ->
                    CompositionLocalProvider(LocalDensity provides Density(DENSITY, scale)) {
                        PushlogNotificationBadge(count = 100, Modifier.onSizeChanged { sizes[scale] = it })
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(sizes.getValue(1f), sizes.getValue(2f))
    }

    @Test
    fun overflowTextStaysLtrInRtl() {
        lateinit var result: TextLayoutResult
        setThemedContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                result =
                    rememberTextMeasurer()
                        .measureNotificationBadgeText("99+", PushlogTheme.typography.t1Bold, LocalDensity.current)
            }
        }
        composeRule.waitForIdle()
        assertTrue(result.getBoundingBox(2).left >= result.getBoundingBox(1).right)
    }

    @Test
    fun hiddenFromAccessibility() {
        setThemedContent {
            Column(Modifier.testTag(TAG)) {
                PushlogNotificationBadge()
                PushlogNotificationBadge(count = 3)
            }
        }
        val children = composeRule.onNodeWithTag(TAG, useUnmergedTree = true).fetchSemanticsNode().children
        assertEquals(2, children.size)
        children.forEach { child ->
            assertEquals(emptyList<Any>(), child.config.map { it.key })
            assertTrue(child.children.isEmpty())
        }
    }

    @Test
    fun zeroAndNegativeEmitNothing() {
        val childCounts = mutableListOf<Int>()
        setThemedContent {
            listOf(0, -1).forEach { count ->
                Layout(content = { PushlogNotificationBadge(count = count) }) { measurables, _ ->
                    childCounts += measurables.size
                    layout(0, 0) {}
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(listOf(0, 0), childCounts.take(2))
        assertTrue(childCounts.all { it == 0 })
    }

    @Test
    fun countExposesNoBaseline() {
        var countLines = emptyList<Int>()
        var dotLine = AlignmentLine.Unspecified
        setThemedContent {
            Box {
                Layout(
                    content = {
                        PushlogNotificationBadge(count = 3)
                        PushlogNotificationBadge()
                    },
                ) { measurables, constraints ->
                    val count = measurables[0].measure(constraints)
                    val dot = measurables[1].measure(constraints)
                    countLines = listOf(count[FirstBaseline], count[LastBaseline], count[NotificationBadgeDotLine])
                    dotLine = dot[NotificationBadgeDotLine]
                    layout(0, 0) {}
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(List(3) { AlignmentLine.Unspecified }, countLines)
        assertNotEquals(AlignmentLine.Unspecified, dotLine)
    }

    private fun squareOf(dp: Int) = IntSize((dp * DENSITY).toInt(), (dp * DENSITY).toInt())

    private fun setThemedContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY, fontScale = 1f)) {
                PushlogTheme(darkTheme = false, content = content)
            }
        }
    }
}
