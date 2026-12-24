package com.citytexi.pushlog.core.designsystem.component.mannertemp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L1
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L10
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L2
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L3
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L4
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L5
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L6
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L7
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L8
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel.L9
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val DENSITY = 2f
private const val HUGE = 1e300

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogMannerTempTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** 단계마다 (글자, 배경). SEED `packages/rootage/color.yaml`. */
    private val lightColors =
        mapOf(
            L1 to (Color(0xFF757B85) to Color(0xFFF1F2F3)),
            L2 to (Color(0xFFAB863F) to Color(0xFFF8F4EC)),
            L3 to (Color(0xFFE08A00) to Color(0xFFFFF5E5)),
            L4 to (Color(0xFFF57E00) to Color(0xFFFFF3E5)),
            L5 to (Color(0xFFFF7300) to Color(0xFFFFF1E5)),
            L6 to (Color(0xFFFF6600) to Color(0xFFFFF0E5)),
            L7 to (Color(0xFFFF5100) to Color(0xFFFFEFE5)),
            L8 to (Color(0xFFFF3300) to Color(0xFFFFEEE5)),
            L9 to (Color(0xFFE82C45) to Color(0xFFFDEDED)),
            L10 to (Color(0xFFCB0123) to Color(0xFFFFEBEE)),
        )

    private val darkColors =
        mapOf(
            L1 to (Color(0xFFB8B8B9) to Color(0xFF292929)),
            L2 to (Color(0xFFF5DB97) to Color(0xFF332605)),
            L3 to (Color(0xFFFDDA65) to Color(0xFF372B01)),
            L4 to (Color(0xFFFBBE55) to Color(0xFF372301)),
            L5 to (Color(0xFFFAAC4B) to Color(0xFF371F01)),
            L6 to (Color(0xFFFC9855) to Color(0xFF351B03)),
            L7 to (Color(0xFFF97A25) to Color(0xFF371701)),
            L8 to (Color(0xFFFE6A34) to Color(0xFF380F00)),
            L9 to (Color(0xFFFE6A5D) to Color(0xFF380500)),
            L10 to (Color(0xFFFB6F82) to Color(0xFF34040A)),
        )

    @Test
    fun levelColorsMatchSeed() {
        val light = mutableMapOf<PushlogMannerTempLevel, Pair<Color, Color>>()
        val dark = mutableMapOf<PushlogMannerTempLevel, Pair<Color, Color>>()
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogMannerTempLevel.entries.forEach { light[it] = it.textColor() to it.badgeColor() }
            }
            PushlogTheme(darkTheme = true) {
                PushlogMannerTempLevel.entries.forEach { dark[it] = it.textColor() to it.badgeColor() }
            }
        }
        composeRule.waitForIdle()
        assertEquals(lightColors, light)
        assertEquals(darkColors, dark)
    }

    @Test
    fun emoteReceivesLevel() {
        val levels = mutableSetOf<PushlogMannerTempLevel>()
        setThemedContent { PushlogMannerTemp(36.5) { levels += it } }
        composeRule.waitForIdle()
        assertEquals(setOf(L4), levels)
    }

    @Test
    fun emoteTakes24dp() {
        var emote = IntSize.Zero
        var withEmote = IntSize.Zero
        var textOnly = IntSize.Zero
        setThemedContent {
            Column {
                PushlogMannerTemp(36.5, Modifier.onSizeChanged { withEmote = it }) {
                    Box(Modifier.fillMaxSize().onSizeChanged { emote = it })
                }
                PushlogMannerTemp(36.5, Modifier.onSizeChanged { textOnly = it })
            }
        }
        composeRule.waitForIdle()
        assertEquals(IntSize((32 * DENSITY).toInt(), (32 * DENSITY).toInt()), emote)
        assertEquals(28f * DENSITY, (withEmote.width - textOnly.width).toFloat(), 0f)
        assertEquals(24f * DENSITY, withEmote.height.toFloat(), 0f)
    }

    @Test
    fun noEmoteNoGap() {
        var component = IntSize.Zero
        var text = IntSize.Zero
        setThemedContent {
            Column {
                PushlogMannerTemp(36.5, Modifier.onSizeChanged { component = it })
                Text("36.5°C", Modifier.onSizeChanged { text = it }, style = PushlogTheme.typography.t5Bold)
            }
        }
        composeRule.waitForIdle()
        assertTrue(text.width > 0)
        assertEquals(text.width, component.width)
    }

    @Test
    fun emoteHiddenFromAccessibility() {
        setThemedContent {
            PushlogMannerTemp(36.5) { Box(Modifier.fillMaxSize().semantics { contentDescription = "얼굴" }) }
        }
        composeRule.onNodeWithText("36.5°C").assertExists()
        // 병합하지 않은 트리에는 clearAndSetSemantics로 지운 자식도 나온다.
        composeRule.onAllNodesWithContentDescription("얼굴").assertCountEquals(0)
    }

    @Test
    fun narrowWidthKeepsEmote() {
        var emote = IntSize.Zero
        setThemedContent {
            Box(Modifier.width(60.dp)) {
                PushlogMannerTemp(HUGE) { Box(Modifier.fillMaxSize().onSizeChanged { emote = it }) }
            }
        }
        composeRule.waitForIdle()
        assertTrue(textLayoutOf(HUGE).isLineEllipsized(0))
        assertEquals(IntSize((32 * DENSITY).toInt(), (32 * DENSITY).toInt()), emote)
    }

    @Test
    fun narrowBadgeEllipsizesInOneLine() {
        setThemedContent { Box(Modifier.width(60.dp)) { PushlogMannerTempBadge(HUGE) } }
        val layout = textLayoutOf(HUGE)
        assertEquals(1, layout.lineCount)
        assertTrue(layout.isLineEllipsized(0))
    }

    @Test
    fun textDirectionIsLtrInRtl() {
        setThemedContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column {
                    PushlogMannerTemp(-5.0)
                    PushlogMannerTempBadge(-6.0)
                }
            }
        }
        listOf(-5.0, -6.0).forEach {
            assertEquals(TextDirection.Ltr, textLayoutOf(it).layoutInput.style.textDirection)
        }
    }

    @Test
    fun badgeMinHeight() {
        var height = 0
        setThemedContent { PushlogMannerTempBadge(36.5, Modifier.onSizeChanged { height = it.height }) }
        composeRule.waitForIdle()
        assertEquals(20f * DENSITY, height.toFloat(), 0f)
    }

    private fun textLayoutOf(temperature: Double): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(mannerTempText(temperature)).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private fun setThemedContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY, fontScale = 1f)) {
                PushlogTheme(darkTheme = false, content = content)
            }
        }
    }
}
