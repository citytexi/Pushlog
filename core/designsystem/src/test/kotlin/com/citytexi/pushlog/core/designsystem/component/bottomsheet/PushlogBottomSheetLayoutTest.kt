package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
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
class PushlogBottomSheetLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val reasons = mutableListOf<PushlogDismissReason>()
    private var visible by mutableStateOf(true)

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun wideWindowCapsWidthAndCenters() {
        setSheet()
        val sheet = bounds(SHEET)
        assertEquals(480.dp, sheet.width)
        assertEquals(sheet.left, window().right - sheet.right)
    }

    @Test
    fun tallContentStopsAtNinetyPercent() {
        setSheet(bodyHeight = 2000)
        // Dialog는 inset을 받기 전까지 내용을 창보다 1px 크게 잰다.
        dispatchInsets(statusBar = 24, navigationBar = 0)
        val sheet = bounds(SHEET)
        assertEquals(720.dp, sheet.height)
        assertEquals(800.dp, sheet.bottom)
        assertTrue(textBounds(TITLE).top >= sheet.top)
        assertEquals(FOOTER_HEIGHT.dp, bounds(FOOTER).height)
        assertEquals(sheet.bottom - 16.dp, bounds(FOOTER).bottom)
    }

    @Test
    fun closeButtonDrawsAndTouchesSeedSizes() {
        setSheet()
        val sheet = bounds(SHEET)
        val pixels = windowPixels()
        val centerX = sheet.right.value.toInt() - 16 - 14
        val centerY = sheet.top.value.toInt() + 24 + 14
        val circle = LightPalette.gray200
        val sheetColor = LightPalette.gray00
        // 원의 네 끝 바로 안쪽은 버튼 색이고 바로 바깥쪽은 시트 색이다.
        EDGES.forEach { (dx, dy) ->
            assertColor(circle, pixels[centerX + dx * 12, centerY + dy * 12])
            assertColor(sheetColor, pixels[centerX + dx * 16, centerY + dy * 16])
        }
        EDGES.forEachIndexed { index, (dx, dy) ->
            composeRule.onNode(isDialog()).performTouchInput { click(Offset(centerX + dx * 21f, centerY + dy * 21f)) }
            composeRule.waitForIdle()
            assertEquals("tap $index", List(index + 1) { PushlogDismissReason.CLOSE_BUTTON }, reasons)
        }
    }

    @Test
    fun titleAvoidsCloseButton() {
        assertTitleMargins(PushlogBottomSheetHeaderAlign.LEFT, showCloseButton = true, left = 16, right = 56)
    }

    @Test
    fun titleFillsWidthWithoutCloseButton() {
        assertTitleMargins(PushlogBottomSheetHeaderAlign.LEFT, showCloseButton = false, left = 16, right = 16)
    }

    @Test
    fun centeredTitleKeepsMarginsEven() {
        assertTitleMargins(PushlogBottomSheetHeaderAlign.CENTER, showCloseButton = true, left = 56, right = 56)
    }

    @Test
    fun handleTouchAreaAboveSheetIsNotOutside() {
        setSheet(showHandle = true)
        val sheet = bounds(SHEET)
        val handleCenter = sheet.left.value + sheet.width.value / 2
        val window = composeRule.onNode(isDialog())
        window.performTouchInput { click(Offset(handleCenter, sheet.top.value - 10f)) }
        composeRule.waitForIdle()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        // 손잡이 자리를 벗어난 같은 높이는 바깥이다.
        window.performTouchInput { click(Offset(handleCenter + 60f, sheet.top.value - 10f)) }
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun handleDrawsSeedSizeAndPressedColor() {
        setSheet(showHandle = true)
        val sheet = bounds(SHEET)
        val top = sheet.top.value.toInt()
        val x = (sheet.left.value + sheet.width.value / 2).toInt()
        val pixels = windowPixels()
        assertColor(LightPalette.gray00, pixels[x, top + 4])
        assertColor(LightPalette.gray400, pixels[x, top + 7])
        assertColor(LightPalette.gray400, pixels[x - 16, top + 8])
        assertColor(LightPalette.gray400, pixels[x + 15, top + 8])
        assertColor(LightPalette.gray00, pixels[x - 20, top + 8])
        assertColor(LightPalette.gray00, pixels[x, top + 11])
        val window = composeRule.onNode(isDialog())
        window.performTouchInput { down(Offset(x.toFloat(), top + 8f)) }
        composeRule.waitForIdle()
        assertColor(LightPalette.gray500, windowPixels()[x, top + 8], tolerance = 0.01f)
        window.performTouchInput { up() }
        composeRule.waitForIdle()
        assertColor(LightPalette.gray400, windowPixels()[x, top + 8], tolerance = 0.01f)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerStaysAboveKeyboardWhenItFits() {
        setSheet(bodyHeight = 2000)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 150)
        assertEquals(24.dp, bounds(SHEET).top)
        assertTrue(textBounds(TITLE).top >= 24.dp)
        assertEquals(FOOTER_HEIGHT.dp, bounds(FOOTER).height)
        assertEquals((360 - 150 - 16).dp, bounds(FOOTER).bottom)
        assertTrue("body ${visibleBounds(BODY)}", visibleBounds(BODY).height > 48.dp)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerSlidesBehindKeyboardWhenItDoesNotFit() {
        setSheet(bodyHeight = 2000)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertEquals(24.dp, bounds(SHEET).top)
        assertTrue(textBounds(TITLE).top >= 24.dp)
        assertBodyAboveKeyboard(bodyHeight = 48)
        assertFooterFollowsBody()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun bodyShorterThanMinimumKeepsItsHeight() {
        setSheet(bodyHeight = 30)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertEquals(24.dp, bounds(SHEET).top)
        assertBodyAboveKeyboard(bodyHeight = 30)
        assertFooterFollowsBody()
    }

    // 헤더 70dp, 푸터 여백 28dp. 키보드가 있을 때 시트 336dp에서 내비게이션 바 48dp를 뺀 288dp를 나눈다. 키보드 위에 남는 높이는 136dp다.
    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerTallerThanSpaceAboveKeyboardKeepsItsHeight() {
        setSheet(bodyHeight = 2000, footerHeight = 140)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertBodyAboveKeyboard(bodyHeight = 48)
        assertFooterFollowsBody(height = 140)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerSlidesNoFurtherThanKeyboardAdds() {
        setSheet(bodyHeight = 2000, footerHeight = 180)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertBodyAboveKeyboard(bodyHeight = 10)
        assertFooterFollowsBody(height = 180)
        assertEquals(FOOTER_BOTTOM_WITHOUT_KEYBOARD, bounds(FOOTER).bottom)
    }

    // 키보드가 없으면 시트 324dp에서 내비게이션 바 48dp를 뺀 276dp를 나눈다.
    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun bodyShrinksUnderMinimumWithoutKeyboard() {
        setSheet(bodyHeight = 2000, footerHeight = 150)
        dispatchInsets(statusBar = 24, navigationBar = 48)
        assertFooterAboveNavigationBar(height = 150, bodyHeight = 28)
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        dispatchInsets(statusBar = 24, navigationBar = 48)
        assertFooterAboveNavigationBar(height = 150, bodyHeight = 28)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun footerFillingHeightStaysAboveNavigationBar() {
        setSheet(bodyHeight = 2000, footerModifier = Modifier.fillMaxHeight())
        dispatchInsets(statusBar = 24, navigationBar = 48)
        assertFooterAboveNavigationBar(height = 178, bodyHeight = 0)
    }

    @Test
    fun callerImePaddingIsNotAddedTwice() {
        setSheet(sheetModifier = Modifier.imePadding())
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertEquals((800 - 200 - 16).dp, bounds(FOOTER).bottom)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun lazyBodyKeepsMinimumHeight() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val list = rememberLazyListState()
                PushlogBottomSheet(
                    visible = true,
                    onDismissRequest = {},
                    modifier = Modifier.testTag(SHEET),
                    title = TITLE,
                    bodyScrollableState = list,
                    footer = { Block(FOOTER, FOOTER_HEIGHT) },
                ) { LazyColumn(Modifier.testTag(BODY), list) { items(100) { Block("row$it", 40) } } }
            }
        }
        dispatchInsets(statusBar = 24, navigationBar = 48, ime = 200)
        assertBodyAboveKeyboard(bodyHeight = 48)
        assertFooterFollowsBody()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun focusedFieldStaysVisibleInSqueezedBody() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(true, {}, title = TITLE, footer = { Block(FOOTER, FOOTER_HEIGHT) }) {
                    Block(BODY, 100)
                    BasicTextField(remember { TextFieldState("a") }, Modifier.fillMaxWidth().height(40.dp).testTag(FIELD))
                    Block("rest", 100)
                }
            }
        }
        dispatchInsets(statusBar = 24, navigationBar = 48)
        composeRule.onNodeWithTag(FIELD).requestFocus()
        composeRule.waitForIdle()
        listOf(60, 120, 180, 200).forEach { dispatchInsets(statusBar = 24, navigationBar = 48, ime = it) }
        val field = visibleBounds(FIELD)
        assertEquals("$field", 40.dp, field.height)
        assertTrue("$field", field.bottom <= 160.dp)
    }

    @Test
    fun navigationBarInsetPadsContentOnly() {
        setSheet()
        dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals(800.dp, bounds(SHEET).bottom)
        assertEquals((800 - 48 - 16).dp, bounds(FOOTER).bottom)
        assertColor(LightPalette.gray00, windowPixels()[200, 799])
    }

    @Test
    fun sideInsetsKeepSheetInSafeArea() {
        setSheet()
        dispatchInsets(statusBar = 24, navigationBar = 0, cutoutLeft = 40)
        assertEquals(40.dp, bounds(SHEET).left)
        assertEquals(400.dp, bounds(SHEET).right)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun sideNavigationBarDoesNotPadContentAgain() {
        setSheet()
        dispatchInsets(statusBar = 24, navigationBar = 0, navigationBarLeft = 48)
        val sheet = bounds(SHEET)
        assertEquals(48.dp + (640 - 48 - 480).dp / 2, sheet.left)
        assertEquals(16.dp, bounds(FOOTER).left - sheet.left)
        assertEquals(16.dp, sheet.right - bounds(FOOTER).right)
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-mdpi")
    fun bodyWithSafeDrawingPaddingIsNotPaddedAgain() {
        setSheet(bodyModifier = Modifier.safeDrawingPadding())
        dispatchInsets(statusBar = 24, navigationBar = 0, navigationBarLeft = 48, cutoutLeft = 40)
        val sheet = bounds(SHEET)
        assertEquals(16.dp, bounds(BODY).left - sheet.left)
        assertEquals(16.dp, sheet.right - bounds(BODY).right)
        assertEquals("gap below the header", 16.dp, bounds(BODY).top - textBounds(TITLE).bottom)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun keyboardMovesSheetWithoutRecomposition() {
        var title by mutableStateOf(TITLE)
        var contentCompositions = 0
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(true, {}, title = title, footer = { Block(FOOTER, FOOTER_HEIGHT) }) {
                    SideEffect { contentCompositions++ }
                    Block(title, 100)
                }
            }
        }
        dispatchInsets(statusBar = 24, navigationBar = 48)
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 제목을 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            contentCompositions = 0
            title = LONG_TITLE
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $contentCompositions", contentCompositions > 0)
            tracer.compositions = 0
            contentCompositions = 0
            listOf(80, 160, 240, 120).forEach { ime ->
                dispatchInsets(statusBar = 24, navigationBar = 48, ime = ime)
                assertEquals("ime $ime reached the sheet", (800 - ime - 16).dp, bounds(FOOTER).bottom)
            }
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("content compositions", 0, contentCompositions)
    }

    @Test
    fun sheetRisesFromBelowWindow() {
        composeRule.mainClock.autoAdvance = false
        setSheet(visible = false)
        composeRule.runOnUiThread {
            visible = true
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        dispatchInsets(statusBar = 24, navigationBar = 48)
        val tops =
            List(ENTER_FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                bounds(SHEET).top
            }
        assertEquals(800.dp, tops.first())
        assertEquals(tops.sortedDescending(), tops)
        assertEquals(800.dp - bounds(SHEET).height, tops.last())
        assertTrue("moves through the middle: $tops", tops.distinct().size > 5)
    }

    @Test
    fun screenReaderSeesWholeTouchAreas() {
        setSheet(showHandle = true)
        val sheet = bounds(SHEET)
        val close = composeRule.onNodeWithContentDescription("닫기").getUnclippedBoundsInRoot()
        assertEquals(DpRect(sheet.right - 52.dp, sheet.top + 16.dp, sheet.right - 8.dp, sheet.top + 60.dp), close)
        val handle = composeRule.onNodeWithContentDescription("시트 손잡이").getUnclippedBoundsInRoot()
        assertEquals(DpRect(178.dp, sheet.top - 14.dp, 222.dp, sheet.top + 30.dp), handle)
    }

    private fun assertTitleMargins(
        align: PushlogBottomSheetHeaderAlign,
        showCloseButton: Boolean,
        left: Int,
        right: Int,
    ) {
        setSheet(title = LONG_TITLE, align = align, showCloseButton = showCloseButton)
        val sheet = bounds(SHEET)
        val title = textBounds(LONG_TITLE)
        assertEquals(left.dp, title.left - sheet.left)
        assertEquals(right.dp, sheet.right - title.right)
    }

    private fun setSheet(
        title: String = TITLE,
        bodyHeight: Int = 100,
        align: PushlogBottomSheetHeaderAlign = PushlogBottomSheetHeaderAlign.LEFT,
        showCloseButton: Boolean = true,
        showHandle: Boolean = false,
        visible: Boolean = true,
        bodyModifier: Modifier = Modifier,
        footerHeight: Int = FOOTER_HEIGHT,
        footerModifier: Modifier = Modifier.height(footerHeight.dp),
        sheetModifier: Modifier = Modifier,
    ) {
        this.visible = visible
        composeRule.setContent { Sheet(title, bodyHeight, align, showCloseButton, showHandle, bodyModifier, footerModifier, sheetModifier) }
    }

    @Composable
    private fun Sheet(
        title: String,
        bodyHeight: Int,
        align: PushlogBottomSheetHeaderAlign,
        showCloseButton: Boolean,
        showHandle: Boolean,
        bodyModifier: Modifier,
        footerModifier: Modifier,
        sheetModifier: Modifier,
    ) {
        PushlogTheme(darkTheme = false) {
            PushlogBottomSheet(
                visible = visible,
                onDismissRequest = { reasons += it },
                modifier = sheetModifier.testTag(SHEET),
                title = title,
                headerAlign = align,
                showHandle = showHandle,
                showCloseButton = showCloseButton,
                footer = { Box(footerModifier.fillMaxWidth().testTag(FOOTER)) },
            ) { Block(BODY, bodyHeight, bodyModifier) }
        }
    }

    @Composable
    private fun Block(
        tag: String,
        height: Int,
        modifier: Modifier = Modifier,
    ) = Box(modifier.fillMaxWidth().height(height.dp).testTag(tag))

    private fun dispatchInsets(
        statusBar: Int,
        navigationBar: Int,
        ime: Int = 0,
        cutoutLeft: Int = 0,
        navigationBarLeft: Int = 0,
    ) {
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(navigationBarLeft, 0, 0, navigationBar))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutoutLeft, 0, 0, 0))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, ime))
                .setVisible(WindowInsetsCompat.Type.ime(), ime > 0)
                .build()
        composeRule.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(checkNotNull(latestDialog().window).decorView, insets) }
        composeRule.waitForIdle()
    }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    /** 스크롤 영역 밖으로 나간 부분을 뺀 자리. */
    private fun visibleBounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()

    private fun assertBodyAboveKeyboard(bodyHeight: Int) {
        val body = visibleBounds(BODY)
        assertEquals("$body", bodyHeight.dp, body.height)
        assertTrue("$body", body.bottom <= 160.dp)
    }

    private fun assertFooterFollowsBody(height: Int = FOOTER_HEIGHT) {
        val footer = bounds(FOOTER)
        assertEquals(height.dp, footer.height)
        assertEquals(visibleBounds(BODY).bottom + 12.dp, footer.top)
        assertTrue("behind the keyboard: $footer", footer.bottom > 160.dp)
    }

    private fun assertFooterAboveNavigationBar(
        height: Int,
        bodyHeight: Int,
    ) {
        val footer = bounds(FOOTER)
        assertEquals(FOOTER_BOTTOM_WITHOUT_KEYBOARD, footer.bottom)
        assertEquals(height.dp, footer.height)
        assertEquals(bodyHeight.dp, visibleBounds(BODY).height)
    }

    private fun textBounds(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun window(): DpRect = composeRule.onNode(isDialog()).getUnclippedBoundsInRoot()

    private fun windowPixels(): PixelMap = composeRule.onNode(isDialog()).captureToImage().toPixelMap()

    private companion object {
        const val SHEET = "sheet"
        const val BODY = "body"
        const val FOOTER = "footer"
        const val FIELD = "field"
        const val FOOTER_HEIGHT = 36

        // 창 360dp에서 내비게이션 바 48dp와 푸터 아래 여백 16dp를 뺀 자리.
        val FOOTER_BOTTOM_WITHOUT_KEYBOARD = 296.dp
        const val ENTER_FRAMES = 30
        const val TITLE = "제목"
        val LONG_TITLE = "긴 제목 ".repeat(12).trim()
        val EDGES = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)
    }
}
