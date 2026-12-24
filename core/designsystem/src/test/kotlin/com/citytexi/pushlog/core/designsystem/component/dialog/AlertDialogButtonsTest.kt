package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil

/** 폭 320dp 창의 버튼 줄(216dp)에서 본다. 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h800dp-mdpi")
class AlertDialogButtonsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var fontScale by mutableStateOf(1f)

    /** 버튼 줄이 받는 최대 너비. `null`이면 무한이다. */
    private var rowWidth by mutableStateOf<Int?>(ROW_WIDTH)
    private var neutral = Color.Unspecified
    private var neutralMuted = Color.Unspecified
    private var inputModeManager: InputModeManager? = null

    @Test
    fun labelsThatFitSitSideBySide() {
        show()
        assertSideBySide(left = CANCEL, right = DELETE)
    }

    @Test
    fun rtlMirrorsRow() {
        show(layoutDirection = LayoutDirection.Rtl)
        assertSideBySide(left = DELETE, right = CANCEL)
    }

    @Test
    fun doubledFontStacksWithPrimaryOnTop() {
        fontScale = 2f
        show()
        assertStacked(primary = DELETE, secondary = CANCEL, gap = 8)
        assertLabelFits(DELETE)
        assertLabelFits(CANCEL)
    }

    @Test
    fun oneLongLabelStacksBoth() {
        show(primary = LONG_LABEL)
        assertStacked(primary = LONG_LABEL, secondary = CANCEL, gap = 8)
    }

    @Test
    fun longSecondaryLabelStacksBoth() {
        show(secondary = LONG_LABEL)
        assertStacked(primary = DELETE, secondary = LONG_LABEL, gap = 8)
    }

    @Test
    fun widerLabelExactlyFillingHalfStaysInRow() {
        show()
        // MEDIUM 버튼의 좌우 안쪽 여백 16dp씩을 더한다.
        val wide = ceil(labelLayout(DELETE).multiParagraph.maxIntrinsicWidth).toInt() + 32
        rowWidth = 2 * wide + 8
        composeRule.waitForIdle()
        assertEquals("same row", bounds(CANCEL).top, bounds(DELETE).top)
        assertEquals("fills the half", wide.dp, bounds(DELETE).width)
        rowWidth = 2 * wide + 6
        composeRule.waitForIdle()
        assertEquals("primary on top", 8.dp, bounds(CANCEL).top - bounds(DELETE).bottom)
    }

    @Test
    fun singleButtonFillsWidth() {
        show(secondary = null)
        assertEquals(DpRect(0.dp, 0.dp, ROW_WIDTH.dp, 40.dp), bounds(DELETE))
    }

    @Test
    fun ghostAlwaysStacks() {
        show(secondaryVariant = PushlogAlertDialogSecondaryVariant.GHOST)
        assertStacked(primary = DELETE, secondary = CANCEL, gap = 6)
        assertEquals("keeps the button height", 40.dp, bounds(CANCEL).height)
        assertNotEquals(neutral, neutralMuted)
        assertEquals(neutralMuted, labelLayout(CANCEL).layoutInput.style.color)
    }

    @Test
    fun unboundedWidthFitsWiderButtonTwice() {
        rowWidth = null
        show()
        val wide = bounds(DELETE).width
        assertTrue("wider label decides", wide > 0.dp && bounds(CANCEL).width == wide)
        assertEquals(DpRect(0.dp, 0.dp, wide, 40.dp), bounds(CANCEL))
        assertEquals(DpRect(wide + 8.dp, 0.dp, wide * 2 + 8.dp, 40.dp), bounds(DELETE))
        assertEquals("one line", 1, labelLayout(DELETE).lineCount)
    }

    @Test
    fun unboundedWidthStacksGhostAtWiderButton() {
        rowWidth = null
        show(secondaryVariant = PushlogAlertDialogSecondaryVariant.GHOST)
        val wide = bounds(DELETE).width
        assertEquals("one line", 1, labelLayout(DELETE).lineCount)
        assertEquals(DpRect(0.dp, 46.dp, wide, 86.dp), bounds(CANCEL))
    }

    @Test
    fun weakKeepsVariantColor() {
        show()
        assertEquals(neutral, labelLayout(CANCEL).layoutInput.style.color)
    }

    @Test
    fun tabFollowsVisibleOrder() {
        show()
        composeRule.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
        assertTabOrder(BEFORE, CANCEL, DELETE, AFTER)
        // 같은 버튼을 다시 놓기만 해도 순서가 바뀌어야 한다.
        fontScale = 2f
        composeRule.waitForIdle()
        assertTabOrder(BEFORE, DELETE, CANCEL, AFTER)
    }

    @Test
    fun rtlTabFollowsVisibleOrder() {
        show(layoutDirection = LayoutDirection.Rtl)
        composeRule.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
        assertTabOrder(BEFORE, CANCEL, DELETE, AFTER)
    }

    @Test
    fun unbreakableLabelWrapsInsideButton() {
        show(primary = UNBREAKABLE_LABEL)
        assertEquals(ROW_WIDTH.dp, bounds(UNBREAKABLE_LABEL).width)
        assertTrue("height ${bounds(UNBREAKABLE_LABEL).height}", bounds(UNBREAKABLE_LABEL).height > 40.dp)
        assertTrue(labelLayout(UNBREAKABLE_LABEL).lineCount > 1)
        assertLabelFits(UNBREAKABLE_LABEL)
    }

    private fun assertSideBySide(
        left: String,
        right: String,
    ) {
        assertEquals(DpRect(0.dp, 0.dp, 104.dp, 40.dp), bounds(left))
        assertEquals(DpRect(112.dp, 0.dp, ROW_WIDTH.dp, 40.dp), bounds(right))
    }

    private fun assertStacked(
        primary: String,
        secondary: String,
        gap: Int,
    ) {
        listOf(primary, secondary).forEach {
            assertEquals(it, 0.dp, bounds(it).left)
            assertEquals(it, ROW_WIDTH.dp, bounds(it).width)
        }
        assertEquals(0.dp, bounds(primary).top)
        assertEquals(gap.dp, bounds(secondary).top - bounds(primary).bottom)
    }

    /**
     * `hasVisualOverflow`는 쓰지 않는다. 의미 정보로 얻은 결과는 문단 너비가 받은 최대 너비라, 자리보다 짧은 한 줄 글자는 늘 넘친 것으로 나온다.
     * MEDIUM 버튼의 안쪽 여백은 좌우 16dp, 위아래 10dp다.
     */
    private fun assertLabelFits(label: String) {
        val layout = labelLayout(label)
        val slot = bounds(label).width.value - 32f
        assertFalse("$label is cut in height", layout.didOverflowHeight)
        assertTrue("$label height", layout.size.height <= bounds(label).height.value - 20f)
        assertEquals("$label is laid out to the end", label.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
        repeat(layout.lineCount) { line ->
            val lineWidth = layout.getLineRight(line) - layout.getLineLeft(line)
            assertTrue("$label line $line is $lineWidth wide", lineWidth <= slot)
            // 줄의 양 끝은 따로 반올림되어 1px까지 넓게 나온다.
            assertTrue("$label line $line is wider than its text box", lineWidth <= layout.size.width + 1f)
        }
    }

    private fun assertTabOrder(vararg labels: String) {
        composeRule.onNodeWithText(labels.first()).requestFocus()
        composeRule.waitForIdle()
        labels.drop(1).forEach {
            composeRule.onRoot().performKeyInput { pressKey(Key.Tab) }
            composeRule.waitForIdle()
            composeRule.onNodeWithText(it).assertIsFocused()
        }
    }

    /** 버튼 줄의 왼쪽 위 모서리에서 잰 자리. */
    private fun bounds(label: String): DpRect {
        val row = composeRule.onNodeWithText(BEFORE).getUnclippedBoundsInRoot()
        val button = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
        return DpRect(button.left - row.left, button.top - row.bottom, button.right - row.left, button.bottom - row.bottom)
    }

    private fun labelLayout(label: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }

    /** 위아래에 버튼을 하나씩 더 둔다. 두 버튼만 있으면 Tab이 한 바퀴 돌아 어느 순서든 맞아 보인다. */
    private fun show(
        primary: String = DELETE,
        secondary: String? = CANCEL,
        secondaryVariant: PushlogAlertDialogSecondaryVariant = PushlogAlertDialogSecondaryVariant.WEAK,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = composeRule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides layoutDirection) {
            PushlogTheme(darkTheme = false) {
                neutral = PushlogTheme.color.fg.neutral
                neutralMuted = PushlogTheme.color.fg.neutralMuted
                inputModeManager = LocalInputModeManager.current
                Column(rowWidth?.let { Modifier.width(it.dp) } ?: Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) {
                    PushlogActionButton(BEFORE, {}, Modifier.width(ROW_WIDTH.dp))
                    AlertDialogButtons(
                        primary = PushlogAlertDialogPrimaryButton(primary, {}),
                        secondary = secondary?.let { PushlogAlertDialogSecondaryButton(it, {}, secondaryVariant) },
                        onPress = { it() },
                    )
                    PushlogActionButton(AFTER, {})
                }
            }
        }
    }

    private companion object {
        const val ROW_WIDTH = 216
        const val CANCEL = "취소"
        const val DELETE = "삭제하기"
        const val LONG_LABEL = "모든 기록을 삭제하기"
        const val BEFORE = "앞"
        const val AFTER = "뒤"
        val UNBREAKABLE_LABEL = "a".repeat(40)
    }
}
