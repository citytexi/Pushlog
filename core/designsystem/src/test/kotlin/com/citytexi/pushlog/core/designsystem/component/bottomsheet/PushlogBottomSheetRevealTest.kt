package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 낮은 자리에서 창 밖에 있는 요소에 키보드와 스크롤로 닿는다.
 *
 * 밀도가 1이라 dp와 px가 같다. 창 높이가 800이라 30%, 60%, 90% 자리의 위쪽 끝은 560, 320, 80이다.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetRevealTest {
    private val motionScale =
        object : MotionDurationScale {
            override var scaleFactor = 1f
        }

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>(motionScale)

    private var snapPoints by mutableStateOf<List<PushlogSheetSnapPoint>?>(THREE_SNAPS)
    private lateinit var focusManager: FocusManager

    private val top: Float get() = composeRule.sheetTop()

    /** 본문이 스크롤된 거리. */
    private val scrolled: Float
        get() =
            composeRule
                .onNode(hasScrollAction())
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsProperties.VerticalScrollAxisRange)
                ?.value
                ?.invoke() ?: 0f

    @Test
    fun openingDoesNotExpand() {
        setSheet { Target(BODY_END, below = TALL) }
        assertEquals(LOW, top)
    }

    @Test
    fun focusOnVisibleButtonDoesNotExpand() {
        setSheet { Target(BODY_START) }
        focus(BODY_START)
        assertEquals(LOW, top)
    }

    @Test
    fun tabToFooterExpands() {
        setSheet { Target(BODY_START) }
        tabTo(BODY_START)
        assertEquals("still visible", LOW, top)
        tabTo(FOOTER)
        assertEquals(HIGH, top)
    }

    // LaunchedEffect는 시트를 처음 잰 뒤에 돈다. v1 테스트 규칙은 조합 중에 바로 돌려 이 순서가 바뀐다.
    @Test
    fun footerFocusedByLaunchedEffectExpands() {
        val requester = FocusRequester()
        setSheet(footerModifier = Modifier.focusRequester(requester)) { LaunchedEffect(Unit) { requester.requestFocus() } }
        composeRule.onNodeWithTag(FOOTER).assertIsFocused()
        assertEquals(HIGH, top)
    }

    // 긴 입력은 포커스만 받아도 펼쳐진다. 다시 낮춘 뒤 커서만 옮긴다.
    @Test
    fun cursorMovedToHiddenLineExpands() {
        val text = TextFieldState(List(LINES) { "줄" }.joinToString("\n"), TextRange.Zero)
        setSheet {
            CompositionLocalProvider(LocalWindowInfo provides FocusedWindow) {
                BasicTextField(text, Modifier.testTag(FIELD).fillMaxWidth())
            }
        }
        try {
            focus(FIELD)
            repeat(2) {
                composeRule.onNodeWithContentDescription("시트 손잡이").performSemanticsAction(SemanticsActions.Collapse)
                composeRule.waitForIdle()
            }
            assertEquals(LOW, top)

            moveCursor(text) { placeCursorBeforeCharAt(2) }
            assertEquals("the second line is visible", LOW, top)
            moveCursor(text) { placeCursorAtEnd() }

            assertEquals(HIGH, top)
        } finally {
            // 입력 칸에 포커스를 남긴 채 끝내면 뒤에 도는 popover 테스트의 창이 1px 크게 재어진다.
            clearFocus()
        }
    }

    @Test
    fun tabToEndOfBodyExpandsAndShowsIt() {
        setSheet { Target(BODY_END, below = TALL) }
        tabTo(BODY_END)
        assertEquals(HIGH, top)
        assertInsideBody(BODY_END)
    }

    // 포커스로 펼치는 동안 스크롤을 소비하면 요소가 늦게 나타난다.
    @Test
    fun focusScrollContinuesWhileExpanding() {
        setSheet { Target(BODY_END, below = TALL) }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(BODY_END).requestFocus()
        repeat(5) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
        assertTrue("still moving: $top", top > HIGH && top < LOW)
        assertTrue("the body scrolls too: $scrolled", scrolled > 0f)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertInsideBody(BODY_END)
    }

    // 창 안에는 다 들어오지만 아래쪽이 내비게이션 바에 덮인다.
    @Test
    fun focusBehindNavigationBarExpands() {
        setSheet { Target(BODY_START, below = SNAP_HEIGHT - 10 - TARGET_HEIGHT - HEADER_HEIGHT) }
        focus(BODY_START)
        assertEquals("above the window bottom", LOW, top)
        clearFocus()

        composeRule.dispatchSheetInsets(navigationBar = 20)
        focus(BODY_START)

        assertEquals(HIGH, top)
    }

    @Test
    fun consumedFocusScrollStillShowsElement() {
        assertConsumedFocusScrollShowsElement()
    }

    @Test
    fun consumedFocusScrollStillShowsElementWithoutMotion() {
        motionScale.scaleFactor = 0f
        assertConsumedFocusScrollShowsElement()
    }

    @Test
    fun firstPageDownOnlyExpands() {
        setSheet { LongText() }
        press(Key.PageDown)
        assertEquals(HIGH, top)
        assertEquals(0f, scrolled)
        press(Key.PageDown)
        assertTrue("the next one scrolls: $scrolled", scrolled > 0f)
    }

    @Test
    fun pageDownIsConsumedUntilExpanded() {
        setSheet { LongText() }
        composeRule.mainClock.autoAdvance = false
        press(Key.PageDown)
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        assertTrue("still moving: $top", top > HIGH && top < LOW)
        press(Key.PageDown)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(HIGH, top)
        assertEquals(0f, scrolled)
    }

    @Test
    fun firstArrowDownOnlyExpandsLongText() {
        setSheet { LongText() }
        press(Key.DirectionDown)
        assertEquals(HIGH, top)
        assertEquals(0f, scrolled)
        press(Key.DirectionDown)
        assertTrue("the next one scrolls: $scrolled", scrolled > 0f)
    }

    @Test
    fun firstArrowDownExpandsBeforeEnteringBody() {
        setSheet { Target(BODY_START) }
        press(Key.DirectionDown)
        assertEquals(HIGH, top)
        assertEquals(false, isFocused(BODY_START))
        press(Key.DirectionDown)
        composeRule.onNodeWithTag(BODY_START).assertIsFocused()
    }

    @Test
    fun arrowDownInsideBodyDoesNotExpand() {
        setSheet {
            Target(BODY_START)
            Target(BODY_END)
        }
        focus(BODY_START)
        press(Key.DirectionDown)
        composeRule.onNodeWithTag(BODY_END).assertIsFocused()
        assertEquals(LOW, top)
    }

    @Test
    fun pageDownExpandsBodyWithoutScroll() {
        setSheet { Spacer(Modifier.height(SHORT.dp)) }
        press(Key.PageDown)
        assertEquals(HIGH, top)
    }

    @Test
    fun arrowDownExpandsBodyWithoutScroll() {
        setSheet { Spacer(Modifier.height(SHORT.dp)) }
        press(Key.DirectionDown)
        assertEquals(HIGH, top)
    }

    @Test
    fun keysWithModifierDoNotExpand() {
        setSheet { LongText() }
        listOf(Key.CtrlLeft, Key.AltLeft, Key.ShiftLeft, Key.MetaLeft).forEach { modifier ->
            listOf(Key.PageDown, Key.DirectionDown).forEach { key ->
                composeRule.sheetWindow().performKeyInput { withKeyDown(modifier) { pressKey(key) } }
                composeRule.waitForIdle()
                assertEquals("$modifier $key", LOW, top)
            }
        }
    }

    @Test
    fun wheelExpandsBeforeScrolling() {
        setSheet { LongText() }
        assertExpandsBeforeScrolling { wheel() }
        wheel()
        composeRule.waitForIdle()
        assertTrue("the next one scrolls: $scrolled", scrolled > 0f)
    }

    @Test
    fun accessibilityScrollExpandsBeforeScrolling() {
        setSheet { LongText() }
        assertExpandsBeforeScrolling { scrollBody(200f) }
    }

    @Test
    fun keyboardGoneKeepsTopForHiddenLowerField() {
        setSheet { Field(below = 230) }
        composeRule.dispatchSheetInsets(KEYBOARD)
        focus(FIELD)
        composeRule.dispatchSheetInsets()
        assertEquals(HIGH, top)
    }

    // 키보드가 있을 때는 끝까지 스크롤된 본문의 위쪽에 있다가, 본문이 커지면 첫 자리 아래로 내려온다.
    @Test
    fun keyboardGoneKeepsTopForFieldInFullyScrolledBody() {
        setSheet {
            Field(below = 260)
            Spacer(Modifier.height(200.dp))
        }
        composeRule.dispatchSheetInsets(KEYBOARD)
        scrollBody(1000f)
        composeRule.waitForIdle()
        focus(FIELD)
        assertTrue("visible at the lowest snap: ${bottomInSheet(FIELD)}", bottomInSheet(FIELD) < SNAP_HEIGHT)

        composeRule.dispatchSheetInsets()

        assertTrue("moved down: ${bottomInSheet(FIELD)}", bottomInSheet(FIELD) > SNAP_HEIGHT)
        assertEquals(HIGH, top)
    }

    // 푸터는 키보드 위에 있을 때 가운데 자리의 보이는 높이 안에 있다가, 키보드가 사라지면 시트 바닥으로 간다.
    @Test
    fun keyboardGoneKeepsTopForFocusedFooterButton() {
        setSheet { Field() }
        composeRule.flick(Offset(SAMPLE_X, top + 40f), distance = -40f, velocity = -600f)
        assertEquals(MIDDLE, top)
        composeRule.dispatchSheetInsets(KEYBOARD)
        focus(FIELD)
        focus(FOOTER)
        assertTrue("visible at the middle snap: ${bottomInSheet(FOOTER)}", bottomInSheet(FOOTER) < WINDOW - MIDDLE)

        composeRule.dispatchSheetInsets()

        assertEquals(HIGH, top)
    }

    @Test
    fun heldKeyboardMoveKeepsFocusVisible() {
        setSheet { Field(below = 230) }
        composeRule.dispatchSheetInsets(KEYBOARD)
        focus(FIELD)
        composeRule.sheetWindow().performTouchInput { down(Offset(SAMPLE_X, top + 40f)) }
        composeRule.dispatchSheetInsets()
        assertEquals("stays under the finger", HIGH, top)
        composeRule.releaseStill()
        assertEquals(HIGH, top)
    }

    @Test
    fun keyboardGoneReturnsForVisibleField() {
        setSheet { Field() }
        composeRule.dispatchSheetInsets(KEYBOARD)
        focus(FIELD)
        composeRule.dispatchSheetInsets()
        assertEquals(LOW, top)
    }

    @Test
    fun keyboardGoneReturnsAfterFocusCleared() {
        setSheet { Field(below = 230) }
        composeRule.dispatchSheetInsets(KEYBOARD)
        focus(FIELD)
        clearFocus()
        composeRule.dispatchSheetInsets()
        assertEquals(LOW, top)
    }

    @Test
    fun sheetWithoutSnapPointsIgnoresAll() {
        snapPoints = null
        setSheet { LongText() }
        val open = top
        press(Key.PageDown)
        val paged = scrolled
        assertTrue("page down scrolls at once: $paged", paged > 0f)
        press(Key.DirectionDown)
        assertEquals("arrow scrolls at once", paged + ARROW_STEP, scrolled, 1f)
        wheel()
        composeRule.waitForIdle()
        assertTrue("wheel scrolls at once: $scrolled", scrolled > paged + ARROW_STEP)
        focus(FOOTER)
        assertEquals(open, top)
        composeRule.dispatchSheetInsets(KEYBOARD)
        composeRule.dispatchSheetInsets()
        assertEquals(open, top)
    }

    /** 푸터가 높아 스크롤을 마친 자리는 첫 자리에서도 보인다. 그래서 펼치기를 시작하는 것은 포커스가 아니라 스크롤이다. */
    private fun assertConsumedFocusScrollShowsElement() {
        setSheet(footerHeight = 470) {
            Target(BODY_END, below = 600)
            Spacer(Modifier.height(400.dp))
        }
        focus(BODY_END)
        assertEquals(HIGH, top)
        assertInsideBody(BODY_END)
        assertTrue("visible at the lowest snap: ${bottomInSheet(BODY_END)}", bottomInSheet(BODY_END) < SNAP_HEIGHT)
    }

    /** 시트가 다 펼쳐질 때까지 본문은 움직이지 않는다. */
    private fun assertExpandsBeforeScrolling(scroll: () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        scroll()
        var frames = 0
        while (top > HIGH && frames++ < MAX_FRAMES) {
            assertEquals("sheet at $top", 0f, scrolled)
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(HIGH, top)
    }

    /** 본문의 보이는 영역 안에 다 들어 있다. */
    private fun assertInsideBody(tag: String) {
        val body = composeRule.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val target = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        assertTrue("$target in $body", target.top >= body.top && target.bottom <= body.bottom)
    }

    /** 시트 위쪽 끝에서 잰 아래쪽 끝. */
    private fun bottomInSheet(tag: String): Float =
        composeRule
            .onNodeWithTag(tag)
            .getUnclippedBoundsInRoot()
            .bottom.value - top

    private fun isFocused(tag: String): Boolean =
        composeRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.Focused) == true

    private fun focus(tag: String) {
        composeRule.onNodeWithTag(tag).requestFocus()
        composeRule.waitForIdle()
    }

    private fun clearFocus() {
        composeRule.runOnUiThread { focusManager.clearFocus() }
        composeRule.waitForIdle()
    }

    private fun moveCursor(
        text: TextFieldState,
        move: TextFieldBuffer.() -> Unit,
    ) {
        composeRule.runOnIdle { text.edit(move) }
        composeRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeRule.sheetWindow().performKeyInput { pressKey(key) }
        if (composeRule.mainClock.autoAdvance) composeRule.waitForIdle()
    }

    private fun tabTo(tag: String) {
        var presses = 0
        while (!isFocused(tag) && presses++ < MAX_TABS) press(Key.Tab)
        composeRule.onNodeWithTag(tag).assertIsFocused()
    }

    private fun wheel() {
        val place = Offset(SAMPLE_X, top + 150f)
        composeRule.sheetWindow().performMouseInput {
            moveTo(place)
            scroll(1f)
        }
    }

    private fun scrollBody(distance: Float): SemanticsNodeInteraction =
        composeRule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }

    @Composable
    private fun LongText() = Spacer(Modifier.fillMaxWidth().height(TALL.dp))

    @Composable
    private fun Target(
        tag: String,
        below: Int = 0,
    ) {
        Spacer(Modifier.height(below.dp))
        Box(
            Modifier
                .testTag(tag)
                .fillMaxWidth()
                .height(TARGET_HEIGHT.dp)
                .focusable(),
        )
    }

    @Composable
    private fun Field(below: Int = 0) {
        Spacer(Modifier.height(below.dp))
        BasicTextField("입력", {}, Modifier.testTag(FIELD).fillMaxWidth().height(TARGET_HEIGHT.dp))
    }

    private fun setSheet(
        footerHeight: Int = 50,
        footerModifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = true,
                    onDismissRequest = {},
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = "제목",
                    showHandle = true,
                    snapPoints = snapPoints,
                    footer = {
                        Box(
                            footerModifier
                                .testTag(FOOTER)
                                .fillMaxWidth()
                                .height(footerHeight.dp)
                                .focusable(),
                        )
                    },
                ) {
                    focusManager = LocalFocusManager.current
                    content()
                }
            }
        }
        composeRule.dispatchSheetInsets()
    }

    /** 입력 칸은 창에 포커스가 있을 때만 커서를 따라간다. Robolectric의 `Dialog` 창에는 포커스가 오지 않는다. */
    private object FocusedWindow : WindowInfo {
        override val isWindowFocused = true
    }

    private companion object {
        const val BODY_START = "bodyStart"
        const val BODY_END = "bodyEnd"
        const val FIELD = "field"
        const val FOOTER = "footer"

        // 제목과 닫기 버튼, 손잡이가 없는 세로줄.
        const val SAMPLE_X = 280f
        const val WINDOW = 800f
        const val KEYBOARD = 300
        const val LOW = 560f
        const val MIDDLE = 320f
        const val HIGH = 80f

        // 첫 자리에서 보이는 높이.
        const val SNAP_HEIGHT = 240
        const val HEADER_HEIGHT = 70
        const val TARGET_HEIGHT = 40
        const val ARROW_STEP = 40f
        const val TALL = 2000
        const val LINES = 25
        const val SHORT = 100
        const val MAX_TABS = 10
        const val MAX_FRAMES = 60
        val THREE_SNAPS: List<PushlogSheetSnapPoint> = listOf(0.3f, 0.6f, 0.9f).map { PushlogSheetSnapPoint.Fraction(it) }
    }
}
