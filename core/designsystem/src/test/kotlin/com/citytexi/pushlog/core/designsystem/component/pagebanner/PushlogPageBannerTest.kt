package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.test.performTouchInput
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
class PushlogPageBannerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val action = PushlogPageBannerAction("보기") { calls += "action" }
    private val icon = ColorPainter(Color.Black)

    @Test
    fun actionableClicksAnywhere() {
        show { Actionable() }
        val banner = composeRule.onNodeWithTag(BANNER)
        banner.performTouchInput { click() }
        assertEquals(listOf("click"), calls)
        banner.performTouchInput { click(Offset(width - 1f, height - 1f)) }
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
        composeRule.onNodeWithTag(BANNER).assertIsDisplayed()
    }

    @Test
    fun dismissibleTextDoesNothing() {
        show { Dismissible() }
        composeRule.onNodeWithText("본문").performTouchInput { click(Offset(1f, centerY)) }
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun actionCallsOnlyItsCallback() {
        show { PushlogPageBanner("본문", action = action) }
        composeRule.onNodeWithText("본문").performTouchInput { click(Offset(1f, centerY)) }
        assertEquals(emptyList<String>(), calls)
        actionNode().performTouchInput { click() }
        assertEquals(listOf("action"), calls)
    }

    @Test
    fun actionIsButton() {
        show { PushlogPageBanner("본문", action = action) }
        val config = actionNode().fetchSemanticsNode().config
        assertEquals(Role.Button, config[SemanticsProperties.Role])
        assertEquals(listOf("보기"), config[SemanticsProperties.Text].map { it.text })
    }

    @Test
    fun replacedCallbackIsCalled() {
        var current by mutableStateOf(action)
        show { PushlogPageBanner("본문", action = current) }
        composeRule.runOnIdle { current = action.copy(onClick = { calls += "new" }) }
        actionNode().performTouchInput { click() }
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun replacedClickCallbackIsCalled() {
        var onClick by mutableStateOf({ add("old") })
        show { PushlogActionablePageBanner("본문", onClick) }
        composeRule.runOnIdle { onClick = { add("new") } }
        actionNode().performTouchInput { click() }
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun replacedDismissCallbackIsCalled() {
        var onDismissRequest by mutableStateOf({ add("old") })
        show { PushlogDismissiblePageBanner("본문", onDismissRequest) }
        composeRule.runOnIdle { onDismissRequest = { add("new") } }
        close().performTouchInput { click() }
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun blankActionHasNoNode() {
        show { PushlogPageBanner("본문", action = action.copy(text = "  ")) }
        actionNode().assertDoesNotExist()
        composeRule.onNodeWithText("본문").assertIsDisplayed()
    }

    @Test
    fun actionSurvivesWrap() {
        var description by mutableStateOf("본문")
        show { PushlogPageBanner(description, Modifier.width(240.dp), action = action) }
        val beside = actionNode().getUnclippedBoundsInRoot()
        composeRule.runOnIdle { description = "여러 줄로 길게 이어지는 안내 글입니다. ".repeat(3) }
        val below = actionNode().getUnclippedBoundsInRoot()
        assertTrue("${below.top} > ${beside.bottom}", below.top > beside.bottom)
        actionNode().performTouchInput { click() }
        assertEquals(listOf("action"), calls)
    }

    @Test
    fun blankTitleMatchesNull() {
        var title by mutableStateOf<String?>(null)
        show { PushlogPageBanner("본문", Modifier.testTag(BANNER), title = title) }
        val bounds = composeRule.onNodeWithTag(BANNER).getUnclippedBoundsInRoot()
        listOf("", "  ").forEach {
            composeRule.runOnIdle { title = it }
            assertEquals("본문", text())
            assertEquals(bounds, composeRule.onNodeWithTag(BANNER).getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun emptyDescriptionKeepsMinHeight() {
        var title by mutableStateOf<String?>(null)
        show { PushlogPageBanner("", Modifier.testTag(BANNER), title = title, prefixIcon = icon) }
        assertEquals(40.dp, composeRule.onNodeWithTag(BANNER).getUnclippedBoundsInRoot().height)
        composeRule.runOnIdle { title = "제목" }
        assertEquals("제목", text())
    }

    @Composable
    private fun Actionable() =
        PushlogActionablePageBanner(
            "본문",
            onClick = { calls += "click" },
            modifier = Modifier.testTag(BANNER),
            title = "제목",
            prefixIcon = icon,
        )

    @Composable
    private fun Dismissible() =
        PushlogDismissiblePageBanner("본문", onDismissRequest = { calls += "dismiss" }, modifier = Modifier.testTag(BANNER))

    private fun show(content: @Composable () -> Unit) = composeRule.setContent { PushlogTheme(darkTheme = false) { Box { content() } } }

    private fun add(call: String) {
        calls += call
    }

    private fun close() = composeRule.onNode(hasContentDescription("닫기"))

    private fun actionNode() = composeRule.onNode(hasClickAction())

    private fun text(): String =
        composeRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
            .text

    private companion object {
        const val BANNER = "banner"
    }
}
