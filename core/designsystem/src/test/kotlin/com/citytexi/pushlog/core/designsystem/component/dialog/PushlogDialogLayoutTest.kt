package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import org.junit.Assert.assertEquals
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
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogDialogLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val reasons = mutableListOf<PushlogDismissReason>()
    private var size by mutableStateOf(PushlogDialogSize.MEDIUM)
    private var title by mutableStateOf<String?>(TITLE)
    private var description by mutableStateOf<String?>(null)
    private var showCloseButton by mutableStateOf(true)
    private var fontScale by mutableStateOf(1f)
    private var bodyModifier by mutableStateOf(Modifier.fillMaxWidth().height(100.dp))
    private var footerTaps = 0

    @Test
    @Config(qualifiers = "w1000dp-h800dp-mdpi")
    fun mediumAndLargeWidths() {
        assertWidths(medium = 480, large = 800, windowWidth = 1000)
    }

    @Test
    fun mediumAndLargeWidthsInNarrowWindow() {
        assertWidths(medium = 360, large = 360, windowWidth = 400)
    }

    @Test
    fun tallBodyStopsAtEightyPercent() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        show(footer = { FooterBox() })
        assertEquals(80.dp, dialog().top)
        assertEquals(720.dp, dialog().bottom)
        assertEquals(dialog().top + 24.dp, textBounds(TITLE).top)
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals(dialog().bottom - 24.dp, bounds(FOOTER).bottom)
        assertEquals("body ends above the footer", bounds(FOOTER).top - 16.dp, visibleBounds(BODY).bottom)
    }

    @Test
    fun fogAndDividerFollowScroll() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp).background(CONTENT)
        show()
        val x = centerX()
        // 본문 좌우 24dp 여백에서 본다. 가운데에서는 내용의 색이 구분선에 섞인다.
        val gutter = dialog().left.value.toInt() + 5
        val bodyTop = bounds(BODY).top.value.toInt()
        val bottom = dialog().bottom.value.toInt()
        val atTop = windowPixels()
        assertColor(FLOATING, atTop[x, bottom - 1])
        assertTrue("fades inside the band: ${atTop[x, bottom - 24]}", atTop[x, bottom - 24].green in 0.1f..0.9f)
        assertColor(CONTENT, atTop[x, bottom - 49])
        assertColor(FLOATING, atTop[gutter, bodyTop], tolerance = 0.01f)
        scrollBy(bodyScroll(), 100f)
        val scrolled = windowPixels()
        assertColor(LightPalette.staticBlackAlpha300.compositeOver(FLOATING), scrolled[gutter, bodyTop], tolerance = 0.01f)
        assertColor(FLOATING, scrolled[gutter, bodyTop + 1], tolerance = 0.01f)
        scrollToEnd(bodyScroll())
        assertEquals(dialog().bottom - 48.dp, bounds(BODY).bottom)
        assertColor(CONTENT, windowPixels()[x, bottom - 49])
    }

    @Test
    fun closeButtonTouchRowsUnderTitle() {
        show()
        assertCloseButtonTouchRows(first = 13, last = 64)
    }

    @Test
    fun closeButtonTouchRowsWithoutTitle() {
        title = null
        show()
        assertCloseButtonTouchRows(first = 2, last = 49)
    }

    @Test
    fun bodyStartsBelowCloseButtonWithoutTitle() {
        title = null
        show()
        assertEquals(50.dp, bounds(BODY).top - dialog().top)
    }

    @Test
    fun bodyStartsAtTopWithoutHeader() {
        title = null
        showCloseButton = false
        show()
        assertEquals(0.dp, bounds(BODY).top - dialog().top)
    }

    @Test
    fun keyboardPushesDialogUpOnlyByOverlap() {
        show(footer = { FooterBox() }) {
            PushlogTextInput(rememberTextFieldState(), Modifier.fillMaxWidth().testTag(BODY), placeholder = "입력")
        }
        val before = dialog()
        val gap = (WINDOW_HEIGHT.dp - before.bottom).value.toInt()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, ime = gap)
        assertEquals("touching keyboard", before, dialog())
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, ime = gap + 100)
        val keyboardTop = (WINDOW_HEIGHT - gap - 100).dp
        assertEquals(keyboardTop, dialog().bottom)
        assertEquals("keeps its size", before.height, dialog().height)
        assertEquals("footer padding ends at the keyboard", keyboardTop - 24.dp, visibleBounds(FOOTER).bottom)
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals("input is not cut", bounds(BODY), visibleBounds(BODY))
        assertTrue("input above the footer", bounds(BODY).bottom <= bounds(FOOTER).top)
    }

    @Test
    fun lazyBodyOpensAndScrolls() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val list = rememberLazyListState()
                PushlogDialog(true, { reasons += it }, title = TITLE, bodyPadding = PaddingValues(0.dp), bodyScrollableState = list) {
                    LazyColumn(Modifier.testTag(LIST), list) { items(ITEMS) { Text("줄 $it", Modifier.fillMaxWidth().height(40.dp)) } }
                }
            }
        }
        composeRule.onNodeWithText("줄 0").assertIsDisplayed()
        composeRule.onNodeWithText("줄 ${ITEMS - 1}").assertDoesNotExist()
        repeat(SWIPES) { composeRule.onNodeWithTag(LIST).performTouchInput { swipeUp() } }
        val last = composeRule.onNodeWithText("줄 ${ITEMS - 1}")
        last.assertIsDisplayed()
        assertEquals("last row is not cut", last.getUnclippedBoundsInRoot(), last.getBoundsInRoot())
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-mdpi")
    fun doubledFontInShortWindowKeepsEveryPartReachable() {
        fontScale = 2f
        title = LONG_TITLE
        description = LONG_DESCRIPTION
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        show(footer = { PushlogActionButton("확인", { footerTaps++ }, Modifier.fillMaxWidth().testTag(FOOTER)) })
        listOf(LONG_TITLE, LONG_DESCRIPTION).forEach { assertEquals(it, 2, lineCount(it)) }
        assertEquals(288.dp, dialog().height)
        assertTrue("body ${visibleBounds(BODY)}", visibleBounds(BODY).height >= 48.dp)
        assertTrue("header starts cut off", textBounds(LONG_DESCRIPTION).bottom > visibleBounds(BODY).top)
        scrollToEnd(headerScroll())
        assertEquals("end of the description", visibleBounds(BODY).top - 16.dp, textBounds(LONG_DESCRIPTION).bottom)
        scrollToEnd(bodyScroll())
        assertTrue("end of the body", bounds(BODY).bottom <= bounds(FOOTER).top)
        val button = visibleBounds(FOOTER)
        assertEquals("button is not cut", bounds(FOOTER), button)
        tap(centerX(), ((button.top + button.bottom).value / 2).toInt())
        assertEquals(1, footerTaps)
    }

    /** 본문이 짧아도 너비가 줄지 않고 창 가운데에 놓인다. */
    private fun assertWidths(
        medium: Int,
        large: Int,
        windowWidth: Int,
    ) {
        show()
        listOf(PushlogDialogSize.MEDIUM to medium, PushlogDialogSize.LARGE to large).forEach { (nextSize, width) ->
            listOf(Modifier.size(10.dp), Modifier.width(2000.dp).height(10.dp)).forEach { body ->
                size = nextSize
                bodyModifier = body
                composeRule.waitForIdle()
                assertEquals("$nextSize", width.dp, dialog().width)
                assertEquals("$nextSize", ((windowWidth - width) / 2).dp, dialog().left)
            }
        }
    }

    /** 겉면의 위쪽 끝에서 [first]번째 줄부터 [last]번째 줄까지가 닫기 버튼이다. 가로로는 아이콘을 가운데에 둔 52dp다. */
    private fun assertCloseButtonTouchRows(
        first: Int,
        last: Int,
    ) {
        val top = dialog().top.value.toInt()
        // 아이콘 22dp는 위에서 28dp, 끝에서 24dp에 놓인다.
        val x = dialog().right.value.toInt() - 35
        val y = top + 39
        val inside = listOf(x to top + first, x to top + last, x - 26 to y, x + 25 to y)
        inside.forEachIndexed { index, (tapX, tapY) ->
            tap(tapX, tapY)
            assertEquals("tap $index", List(index + 1) { PushlogDismissReason.CLOSE_BUTTON }, reasons)
        }
        reasons.clear()
        listOf(x to top + first - 1, x to top + last + 1, x - 27 to y, x + 26 to y).forEach { (tapX, tapY) -> tap(tapX, tapY) }
        assertEquals("outside the touch area", emptyList<PushlogDismissReason>(), reasons)
    }

    /** `Dialog`는 inset이 바뀌기 전까지 내용을 창보다 1px 크게 잰다. 처음부터 0을 보내면 바뀐 것이 없어 다시 재지 않는다. */
    private fun show(
        footer: (@Composable ColumnScope.() -> Unit)? = null,
        content: @Composable ColumnScope.() -> Unit = { Box(bodyModifier.testTag(BODY)) },
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                PushlogTheme(darkTheme = false) {
                    PushlogDialog(
                        visible = true,
                        onDismissRequest = { reasons += it },
                        modifier = Modifier.testTag(DIALOG),
                        size = size,
                        title = title,
                        description = description,
                        contentDescription = "이름",
                        showCloseButton = showCloseButton,
                        footer = footer,
                        content = content,
                    )
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 24)
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
    }

    @Composable
    private fun FooterBox() = Box(Modifier.fillMaxWidth().height(FOOTER_HEIGHT.dp).testTag(FOOTER))

    private fun tap(
        x: Int,
        y: Int,
    ) {
        composeRule.onNode(isDialog()).performTouchInput { click(Offset(x.toFloat(), y.toFloat())) }
        composeRule.waitForIdle()
    }

    private fun scrollBy(
        matcher: SemanticsMatcher,
        y: Float,
    ) {
        composeRule.onNode(matcher).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y) }
        composeRule.waitForIdle()
    }

    private fun scrollToEnd(matcher: SemanticsMatcher) {
        val range = composeRule.onNode(matcher).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        scrollBy(matcher, range.maxValue())
    }

    private fun bodyScroll() = HasVerticalScroll and hasAnyDescendant(hasTestTag(BODY))

    private fun headerScroll() = HasVerticalScroll and hasAnyDescendant(isHeading())

    private fun dialog(): DpRect = bounds(DIALOG)

    private fun centerX(): Int = dialog().let { ((it.left + it.right).value / 2).toInt() }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    /** 스크롤 영역 밖으로 나간 부분을 뺀 자리. */
    private fun visibleBounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()

    private fun textBounds(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun lineCount(text: String): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().lineCount
    }

    private fun windowPixels(): PixelMap = composeRule.onNode(isDialog()).captureToImage().toPixelMap()

    private companion object {
        const val DIALOG = "dialog"
        const val BODY = "body"
        const val FOOTER = "footer"
        const val LIST = "list"
        const val WINDOW_HEIGHT = 800
        const val FOOTER_HEIGHT = 44
        const val ITEMS = 40
        const val SWIPES = 8
        const val TITLE = "제목"

        // 글자 200%, 너비 480dp에서 두 줄씩이다.
        val LONG_TITLE = "긴 제목 ".repeat(5).trim()
        val LONG_DESCRIPTION = "긴 설명 ".repeat(6).trim()
        val HasVerticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        val FLOATING = LightPalette.gray00
        val CONTENT = Color.Red
    }
}
