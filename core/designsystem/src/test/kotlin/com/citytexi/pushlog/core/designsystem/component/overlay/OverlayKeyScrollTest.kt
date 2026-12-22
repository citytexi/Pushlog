package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.popover.PushlogPopover
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSlider
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 하드웨어 키보드로 오버레이의 글을 끝까지 읽는다. 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class OverlayKeyScrollTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var title by mutableStateOf("제목")
    private var fontScale by mutableStateOf(1f)
    private var inputModeManager: InputModeManager? = null

    @Test
    fun keysScrollTextOnlyPopover() {
        showPopover { LongText() }
        assertKeysScrollBody(fog = 48f)
    }

    @Test
    fun keysScrollTextOnlySheet() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(true, {}, title = title, footer = { FooterButton() }) { LongText() }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        assertKeysScrollBody(fog = 20f)
    }

    @Test
    fun keysScrollCallersList() {
        lateinit var list: LazyListState
        composeRule.setContent {
            OnAnchor {
                list = rememberLazyListState()
                PushlogPopover(true, {}, title = title, bodyScrollableState = list) {
                    LazyColumn(state = list) { items(50) { Text("줄 $it", Modifier.fillMaxWidth().height(40.dp)) } }
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        press(Key.DirectionDown)
        assertEquals(1 to 0, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset)
        press(Key.PageDown)
        assertTrue("item ${list.firstVisibleItemIndex}", list.firstVisibleItemIndex > 5)
    }

    // 본문 160dp에서 고정된 칸 60dp를 빼면 목록은 100dp이고, 그 아래 40dp를 띠가 덮는다.
    @Test
    fun pageOfListUnderFixedContentSkipsNoLine() {
        val list = showListUnderFixedContent(fixed = 60)
        press(Key.PageDown)
        assertEquals(60, list.firstVisibleItemIndex * ROW + list.firstVisibleItemScrollOffset)
    }

    // 목록이 띠보다 낮아 온전히 보이는 줄이 없다. 그래도 멈추거나 거꾸로 가지 않는다.
    @Test
    fun pageOfListCoveredByFogStillMoves() {
        val list = showListUnderFixedContent(fixed = 128)
        press(Key.PageDown)
        assertEquals("three quarters of 32", 24, list.firstVisibleItemIndex * ROW + list.firstVisibleItemScrollOffset)
    }

    // 띠 40dp를 빼면 4dp만 남는다.
    @Test
    fun pageOfListJustTallerThanFogMovesUsefully() {
        val list = showListUnderFixedContent(fixed = 116)
        press(Key.PageDown)
        assertEquals("three quarters of 44", 33, list.firstVisibleItemIndex * ROW + list.firstVisibleItemScrollOffset)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-mdpi")
    fun squeezedHeaderScrollsBeforeBodyAndAfterItOnTheWayBack() {
        fontScale = 2f
        title = "긴 제목 ".repeat(30).trim()
        showPopover { LongText() }
        val headerEnd = headerRange().maxValue()
        assertTrue("header overflows by $headerEnd", headerEnd > 0f)
        press(Key.DirectionDown)
        assertEquals(minOf(40f, headerEnd), headerRange().value(), 0f)
        assertEquals(0f, bodyScroll(), 0f)
        repeat(30) { press(Key.PageDown) }
        assertEquals(headerEnd, headerRange().value(), 0f)
        val read = bodyScroll()
        assertTrue("body $read", read > 0f)
        press(Key.DirectionUp)
        // 본문이 48dp라 띠 12dp를 뺀 한 쪽이 방향키의 40dp보다 작다.
        assertEquals("body goes back first", read - 36f, bodyScroll(), 0f)
        assertEquals(headerEnd, headerRange().value(), 0f)
        repeat(60) { press(Key.PageUp) }
        assertEquals(0f, bodyScroll(), 0f)
        assertEquals(0f, headerRange().value(), 0f)
    }

    @Test
    fun arrowsEnterBodyThatHasFocusableContent() {
        showPopover {
            Field("first")
            LongText()
        }
        press(Key.DirectionDown)
        composeRule.onNodeWithTag("first").assertIsFocused()
        assertEquals(0f, bodyScroll(), 0f)
    }

    @Test
    fun focusedChildKeepsItsKeys() {
        var value by mutableFloatStateOf(50f)
        showPopover {
            Field("first", "가\n나\n다")
            PushlogSlider(value, { value = it }, valueRange = 0f..100f, contentDescription = "값")
            LongText()
        }
        composeRule.onNodeWithTag("first").requestFocus()
        press(Key.DirectionDown)
        composeRule.onNodeWithTag("first").assertIsFocused()
        assertEquals("caret moved, body did not", 0f, bodyScroll(), 0f)
        press(Key.PageDown)
        assertEquals("page key moved the caret only", 0f, bodyScroll(), 0f)
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).requestFocus()
        press(Key.PageDown)
        assertEquals(40f, value, 0.01f)
        assertEquals(0f, bodyScroll(), 0f)
    }

    @Test
    fun pageKeysReachBodyFromFooter() {
        showPopover { LongText() }
        composeRule.onNodeWithTag(FOOTER).requestFocus()
        press(Key.PageDown)
        val read = bodyScroll()
        assertTrue("scrolled $read", read > 0f)
        composeRule.onNodeWithTag(FOOTER).assertIsFocused()
        press(Key.DirectionUp)
        assertEquals("arrows move focus instead", read, bodyScroll(), 0f)
    }

    @Test
    fun scrollableTextIsNotTabStop() {
        showPopover { LongText() }
        press(Key.DirectionDown)
        press(Key.Tab)
        composeRule.onNodeWithTag(FOOTER).assertIsFocused()
    }

    @Test
    fun modifiedKeysAreLeftAlone() {
        showPopover { LongText() }
        composeRule.onNode(isDialog()).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.PageDown) } }
        composeRule.waitForIdle()
        assertEquals(0f, bodyScroll(), 0f)
    }

    /** 한 쪽을 넘길 때는 띠에 가려 읽지 못한 줄이 다시 보이게 띠만큼 덜 넘긴다. */
    private fun assertKeysScrollBody(fog: Float) {
        press(Key.DirectionDown)
        assertEquals(40f, bodyScroll(), 0f)
        press(Key.DirectionUp)
        assertEquals(0f, bodyScroll(), 0f)
        press(Key.PageDown)
        assertEquals(bodyHeight() - fog, bodyScroll(), 0f)
        press(Key.PageUp)
        assertEquals(0f, bodyScroll(), 0f)
    }

    private fun showListUnderFixedContent(fixed: Int): LazyListState {
        val list = LazyListState()
        composeRule.setContent {
            OnAnchor {
                PushlogPopover(
                    visible = true,
                    onDismissRequest = {},
                    modifier = Modifier.height(160.dp),
                    contentDescription = "이름",
                    showCloseButton = false,
                    bodyScrollableState = list,
                ) {
                    Spacer(Modifier.height(fixed.dp))
                    LazyColumn(state = list) { items(50) { Text("줄 $it", Modifier.fillMaxWidth().height(ROW.dp)) } }
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        return list
    }

    private fun showPopover(content: @Composable ColumnScope.() -> Unit) {
        composeRule.setContent {
            OnAnchor { PushlogPopover(true, {}, title = title, footer = { FooterButton() }, content = content) }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        composeRule.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
    }

    @Composable
    private fun OnAnchor(popover: @Composable () -> Unit) {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
            PushlogTheme(darkTheme = false) {
                Box {
                    Box(Modifier.fillMaxWidth().height(40.dp))
                    popover()
                }
            }
        }
    }

    @Composable
    private fun LongText() = Column(Modifier.testTag(TEXT).fillMaxWidth().height(3000.dp)) { Text("본문") }

    @Composable
    private fun FooterButton() {
        // 버튼은 터치 모드에서 포커스를 받지 않는다. 모드는 창마다 달라 창 안에서 받는다.
        inputModeManager = LocalInputModeManager.current
        PushlogActionButton("확인", {}, Modifier.testTag(FOOTER).fillMaxWidth())
    }

    @Composable
    private fun Field(
        tag: String,
        text: String = "",
    ) {
        BasicTextField(text, {}, Modifier.testTag(tag).fillMaxWidth())
    }

    private fun press(key: Key) {
        composeRule.onNode(isDialog()).performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun bodyScroll(): Float = range(hasTestTag(TEXT)).value()

    private fun headerRange() = range(isHeading())

    private fun range(child: SemanticsMatcher) =
        composeRule.onNode(scrollableWith(child)).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]

    private fun bodyHeight(): Float =
        composeRule
            .onNode(scrollableWith(hasTestTag(TEXT)))
            .fetchSemanticsNode()
            .size.height
            .toFloat()

    private fun scrollableWith(child: SemanticsMatcher) =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(child)

    private companion object {
        const val TEXT = "text"
        const val FOOTER = "footer"
        const val ROW = 20
    }
}
