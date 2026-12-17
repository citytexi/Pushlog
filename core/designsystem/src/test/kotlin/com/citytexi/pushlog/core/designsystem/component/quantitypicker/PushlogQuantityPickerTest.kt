package com.citytexi.pushlog.core.designsystem.component.quantitypicker

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w600dp-h800dp")
class PushlogQuantityPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val decrement get() = composeRule.onNodeWithContentDescription(DECREMENT)
    private val increment get() = composeRule.onNodeWithContentDescription(INCREMENT)
    private val remove get() = composeRule.onNodeWithContentDescription(REMOVE)
    private val root get() = composeRule.onNodeWithContentDescription(NAME)

    private var inputModeManager: InputModeManager? = null

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            inputModeManager = LocalInputModeManager.current
            PushlogTheme(darkTheme = false) { content() }
        }
    }

    // 터치 모드에서는 클릭 버튼이 포커스를 받지 않는다. 키보드 사용자처럼 키보드 모드로 바꾼다.
    @OptIn(ExperimentalComposeUiApi::class)
    private fun useKeyboardMode() {
        composeRule.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
    }

    /** 값을 상태로 들고 있는 picker. 바뀐 값을 [values]에 쌓는다. */
    private fun showStateful(
        initial: Int,
        min: Int,
        max: Int,
        values: MutableList<Int> = mutableListOf(),
        onRemove: (() -> Unit)? = null,
        accept: Boolean = true,
    ) {
        show {
            var value by remember { mutableIntStateOf(initial) }
            // 플랫폼은 포커스를 잃으면 첫 포커스 대상으로 되돌린다. 앞에 다른 대상을 두어 picker가 옮긴 것만 통과하게 한다.
            Column {
                Box(Modifier.size(8.dp).focusable())
                PushlogQuantityPicker(
                    value = value,
                    onValueChange = {
                        values += it
                        if (accept) value = it
                    },
                    min = min,
                    max = max,
                    contentDescription = NAME,
                    onRemove = onRemove,
                )
            }
        }
    }

    @Test
    fun incrementAndDecrementCallOnValueChange() {
        val values = mutableListOf<Int>()
        show { PushlogQuantityPicker(2, { values += it }, min = 0, max = 5, contentDescription = NAME, step = 2) }
        increment.performClick()
        decrement.performClick()
        assertEquals(listOf(4, 0), values)
    }

    @Test
    fun boundaryDisablesButton() {
        show { PushlogQuantityPicker(5, {}, min = 0, max = 5, contentDescription = NAME) }
        increment.assertIsNotEnabled()
        decrement.assertIsEnabled()
    }

    @Test
    fun boundaryDisablesDecrementAtMin() {
        show { PushlogQuantityPicker(0, {}, min = 0, max = 5, contentDescription = NAME) }
        decrement.assertIsNotEnabled()
        increment.assertIsEnabled()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusMovesToOppositeButtonAtBound() {
        val values = mutableListOf<Int>()
        showStateful(initial = 4, min = 0, max = 5, values = values)
        useKeyboardMode()
        increment.requestFocus()
        increment.assertIsFocused()
        increment.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(5), values)
        increment.assertIsNotEnabled()
        decrement.assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusMovesToIncrementAtMin() {
        val values = mutableListOf<Int>()
        showStateful(initial = 1, min = 0, max = 5, values = values)
        useKeyboardMode()
        decrement.requestFocus()
        decrement.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(0), values)
        increment.assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun removeKeepsFocusOnSameNode() {
        val values = mutableListOf<Int>()
        showStateful(initial = 2, min = 1, max = 5, values = values, onRemove = {})
        useKeyboardMode()
        decrement.requestFocus()
        decrement.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(1), values)
        remove.assertIsEnabled().assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusMovesWhenDecrementReachesBothBounds() {
        val values = mutableListOf<Int>()
        showStateful(initial = 1, min = 0, max = 1, values = values)
        useKeyboardMode()
        decrement.requestFocus()
        decrement.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(0), values)
        increment.assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusMovesWhenIncrementReachesBothBounds() {
        val values = mutableListOf<Int>()
        showStateful(initial = 0, min = 0, max = 1, values = values)
        useKeyboardMode()
        increment.requestFocus()
        increment.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(1), values)
        decrement.assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rejectedValueKeepsFocusOnPressedButton() {
        val values = mutableListOf<Int>()
        showStateful(initial = 4, min = 0, max = 5, values = values, accept = false)
        useKeyboardMode()
        increment.requestFocus()
        increment.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals(listOf(5), values)
        increment.assertIsEnabled().assertIsFocused()
    }

    @Test
    fun removeButtonAtMinCallsOnRemoveOnly() {
        var removeCalls = 0
        var changes = 0
        show {
            PushlogQuantityPicker(1, { changes++ }, min = 1, max = 5, contentDescription = NAME, onRemove = { removeCalls++ })
        }
        remove.performClick()
        assertEquals(1, removeCalls)
        assertEquals(0, changes)
    }

    @Test
    fun singleValueRangeShowsRemoveAndDisablesIncrement() {
        show { PushlogQuantityPicker(1, {}, min = 1, max = 1, contentDescription = NAME, onRemove = {}) }
        remove.assertIsEnabled()
        increment.assertIsNotEnabled()
    }

    @Test
    fun defaultLabels() {
        show { PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME) }
        decrement.assertExists()
        increment.assertExists()
    }

    @Test
    fun defaultRemoveLabelAtMin() {
        show { PushlogQuantityPicker(0, {}, min = 0, max = 5, contentDescription = NAME, onRemove = {}) }
        remove.assertExists()
        decrement.assertDoesNotExist()
    }

    @Test
    fun smallTouchTargetIs40dp() {
        var density = 1f
        val values = mutableListOf<Int>()
        show {
            density = LocalDensity.current.density
            PushlogQuantityPicker(
                2,
                { values += it },
                min = 0,
                max = 5,
                contentDescription = NAME,
                size = PushlogQuantityPickerSize.SMALL,
            )
        }
        // touchBoundsInRoot는 플랫폼 최소 터치 크기(48dp)로 늘려 보고하므로, 버튼 노드 자체의 크기로 판정 영역을 잰다.
        val bounds = increment.fetchSemanticsNode().boundsInRoot
        assertNear(40.dp, bounds.width, density)
        assertNear(40.dp, bounds.height, density)
        root.assertHeightIsEqualTo(36.dp)
        // 그리는 36dp 밖, 넓힌 40dp 안(루트 위 1dp)을 눌러도 더하기 버튼이 받는다.
        val rootBounds = root.fetchSemanticsNode().boundsInRoot
        root.performTouchInput { click(Offset(bounds.center.x - rootBounds.left, bounds.top - rootBounds.top + density)) }
        assertEquals(listOf(3), values)
    }

    @Test
    fun rtlReversesButtonOrder() {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME)
            }
        }
        assertTrue(increment.getBoundsInRoot().left < decrement.getBoundsInRoot().left)
    }

    @Test
    fun loadingBlocksOnlyThatButton() {
        val values = mutableListOf<Int>()
        show {
            PushlogQuantityPicker(
                2,
                { values += it },
                min = 0,
                max = 5,
                contentDescription = NAME,
                loading = PushlogQuantityPickerLoading.INCREMENT,
            )
        }
        increment
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, LOADING))
            .performClick()
        assertEquals(emptyList<Int>(), values)
        decrement.performClick()
        assertEquals(listOf(1), values)
    }

    @Test
    fun readOnlyFocusableButNoChange() {
        var changes = 0
        show { PushlogQuantityPicker(2, { changes++ }, min = 0, max = 5, contentDescription = NAME, readOnly = true) }
        increment.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        increment.requestFocus()
        increment.assertIsFocused()
        increment.performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals(0, changes)
    }

    @Test
    fun valueTextIsPoliteLiveRegion() {
        show { PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME, valueText = { "${it}개" }) }
        composeRule
            .onNodeWithText("2개")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun rootCarriesNameAndFieldError() {
        show {
            PushlogField(invalid = true, errorMessage = "재고 부족") {
                PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME)
            }
        }
        root
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(NAME)))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "재고 부족"))
    }

    @Test
    fun fieldDisabledPropagates() {
        show {
            PushlogField(enabled = false) {
                PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME)
            }
        }
        decrement.assertIsNotEnabled()
        increment.assertIsNotEnabled()
    }

    @Test
    fun fieldReadOnlyPropagates() {
        var changes = 0
        show {
            PushlogField(readOnly = true) {
                PushlogQuantityPicker(2, { changes++ }, min = 0, max = 5, contentDescription = NAME)
            }
        }
        listOf(decrement, increment).forEach { button ->
            button.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
            button.requestFocus()
            button.assertIsFocused()
            button.performTouchInput { click() }
        }
        composeRule.waitForIdle()
        assertEquals(0, changes)
    }

    @Test
    fun fieldInvalidDrawsTwoDpBorder() {
        var critical = Color.Unspecified
        var density = 1f
        show {
            critical = PushlogTheme.color.stroke.criticalSolid
            density = LocalDensity.current.density
            PushlogField(invalid = true, errorMessage = "재고 부족") {
                PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME)
            }
        }
        assertEquals(critical.toArgb(), borderInnerPixel(density))
    }

    @Test
    fun invalidDrawsTwoDpBorder() {
        var critical = Color.Unspecified
        var density = 1f
        var invalid by mutableStateOf(true)
        show {
            critical = PushlogTheme.color.stroke.criticalSolid
            density = LocalDensity.current.density
            PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME, invalid = invalid)
        }
        assertEquals(critical.toArgb(), borderInnerPixel(density))
        invalid = false
        composeRule.waitForIdle()
        assertNotEquals(critical.toArgb(), borderInnerPixel(density))
    }

    @Test
    fun rootGrowsWithFontScale() {
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME, size = PushlogQuantityPickerSize.SMALL)
            }
        }
        // 비선형 글자 배율로 2배의 t5 줄 높이(22sp)는 39dp라 MEDIUM(40dp)을 넘지 못한다. SMALL(x9 = 36dp)로 늘어남을 본다.
        val rootBounds = root.getBoundsInRoot()
        val rootHeight = rootBounds.bottom - rootBounds.top
        assertTrue("root $rootHeight > 36dp", rootHeight > 36.dp)
        val text = composeRule.onNodeWithText("2").getBoundsInRoot()
        assertTrue(text.top >= rootBounds.top && text.bottom <= rootBounds.bottom)
        assertTrue(text.left >= rootBounds.left && text.right <= rootBounds.right)
    }

    @Test
    fun fillWidthGrowsOnlyValueCell() {
        show { PushlogQuantityPicker(2, {}, min = 0, max = 5, contentDescription = NAME, modifier = Modifier.width(300.dp)) }
        val button = increment.getBoundsInRoot()
        assertDpNear(40.dp, button.right - button.left)
        val value = composeRule.onNodeWithText("2").getBoundsInRoot()
        assertDpNear(300.dp - 40.dp * 2 - 2.dp, value.right - value.left)
    }

    // MEDIUM 버튼 둘(40dp)과 구분선 둘(1dp)의 합 82dp보다 좁게 준다.
    // SMALL은 판정 영역이 그리는 크기보다 커서 원래 경계 밖으로 걸치므로 이 검사에서 뺀다.
    @Test
    fun narrowWidthSplitsWidthBetweenButtons() {
        showNarrow(LayoutDirection.Ltr)
        assertButtonsSplitRoot()
    }

    @Test
    fun narrowWidthSplitsWidthBetweenButtonsInRtl() {
        showNarrow(LayoutDirection.Rtl)
        assertButtonsSplitRoot()
    }

    @Test
    fun narrowWidthTapsReachTheirOwnButton() {
        val values = mutableListOf<Int>()
        showNarrow(LayoutDirection.Ltr, values)
        // 두 버튼이 맞닿은 쪽 가까이를 눌러 이웃이 가로채지 않는지 본다.
        decrement.performTouchInput { click(Offset(width * 0.75f, centerY)) }
        increment.performTouchInput { click(Offset(width * 0.25f, centerY)) }
        composeRule.waitForIdle()
        assertEquals(listOf(1, 3), values)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidArgsThrow() {
        show { PushlogQuantityPicker(9, {}, min = 0, max = 5, contentDescription = NAME) }
    }

    private fun showNarrow(
        direction: LayoutDirection,
        values: MutableList<Int> = mutableListOf(),
    ) {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                PushlogQuantityPicker(2, { values += it }, min = 0, max = 5, contentDescription = NAME, modifier = Modifier.width(60.dp))
            }
        }
    }

    private fun assertButtonsSplitRoot() {
        val rootBounds = root.getBoundsInRoot()
        assertDpNear(60.dp, rootBounds.right - rootBounds.left)
        val buttons = listOf(decrement, increment).map { it.getBoundsInRoot() }.sortedBy { it.left }
        buttons.forEach {
            assertTrue("$it inside $rootBounds", it.left >= rootBounds.left && it.right <= rootBounds.right)
        }
        assertTrue("buttons do not overlap: $buttons", buttons[0].right <= buttons[1].left)
    }

    // 왼쪽 가장자리에서 1dp 안쪽, 세로 가운데 픽셀. 2dp 테두리 안이고 1dp 테두리 밖이다.
    private fun borderInnerPixel(density: Float): Int {
        val image = root.captureToImage().toPixelMap()
        val x = (1.5f * density).toInt()
        return image[x, image.height / 2].toArgb()
    }

    private fun assertNear(
        expected: Dp,
        actualPx: Float,
        density: Float,
    ) {
        assertTrue("expected $expected but was ${actualPx / density}dp", abs(expected.value * density - actualPx) < 1f)
    }

    private fun assertDpNear(
        expected: Dp,
        actual: Dp,
    ) {
        assertTrue("expected $expected but was $actual", abs(expected.value - actual.value) < 0.5f)
    }

    private companion object {
        const val NAME = "수량"
        const val DECREMENT = "줄이기"
        const val INCREMENT = "늘리기"
        const val REMOVE = "삭제"
        const val LOADING = "불러오는 중"
    }
}
