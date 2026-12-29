package com.citytexi.pushlog.core.designsystem.component.select

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** 창 없이 조합한 목록. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectListTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var values by mutableStateOf(emptyList<Int>())
    private val highlight = SelectHighlight { true }
    private val picked = mutableListOf<Int>()
    private var neutral = Color.Unspecified
    private var neutralSubtle = Color.Unspecified
    private var disabled = Color.Unspecified

    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun indicesSurviveWideShortWindowWhenSingle() = assertIndices(multiple = false)

    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun indicesSurviveWideShortWindowWhenMultiple() = assertIndices(multiple = true)

    @Test
    fun rowIsOneNode() {
        values = listOf(0)
        val described = PushlogSelectItem(0, itemLabel(0), description = DESCRIPTION)
        show(listOf(PushlogSelectGroup(listOf(described, PushlogSelectItem(1, itemLabel(1))), label = GROUP)))

        composeRule.onNode(hasText(itemLabel(0)) and hasText(DESCRIPTION)).assertIsSelected()
        composeRule.onNodeWithText(itemLabel(1)).assertIsNotSelected()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assert(hasText(GROUP))
    }

    @Test
    fun disabledRowIgnoresTap() {
        show(listOf(PushlogSelectGroup(numberedItems(3, disabled = setOf(1)))))
        composeRule.onNodeWithText(itemLabel(1)).assertIsNotEnabled().performClick()
        assertEquals(emptyList<Int>(), picked)
        composeRule.onNodeWithText(itemLabel(2)).performClick()
        assertEquals(listOf(2), picked)
    }

    @Test
    fun emptyGroupsShowOnlyPadding() {
        show(emptyList())
        val list = composeRule.selectListBounds()
        assertEquals(16.dp, list.bottom - list.top)
    }

    @Test
    fun checkIsAtStartEdgeInRtl() {
        values = listOf(0)
        val groups = listOf(PushlogSelectGroup(listOf(PushlogSelectItem(0, SQUARES), PushlogSelectItem(1, "$SQUARES$SQUARES"))))
        show(groups, LayoutDirection.Rtl)
        val row = composeRule.onNodeWithText(SQUARES)
        val pixels = row.captureToImage().toPixelMap()
        val labelLeft = composeRule.onNodeWithText(SQUARES, useUnmergedTree = true).getUnclippedBoundsInRoot().left
        val left = pixels.columnsOf(neutral).filter { it < labelLeft.value - 1 }

        assertTrue("no check left of the label", left.isNotEmpty())
        assertTrue("check $left is not at the edge", left.all { it in PADDING until PADDING + CHECK })
        // 고르지 않은 줄에는 없다.
        val other = composeRule.onNodeWithText("$SQUARES$SQUARES")
        val otherLeft = composeRule.onNodeWithText("$SQUARES$SQUARES", useUnmergedTree = true).getUnclippedBoundsInRoot().left
        assertEquals(
            emptyList<Int>(),
            other
                .captureToImage()
                .toPixelMap()
                .columnsOf(neutral)
                .filter { it < otherLeft.value - 1 },
        )
    }

    @Test
    fun rowColorsFollowEnabled() {
        val icon = ColorPainter(Color.Red)
        val items =
            listOf(
                PushlogSelectItem(0, SQUARES, SQUARES.repeat(2), icon),
                PushlogSelectItem(1, SQUARES.repeat(3), SQUARES.repeat(4), icon, enabled = false),
            )
        show(listOf(PushlogSelectGroup(items)))
        assertEquals(listOf(neutral, neutral, neutralSubtle), rowColors(items[0]))
        assertEquals(listOf(disabled, disabled, disabled), rowColors(items[1]))
    }

    @Test
    fun toggleRecomposesOnlyChangedRow() {
        show(listOf(PushlogSelectGroup(numberedItems(8))), multiple = true)
        val rows = countRowCompositions { composeRule.onNodeWithText(itemLabel(3)).performClick() }
        composeRule.onNodeWithText(itemLabel(3)).assertIsSelected()
        assertEquals(1, rows)
    }

    @Test
    fun highlightRecomposesOnlyTwoRows() {
        highlight.moveByMouse(1)
        show(listOf(PushlogSelectGroup(numberedItems(8))))
        assertEquals(2, countRowCompositions { composeRule.runOnIdle { highlight.moveByMouse(5) } })
        assertEquals(2, countRowCompositions { composeRule.runOnIdle { highlight.moveByKeyboard(3) } })
        assertEquals(2, countRowCompositions { composeRule.runOnIdle { highlight.moveByKeyboard(4) } })
        assertEquals("same row", 1, countRowCompositions { composeRule.runOnIdle { highlight.moveByKeyboard(4) } })
    }

    @Test
    fun scrollAndHighlightDoNotRemeasure() {
        val scroll = SelectListScroll(ScrollState(0), revealed = false)
        scroll.recordItem(0, 8, 48)
        var viewport by mutableStateOf(100.dp)
        var measures = 0
        composeRule.setContent {
            Box(
                Modifier
                    .height(viewport)
                    .selectListReveal(scroll, 8.dp) { highlight.index }
                    .layout { measurable, constraints ->
                        measures++
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }.verticalScroll(scroll.state),
            ) { Box(Modifier.size(100.dp, 1000.dp)) }
        }
        composeRule.waitForIdle()
        measures = 0
        composeRule.runOnIdle {
            highlight.moveByMouse(0)
            scroll.state.dispatchRawDelta(300f)
        }
        composeRule.waitForIdle()
        assertEquals(300, scroll.state.value)
        assertEquals(0, measures)
        // 대조군: 뷰포트가 바뀌면 센다.
        viewport = 80.dp
        composeRule.waitForIdle()
        assertTrue("measure was not counted", measures > 0)
    }

    // 누른 채 목록 밖으로 끌면 이런 자리가 온다.
    @Test
    fun itemAtIgnoresPlacesOutsideViewport() {
        val scroll = SelectListScroll(ScrollState(0), revealed = false)
        scroll.recordItem(0, 0, 100)
        scroll.recordItem(1, 100, 1000)
        composeRule.setContent {
            Box(Modifier.height(100.dp).verticalScroll(scroll.state)) { Box(Modifier.size(100.dp, 1000.dp)) }
        }
        composeRule.runOnIdle { scroll.state.dispatchRawDelta(50f) }
        composeRule.runOnIdle {
            assertEquals(listOf(0, 1), listOf(0f, 99f).map(scroll::itemAt))
            assertEquals(listOf(null, null), listOf(-1f, 100f).map(scroll::itemAt))
        }
    }

    @OptIn(InternalComposeTracingApi::class)
    private fun countRowCompositions(change: () -> Unit): Int {
        val tracer = RowTracer()
        Composer.setTracer(tracer)
        try {
            change()
            composeRule.waitForIdle()
        } finally {
            Composer.setTracer(null)
        }
        return tracer.rows
    }

    private fun assertIndices(multiple: Boolean) {
        values = listOf(1)
        show(
            listOf(PushlogSelectGroup(numberedItems(20).take(8), "첫째"), PushlogSelectGroup(numberedItems(20).drop(8), "둘째")),
            multiple = multiple,
            width = 800.dp,
        )
        val before = assertVisibleIndices()
        composeRule.selectListScroller().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        composeRule.waitForIdle()
        val after = assertVisibleIndices()
        assertTrue("first row is hidden before scroll: $before", 0 in before && 19 !in before)
        assertTrue("last row is hidden after scroll: $after", 19 in after && 0 !in after)
    }

    /** 보이는 줄의 순번이 라벨의 번호와 같은지 보고 그 순번을 돌려준다. */
    private fun assertVisibleIndices(): List<Int> {
        val list = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo)).fetchSemanticsNode()
        val collection = checkNotNull(info(list.id)?.collectionInfo)
        assertEquals(20 to 1, collection.rowCount to collection.columnCount)
        val rows =
            (0 until 20).mapNotNull { index ->
                val node = composeRule.onNodeWithText(itemLabel(index)).fetchSemanticsNode()
                // 가려진 줄은 빈 노드로 온다.
                info(node.id)?.takeIf { it.isVisibleToUser }?.let { index to checkNotNull(it.collectionItemInfo) }
            }
        rows.forEach { (index, item) ->
            assertEquals(index to 0, item.rowIndex to item.columnIndex)
            assertEquals(1 to 1, item.rowSpan to item.columnSpan)
        }
        return rows.map { it.first }
    }

    private fun show(
        groups: List<PushlogSelectGroup<Int>>,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        multiple: Boolean = false,
        width: Dp = WIDTH,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                PushlogTheme(darkTheme = false) {
                    neutral = PushlogTheme.color.fg.neutral
                    neutralSubtle = PushlogTheme.color.fg.neutralSubtle
                    disabled = PushlogTheme.color.fg.disabled
                    val selection = rememberSelectSelection(values, multiple) { values = it }
                    Box(Modifier.width(width)) {
                        TestSelectList(
                            state = remember { ModalLayerState(initiallyShown = true) },
                            groups = groups,
                            selection = selection,
                            highlight = highlight,
                            onPick = {
                                picked += it.value
                                if (multiple) selection.toggle(it.value)
                            },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun composeView(): View {
        var view: View = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
        while (view is ViewGroup && view.javaClass.simpleName != "AndroidComposeView") view = view.getChildAt(0)
        return view
    }

    private fun info(id: Int): AccessibilityNodeInfo? = composeView().accessibilityNodeProvider.createAccessibilityNodeInfo(id)

    /** 앞 아이콘, 라벨, 설명의 색. */
    private fun rowColors(item: PushlogSelectItem<Int>): List<Color> {
        val row = composeRule.onNodeWithText(item.label).captureToImage().toPixelMap()
        val texts =
            listOf(item.label, checkNotNull(item.description)).map {
                composeRule.onNodeWithText(it, useUnmergedTree = true).captureToImage().toPixelMap()
            }
        return listOf(row.contentColor(0 until PADDING + ICON)) + texts.map { it.contentColor(0 until it.width) }
    }

    /** [columns]에서 가장 넓게 칠해진 글자색. 가장자리에는 다른 색과 비슷한 중간색이 섞여 있다. */
    private fun PixelMap.contentColor(columns: IntRange): Color {
        val counts =
            listOf(neutral, neutralSubtle, disabled).associateWith { color ->
                columns.sumOf { x -> (0 until height).count { y -> this[x, y].near(color) } }
            }
        val (color, count) = counts.maxBy { it.value }
        assertTrue("no pixel has an expected content color", count > 0)
        return color
    }

    private fun PixelMap.columnsOf(color: Color): List<Int> =
        (0 until width).filter { x -> (0 until height).any { y -> this[x, y].near(color) } }

    private fun Color.near(other: Color): Boolean =
        listOf(Color::red, Color::green, Color::blue).all { abs(it(this) - it(other)) <= CHANNEL_TOLERANCE }

    /** 항목 줄의 조합이 몇 번 실행됐는지 센다. */
    @OptIn(InternalComposeTracingApi::class)
    private class RowTracer : CompositionTracer {
        var rows = 0

        override fun traceEventStart(
            key: Int,
            dirty1: Int,
            dirty2: Int,
            info: String,
        ) {
            if (".SelectItemRow (" in info) rows++
        }

        override fun traceEventEnd() = Unit

        override fun isTraceInProgress(): Boolean = true
    }

    private companion object {
        const val GROUP = "그룹"
        const val DESCRIPTION = "설명"
        const val SQUARES = "■■"
        const val PADDING = 16
        const val CHECK = 14
        const val ICON = 22
        const val CHANNEL_TOLERANCE = 2f / 255f
        val WIDTH: Dp = 320.dp
    }
}
