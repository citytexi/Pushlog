package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.test.assertIsNotDisplayed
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.overlay.CountingTracer
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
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
class PushlogPopoverLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val reasons = mutableListOf<PushlogDismissReason>()
    private var title by mutableStateOf<String?>(TITLE)
    private var description by mutableStateOf<String?>(null)
    private var showCloseButton by mutableStateOf(true)
    private var showFooter by mutableStateOf(false)
    private var footerHeight by mutableStateOf(FOOTER_HEIGHT)
    private var fontScale by mutableStateOf(1f)
    private var anchorTop by mutableStateOf(20)
    private var anchorHeight by mutableStateOf(ANCHOR_SIZE)
    private var bodyCompositions = 0
    private var bodyModifier by mutableStateOf(Modifier.fillMaxWidth().height(100.dp))

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun widthStaysBetweenSeedLimits() {
        bodyModifier = Modifier.size(10.dp)
        show()
        assertEquals("short content", 320.dp, popover().width)
        bodyModifier = Modifier.fillMaxWidth().height(10.dp)
        composeRule.waitForIdle()
        assertEquals("filling content", 480.dp, popover().width)
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-mdpi")
    fun narrowWindowShrinksWidth() {
        show()
        assertEquals(288.dp, popover().width)
        assertEquals(16.dp, popover().left)
    }

    @Test
    @Config(qualifiers = "w400dp-h1600dp-mdpi")
    fun tallContentStopsAtSeedMaxHeight() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        showFooter = true
        show()
        assertEquals(600.dp, popover().height)
        assertEquals("gutter", (20 + ANCHOR_SIZE + 8).dp, popover().top)
        assertEquals(popover().top + 24.dp, textBounds(TITLE).top)
        assertEquals(FOOTER_HEIGHT.dp, bounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
        assertEquals("body ends above the footer", bounds(FOOTER).top - 16.dp, visibleBounds(BODY).bottom)
    }

    @Test
    fun closeButtonDrawsSeedSize() {
        show()
        val (x, y) = closeCenter()
        val pixels = windowPixels()
        // X의 네 팔은 가운데에서 8dp 남짓까지다. 아이콘이 22dp보다 크거나 작으면 어느 한쪽이 어긋난다.
        assertColor(LightPalette.gray700, pixels[x, y])
        DIAGONALS.forEach { (dx, dy) ->
            assertTrue("arm $dx $dy", pixels[x + dx * 7, y + dy * 7].green < 0.7f)
            assertColor(FLOATING, pixels[x + dx * 10, y + dy * 10])
        }
    }

    @Test
    fun closeButtonTouchAreaIsCentredOnIconUnderTitle() {
        show()
        assertCloseButtonTouchRows(first = 12, last = 63)
    }

    // 본문이 아이콘 바로 아래에서 시작한다. 본문 끝 쪽의 첫 줄을 누르다 popover가 닫히면 입력하던 것을 잃는다.
    @Test
    fun closeButtonTouchAreaEndsAboveBodyWithoutTitle() {
        title = null
        show()
        assertCloseButtonTouchRows(first = 1, last = 48)
        assertEquals(49.dp, bounds(BODY).top - popover().top)
    }

    /** 겉면의 위쪽 끝에서 [first]번째 줄부터 [last]번째 줄까지가 닫기 버튼이다. 가로로는 아이콘을 가운데에 둔 52dp다. */
    private fun assertCloseButtonTouchRows(
        first: Int,
        last: Int,
    ) {
        val (x, y) = closeCenter()
        val top = popover().top.value.toInt()
        val inside = listOf(x to top + first, x to top + last, x - 26 to y, x + 25 to y)
        inside.forEachIndexed { index, (tapX, tapY) ->
            tap(tapX, tapY)
            assertEquals("tap $index", List(index + 1) { PushlogDismissReason.CLOSE_BUTTON }, reasons)
        }
        reasons.clear()
        listOf(x to top + first - 1, x to top + last + 1, x - 27 to y, x + 26 to y).forEach { (tapX, tapY) -> tap(tapX, tapY) }
        assertEquals("outside the touch area", emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun closeButtonPressedBackgroundKeepsSeedSize() {
        show()
        val (x, y) = closeCenter()
        EDGES.forEach { (dx, dy) -> assertColor(FLOATING, windowPixels()[x + dx * 23, y + dy * 23], tolerance = 0.01f) }
        composeRule.onNode(isDialog()).performTouchInput { down(Offset(x.toFloat(), y.toFloat())) }
        composeRule.waitForIdle()
        val pixels = windowPixels()
        val pressed = LightPalette.staticBlackAlpha100.compositeOver(FLOATING)
        EDGES.forEach { (dx, dy) ->
            assertColor(pressed, pixels[x + dx * 23, y + dy * 23], tolerance = 0.01f)
            assertColor(FLOATING, pixels[x + dx * 28, y + dy * 28], tolerance = 0.01f)
        }
        composeRule.onNode(isDialog()).performTouchInput { up() }
    }

    @Test
    fun headerAvoidsCloseButton() {
        title = LONG_TITLE
        description = LONG_DESCRIPTION
        show()
        listOf(LONG_TITLE, LONG_DESCRIPTION).forEach {
            assertEquals(24.dp, textBounds(it).left - popover().left)
            assertEquals(52.dp, popover().right - textBounds(it).right)
        }
        assertEquals("between title and description", 6.dp, textBounds(LONG_DESCRIPTION).top - textBounds(LONG_TITLE).bottom)
        assertEquals("header bottom", 16.dp, bounds(BODY).top - textBounds(LONG_DESCRIPTION).bottom)
        showCloseButton = false
        composeRule.waitForIdle()
        listOf(LONG_TITLE, LONG_DESCRIPTION).forEach { assertEquals(24.dp, popover().right - textBounds(it).right) }
    }

    @Test
    fun bodyStartsBelowCloseButtonWithoutTitle() {
        title = null
        show()
        assertEquals(49.dp, bounds(BODY).top - popover().top)
        showCloseButton = false
        composeRule.waitForIdle()
        assertEquals(0.dp, bounds(BODY).top - popover().top)
    }

    @Test
    fun fogBandMatchesOverflow() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp).background(CONTENT)
        show()
        val x = centerX()
        val bottom = popover().bottom.value.toInt()
        val pixels = windowPixels()
        assertColor(FLOATING, pixels[x, bottom - 1])
        assertTrue("fades inside the band: ${pixels[x, bottom - 24]}", pixels[x, bottom - 24].green in 0.1f..0.9f)
        assertColor(CONTENT, pixels[x, bottom - 49])
        scrollToEnd()
        assertEquals(popover().bottom - 48.dp, bounds(BODY).bottom)
        assertColor(CONTENT, windowPixels()[x, bottom - 49])
    }

    @Test
    fun dividerAppearsUnderHeaderWhenScrolled() {
        bodyModifier = Modifier.width(10.dp).height(2000.dp)
        show()
        val y = bounds(BODY).top.value.toInt()
        val columns = listOf(popover().left.value.toInt(), centerX(), popover().right.value.toInt() - 1)
        columns.forEach { assertColor(FLOATING, windowPixels()[it, y], tolerance = 0.01f) }
        scrollBy(100f)
        val divider = LightPalette.staticBlackAlpha300.compositeOver(FLOATING)
        columns.forEach {
            assertColor(divider, windowPixels()[it, y], tolerance = 0.01f)
            assertColor(FLOATING, windowPixels()[it, y + 1], tolerance = 0.01f)
        }
    }

    @Test
    fun dividerNeedsHeader() {
        bodyModifier = Modifier.width(10.dp).height(2000.dp)
        title = null
        show()
        scrollBy(100f)
        val x = centerX()
        val top = popover().top.value.toInt()
        val divider = LightPalette.staticBlackAlpha300.compositeOver(FLOATING)
        assertColor(divider, windowPixels()[x, top + 49], tolerance = 0.01f)
        showCloseButton = false
        composeRule.waitForIdle()
        val pixels = windowPixels()
        listOf(0, 1, 49).forEach { assertColor(FLOATING, pixels[x, top + it], tolerance = 0.01f) }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-mdpi")
    fun shortWindowKeepsBodyVisible() {
        anchorTop = 160
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        showFooter = true
        show()
        val popover = popover()
        assertTrue("$popover", popover.top >= 16.dp && popover.bottom <= (360 - 16).dp)
        assertTrue("$popover", popover.left >= 16.dp && popover.right <= (800 - 16).dp)
        assertEquals(popover.top + 24.dp, textBounds(TITLE).top)
        assertTrue("body ${visibleBounds(BODY)}", visibleBounds(BODY).height >= 48.dp)
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals(popover.bottom - 24.dp, bounds(FOOTER).bottom)
    }

    @Test
    fun doubledFontKeepsHeaderAndFooter() {
        title = LONG_TITLE
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        showFooter = true
        show()
        val normalHeight = textBounds(LONG_TITLE).height
        fontScale = 2f
        composeRule.waitForIdle()
        val title = textBounds(LONG_TITLE)
        assertTrue("font grew from $normalHeight to ${title.height}", title.height > normalHeight * 1.5f)
        assertTrue("$title", title.right.value <= closeCenter().first - 11)
        assertTrue("body ${visibleBounds(BODY)}", visibleBounds(BODY).top >= title.bottom && visibleBounds(BODY).height > 0.dp)
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
    }

    // 앵커가 화면을 거의 채워 양쪽이 모두 좁다.
    @Test
    fun crampedHeightGrowsWithFontScale() {
        anchorTop = 40
        anchorHeight = 720
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        show()
        listOf(0.85f to 240, 1f to 240, 2f to 480).forEach { (scale, height) ->
            fontScale = scale
            composeRule.waitForIdle()
            assertEquals("font $scale", height.dp, popover().height)
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 400)
        assertEquals("capped by the boundary", (800 - 400 - 16 * 2).dp, popover().height)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-mdpi")
    fun doubledFontInShortWindowKeepsEveryPartReachable() {
        showSqueezedHeader()
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
        assertTrue("body ${visibleBounds(BODY)}", visibleBounds(BODY).height >= 48.dp)
        assertTrue("starts cut off", textBounds(LONG_DESCRIPTION).bottom > visibleBounds(BODY).top)
        scrollHeaderBy(headerScrollRange())
        assertEquals("end of the description", visibleBounds(BODY).top - 16.dp, textBounds(LONG_DESCRIPTION).bottom)
    }

    // 헤더 아래 여백이 16dp라, 14dp를 남기고 스크롤하면 설명의 마지막 줄이 띠 안에 들어온다.
    @Test
    @Config(qualifiers = "w800dp-h360dp-mdpi")
    fun headerFogFadesTextWhileHeaderCanScroll() {
        showSqueezedHeader()
        scrollHeaderBy(headerScrollRange() - 14f)
        val faded = darkestInLastLine()
        scrollHeaderBy(14f)
        val clear = darkestInLastLine()
        assertTrue("faded $faded, clear $clear", faded > clear + 0.2f)
    }

    @Test
    fun headerThatFitsDoesNotScroll() {
        title = LONG_TITLE
        description = LONG_DESCRIPTION
        showFooter = true
        show()
        assertEquals(0f, headerScrollRange())
        assertEquals(popover().top + 24.dp, textBounds(LONG_TITLE).top)
        assertEquals(textBounds(LONG_DESCRIPTION).bottom + 16.dp, bounds(BODY).top)
        assertEquals(100.dp, visibleBounds(BODY).height)
        assertEquals(bounds(BODY).bottom + 16.dp, bounds(FOOTER).top)
    }

    // 겉면 높이의 한도 600dp에 헤더 67dp, 푸터 여백 40dp, 본문 20dp가 꼭 들어간다.
    @Test
    @Config(qualifiers = "w400dp-h1600dp-mdpi")
    fun shortBodyLeavesItsUnusedRoomToHeader() {
        bodyModifier = Modifier.fillMaxWidth().height(20.dp)
        footerHeight = 600 - 67 - 40 - 20
        showFooter = true
        show()
        assertEquals(600.dp, popover().height)
        assertEquals(20.dp, visibleBounds(BODY).height)
        assertEquals("header keeps its natural height", 67.dp, bounds(BODY).top - popover().top)
        assertEquals(0f, headerScrollRange())
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun keyboardInShortWindowKeepsHeaderAndBodyBeforeFooter() {
        footerHeight = 40
        showInShortWindow()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0, ime = 200)
        assertEquals("body", 48.dp, visibleBounds(BODY).height)
        assertEquals("header", 56.dp, visibleBounds(BODY).top - popover().top)
        assertTrue("${popover()}", popover().top >= (24 + 16).dp && popover().bottom <= (360 - 200 - 16).dp)
        assertTrue("${visibleBounds(BODY)}", visibleBounds(BODY).bottom <= popover().bottom)
        composeRule.onNodeWithTag(FOOTER).assertIsNotDisplayed()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0)
        assertEquals("footer returns", footerHeight.dp, visibleBounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
    }

    // 겉면 104dp에서 본문이 56dp까지 올라와 위쪽 8dp는 닫기 버튼이 받는다. 나머지를 누르다 닫히면 입력하던 글자를 잃는다.
    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun closeButtonCoversOnlyTopOfBodyAboveKeyboard() {
        showInShortWindow()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0, ime = 200)
        val body = visibleBounds(BODY)
        assertEquals(56.dp, body.top - popover().top)
        val x = closeCenter().first
        tap(x, body.top.value.toInt() + 8)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        tap(x, body.top.value.toInt() + 7)
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    // 겉면 154dp에 헤더 67dp와 본문 48dp가 먼저 놓이고 푸터에는 위 여백 16dp를 뺀 23dp가 보인다.
    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerShowsPartlyAboveKeyboard() {
        showInShortWindow()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0, ime = 150)
        assertEquals(154.dp, popover().height)
        assertEquals(67.dp, bounds(BODY).top - popover().top)
        assertEquals(48.dp, visibleBounds(BODY).height)
        assertEquals(23.dp, visibleBounds(FOOTER).height)
        assertEquals("footer keeps its height", FOOTER_HEIGHT.dp, bounds(FOOTER).height)
        assertEquals("footer follows the body", bounds(BODY).bottom + 16.dp, bounds(FOOTER).top)
    }

    @Test
    fun longBodyStillYieldsToFooterAboveKeyboard() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        showFooter = true
        show()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, ime = 300)
        assertEquals(FOOTER_HEIGHT.dp, visibleBounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
    }

    // 겉면 180dp에서 푸터가 160dp를 먼저 받아 본문에는 20dp만 남는다.
    @Test
    @Config(qualifiers = "w640dp-h212dp-mdpi")
    fun footerKeepsItsPlaceWithoutKeyboard() {
        footerHeight = 120
        showInShortWindow(anchorTop = 80)
        assertEquals(180.dp, popover().height)
        assertEquals(120.dp, visibleBounds(FOOTER).height)
        assertEquals(popover().bottom - 24.dp, bounds(FOOTER).bottom)
        assertEquals(20.dp, visibleBounds(BODY).height)
    }

    @Test
    fun keyboardDoesNotChangeLayoutThatFits() {
        showFooter = true
        show()
        val before = listOf(BODY, FOOTER).map { bounds(it).top - popover().top } + popover().height
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, ime = 200)
        assertEquals(before, listOf(BODY, FOOTER).map { bounds(it).top - popover().top } + popover().height)
        assertEquals(0f, headerScrollRange())
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun keyboardDoesNotRecompose() {
        showInShortWindow()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0)
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 제목과 본문을 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            bodyCompositions = 0
            title = LONG_TITLE
            bodyModifier = Modifier.fillMaxWidth().height(50.dp)
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $bodyCompositions", bodyCompositions > 0)
            tracer.compositions = 0
            bodyCompositions = 0
            listOf(120, 160, 200).forEach { ime ->
                composeRule.dispatchInsets(statusBar = 24, navigationBar = 0, ime = ime)
                assertEquals("ime $ime reached the popover", (360 - ime - 16).dp, popover().bottom)
            }
            composeRule.dispatchInsets(statusBar = 24, navigationBar = 0)
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("content compositions", 0, bodyCompositions)
    }

    @Test
    fun visibleFromFirstCompositionOpensAtAnchorWithoutMotion() {
        anchorTop = 300
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Page() }
        composeRule.waitForIdle()
        repeat(ENTER_FRAMES) { frame ->
            assertEquals("frame $frame", (300 + ANCHOR_SIZE + 8).dp, popover().top)
            assertEquals("frame $frame", (400 - 16 * 2).dp, popover().width)
            assertColor(FLOATING, windowPixels()[centerX(), popover().top.value.toInt() + 5], tolerance = 0.01f)
            composeRule.mainClock.advanceTimeByFrame()
        }
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun scrollingBodyDoesNotRecompose() {
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        show()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 구분선이 나타날 때는 센다. 0이면 아래 단언이 의미 없이 통과한다.
            scrollBy(50f)
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            tracer.compositions = 0
            repeat(5) {
                val before = bounds(BODY).top
                scrollBy(50f)
                assertEquals("scroll $it moved the body", before - 50.dp, bounds(BODY).top)
            }
            assertEquals(0, tracer.compositions)
        } finally {
            Composer.setTracer(null)
        }
    }

    /** `Dialog`는 inset을 받기 전까지 내용을 창보다 1px 크게 잰다. */
    private fun show() {
        composeRule.setContent { Page() }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
    }

    @Composable
    private fun Page() {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(y = anchorTop.dp).fillMaxWidth().height(anchorHeight.dp)) {
                        PushlogPopover(
                            visible = true,
                            onDismissRequest = { reasons += it },
                            modifier = Modifier.testTag(POPOVER),
                            title = title,
                            description = description,
                            contentDescription = "이름",
                            showCloseButton = showCloseButton,
                            footer = if (showFooter) ({ Box(Modifier.fillMaxWidth().height(footerHeight.dp).testTag(FOOTER)) }) else null,
                        ) {
                            SideEffect { bodyCompositions++ }
                            Box(bodyModifier.testTag(BODY))
                        }
                    }
                }
            }
        }
    }

    private fun closeCenter(): Pair<Int, Int> = popover().let { (it.right.value.toInt() - 35) to (it.top.value.toInt() + 38) }

    private fun tap(
        x: Int,
        y: Int,
    ) {
        composeRule.onNode(isDialog()).performTouchInput { click(Offset(x.toFloat(), y.toFloat())) }
        composeRule.waitForIdle()
    }

    private fun scrollBy(y: Float) {
        composeRule.onNode(bodyScroll()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y) }
        composeRule.waitForIdle()
    }

    private fun showSqueezedHeader() {
        anchorTop = 160
        fontScale = 2f
        title = LONG_TITLE
        description = LONG_DESCRIPTION
        bodyModifier = Modifier.fillMaxWidth().height(2000.dp)
        showFooter = true
        show()
    }

    /** 푸터와 48dp 본문을 화면 가운데 앵커에서 연다. */
    private fun showInShortWindow(anchorTop: Int = 160) {
        this.anchorTop = anchorTop
        bodyModifier = Modifier.fillMaxWidth().height(48.dp)
        showFooter = true
        show()
    }

    private fun scrollHeaderBy(y: Float) {
        composeRule.onNode(headerScroll()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, y) }
        composeRule.waitForIdle()
    }

    /** 설명 마지막 줄의 글자 아래쪽에서 가장 어두운 픽셀의 밝기. */
    private fun darkestInLastLine(): Float {
        val text = textBounds(LONG_DESCRIPTION)
        val bottom = text.bottom.value.toInt()
        val pixels = windowPixels()
        return (bottom - 12..bottom - 4).minOf { y -> (text.left.value.toInt()..text.right.value.toInt()).minOf { pixels[it, y].green } }
    }

    private fun scrollToEnd() {
        val range = composeRule.onNode(bodyScroll()).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        scrollBy(range.maxValue())
    }

    private fun headerScrollRange(): Float =
        composeRule
            .onNode(headerScroll())
            .fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
            .maxValue()

    private fun bodyScroll() = HasVerticalScroll and hasAnyDescendant(hasTestTag(BODY))

    private fun headerScroll() = HasVerticalScroll and hasAnyDescendant(isHeading())

    private fun popover(): DpRect = bounds(POPOVER)

    private fun centerX(): Int = popover().let { ((it.left + it.right).value / 2).toInt() }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    /** 스크롤 영역 밖으로 나간 부분을 뺀 자리. */
    private fun visibleBounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()

    private fun textBounds(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun windowPixels(): PixelMap = composeRule.onNode(isDialog()).captureToImage().toPixelMap()

    private companion object {
        const val POPOVER = "popover"
        const val BODY = "body"
        const val FOOTER = "footer"
        const val FOOTER_HEIGHT = 44
        const val ANCHOR_SIZE = 40
        const val ENTER_FRAMES = 12
        const val TITLE = "제목"
        val LONG_TITLE = "긴 제목 ".repeat(12).trim()
        val LONG_DESCRIPTION = "긴 설명 ".repeat(20).trim()
        val HasVerticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        val EDGES = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)
        val DIAGONALS = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
        val FLOATING = LightPalette.gray00
        val CONTENT = Color.Red
    }
}
