package com.citytexi.pushlog.core.designsystem.component.callout

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** callout은 너비 300의 흰 바탕에서 (20, 20)에 놓인다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PushlogCalloutLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private val icon = ColorPainter(Color.Black)

    @Test
    fun readOnlyFillsWidthAtMinHeight() = assertOneLineSize { PushlogCallout("본문", it) }

    @Test
    fun actionableFillsWidthAtMinHeight() = assertOneLineSize { PushlogActionableCallout("본문", {}, it) }

    @Test
    fun dismissibleFillsWidthAtMinHeight() = assertOneLineSize { PushlogDismissibleCallout("본문", {}, it) }

    @Test
    fun givenWidthWins() {
        show {
            PushlogCallout("", Modifier.width(120.dp).testTag("readOnly"))
            PushlogActionableCallout("", {}, Modifier.width(120.dp).testTag("actionable"))
            PushlogDismissibleCallout("", {}, Modifier.width(120.dp).testTag("dismissible"))
        }
        listOf("readOnly", "actionable", "dismissible").forEach {
            assertEquals(it, 120.dp, composeRule.onNodeWithTag(it).getUnclippedBoundsInRoot().width)
        }
    }

    @Test
    fun longTextGrowsHeight() {
        show { PushlogDismissibleCallout("길게 이어지는 안내 글입니다. ".repeat(10), {}, Modifier.testTag(CALLOUT)) }
        assertTrue("${bounds().height}", bounds().height > 50.dp)
    }

    @Test
    fun endsMirrorInRtl() {
        show(LayoutDirection.Rtl) { PushlogDismissibleCallout("", {}, Modifier.testTag(CALLOUT), prefixIcon = icon) }
        val callout = bounds()
        // 40dp 판정 영역이 여백 14dp 안의 16dp 자리에서 12dp씩 넘친다.
        assertEquals(2.dp, closeBounds().left - callout.left)
        val image = composeRule.bodyImage(CALLOUT)
        assertColor(LightPushlogColors.fg.neutral, image[image.width - 22, 25])
    }

    @Test
    fun iconStartsAndCloseEndsInLtr() {
        show { PushlogDismissibleCallout("", {}, Modifier.testTag(CALLOUT), prefixIcon = icon) }
        assertEquals(2.dp, bounds().right - closeBounds().right)
        assertColor(LightPushlogColors.fg.neutral, composeRule.bodyImage(CALLOUT)[22, 25])
    }

    @Test
    fun everyFormPaintsToneBackground() {
        show {
            PushlogCallout("", Modifier.testTag("readOnly"), PushlogCalloutTone.CRITICAL)
            PushlogActionableCallout("", {}, Modifier.testTag("actionable"), PushlogCalloutTone.CRITICAL)
            PushlogDismissibleCallout("", {}, Modifier.testTag("dismissible"), PushlogCalloutTone.CRITICAL)
        }
        listOf("readOnly", "actionable", "dismissible").forEach {
            assertColor(LightPushlogColors.bg.criticalWeak, composeRule.bodyImage(it)[2, 25])
        }
    }

    @Test
    fun everyFormPaintsMagicGradient() {
        show {
            PushlogCallout("", Modifier.testTag("readOnly"), PushlogCalloutTone.MAGIC)
            PushlogActionableCallout("", {}, Modifier.testTag("actionable"), PushlogCalloutTone.MAGIC)
            PushlogDismissibleCallout("", {}, Modifier.testTag("dismissible"), PushlogCalloutTone.MAGIC)
        }
        val start =
            LightPushlogColors.gradient.glowMagic.stops
                .first()
                .color
        listOf("readOnly", "actionable", "dismissible").forEach {
            assertColor(start, composeRule.bodyImage(it)[2, 25], tolerance = 0.01f)
        }
    }

    @Test
    fun pressShrinksBackground() {
        showActionable()
        val rest = paintedWidth()
        press()
        assertTrue("${paintedWidth()} < $rest", paintedWidth() < rest)
    }

    @Test
    fun removedAnimationsKeepSize() {
        val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        showActionable()
        val rest = paintedWidth()
        press()
        assertEquals(rest, paintedWidth())
    }

    private fun assertOneLineSize(callout: @Composable (Modifier) -> Unit) {
        show { callout(Modifier.testTag(CALLOUT)) }
        assertEquals(50.dp, bounds().height)
        assertEquals(260.dp, bounds().width)
    }

    private fun showActionable() = show { PushlogActionableCallout("본문", {}, interactionSource = source) }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        PushlogTheme(darkTheme = false) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Column(
                    Modifier
                        .testTag(PAGE)
                        .width(300.dp)
                        .background(Color.White)
                        .padding(20.dp),
                ) { content() }
            }
        }
    }

    private fun press() {
        composeRule.runOnIdle { assertTrue(source.tryEmit(PressInteraction.Press(Offset.Zero))) }
        composeRule.waitForIdle()
    }

    /** 위쪽 여백 안의 한 줄에서 흰 바탕이 아닌 픽셀의 수. */
    private fun paintedWidth(): Int {
        val image = composeRule.bodyImage(PAGE)
        return (0 until image.width).count { image[it, 32] != Color.White }
    }

    private fun bounds() = composeRule.onNodeWithTag(CALLOUT).getUnclippedBoundsInRoot()

    private fun closeBounds() = composeRule.onNode(hasContentDescription("닫기")).getUnclippedBoundsInRoot()

    private companion object {
        const val PAGE = "page"
        const val CALLOUT = "callout"
    }
}
