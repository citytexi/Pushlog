package com.citytexi.pushlog.core.designsystem.component.menusheet

import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.sheetWindow
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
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
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogMenuSheetLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** 닫기 요청의 이유와 누른 항목의 라벨을 온 순서대로 담는다. */
    private val calls = mutableListOf<Any>()

    @Test
    fun iconAnywhereAlignsAllToStart() {
        show(listOf("가"), listOf("나"), iconLabel = "나")
        val start = sheet().left.value + TEXT_START
        assertEquals("no icon", start, hugged("가").left.value, HALF_PIXEL)
        assertEquals("description", start, hugged("가 설명").left.value, HALF_PIXEL)
        assertEquals("after the icon", start + ICON_AND_GAP, hugged("나").left.value, HALF_PIXEL)
    }

    @Test
    fun iconAnywhereAlignsAllToStartInRtl() {
        show(listOf("가"), listOf("나"), iconLabel = "나", layoutDirection = LayoutDirection.Rtl)
        val start = sheet().right.value - TEXT_START
        assertEquals("no icon", start, hugged("가").right.value, HALF_PIXEL)
        assertEquals("description", start, hugged("가 설명").right.value, HALF_PIXEL)
        assertEquals("after the icon", start - ICON_AND_GAP, hugged("나").right.value, HALF_PIXEL)
    }

    @Test
    fun wrappedLinesAlignToStart() {
        show(listOf(LONG_LABEL), iconLabel = LONG_LABEL)
        val start = sheet().left.value + TEXT_START + ICON_AND_GAP
        listOf(LONG_LABEL, "$LONG_LABEL 설명").forEach { text ->
            wrappedLines(text).forEach { assertEquals("line $it", start, lineLeft(text, it), HALF_PIXEL) }
        }
    }

    @Test
    fun wrappedLinesAlignToStartInRtl() {
        show(listOf(LONG_LABEL), iconLabel = LONG_LABEL, layoutDirection = LayoutDirection.Rtl)
        val start = sheet().right.value - TEXT_START - ICON_AND_GAP
        listOf(LONG_LABEL, "$LONG_LABEL 설명").forEach { text ->
            wrappedLines(text).forEach { assertEquals("line $it", start, lineRight(text, it), HALF_PIXEL) }
        }
    }

    @Test
    fun noIconCentersAll() {
        show(listOf("가", "조금 더 긴 라벨"), listOf("나"))
        val center = (sheet().left + sheet().right).value / 2
        listOf("가", "가 설명", "조금 더 긴 라벨", "나").forEach {
            assertEquals(it, center, (hugged(it).left + hugged(it).right).value / 2, 1f)
        }
    }

    @Test
    fun emptyGroupLeavesNoGap() {
        show(emptyList(), listOf("가"), emptyList(), listOf("나"), emptyList(), title = null)
        assertEquals(24.dp, item("가").top - sheet().top)
        assertEquals(10.dp, item("나").top - item("가").bottom)
        assertEquals(16.dp, sheet().bottom - item("나").bottom)
    }

    @Test
    fun itemIsAtLeast52Dp() {
        show(listOf("가", "나"), describe = false)
        assertEquals(52.dp, item("가").height)
        assertEquals("the divider adds nothing", item("가").bottom, item("나").top)
        assertEquals(52.dp, item("나").height)
    }

    @Test
    fun groupsAreTenDpApart() {
        show(listOf("가", "나"), listOf("다"))
        assertEquals(item("가").bottom, item("나").top)
        assertEquals(10.dp, item("다").top - item("나").bottom)
        listOf("가", "다").forEach {
            assertEquals(16.dp, item(it).left - sheet().left)
            assertEquals(16.dp, sheet().right - item(it).right)
        }
    }

    @Test
    fun headerSpacingFollowsSeed() {
        show(listOf("가"), description = "시트 설명")
        val title = composeRule.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        val description = composeRule.onNodeWithText("시트 설명").getUnclippedBoundsInRoot()
        assertEquals(24.dp, title.top - sheet().top)
        assertEquals(4.dp, description.top - title.bottom)
        assertEquals(16.dp, item("가").top - description.bottom)
        val center = (sheet().left + sheet().right).value / 2
        listOf(TITLE, "시트 설명").forEach { assertEquals(it, center, (lineLeft(it) + lineRight(it)) / 2, 1f) }
    }

    @Test
    fun topEdgeOfFirstItemIsTappableWithoutTitle() {
        show(listOf("가"), title = null)
        val edge = item("가").top.value
        assertEquals(24f, edge - sheet().top.value)
        // 손잡이의 터치 영역 바로 아래다.
        tap(CENTER_X, edge + HALF_PIXEL)
        assertEquals(listOf<Any>("가"), calls)
        tap(CENTER_X, edge - HALF_PIXEL)
        assertEquals("the handle is above the item", listOf<Any>("가"), calls)
    }

    @Test
    fun handleTouchAreaStillReachesAboveSheet() {
        show(listOf("가"))
        val top = sheet().top
        val handle = composeRule.onNodeWithContentDescription("시트 손잡이").getUnclippedBoundsInRoot()
        assertEquals(DpRect(178.dp, top - 14.dp, 222.dp, top + 24.dp), handle)
        tap(CENTER_X, top.value - 10f)
        assertEquals(emptyList<Any>(), calls)
        tap(CENTER_X + 60f, top.value - 10f)
        assertEquals(listOf<Any>(PushlogDismissReason.OUTSIDE), calls)
    }

    @Test
    fun longLabelWrapsAndGrowsItem() {
        show(listOf(LONG_LABEL), iconLabel = LONG_LABEL, describe = false)
        val layout = textLayout(LONG_LABEL)
        assertTrue("wrapped into ${layout.lineCount} lines", layout.lineCount > 1)
        assertFalse(layout.hasVisualOverflow)
        assertEquals((layout.size.height + VERTICAL_PADDING).dp, item(LONG_LABEL).height)
        assertEquals("inside the padding", sheet().right.value - TEXT_START, textBounds(LONG_LABEL).right.value, HALF_PIXEL)
    }

    @Test
    @Config(qualifiers = "w400dp-h360dp-mdpi")
    fun longMenuInShortWindowReachesLastItem() {
        val labels = List(12) { "항목 ${it + 1}" }
        show(labels.take(4), labels.drop(4).take(4), labels.drop(8), fontScale = 2f)
        val last = composeRule.onNodeWithText(labels.last())
        last.assertIsNotDisplayed()
        repeat(SWIPES) {
            composeRule.sheetWindow().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.5f) }
            composeRule.waitForIdle()
        }
        assertEquals("not cut", item(labels.last()), last.getBoundsInRoot())
        assertEquals(16.dp, sheet().bottom - item(labels.last()).bottom)
        last.performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<Any>(labels.last()), calls)
    }

    @Test
    fun overflowingListShowsFog() {
        show(List(30) { "항목 ${it + 1}" })
        val pixels = composeRule.sheetWindow().captureToImage().toPixelMap()
        val listBottom = sheet().bottom.value.toInt() - 16
        // 항목의 왼쪽 여백이라 글자가 없다.
        val x = item("항목 1").left.value.toInt() + 4
        assertColor(LightPalette.gray200, pixels[x, listBottom - 40])
        assertColor(LightPalette.gray00, pixels[x, listBottom - 1])
    }

    @Test
    fun closeButtonFillsWidth() {
        show(listOf("가"), showCloseButton = true)
        val close = item("닫기")
        assertEquals(16.dp, close.left - sheet().left)
        assertEquals(16.dp, sheet().right - close.right)
        assertEquals(10.dp, close.top - item("가").bottom)
        assertEquals(16.dp, sheet().bottom - close.bottom)
    }

    /** 그룹마다 라벨 목록 하나를 준다. [describe]면 라벨 뒤에 " 설명"을 붙인 설명도 넣는다. */
    private fun show(
        vararg labels: List<String>,
        iconLabel: String? = null,
        describe: Boolean = true,
        title: String? = TITLE,
        description: String? = null,
        showCloseButton: Boolean = false,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        if (layoutDirection == LayoutDirection.Rtl) {
            // 라이브러리의 테스트 매니페스트에는 supportsRtl이 없어, 켜지 않으면 창이 받은 방향을 무시한다.
            composeRule.activity.applicationInfo.flags = composeRule.activity.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        composeRule.setContent {
            val icon = rememberVectorPainter(PreviewSampleIcons.Plus)
            val groups =
                labels.map { group ->
                    PushlogMenuSheetGroup(
                        group.map { label ->
                            val itemDescription = if (describe) "$label 설명" else null
                            PushlogMenuSheetItem(label, { calls += label }, itemDescription, if (label == iconLabel) icon else null)
                        },
                    )
                }
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides layoutDirection) {
                PushlogTheme(darkTheme = false) {
                    PushlogMenuSheet(
                        visible = true,
                        onDismissRequest = { calls += it },
                        groups = groups,
                        modifier = Modifier.testTag(SHEET),
                        title = title,
                        description = description,
                        contentDescription = "메뉴",
                        showCloseButton = showCloseButton,
                    )
                }
            }
        }
        // Dialog는 inset을 받기 전까지 내용을 창보다 1px 크게 잰다.
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 0)
    }

    private fun tap(
        x: Float,
        y: Float,
    ) {
        composeRule.sheetWindow().performTouchInput { click(Offset(x, y)) }
        composeRule.waitForIdle()
    }

    private fun sheet(): DpRect = composeRule.onNodeWithTag(SHEET).getUnclippedBoundsInRoot()

    /** 라벨과 설명은 항목에 합쳐져 있어 항목 전체의 자리가 나온다. */
    private fun item(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun lineLeft(
        text: String,
        line: Int = 0,
    ): Float = textBounds(text).left.value + textLayout(text).getLineLeft(line)

    private fun lineRight(
        text: String,
        line: Int = 0,
    ): Float = textBounds(text).left.value + textLayout(text).getLineRight(line)

    private fun wrappedLines(text: String): IntRange =
        (0 until textLayout(text).lineCount).also { assertTrue("$text is on one line", it.last > 0) }

    /** 글자에 꼭 맞는 자리. 글자보다 넓으면 이 자리로는 정렬을 알 수 없다. */
    private fun hugged(text: String): DpRect =
        textBounds(text).also { assertTrue("$text is ${it.width} wide", it.width < MAX_HUGGED_WIDTH) }

    private fun textBounds(text: String): DpRect = composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun textLayout(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule
            .onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }

    private companion object {
        const val SHEET = "sheet"
        const val TITLE = "제목"
        const val CENTER_X = 200f
        const val HALF_PIXEL = 0.5f

        // 시트의 좌우 여백 16dp와 항목의 좌우 여백 16dp.
        const val TEXT_START = 32f

        // 아이콘 22dp와 간격 14dp.
        const val ICON_AND_GAP = 36f

        // 항목의 위아래 여백 14dp씩.
        const val VERTICAL_PADDING = 28
        const val SWIPES = 20
        val MAX_HUGGED_WIDTH = 120.dp
        val LONG_LABEL = "아주 긴 라벨 ".repeat(20).trim()
    }
}
