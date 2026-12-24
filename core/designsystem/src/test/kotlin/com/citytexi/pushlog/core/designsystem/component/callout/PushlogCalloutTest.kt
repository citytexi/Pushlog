package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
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
class PushlogCalloutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val link = PushlogCalloutLink("더 보기") { calls += "link" }

    @Test
    fun actionableClicksAnywhere() {
        show { Actionable() }
        val callout = composeRule.onNodeWithTag(CALLOUT)
        callout.performTouchInput { click() }
        assertEquals(listOf("click"), calls)
        callout.performTouchInput { click(Offset(width - 1f, height - 1f)) }
        assertEquals(listOf("click", "click"), calls)
    }

    @Test
    fun actionableIsOneButtonNode() {
        show { Actionable() }
        val node =
            composeRule
                .onRoot()
                .fetchSemanticsNode()
                .children
                .single()
        assertEquals(Role.Button, node.config[SemanticsProperties.Role])
        assertEquals(listOf("제목  본문"), node.config[SemanticsProperties.Text].map { it.text })
        assertFalse("icons are not read", SemanticsProperties.ContentDescription in node.config)
        assertEquals("nothing else is read", 0, node.children.size)
    }

    @Test
    fun dismissCallsRequestAndStays() {
        show { Dismissible() }
        close().performTouchInput { click() }
        close().performTouchInput { click() }
        assertEquals(listOf("dismiss", "dismiss"), calls)
        composeRule.onNodeWithTag(CALLOUT).assertIsDisplayed()
    }

    @Test
    fun dismissibleTextDoesNothing() {
        show { Dismissible(link = link) }
        composeRule.onNodeWithText("본문", substring = true).performTouchInput { click(Offset(1f, centerY)) }
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun linkCallsOnlyItsCallback() {
        show { Dismissible(link = link) }
        linkNode().performTouchInput { click() }
        assertEquals(listOf("link"), calls)
    }

    @Test
    fun readOnlyLinkCallsItsCallback() {
        show { PushlogCallout("본문", link = link) }
        composeRule.onNode(hasClickAction()).performTouchInput { click() }
        assertEquals(listOf("link"), calls)
    }

    @Test
    fun replacedClickCallbackIsCalled() {
        var onClick by mutableStateOf({ add("old") })
        show { PushlogActionableCallout("본문", onClick) }
        composeRule.runOnIdle { onClick = { add("new") } }
        composeRule.onNode(hasClickAction()).performTouchInput { click() }
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun replacedDismissCallbackIsCalled() {
        var onDismissRequest by mutableStateOf({ add("old") })
        show { PushlogDismissibleCallout("본문", onDismissRequest) }
        composeRule.runOnIdle { onDismissRequest = { add("new") } }
        close().performTouchInput { click() }
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun linkAndCloseDoNotOverlap() {
        val longLink = link.copy(text = "이어지는 자세한 내용을 모두 보려면 여기를 눌러 주세요")
        show { Dismissible(Modifier.width(240.dp), description = "여러 줄로 길게 이어지는 안내 글입니다. ".repeat(3), link = longLink) }
        val nearest = linkCharacters().maxBy { it.right }
        val button = close().getUnclippedBoundsInRoot()
        assertTrue("${nearest.right} <= ${button.left}", nearest.right <= button.left.value)

        composeRule.onRoot().performTouchInput { click(Offset(nearest.right - 1f, nearest.center.y)) }
        assertEquals(listOf("link"), calls)
        close().performTouchInput { click(Offset(1f, centerY)) }
        assertEquals(listOf("link", "dismiss"), calls)
    }

    @Test
    fun blankLinkHasNoNode() {
        show { PushlogCallout("본문", link = PushlogCalloutLink("  ") {}) }
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
        assertEquals("no gap is left", "본문", text())
    }

    @Test
    fun blankTitleMatchesNull() {
        var title by mutableStateOf<String?>(null)
        show { PushlogCallout("본문", Modifier.testTag(CALLOUT), title = title) }
        val bounds = composeRule.onNodeWithTag(CALLOUT).getUnclippedBoundsInRoot()
        listOf("", "  ").forEach {
            composeRule.runOnIdle { title = it }
            assertEquals("본문", text())
            assertEquals(bounds, composeRule.onNodeWithTag(CALLOUT).getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun emptyDescriptionKeepsMinHeight() {
        var title by mutableStateOf<String?>(null)
        show { PushlogCallout("", Modifier.testTag(CALLOUT), title = title, prefixIcon = ColorPainter(Color.Black)) }
        assertEquals(50.dp, composeRule.onNodeWithTag(CALLOUT).getUnclippedBoundsInRoot().height)
        composeRule.runOnIdle { title = "제목" }
        assertEquals("제목", text())
    }

    @Composable
    private fun Actionable() =
        PushlogActionableCallout(
            "본문",
            onClick = { calls += "click" },
            modifier = Modifier.testTag(CALLOUT),
            title = "제목",
            prefixIcon = ColorPainter(Color.Black),
        )

    @Composable
    private fun Dismissible(
        modifier: Modifier = Modifier,
        description: String = "본문",
        link: PushlogCalloutLink? = null,
    ) = PushlogDismissibleCallout(
        description,
        onDismissRequest = { calls += "dismiss" },
        modifier = modifier.testTag(CALLOUT),
        link = link,
    )

    private fun show(content: @Composable () -> Unit) = composeRule.setContent { PushlogTheme(darkTheme = false) { Box { content() } } }

    private fun add(call: String) {
        calls += call
    }

    private fun close() = composeRule.onNode(hasContentDescription("닫기"))

    private fun linkNode() = composeRule.onNode(hasClickAction() and !hasContentDescription("닫기"))

    private fun textNode() = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))

    private fun text(): String =
        textNode()
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
            .text

    /** 링크 글자마다의 상자. 화면 좌표다. */
    private fun linkCharacters(): List<Rect> {
        val results = mutableListOf<TextLayoutResult>()
        textNode().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val origin = textNode().fetchSemanticsNode().positionInRoot
        val layout = results.single()
        val range =
            layout.layoutInput.text
                .getLinkAnnotations(0, layout.layoutInput.text.length)
                .single()
        return (range.start until range.end)
            .filterNot { layout.layoutInput.text[it].isWhitespace() }
            .map { layout.getBoundingBox(it).translate(origin) }
    }

    private companion object {
        const val CALLOUT = "callout"
    }
}
