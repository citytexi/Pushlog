package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class SnackbarBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var message by mutableStateOf(MESSAGE)
    private var actionLabel by mutableStateOf<String?>(ACTION)
    private var variant by mutableStateOf(PushlogSnackbarVariant.DEFAULT)
    private var maxWidth by mutableStateOf(Dp.Unspecified)
    private var maxHeight by mutableStateOf(Dp.Unspecified)
    private var fontScale by mutableStateOf(1f)
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private var rootModifier by mutableStateOf<Modifier>(Modifier)
    private var actions = 0

    @Test
    fun singleLineBarIs44dpHigh() {
        show()
        assertEquals("with action", 44.dp, bar().height)
        actionLabel = null
        composeRule.waitForIdle()
        assertEquals("without action", 44.dp, bar().height)
        variant = PushlogSnackbarVariant.POSITIVE
        composeRule.waitForIdle()
        assertEquals("with icon", 44.dp, bar().height)
        message = ""
        composeRule.waitForIdle()
        assertEquals("empty message", 44.dp, bar().height)
    }

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun barStopsAt464dp() {
        show()
        assertEquals(464.dp, bar().width)
        maxWidth = 300.dp
        composeRule.waitForIdle()
        assertEquals("fills a narrower parent", 300.dp, bar().width)
    }

    @Test
    fun actionTouchAreaIsLabelPlusOverhang() {
        show()
        assertEquals("label keeps its 24dp box", 44.dp, action().height)
        assertEquals(8.dp, label().left - action().left)
        assertEquals(8.dp, action().right - label().right)
        // 글자가 24dp보다 높아야 라벨 상자와 글자의 높이가 같다.
        fontScale = 2f
        composeRule.waitForIdle()
        assertTrue("${label()}", label().height > 24.dp)
        assertEquals(10.dp, label().top - action().top)
        assertEquals(10.dp, action().bottom - label().bottom)
        assertInsideBar(action())
    }

    @Test
    fun edgesOfTouchAreaCallOnAction() {
        show()
        val area = action()
        val corners =
            listOf(
                Offset(area.left.value + 1f, area.top.value + 1f),
                Offset(area.right.value - 1f, area.bottom.value - 1f),
            )
        corners.forEach { corner -> composeRule.onNodeWithTag(ROOT).performTouchInput { click(corner) } }
        composeRule.waitForIdle()
        assertEquals(corners.size, actions)
    }

    @Test
    fun shortActionStaysBesideLongMessage() {
        message = LONG_MESSAGE
        show()
        assertTrue("message wraps", text(LONG_MESSAGE).height > 24.dp)
        assertEquals("gap", 10.dp, label().left - text(LONG_MESSAGE).right)
        assertEquals(bar().right - 16.dp, label().right)
        assertEquals("centred", centerY(bar()), centerY(action()), 1f)
        assertEquals("centred", centerY(bar()), centerY(text(LONG_MESSAGE)), 1f)
    }

    @Test
    fun longActionMovesBelowMessage() {
        message = LONG_MESSAGE
        actionLabel = WIDE_ACTION
        show()
        val messageBounds = text(LONG_MESSAGE)
        assertEquals("message uses the whole width", bar().width - 32.dp, messageBounds.width)
        assertEquals("gap", 10.dp, action().top + 10.dp - messageBounds.bottom)
        assertEquals("end edge", bar().right - 16.dp, label().right)
        assertEquals(bar().bottom, action().bottom)
    }

    @Test
    fun actionStaysInsideNarrowBar() {
        actionLabel = LONG_ACTION
        maxWidth = 160.dp
        fontScale = 2f
        show()
        assertInsideBar(action())
        assertInsideBar(label())
        assertTrue("wraps", labelLayout().lineCount > 1)
        assertFalse("shows every line", labelLayout().hasVisualOverflow)
    }

    @Test
    fun shortHeightKeepsActionAndCutsMessage() {
        message = LONG_MESSAGE
        actionLabel = WIDE_ACTION
        show()
        val fullAction = action()
        val fullMessage = text(LONG_MESSAGE)
        maxHeight = 80.dp
        composeRule.waitForIdle()
        assertEquals(80.dp, bar().height)
        assertEquals(fullAction.height, action().height)
        assertInsideBar(action())
        assertTrue("${text(LONG_MESSAGE)}", text(LONG_MESSAGE).height < fullMessage.height)
        assertEquals("gap", 10.dp, action().top + 10.dp - text(LONG_MESSAGE).bottom)
    }

    // intrinsic을 잴 때 버튼의 placeable은 최대 너비를 다 가진 가짜다. 그 너비를 빼면 메시지가 글자마다 줄을 바꾼 높이가 나온다.
    @Test
    fun intrinsicHeightParentKeepsNaturalHeight() {
        message = LONG_MESSAGE
        show()
        val besideHeight = bar().height
        actionLabel = WIDE_ACTION
        composeRule.waitForIdle()
        val stackedHeight = bar().height
        rootModifier = Modifier.height(IntrinsicSize.Min)
        composeRule.waitForIdle()
        assertEquals("stacked", stackedHeight, rootHeight())
        actionLabel = ACTION
        composeRule.waitForIdle()
        assertEquals("beside", besideHeight, rootHeight())
    }

    @Test
    fun rtlPutsActionAtStartEdge() {
        direction = LayoutDirection.Rtl
        variant = PushlogSnackbarVariant.POSITIVE
        show()
        assertEquals(bar().left + 16.dp, label().left)
        // 아이콘 24dp와 뒤의 2dp, 안쪽 여백 10dp와 6dp를 더한 자리다.
        assertEquals(bar().right - 42.dp, text(MESSAGE).right)
    }

    @Test
    fun variantDrawsItsIcon() {
        show()
        assertColor(LightPushlogColors.bg.neutralSolid, iconPixel())
        assertEquals(16.dp, text(MESSAGE).left - bar().left)
        variant = PushlogSnackbarVariant.POSITIVE
        composeRule.waitForIdle()
        assertColor(LightSnackbarAccentColors.positive, iconPixel())
        assertEquals(42.dp, text(MESSAGE).left - bar().left)
        variant = PushlogSnackbarVariant.CRITICAL
        composeRule.waitForIdle()
        assertColor(LightSnackbarAccentColors.critical, iconPixel())
    }

    @Test
    fun iconHasNoContentDescription() {
        variant = PushlogSnackbarVariant.CRITICAL
        show()
        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun actionHasButtonRole() {
        show()
        composeRule.onNode(hasClickAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun tapOnActionCallsOnAction() {
        show()
        composeRule.onNodeWithText(MESSAGE).performClick()
        assertEquals("message is not a button", 0, actions)
        composeRule.onNodeWithText(ACTION).performClick()
        assertEquals(1, actions)
    }

    @Test
    fun keyboardFocusDrawsRingAroundLabelBox() {
        show(InputMode.Keyboard)
        // 라벨 상자는 판정 영역보다 좌우로 8dp, 위아래로 10dp 안쪽이다.
        val left = action().left.value.toInt() + 8
        val top = action().top.value.toInt() + 10
        val x = ((action().left + action().right).value / 2).toInt()
        val y = centerY(action()).toInt()
        composeRule.onNode(hasClickAction()).requestFocus()
        composeRule.waitForIdle()
        val pixels = barPixels()
        // 상자 끝에서 2dp 띄우고 2dp 두께.
        listOf(pixels[left - 3, y], pixels[x, top - 3]).forEach { assertColor(LightPushlogColors.stroke.focusRing, it) }
        listOf(pixels[left - 1, y], pixels[left - 5, y], pixels[x, top - 1], pixels[x, top - 5])
            .forEach { assertColor(LightPushlogColors.bg.neutralSolid, it) }
    }

    private fun show(inputMode: InputMode = InputMode.Touch) {
        composeRule.setContent {
            val inputModeManager = LocalInputModeManager.current
            LaunchedEffect(inputMode) { inputModeManager.requestInputMode(inputMode) }
            PushlogTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f, fontScale),
                    LocalLayoutDirection provides direction,
                ) {
                    Box(rootModifier.testTag(ROOT).widthIn(max = maxWidth).heightIn(max = maxHeight)) {
                        SnackbarBar(message, actionLabel, variant, onAction = { actions++ }, modifier = Modifier.testTag(BAR))
                    }
                }
            }
        }
    }

    private fun bar(): DpRect = composeRule.onNodeWithTag(BAR).getUnclippedBoundsInRoot()

    private fun rootHeight(): Dp = composeRule.onNodeWithTag(ROOT).getUnclippedBoundsInRoot().height

    private fun action(): DpRect = composeRule.onNode(hasClickAction()).getUnclippedBoundsInRoot()

    private fun label(): DpRect = text(requireNotNull(actionLabel))

    private fun text(text: String): DpRect = composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun labelLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeRule
            .onNodeWithText(requireNotNull(actionLabel), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    /** 아이콘 원의 왼쪽 안쪽. 원 안의 그림과 겹치지 않는다. */
    private fun iconPixel() = barPixels()[10 + 4, 22]

    private fun barPixels() = composeRule.onNodeWithTag(BAR).captureToImage().toPixelMap()

    private fun assertInsideBar(bounds: DpRect) {
        val bar = bar()
        assertTrue(
            "$bounds in $bar",
            bounds.left >= bar.left && bounds.top >= bar.top && bounds.right <= bar.right && bounds.bottom <= bar.bottom,
        )
    }

    private fun centerY(bounds: DpRect): Float = (bounds.top.value + bounds.bottom.value) / 2

    private companion object {
        const val ROOT = "root"
        const val BAR = "bar"
        const val MESSAGE = "저장했어요"
        const val LONG_MESSAGE = "알림을 보관함으로 옮겼어요. 보관함에서 언제든 다시 꺼내 볼 수 있고 삼십 일이 지나면 지워져요."
        const val ACTION = "되돌리기"
        const val LONG_ACTION = "아주 긴 버튼 라벨을 넣은 경우"

        // 360dp 막대의 내용 너비 절반보다 넓어 아래 줄로 내려간다.
        const val WIDE_ACTION = "메시지보다 자리를 더 많이 쓰는 버튼 라벨"
    }
}
