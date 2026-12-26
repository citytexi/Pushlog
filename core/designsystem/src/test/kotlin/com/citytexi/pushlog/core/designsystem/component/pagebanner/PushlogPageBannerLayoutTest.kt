package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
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

private const val PAGE = "page"
private const val BANNER = "banner"
private const val ACTION = "보기"
private val LongText = "길게 이어지는 안내 글입니다. ".repeat(6)
private val HorizontalInsets = WindowInsets(left = 20, right = 20)

/** 배너는 너비 300의 흰 바탕에서 (20, 20)에 놓이고 너비가 260이다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PushlogPageBannerLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private val icon = ColorPainter(Color.Black)
    private val action = PushlogPageBannerAction(ACTION) {}
    private var fontScale by mutableFloatStateOf(1f)

    @Test
    fun readOnlyFillsWidthAtMinHeight() = assertOneLineSize { PushlogPageBanner("본문", it) }

    @Test
    fun actionableFillsWidthAtMinHeight() = assertOneLineSize { PushlogActionablePageBanner("본문", {}, it) }

    @Test
    fun dismissibleFillsWidthAtMinHeight() = assertOneLineSize { PushlogDismissiblePageBanner("본문", {}, it) }

    @Test
    fun givenWidthWins() {
        show {
            PushlogPageBanner("", Modifier.width(120.dp).testTag("readOnly"))
            PushlogActionablePageBanner("", {}, Modifier.width(120.dp).testTag("actionable"))
            PushlogDismissiblePageBanner("", {}, Modifier.width(120.dp).testTag("dismissible"))
        }
        forEachForm { assertEquals(it, 120.dp, composeRule.onNodeWithTag(it).getUnclippedBoundsInRoot().width) }
    }

    @Test
    fun actionKeepsOneLineHeight() = assertOneLineSize { PushlogPageBanner("본문", it, action = action) }

    @Test
    fun longTextGrowsHeight() {
        show { PushlogDismissiblePageBanner(LongText, {}, Modifier.testTag(BANNER)) }
        assertTrue("${bounds().height}", bounds().height > 40.dp)
    }

    @Test
    fun actionTouchHeightIsKept() {
        show { PushlogPageBanner("본문", action = action) }
        assertEquals(40.dp, actionBounds().height)
        composeRule.runOnIdle { fontScale = 2f }
        // 한 줄이 35px라 위아래로 2.5px씩 넓힌 값이 3px로 올림된다.
        assertEquals(40f, actionBounds().height.value, 1f)
    }

    @Test
    fun besideActionIsAtEnd() {
        show { PushlogPageBanner("본문", Modifier.testTag(BANNER), action = action) }
        assertEquals(bounds().right - 16.dp, textBounds(ACTION).right)
        assertEquals(bounds().left + 16.dp, textBounds("본문").left)
    }

    @Test
    fun wrappedActionIsAtStart() {
        show { PushlogPageBanner(LongText, Modifier.testTag(BANNER), action = action) }
        assertEquals(bounds().left + 16.dp, textBounds(ACTION).left)
        assertEquals(textBounds(LongText).bottom + 6.dp, textBounds(ACTION).top)
        assertEquals(bounds().bottom - 10.dp, textBounds(ACTION).bottom)
    }

    @Test
    fun wrappedActionIsAtStartInRtl() {
        show(LayoutDirection.Rtl) { PushlogPageBanner(LongText, Modifier.testTag(BANNER), action = action) }
        assertEquals(bounds().right - 16.dp, textBounds(ACTION).right)
        assertEquals(textBounds(LongText).bottom + 6.dp, textBounds(ACTION).top)
    }

    @Test
    fun wideActionStaysInsideContent() {
        show { PushlogPageBanner("본문", Modifier.testTag(BANNER), action = action.copy(text = LongText)) }
        assertEquals(bounds().left + 16.dp, textBounds(LongText).left)
        assertTrue(textBounds(LongText).right <= bounds().right - 16.dp)
    }

    @Test
    fun iconAndBesideActionMirrorInRtl() {
        show(LayoutDirection.Rtl) { PushlogPageBanner("본문", Modifier.testTag(BANNER), prefixIcon = icon, action = action) }
        assertEquals(bounds().left + 16.dp, textBounds(ACTION).left)
        // 아이콘 16dp와 간격 8dp가 글의 오른쪽에 있다.
        assertEquals(bounds().right - 40.dp, textBounds("본문").right)
        val image = composeRule.bodyImage(BANNER)
        assertColor(LightPushlogColors.fg.neutral, image[image.width - 24, 20])
    }

    @Test
    fun closeMirrorsInRtl() {
        show(LayoutDirection.Rtl) { PushlogDismissiblePageBanner("본문", {}, Modifier.testTag(BANNER)) }
        // 40dp 판정 영역이 여백 16dp 안의 16dp 자리에서 12dp씩 넘친다.
        assertEquals(4.dp, composeRule.onNode(hasContentDescription("닫기")).getUnclippedBoundsInRoot().left - bounds().left)
    }

    @Test
    fun everyFormPlacesTextAtSameHeight() {
        show {
            PushlogPageBanner("읽기", Modifier.testTag("readOnly"))
            PushlogActionablePageBanner("누름", {}, Modifier.testTag("actionable"))
            PushlogDismissiblePageBanner("닫힘", {}, Modifier.testTag("dismissible"))
        }
        listOf("readOnly" to "읽기", "actionable" to "누름", "dismissible" to "닫힘").forEach { (tag, text) ->
            assertEquals(tag, 10.dp, textBounds(text).top - composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun iconIsCenteredOnFirstLine() {
        show { PushlogPageBanner(LongText, Modifier.testTag(BANNER), prefixIcon = icon) }
        assertIconOnFirstLine()
        composeRule.runOnIdle { fontScale = 2f }
        assertIconOnFirstLine()
    }

    @Test
    fun iconIsCenteredOnFirstLineAtLargeFont() {
        fontScale = 2f
        show { PushlogPageBanner(LongText, Modifier.testTag(BANNER), prefixIcon = icon) }
        assertIconOnFirstLine()
    }

    @Test
    fun intrinsicHeightParentIsSupported() {
        show {
            Row(Modifier.height(IntrinsicSize.Min)) {
                PushlogPageBanner(LongText, Modifier.testTag(BANNER), prefixIcon = icon, action = action)
            }
        }
        assertEquals(textBounds(ACTION).bottom + 10.dp, bounds().bottom)
    }

    // intrinsic을 잴 때 버튼의 placeable은 최대 너비를 다 가진 가짜다. 그 너비를 빼면 본문이 글자마다 줄을 바꾼 높이가 나온다.
    @Test
    fun besideActionKeepsOneLineInIntrinsicHeightParent() {
        show {
            Row(Modifier.testTag("parent").height(IntrinsicSize.Min)) {
                PushlogPageBanner("짧은 안내 글", Modifier.testTag(BANNER), action = action)
            }
        }
        assertTrue("beside", textBounds(ACTION).left > textBounds("짧은 안내 글").right)
        assertEquals(40.dp, bounds().height)
        assertEquals(40.dp, composeRule.onNodeWithTag("parent").getUnclippedBoundsInRoot().height)
    }

    @Test
    fun horizontalInsetsMoveOnlyContent() = assertInsets(HorizontalInsets, textStart = 36, height = 40)

    @Test
    fun verticalInsetsAreIgnored() = assertInsets(WindowInsets(top = 30, bottom = 30), textStart = 16, height = 40)

    @Test
    fun consumedInsetsAreNotAddedAgain() =
        assertInsets(HorizontalInsets, textStart = 16, height = 40, parent = Modifier.consumeWindowInsets(HorizontalInsets))

    @Test
    fun everyFormPaintsVariantBackground() {
        show {
            Forms(PushlogPageBannerVariant.CRITICAL_SOLID)
        }
        forEachForm { assertColor(LightPushlogColors.bg.criticalSolid, composeRule.bodyImage(it)[2, 20]) }
    }

    @Test
    fun everyFormPaintsMagicGradient() {
        show { Forms(PushlogPageBannerVariant.MAGIC) }
        val start =
            LightPushlogColors.gradient.glowMagic.stops
                .first()
                .color
        forEachForm { assertColor(start, composeRule.bodyImage(it)[2, 20], tolerance = 0.01f) }
    }

    @Test
    fun pressShrinksOnlyContent() {
        show { PushlogActionablePageBanner("", {}, prefixIcon = icon, interactionSource = source) }
        val background = paintedWidth()
        val iconStart = iconStart()
        composeRule.runOnIdle { assertTrue(source.tryEmit(PressInteraction.Press(Offset.Zero))) }
        composeRule.waitForIdle()
        assertEquals(260, background)
        assertEquals(background, paintedWidth())
        assertTrue("${iconStart()} > $iconStart", iconStart() > iconStart)
    }

    @Composable
    private fun Forms(variant: PushlogPageBannerVariant) {
        PushlogPageBanner("", Modifier.testTag("readOnly"), variant)
        PushlogActionablePageBanner("", {}, Modifier.testTag("actionable"), variant)
        PushlogDismissiblePageBanner("", {}, Modifier.testTag("dismissible"), variant)
    }

    private fun forEachForm(block: (String) -> Unit) = listOf("readOnly", "actionable", "dismissible").forEach(block)

    private fun assertOneLineSize(banner: @Composable (Modifier) -> Unit) {
        show { banner(Modifier.testTag(BANNER)) }
        assertEquals(40.dp, bounds().height)
        assertEquals(260.dp, bounds().width)
    }

    private fun assertInsets(
        insets: WindowInsets,
        textStart: Int,
        height: Int,
        parent: Modifier = Modifier,
    ) {
        show { Column(parent) { PushlogPageBanner("본문", Modifier.testTag(BANNER), contentWindowInsets = insets) } }
        assertEquals(textStart.dp, textBounds("본문").left - bounds().left)
        assertEquals(height.dp, bounds().height)
        assertEquals(260, paintedWidth())
    }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        PushlogTheme(darkTheme = false) {
            CompositionLocalProvider(LocalLayoutDirection provides direction, LocalDensity provides Density(1f, fontScale)) {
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

    /** 아이콘과 첫 줄의 가운데 차이가 1px 이하다. */
    private fun assertIconOnFirstLine() {
        val image = composeRule.bodyImage(BANNER)
        val rows = (0 until image.height).filter { image[24, it] == LightPushlogColors.fg.neutral }
        val iconCenter = (rows.first() + rows.last() + 1) / 2f
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(LongText).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        val lineCenter = (textBounds(LongText).top - bounds().top).value + (layout.getLineTop(0) + layout.getLineBottom(0)) / 2
        assertEquals(16, rows.size)
        assertEquals(lineCenter, iconCenter, 1f)
    }

    /** 배너 위쪽 여백 안의 한 줄에서 흰 바탕이 아닌 픽셀의 수. */
    private fun paintedWidth(): Int {
        val image = composeRule.bodyImage(PAGE)
        return (0 until image.width).count { image[it, 24] != Color.White }
    }

    private fun iconStart(): Int {
        val image = composeRule.bodyImage(PAGE)
        return (0 until image.width).first { image[it, 40] == LightPushlogColors.fg.neutral }
    }

    private fun bounds() = composeRule.onNodeWithTag(BANNER).getUnclippedBoundsInRoot()

    private fun textBounds(text: String) = composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun actionBounds() = composeRule.onNode(hasClickAction()).getUnclippedBoundsInRoot()
}
