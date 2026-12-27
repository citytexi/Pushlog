package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 글은 [PAGE]의 (20, 40)에 놓인다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogLinkTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var windowInputMode: InputModeManager? = null
    private val clicks = mutableListOf<String>()
    private var onLinkClick by mutableStateOf({ clicks += "first" })
    private var text by mutableStateOf(AnnotatedString("본문  "))
    private var linkText by mutableStateOf("링크")

    // Compose가 링크의 interactionSource를 내지 않아 고리는 이 동작에 기댄다.
    @Test
    fun textNodeSeesLinkFocus() {
        var hasFocus by mutableStateOf(false)
        show {
            Text(
                buildAnnotatedString {
                    append("본문  ")
                    withLink(LinkAnnotation.Clickable("link") {}) { append("링크") }
                },
                Modifier.onFocusChanged { hasFocus = it.hasFocus },
            )
        }
        composeRule.runOnIdle { assertFalse(hasFocus) }
        link().requestFocus()
        composeRule.runOnIdle { assertTrue(hasFocus) }
        focusElsewhere()
        composeRule.runOnIdle { assertFalse(hasFocus) }
    }

    @Test
    fun clickCallsLatestCallback() {
        showLinkText()
        link().performTouchInput { click() }
        composeRule.runOnIdle {
            assertEquals(listOf("first"), clicks)
            clicks.clear()
            onLinkClick = { clicks += "second" }
        }
        link().performTouchInput { click() }
        composeRule.runOnIdle { assertEquals(listOf("second"), clicks) }
    }

    @Test
    fun callbackChangeKeepsFocus() {
        showLinkText()
        link().requestFocus()
        link().assertIsFocused()
        val before = layout().layoutInput.text
        composeRule.runOnIdle { onLinkClick = { clicks += "second" } }
        link().assertIsFocused()
        assertSame("text is not rebuilt", before, layout().layoutInput.text)
        assertTrue("ring stays", ringPoints().isNotEmpty())
    }

    @Test
    fun linkIsUnderlinedInTextColor() {
        showLinkText()
        val input = layout().layoutInput
        assertEquals("본문  링크", input.text.text)
        assertEquals(TEXT_COLOR, input.style.color)
        val underline = input.text.spanStyles.single()
        assertEquals(4 to 6, underline.start to underline.end)
        assertEquals(TextDecoration.Underline, underline.item.textDecoration)
        assertEquals("link inherits the text color", Color.Unspecified, underline.item.color)
    }

    @Test
    fun ringFollowsFocus() {
        showLinkText()
        assertEquals(emptyList<Any>(), ringPoints())
        link().requestFocus()
        assertRingAround(linkBounds())
        focusElsewhere()
        assertEquals(emptyList<Any>(), ringPoints())
        link().requestFocus()
        assertTrue(ringPoints().isNotEmpty())
        composeRule.runOnIdle { linkText = "" }
        assertEquals("ring leaves with the link", emptyList<Any>(), ringPoints())
    }

    @Test
    fun ringFollowsChangedLinkText() {
        showLinkText()
        link().requestFocus()
        val before = linkBounds()
        composeRule.runOnIdle { linkText = "더 긴 링크" }
        composeRule.waitForIdle()
        link().requestFocus()
        assertTrue(linkBounds().width > before.width)
        assertRingAround(linkBounds())
    }

    @Test
    fun ringWrapsAllLines() {
        linkText = "두 줄에 걸치는 아주 긴 링크 글자"
        showLinkText(width = 160)
        val layout = layout()
        val lines = layout.getLineForOffset(4) to layout.getLineForOffset(layout.layoutInput.text.length - 1)
        assertEquals(0 to 1, lines)
        link().requestFocus()
        assertRingAround(linkBounds())
    }

    // 화면 번역은 글 노드 안에서 다른 글로 바꿔 잰다. 링크가 있던 구간이 번역문에는 없을 수 있다.
    @Test
    fun shorterTranslationHidesRing() = assertTranslationHidesRing("Hi")

    @Test
    fun longerTranslationHidesRing() = assertTranslationHidesRing("Body text and a link")

    // 옮긴 뒤에도 포커스가 남은 것으로 알면 다음 포커스에서 고리가 나오지 않는다.
    @Test
    fun ringReturnsAfterContentMoves() {
        var moved by mutableStateOf(false)
        val content = movableContentOf { LinkText(Modifier) }
        show { if (moved) Column { content() } else Box { content() } }
        link().requestFocus()
        assertTrue(ringPoints().isNotEmpty())
        composeRule.runOnIdle { moved = true }
        val focused = link().fetchSemanticsNode().config[SemanticsProperties.Focused]
        assertEquals("ring matches link focus right after the move", focused, ringPoints().isNotEmpty())
        focusElsewhere()
        assertEquals(emptyList<Any>(), ringPoints())
        link().requestFocus()
        assertRingAround(linkBounds())
    }

    // Compose 1.12.0은 번역을 끌 때 번역문을 원문 자리에 남긴다.
    @Test
    fun linkWorksAfterTranslationIsHidden() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        assertTrue(isShowingTranslation())
        hideTranslation()
        assertOriginalWithWorkingLink()
    }

    @Test
    fun linkWorksAfterTranslationIsCleared() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TEXT).performSemanticsAction(SemanticsActions.ClearTextSubstitution) { it() }
        composeRule.waitForIdle()
        assertFalse(SemanticsProperties.IsShowingTextSubstitution in textConfig())
        assertOriginalWithWorkingLink()
    }

    @Test
    fun translationCanBeShownAgain() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        hideTranslation()
        assertFalse(isShowingTranslation())
        assertTrue(requestTranslation(true))
        assertEquals("translated text", shownText())
        assertTrue(isShowingTranslation())
    }

    @Test
    fun semanticsTextStaysOriginalWhileTranslated() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        assertEquals("translated text", shownText())
        assertEquals(listOf("본문  링크"), textConfig()[SemanticsProperties.Text].map { it.text })
    }

    @Test
    fun showingWithoutTranslationIsRejected() {
        showLinkText()
        assertFalse(requestTranslation(true))
        assertFalse(requestTranslation(false))
        assertFalse(SemanticsProperties.IsShowingTextSubstitution in textConfig())
        assertOriginalWithWorkingLink()
    }

    @Test
    fun newTranslationReplacesShownOne() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        setTranslation("newer translation")
        composeRule.waitForIdle()
        assertEquals("newer translation", shownText())
        assertTrue(isShowingTranslation())
    }

    @Test
    fun changedTextDropsTranslation() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        composeRule.runOnIdle { linkText = "새 링크" }
        assertFalse(SemanticsProperties.TextSubstitution in textConfig())
        assertOriginalWithWorkingLink("본문  새 링크")
    }

    @Test
    fun changedStyleKeepsTranslation() {
        showLinkText()
        showTranslation("translated text")
        composeRule.waitForIdle()
        composeRule.runOnIdle { text = AnnotatedString("본문  ", SpanStyle(fontWeight = FontWeight.Bold)) }
        assertEquals("translated text", shownText())
        assertTrue(isShowingTranslation())
    }

    @Test
    fun focusDoesNotReturnWithLink() {
        assertTranslationHidesRing("translated text")
        hideTranslation()
        assertEquals("본문  링크", shownText())
        assertEquals("focus does not come back", emptyList<Any>(), ringPoints())
        link().requestFocus()
        assertRingAround(linkBounds())
    }

    private fun showLinkText(width: Int = 260) = show { LinkText(Modifier.width(width.dp)) }

    @Composable
    private fun LinkText(modifier: Modifier) =
        PushlogLinkText(
            text = text,
            linkText = linkText,
            onLinkClick = onLinkClick,
            color = TEXT_COLOR,
            style = PushlogTheme.typography.t4Regular,
            modifier = modifier.testTag(TEXT),
        )

    // 창이 첫 포커스를 스스로 주므로 링크보다 앞에 받을 자리를 둔다.
    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            windowInputMode = LocalInputModeManager.current
            PushlogTheme(darkTheme = false) {
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Column(
                        Modifier
                            .testTag(PAGE)
                            .size(300.dp)
                            .background(Color.White)
                            .padding(20.dp),
                    ) {
                        Box(Modifier.testTag(OTHER).size(20.dp).focusable())
                        content()
                    }
                }
            }
        }
        // 실제 창도 키보드 모드여야 링크가 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
        focusElsewhere()
    }

    private fun assertTranslationHidesRing(translation: String) {
        showLinkText()
        link().requestFocus()
        assertRingAround(linkBounds())
        showTranslation(translation)
        composeRule.waitForIdle()
        assertTrue(isShowingTranslation())
        assertEquals(emptyList<Any>(), ringPoints())
    }

    private fun assertOriginalWithWorkingLink(original: String = "본문  링크") {
        assertEquals(original, shownText())
        link().performTouchInput { click() }
        composeRule.runOnIdle { assertEquals(listOf("first"), clicks) }
    }

    private fun hideTranslation() {
        assertTrue(requestTranslation(false))
    }

    private fun showTranslation(text: String) {
        setTranslation(text)
        assertTrue(requestTranslation(true))
    }

    private fun setTranslation(text: String) {
        composeRule.onNodeWithTag(TEXT).performSemanticsAction(SemanticsActions.SetTextSubstitution) { it(AnnotatedString(text)) }
    }

    /** 화면 번역을 켜거나 끄고 받아들였는지 돌려준다. */
    private fun requestTranslation(shown: Boolean): Boolean {
        var accepted = false
        composeRule.onNodeWithTag(TEXT).performSemanticsAction(SemanticsActions.ShowTextSubstitution) { accepted = it(shown) }
        composeRule.waitForIdle()
        return accepted
    }

    private fun isShowingTranslation(): Boolean = textConfig()[SemanticsProperties.IsShowingTextSubstitution]

    private fun textConfig(): SemanticsConfiguration = composeRule.onNodeWithTag(TEXT).fetchSemanticsNode().config

    private fun shownText(): String = layout().layoutInput.text.text

    private fun link() = composeRule.onNode(hasClickAction())

    private fun focusElsewhere() {
        composeRule.onNodeWithTag(OTHER).requestFocus()
    }

    private fun layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag(TEXT).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    /** 링크 구간의 경계 상자. [PAGE] 좌표다. */
    private fun linkBounds(): Rect {
        val layout = layout()
        return layout
            .getPathForRange(4, layout.layoutInput.text.length)
            .getBounds()
            .translate(20f, 40f)
    }

    /** 고리의 바깥 끝은 상자에서 4dp다. 상자가 소수 자리에 놓여 1px까지 다를 수 있다. */
    private fun assertRingAround(bounds: Rect) {
        val points = ringPoints()
        assertTrue("ring is drawn", points.isNotEmpty())
        val expected = bounds.inflate(4f)
        assertEquals("left", expected.left, points.minOf { it.first }.toFloat(), 1f)
        assertEquals("right", expected.right, points.maxOf { it.first } + 1f, 1f)
        assertEquals("top", expected.top, points.minOf { it.second }.toFloat(), 1f)
        assertEquals("bottom", expected.bottom, points.maxOf { it.second } + 1f, 1f)
    }

    private fun ringPoints(): List<Pair<Int, Int>> {
        composeRule.waitForIdle()
        val pixels = composeRule.bodyImage(PAGE)
        return (0 until pixels.width).flatMap { x -> (0 until pixels.height).filter { pixels.isRing(x, it) }.map { x to it } }
    }

    private fun PixelMap.isRing(
        x: Int,
        y: Int,
    ): Boolean = this[x, y].let { it.blue - it.red > 0.5f }

    private companion object {
        const val PAGE = "page"
        const val OTHER = "other"
        const val TEXT = "text"
        val TEXT_COLOR = Color.Black
    }
}
